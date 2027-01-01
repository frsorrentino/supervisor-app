package it.pixelbox.cmwatch.mobile.notes

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import it.pixelbox.cmwatch.contract.CmdOp
import it.pixelbox.cmwatch.contract.CmdResult
import it.pixelbox.cmwatch.contract.Freshness
import it.pixelbox.cmwatch.data.NoteReminders
import it.pixelbox.cmwatch.data.NotesOutbox
import it.pixelbox.cmwatch.data.Repo
import it.pixelbox.cmwatch.mobile.PhoneApp
import it.pixelbox.cmwatch.mobile.R
import it.pixelbox.cmwatch.pairing.FirebaseBoot
import it.pixelbox.cmwatch.rules.ShareLimits
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Le note sul telefono (app-note-31-12): la coda di [NotesOutbox] col canale dell'app, e quando allinearle. Vive con l'app e non con la
 * pagina: ciò che è in coda parte anche a pagina chiusa. Si manda solo se il PC ha parlato da poco: con lo Yoga spento un comando resterebbe
 * sul bus ad aspettarlo. Al suo ritorno lo stato arriva da solo (stream o sveglia FCM), e con lui parte la coda.
 */
class NotesHost(private val app: PhoneApp, private val scope: CoroutineScope) {
    private val opened = scope.async(Dispatchers.IO, start = kotlinx.coroutines.CoroutineStart.LAZY) {
        NotesOutbox(File(app.filesDir, "note"), copyWords = { app.getString(R.string.notes_copy_words) })
    }
    suspend fun box(): NotesOutbox = opened.await()

    /** Le scritture delle note, una alla volta e nell'ordine in cui sono state fatte. */
    val writes = Dispatchers.IO.limitedParallelism(1)
    /** Per i fogli aperti: una scrittura partita finisce anche se la pagina si chiude. */
    val ui = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @OptIn(FlowPreview::class)
    fun start() {
        // Con l'accesso limitato le note non esistono: né l'icona né la voce in «Condividi».
        scope.launch { app.repo.snapshot.map { it.state?.guest != null || guest() }.distinctUntilChanged().collect { icon(!it) } }
        scope.launch(Dispatchers.IO) {
            val box = box()
            launch { app.repo.snapshot.map { it.state?.notes?.cursor to (it.freshness is Freshness.Stale) }.distinctUntilChanged().collect { sync() } }
            launch { box.notes.map { l -> l.map { it.id to it.date } }.distinctUntilChanged().collect { remind() } }
            launch { box.notes.debounce(1_500).collect { if (box.waiting) sync() } }
        }
    }

    private val reminders by lazy { NoteReminders(File(app.filesDir, "avvisi-note"), java.time.ZonedDateTime::now, NoteBell(app)) }

    /** Gli avvisi degli impegni (app-note-date-31-12), con le note che sono qui: suona ciò che è arrivato e mette la prossima sveglia. */
    suspend fun remind() { val box = box(); withContext(writes) { reminders.check(if (guest()) emptyList() else box.notes.value) } }

    private fun guest() = FirebaseBoot.active?.gid != null

    private fun icon(on: Boolean) {
        for (c in listOf(NotesActivity::class.java, NoteShareActivity::class.java)) runCatching {
            val name = ComponentName(app, c)
            val want = if (on) PackageManager.COMPONENT_ENABLED_STATE_DEFAULT else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            if (app.packageManager.getComponentEnabledSetting(name) != want) app.packageManager.setComponentEnabledSetting(name, want, PackageManager.DONT_KILL_APP)
        }
    }

    /** Manda la coda e legge ciò che è cambiato, se il PC c'è. Ciò che resta lo riprende [NotesWorker], ogni quarto d'ora e con la rete. */
    suspend fun sync() {
        val box = box()
        val snap = app.repo.snapshot.value; val st = snap.state; val notes = st?.notes
        if (notes != null && st.guest == null && !guest() && snap.freshness !is Freshness.Stale && app.isOnline()) withContext(Dispatchers.IO) { box.sync(link, notes.cursor) }
        if (box.waiting) NotesWorker.arm(app) else NotesWorker.stop(app)
    }

    /** L'immagine di una nota: se non è qui la chiede al PC, e la tiene. */
    suspend fun picture(id: String, name: String): File? {
        val box = box()
        box.image(id, name)?.let { return it }
        if (app.repo.snapshot.value.freshness is Freshness.Stale) return null
        return withContext(Dispatchers.IO) { if (box.fetch(id, name, link)) box.image(id, name) else null }
    }

    /** Cosa si è potuto prendere da un'immagine scelta o condivisa. */
    sealed interface Picked {
        class Ok(val pic: NotesOutbox.Pic) : Picked
        class No(val why: String) : Picked
    }

    /** L'immagine com'è, byte per byte: mai ridotta di nascosto (Franz, 02/12). */
    suspend fun read(uri: Uri): Picked = withContext(Dispatchers.IO) {
        val mime = app.contentResolver.getType(uri)?.lowercase()?.let { if (it == "image/jpg") "image/jpeg" else it }
        if (mime !in TYPES) return@withContext Picked.No(app.getString(R.string.notes_image_type))
        val max = app.repo.snapshot.value.state?.share?.let(ShareLimits::maxFileBytes)?.takeIf { it > 0 } ?: MAX
        val bytes = runCatching { app.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull() ?: return@withContext Picked.No(app.getString(R.string.share_unreadable))
        if (bytes.size > max) Picked.No(app.getString(R.string.notes_image_big, android.text.format.Formatter.formatShortFileSize(app, max)))
        else Picked.Ok(NotesOutbox.Pic(mime!!, bytes))
    }

    private val link = object : NotesOutbox.Link {
        override suspend fun send(op: CmdOp, arg: String?): CmdResult? {
            val id = UUID.randomUUID().toString()
            return (app.repo.deliver(op, null, arg, id) as? Repo.Delivery.Done)?.result.also { app.repo.forget(id) }
        }

        override suspend fun upload(mime: String, bytes: ByteArray, name: String): String? {
            val sh = app.repo.snapshot.value.state?.share ?: return null
            return runCatching { app.repo.shareFilm(mime, bytes, name, sh.maxBytes, sh.takeIf { it.parts }?.maxPartsBytes) }.getOrNull()
        }

        override suspend fun file(path: String): ByteArray? = (app.repo.openFile(null, path) as? Repo.Opened.Ok)?.file?.bytes
    }

    private companion object {
        val TYPES = setOf("image/jpeg", "image/png", "image/webp", "image/gif", "image/heic")
        const val MAX = 25L * 1024 * 1024
    }
}

/** Il giro di riserva delle note in coda: solo finché ce n'è una, con la rete, ogni quarto d'ora. */
class NotesWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as PhoneApp
        app.repo.refresh()
        withTimeoutOrNull(5_000) { app.repo.snapshot.first { it.state != null } }
        app.notes.sync()
        return Result.success()
    }

    companion object {
        private const val NAME = "note"
        fun arm(ctx: Context) {
            val net = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
            val req = PeriodicWorkRequestBuilder<NotesWorker>(15, TimeUnit.MINUTES).setInitialDelay(15, TimeUnit.MINUTES).setConstraints(net).build()
            WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, req)
        }
        fun stop(ctx: Context) { WorkManager.getInstance(ctx).cancelUniqueWork(NAME) }
    }
}
