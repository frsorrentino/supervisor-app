package it.pixelbox.cmwatch.mobile.root

import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.CancellationSignal
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import android.security.keystore.StrongBoxUnavailableException
import it.pixelbox.cmwatch.crypto.RootFirma
import kotlinx.coroutines.suspendCancellableCoroutine
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PrivateKey
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import kotlin.coroutines.resume

/**
 * app-root-approva-07-12: la chiave con cui il telefono firma i comandi di root dello Yoga (PROTOCOLLO.md di approva-root, §5, tipo
 * `keystore`). EC P-256 nell'Android Keystore, nel chip StrongBox se c'è; non esportabile e mai sincronizzata, per questo non una
 * passkey (su Android le passkey vanno nel Gestore password di Google e si sincronizzano). Ogni uso chiede l'impronta (timeout 0,
 * solo biometria forte); un'impronta aggiunta al telefono annulla la chiave e si registra di nuovo. La firma è SHA256withECDSA del
 * valore (D o R di [RootFirma]), in DER.
 *
 * Due alias: quello attivo, confermato sullo Yoga, e quello in prova durante una registrazione. La chiave nuova nasce con un alias suo
 * e diventa attiva solo dopo il «si» sullo Yoga; una registrazione rifiutata o scaduta la toglie e lascia la vecchia com'era, come il
 * servizio, che sostituisce la chiave solo dopo la conferma.
 */
object RootKey {
    private const val PREFIX = "approva-root-"
    private const val PREFS = "root_key"
    private fun ks() = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

    /** La chiave confermata sullo Yoga: alias, impronta, da quando, se sta nel chip StrongBox. */
    data class Attiva(val alias: String, val impronta: String, val at: Long, val strongBox: Boolean)
    /** La registrazione in corso: la chiave nuova aspetta il «si» sullo Yoga. */
    data class Pendente(val alias: String, val regId: String, val impronta: String, val scade: Long, val strongBox: Boolean)

    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    fun attiva(c: Context): Attiva? = prefs(c).run {
        val a = getString("alias", null) ?: return null
        if (!ks().containsAlias(a)) return null
        Attiva(a, getString("impronta", "")!!, getLong("at", 0), getBoolean("strong", false))
    }
    fun pendente(c: Context): Pendente? = prefs(c).run {
        val a = getString("p_alias", null) ?: return null
        if (!ks().containsAlias(a)) return null
        Pendente(a, getString("p_reg", "")!!, getString("p_impronta", "")!!, getLong("p_scade", 0), getBoolean("p_strong", false))
    }
    fun segnaPendente(c: Context, p: Pendente) {
        prefs(c).edit().putString("p_alias", p.alias).putString("p_reg", p.regId).putString("p_impronta", p.impronta).putLong("p_scade", p.scade).putBoolean("p_strong", p.strongBox).apply()
    }
    /** Dopo il «si» sullo Yoga: la chiave in prova diventa quella attiva e la vecchia si toglie. */
    fun conferma(c: Context, nowS: Long) {
        val p = pendente(c) ?: return
        val old = prefs(c).getString("alias", null)
        prefs(c).edit().putString("alias", p.alias).putString("impronta", p.impronta).putLong("at", nowS).putBoolean("strong", p.strongBox)
            .remove("p_alias").remove("p_reg").remove("p_impronta").remove("p_scade").remove("p_strong").apply()
        if (old != null && old != p.alias) togliAlias(old)
    }
    /** Registrazione rifiutata, scaduta o fallita: via la chiave nuova, resta quella attiva. */
    fun scarta(c: Context) {
        prefs(c).getString("p_alias", null)?.let(::togliAlias)
        prefs(c).edit().remove("p_alias").remove("p_reg").remove("p_impronta").remove("p_scade").remove("p_strong").apply()
    }
    /** «Togli la chiave»: il telefono non firma più finché non si registra di nuovo. */
    fun togli(c: Context) {
        scarta(c)
        prefs(c).getString("alias", null)?.let(::togliAlias)
        prefs(c).edit().clear().apply()
    }

    fun aliasPer(regId: String) = PREFIX + regId.take(16)
    fun spki(alias: String): ByteArray? = ks().getCertificate(alias)?.publicKey?.encoded

    /**
     * Crea la chiave `alias`. `challenge` va nell'attestazione del Keystore (il nonce della finestra di registrazione): la catena la
     * manda [attestazione]. Ritorna la SPKI e se sta nel chip StrongBox.
     */
    fun crea(alias: String, challenge: ByteArray): Pair<ByteArray, Boolean> {
        fun spec(strongBox: Boolean) = KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_SIGN)
            .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
            .setDigests(KeyProperties.DIGEST_SHA256)
            .setUserAuthenticationRequired(true)
            .setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
            .setInvalidatedByBiometricEnrollment(true)
            .setAttestationChallenge(challenge)
            .setIsStrongBoxBacked(strongBox)
            .build()
        togliAlias(alias)
        val g = KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC, "AndroidKeyStore")
        val strong = try { g.initialize(spec(true)); g.generateKeyPair(); true } catch (_: StrongBoxUnavailableException) {
            g.initialize(spec(false)); g.generateKeyPair(); false
        }
        return spki(alias)!! to strong
    }

    /** La catena di attestazione, in base64url (§8: accettata e registrata dal servizio, non verificata in v1). */
    fun attestazione(alias: String): List<String> = ks().getCertificateChain(alias)?.map { RootFirma.b64u(it.encoded) }.orEmpty()

    private fun togliAlias(alias: String) { ks().run { if (containsAlias(alias)) deleteEntry(alias) } }

    /** Il telefono può chiedere l'impronta: c'è un'impronta registrata e la biometria forte. */
    fun biometriaPronta(c: Context): Boolean =
        c.getSystemService(BiometricManager::class.java)?.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS

    sealed interface Esito {
        class Firmato(val der: ByteArray, val spki: ByteArray) : Esito
        /** Un'impronta aggiunta, o il blocco schermo tolto: la chiave non vale più e il telefono va registrato di nuovo. */
        data object ChiaveAnnullata : Esito
        data object NessunaChiave : Esito
        data object Annullato : Esito
        data class Errore(val testo: String) : Esito
    }

    /** Chiede l'impronta col prompt di sistema e firma `valore` con la chiave `alias`, sbloccata solo per questa firma. */
    suspend fun firma(context: Context, alias: String, valore: ByteArray, titolo: String, sotto: String, annulla: String): Esito {
        val spki = spki(alias) ?: return Esito.NessunaChiave
        val sig = try {
            Signature.getInstance("SHA256withECDSA").apply { initSign(ks().getKey(alias, null) as PrivateKey) }
        } catch (_: KeyPermanentlyInvalidatedException) { return Esito.ChiaveAnnullata }
        return suspendCancellableCoroutine { cont ->
            val cancel = CancellationSignal()
            cont.invokeOnCancellation { cancel.cancel() }
            val prompt = BiometricPrompt.Builder(context).setTitle(titolo).setSubtitle(sotto)
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .setNegativeButton(annulla, context.mainExecutor) { _, _ -> if (cont.isActive) cont.resume(Esito.Annullato) }
                .build()
            prompt.authenticate(BiometricPrompt.CryptoObject(sig), cancel, context.mainExecutor, object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    val r = runCatching { result.cryptoObject!!.signature!!.run { update(valore); sign() } }
                    if (cont.isActive) cont.resume(r.fold({ Esito.Firmato(it, spki) }, { Esito.Errore(it.message ?: it.javaClass.simpleName) }))
                }
                override fun onAuthenticationError(code: Int, msg: CharSequence) {
                    if (!cont.isActive) return
                    cont.resume(if (code == BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED || code == BiometricPrompt.BIOMETRIC_ERROR_CANCELED) Esito.Annullato else Esito.Errore(msg.toString()))
                }
            })
        }
    }
}
