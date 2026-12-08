<script lang="ts">
  import type { CmdResult } from './contract'
  import HoldButton from './HoldButton.svelte'
  import { locale } from './lang'
  import { formattaCodice, motivoRifiuto, RP_ID } from './rootCard'
  import { normalizzaCodice } from './rootFirma'
  import { leggiChiave, salvaChiave, type ChiaveWeb, type InfoRegistrazione, type Registrazione } from './rootWebauthn'
  import { t } from './t'
  // app-root-approva-07-12 (mockup docs/mockup/2026-12-07-root, schermate D ed E, approvato l'08/12 alle 07:06): la registrazione del
  // dispositivo per i comandi di root (PROTOCOLLO.md di approva-root, §8). Tre passi: sullo Yoga «sudo approva-root registra» nella
  // console di testo, il codice che compare, poi «Crea la chiave e registra»: root_reg_info dà reg_id e nonce, la chiave nasce, firma R
  // e va allo Yoga con root_registra; l'impronta da confrontare resta a schermo finché sullo Yoga non scrivono «si» (root_reg_stato).
  // Gemello di RootSetupScreen.kt; sul telefono la chiave sta nel Keystore, qui è una credenziale WebAuthn.
  let { onInfo, onRegistra, onStato, crea, keyKind = t.root.kvKeyWeb }: {
    onInfo: () => Promise<CmdResult | null>
    onRegistra: (c: Extract<Registrazione, { ok: true }>['cmd']) => Promise<CmdResult | null>
    onStato: (regId: string) => Promise<CmdResult | null>
    crea: (info: InfoRegistrazione, codice: string) => Promise<Registrazione>
    keyKind?: string
  } = $props()

  let chiave = $state<ChiaveWeb | null>(leggiChiave())
  let codice = $state('')
  let fase = $state<'vuoto' | 'creo' | 'conferma'>(chiave && !chiave.confermata ? 'conferma' : 'vuoto')
  let errore = $state<string | null>(null)
  let scade = $state<number | null>(null)
  const pronto = $derived(normalizzaCodice(codice) != null)
  const hm = (s: number) => new Date(s * 1000).toLocaleTimeString(locale, { hour: '2-digit', minute: '2-digit' })
  const giorno = (s: number) => new Date(s * 1000).toLocaleDateString(locale, { day: 'numeric', month: 'long', year: 'numeric' })
  const why = (r: CmdResult | null) => (!r ? t.noAnswer : r.ok ? null : motivoRifiuto(r.codice) === 'altro' ? r.text : t.root.why[motivoRifiuto(r.codice)])

  async function registra() {
    errore = null
    fase = 'creo'
    const info = await onInfo()
    const no = why(info)
    if (no || !info?.risposta) { fase = 'vuoto'; errore = no ?? t.noAnswer; return }
    const i = info.risposta as unknown as InfoRegistrazione
    const c = await crea(i, codice)
    if (!c.ok) { fase = 'vuoto'; errore = t.root.why[c.errore] ?? c.testo ?? c.errore; return }
    const r = await onRegistra(c.cmd)
    const no2 = why(r)
    if (no2) { fase = 'vuoto'; errore = no2; return }
    chiave = { credential_id: c.cmd.credential_id, impronta: c.impronta, at: Math.round(Date.now() / 1000), reg_id: i.reg_id, confermata: false }
    salvaChiave(chiave)
    scade = i.scade
    fase = 'conferma'
    codice = ''
  }

  // Mentre si aspetta il «si» sullo Yoga: root_reg_stato ogni 3 s, finché non è confermata, rifiutata o scaduta.
  $effect(() => {
    if (fase !== 'conferma' || !chiave) return
    const regId = chiave.reg_id
    let stop = false
    const giro = async () => {
      if (stop) return
      const r = await onStato(regId)
      if (stop) return
      const s = (r?.risposta as { stato?: string } | undefined)?.stato
      if (s === 'confermata') { chiave = { ...chiave!, confermata: true, at: Math.round(Date.now() / 1000) }; salvaChiave(chiave); fase = 'vuoto'; return }
      if (s === 'rifiutata' || s === 'scaduta' || (r && !r.ok)) { errore = s === 'rifiutata' ? t.root.refused : s === 'scaduta' ? t.root.expired : why(r); togli(); return }
      setTimeout(giro, 3000)
    }
    void giro()
    return () => { stop = true }
  })

  function togli() {
    const id = chiave?.credential_id
    chiave = null; salvaChiave(null); fase = 'vuoto'
    // La credenziale resta nel gestore delle chiavi del browser: si segnala che non serve più, dove il browser lo sa fare.
    const pk = typeof PublicKeyCredential !== 'undefined' ? PublicKeyCredential as unknown as { signalUnknownCredential?: (x: { rpId: string; credentialId: string }) => Promise<void> } : null
    if (id) void pk?.signalUnknownCredential?.({ rpId: RP_ID, credentialId: id }).catch(() => {})
  }
  const gruppi = (s: string) => s.split(' ')
</script>

<div class="page" data-testid="root-setup">
  {#if chiave?.confermata}
    <div class="card">
      <p class="okline good"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M20 13c0 5-3.5 7.5-7.66 8.95a1 1 0 0 1-.67-.01C7.5 20.5 4 18 4 13V6a1 1 0 0 1 1-1c2 0 4.5-1.2 6.24-2.72a1.17 1.17 0 0 1 1.52 0C14.51 3.81 17 5 19 5a1 1 0 0 1 1 1z M9 12l2 2 4-4" /></svg>{t.root.done}</p>
      <div class="fp" aria-label={chiave.impronta}>{#each gruppi(chiave.impronta) as g}<span>{g}</span>{/each}</div>
      <dl class="kv"><dt>{t.root.kvKey}</dt><dd>{keyKind}</dd><dt>{t.root.kvUse}</dt><dd>{t.root.kvUseText}</dd></dl>
      <p class="sub">{t.root.doneSince(giorno(chiave.at))}</p>
      <div class="rm"><HoldButton label={t.root.remove} tone="red" ms={1200} said={t.root.removeSaid} onDone={togli} testid="root-togli" /></div>
    </div>
    <p class="intro small">{t.root.note}</p>
  {:else if fase === 'conferma' && chiave}
    <div class="card">
      <p class="okline wait"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M10 2h4 M12 14l3-3 M12 22a8 8 0 1 0 0-16 8 8 0 0 0 0 16" /></svg>{t.root.confirmTitle}</p>
      <p class="intro flush">{t.root.confirmText}</p>
      <div class="fp" data-testid="root-impronta">{#each gruppi(chiave.impronta) as g}<span>{g}</span>{/each}</div>
      <dl class="kv"><dt>{t.root.kvKey}</dt><dd>{keyKind}</dd><dt>{t.root.kvUse}</dt><dd>{t.root.kvUseText}</dd>{#if scade}<dt>{t.root.kvWindow}</dt><dd>{t.root.kvWindowText(hm(scade))}</dd>{/if}</dl>
    </div>
    <p class="intro small">{t.root.note}</p>
  {:else}
    <p class="intro">{t.root.setupIntro}</p>
    <div class="card">
      <div class="stp"><span class="n">1</span><div><p>{t.root.step1}</p><code class="code">sudo approva-root registra</code></div></div>
      <div class="stp"><span class="n" class:done={pronto}>2</span><div><label for="root-codice">{t.root.step2}</label>
        <input id="root-codice" class="field" value={codice} oninput={(e) => { codice = formattaCodice(e.currentTarget.value); e.currentTarget.value = codice }}
          autocomplete="off" autocapitalize="characters" spellcheck="false" inputmode="text" enterkeyhint="go" maxlength="11" placeholder="XXXXX-XXXXX" aria-label={t.root.codeLabel}
          onkeydown={(e) => { if (e.key === 'Enter' && pronto && fase === 'vuoto') void registra() }} data-testid="root-codice" /></div></div>
      <div class="stp"><span class="n">3</span><div><p>{t.root.step3}</p>
        <button type="button" class="primary" disabled={!pronto || fase !== 'vuoto'} onclick={registra} data-testid="root-crea">
          <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 10a2 2 0 0 0-2 2c0 1.02-.1 2.51-.26 4 M14 13.12c0 2.38 0 6.38-1 8.88 M17.29 21.02c.12-.6.43-2.3.5-3.02 M2 12a10 10 0 0 1 18-6 M2 16h.01 M21.8 16c.2-2 .131-5.354 0-6 M5 19.5C5.5 18 6 15 6 12a6 6 0 0 1 .34-2 M8.65 22c.21-.66.45-1.32.57-2 M9 6.8a6 6 0 0 1 9 5.2v2" /></svg>
          {fase === 'creo' ? t.root.creating : t.root.create}</button></div></div>
    </div>
  {/if}
  {#if errore}<p class="err" role="alert">{errore}</p>{/if}
</div>

<style>
  .page { padding: 0 0 24px; }
  svg { width: 22px; height: 22px; fill: none; stroke: currentColor; stroke-width: 2; stroke-linecap: round; stroke-linejoin: round; flex: none; }
  .intro { margin: 6px 20px 0; font: 400 15.5px/1.45 var(--sans); color: var(--tx2); }
  .intro.flush { margin: 10px 0 0; color: var(--tx); }
  .intro.small { font-size: 14px; margin-top: 14px; }
  .card { margin: 16px 12px 0; background: var(--s1); border: 1px solid var(--line); border-radius: var(--angolo); padding: 16px; }
  .stp { display: grid; grid-template-columns: 28px 1fr; gap: 10px; align-items: start; }
  .stp + .stp { margin-top: 18px; }
  .n { width: 26px; height: 26px; border-radius: 50%; background: var(--s3); display: grid; place-items: center; font: 600 14px var(--display); transition: background-color .2s, color .2s; }
  .n.done { background: var(--good); color: var(--bg); }
  .stp p, .stp label { display: block; margin: 2px 0 0; font: 400 15.5px/1.4 var(--sans); }
  .code { margin-top: 8px; display: block; padding: 10px 12px; border-radius: 12px; background: var(--bg); border: 1px solid var(--line); font: 400 14px var(--mono); user-select: all; }
  .field { margin-top: 8px; width: 100%; box-sizing: border-box; height: 56px; border-radius: 12px; background: var(--s2); border: 1px solid #4a4a4a; padding: 0 14px;
    font: 500 22px var(--mono); letter-spacing: .14em; color: var(--tx); caret-color: var(--wait); text-transform: uppercase; }
  .field::placeholder { color: var(--tx3); opacity: .5; }
  .field:focus-visible { outline: 2px solid var(--wait); outline-offset: 1px; }
  .primary { margin-top: 12px; width: 100%; height: 52px; border-radius: 999px; border: 0; background: var(--act); color: var(--on-act); display: flex; align-items: center; justify-content: center; gap: 8px;
    font: 600 16px var(--display); cursor: pointer; transition: transform .16s cubic-bezier(.23, 1, .32, 1), opacity .2s; }
  .primary:active:not(:disabled) { transform: scale(.97); }
  .primary:disabled { opacity: .4; cursor: default; }
  .okline { margin: 0; display: flex; align-items: center; gap: 8px; font: 600 17px var(--display); }
  .okline.good { color: var(--good); } .okline.wait { color: var(--wait); }
  .fp { margin-top: 10px; display: flex; flex-wrap: wrap; gap: 4px 12px; font: 500 22px var(--mono); letter-spacing: .04em; }
  .kv { margin: 14px 0 0; display: grid; grid-template-columns: auto 1fr; gap: 8px 14px; font: 400 14.5px var(--sans); }
  .kv dt { color: var(--tx2); } .kv dd { margin: 0; }
  .sub { margin: 12px 0 0; font: 400 14px var(--sans); color: var(--tx2); }
  .rm { margin-top: 16px; }
  .err { margin: 14px 20px 0; font: 500 14.5px/1.4 var(--sans); color: var(--red); }
</style>
