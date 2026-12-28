<script lang="ts">
  import type { CmdResult, RootRequest } from './contract'
  import HoldButton from './HoldButton.svelte'
  import { locale } from './lang'
  import { esito, minutiRestanti, motivoRifiuto, sbloccato, ultimeRighe, type Dove } from './rootCard'
  import type { Firmato } from './rootWebauthn'
  import { t } from './t'
  // app-root-approva-07-12 (Franz 07/12 22:33, mockup docs/mockup/2026-12-07-root approvato l'08/12 alle 07:06): il foglio «Comando
  // di root». Il comando intero, la sessione e il motivo; per un comando fuori dall'elenco consueto il riquadro rosso e «Ho letto il
  // comando intero», che sblocca il tasto. Si tiene premuto l'ambra, poi l'impronta firma D ricalcolato dall'argv mostrato
  // (rootFirma.ts); la firma va allo Yoga con root_approva. Dopo la firma lo stesso foglio segue lo stato della scheda fino all'esito:
  // i passi, l'uscita e le ultime righe dell'output. Gemello di RootSheet.kt.
  let { r, now, dove = { dove: 'qui' }, onFirma, onApprova, onRifiuta, onClose, onRegistra }: {
    r: RootRequest; now: number
    /** Chiede l'impronta e firma la scheda (WebAuthn; nella demo una firma finta). */
    onFirma: (r: RootRequest) => Promise<Firmato>
    onApprova: (r: RootRequest, firma: object) => Promise<CmdResult | null>
    onRifiuta: (r: RootRequest) => Promise<CmdResult | null>
    onClose: () => void
    /** app-root-dispositivo-28-12: dove non si approva il foglio è in sola lettura, e senza un dispositivo abilitato porta alla registrazione. */
    dove?: Dove; onRegistra?: () => void
  } = $props()

  let dlg: HTMLDialogElement | undefined = $state()
  let letto = $state(false)
  /** chiedi: il tasto; firmo: aspetta l'impronta; mandata: la firma è partita e si aspetta lo stato nuovo. */
  let fase = $state<'chiedi' | 'firmo' | 'mandata'>('chiedi')
  let errore = $state<string | null>(null)
  let tutta = $state(false)
  let copiato = $state(false)
  const e = $derived(esito(r))
  const inAttesa = $derived(e === 'attesa' && r.scade > now)
  const fuori = $derived(!(r.consueto && !r.fuori_elenco))
  const hm = (s: number, sec = false) => new Date(s * 1000).toLocaleTimeString(locale, sec ? { hour: '2-digit', minute: '2-digit', second: '2-digit' } : { hour: '2-digit', minute: '2-digit' })
  const fine = $derived(r.iniziata != null && r.durata_s != null ? r.iniziata + r.durata_s : null)
  const righe = $derived(tutta ? ultimeRighe(r.coda, 10_000) : ultimeRighe(r.coda, 3))
  const FINGER = 'M12 10a2 2 0 0 0-2 2c0 1.02-.1 2.51-.26 4 M14 13.12c0 2.38 0 6.38-1 8.88 M17.29 21.02c.12-.6.43-2.3.5-3.02 M2 12a10 10 0 0 1 18-6 M2 16h.01 M21.8 16c.2-2 .131-5.354 0-6 M5 19.5C5.5 18 6 15 6 12a6 6 0 0 1 .34-2 M8.65 22c.21-.66.45-1.32.57-2 M9 6.8a6 6 0 0 1 9 5.2v2'

  $effect(() => { if (dlg && !dlg.open) dlg.showModal() })

  async function approva() {
    errore = null
    fase = 'firmo'
    const f = await onFirma(r)
    if (!f.ok) { fase = 'chiedi'; errore = t.root.why[f.errore] ?? f.testo ?? f.errore; return }
    fase = 'mandata'
    const res = await onApprova(r, f.firma)
    if (res && !res.ok) { fase = 'chiedi'; const m = motivoRifiuto(res.codice); errore = m === 'altro' ? res.text : t.root.why[m] }
  }
  async function rifiuta() { dlg?.close(); await onRifiuta(r) }
  async function copia() {
    try { await navigator.clipboard.writeText(r.comando_testo); copiato = true; setTimeout(() => (copiato = false), 1600) } catch { /* niente appunti */ }
  }
  // Il tasto resta il cerchio verde mentre si firma e finché lo stato non cambia; se l'impronta si annulla torna pillola.
  const tenuto = $derived(fase !== 'chiedi')
</script>

<dialog bind:this={dlg} class="sheet" {...({ closedby: 'any' } as Record<string, string>)} aria-labelledby="root-title" onclose={onClose} data-testid="root-sheet">
  <div class="grab" aria-hidden="true"></div>
  <div class="hd">
    <svg class="ic {inAttesa ? 'wait' : e === 'ok' || e === 'in_corso' ? 'good' : 'bad'}" viewBox="0 0 24 24" aria-hidden="true"><path d="M20 13c0 5-3.5 7.5-7.66 8.95a1 1 0 0 1-.67-.01C7.5 20.5 4 18 4 13V6a1 1 0 0 1 1-1c2 0 4.5-1.2 6.24-2.72a1.17 1.17 0 0 1 1.52 0C14.51 3.81 17 5 19 5a1 1 0 0 1 1 1z" /><path d={inAttesa ? 'M12 8v4 M12 16h.01' : e === 'ok' || e === 'in_corso' ? 'm9 12 2 2 4-4' : 'm14.5 9.5-5 5 M9.5 9.5l5 5'} /></svg>
    <h2 id="root-title">{t.root.title}</h2>
    {#if inAttesa}
      <span class="exp"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M10 2h4 M12 14l3-3 M12 22a8 8 0 1 0 0-16 8 8 0 0 0 0 16" /></svg>{t.root.left(minutiRestanti(r, now))}</span>
    {:else if e === 'ok' || e === 'ko'}
      <span class="exit {e}">{t.root.exitN(r.exit ?? 0)}</span>
    {:else if e !== 'attesa'}
      <span class="exit {e === 'in_corso' ? 'run' : 'ko'}">{t.root.state[e]}</span>
    {/if}
  </div>
  <div class="who"><span class="chip"><span class="dot"></span>{r.sessione}</span>{r.firmata ? t.root.approvedAt(hm(r.firmata)) : t.root.asks(hm(r.creata))}</div>
  {#if r.motivo}<p class="why">{r.motivo}</p>{/if}
  <div class="lab">{t.root.whole}<button type="button" class="cp" onclick={copia}><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M10 8h10a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H10a2 2 0 0 1-2-2V10a2 2 0 0 1 2-2z M4 16c-1.1 0-2-.9-2-2V4c0-1.1.9-2 2-2h10c1.1 0 2 .9 2 2" /></svg>{copiato ? t.root.copied : t.root.copy}</button></div>
  <pre class="cmd" data-testid="root-cmd"><span class="p" aria-hidden="true"># </span>{r.comando_testo}</pre>

  {#if inAttesa}
    {#if fuori}
      <div class="warn">
        <p class="t"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M22 12a10 10 0 1 1-20 0 10 10 0 0 1 20 0 M12 8v4 M12 16h.01" /></svg><span><b>{t.root.outside}</b> {r.fuori_elenco ?? ''} {t.root.outsideTail}</span></p>
        {#if dove.dove === 'qui'}<label class="sw"><span>{t.root.readAll}</span><input type="checkbox" role="switch" bind:checked={letto} data-testid="root-letto" /></label>{/if}
      </div>
    {:else}
      <p class="note ok"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M22 12a10 10 0 1 1-20 0 10 10 0 0 1 20 0 M9 12l2 2 4-4" /></svg>{t.root.usual}</p>
    {/if}
    {#if r.avviso}<p class="note"><svg class="w" viewBox="0 0 24 24" aria-hidden="true"><path d="M22 12a10 10 0 1 1-20 0 10 10 0 0 1 20 0 M12 8v4 M12 16h.01" /></svg>{r.avviso}</p>{/if}
    {#if dove.dove !== 'qui'}
      <p class="note" data-testid="root-dove"><svg class="w" viewBox="0 0 24 24" aria-hidden="true"><path d="M7 2h10a2 2 0 0 1 2 2v16a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2z M12 18h.01" /></svg>{dove.dove === 'altrove' ? t.root.readOnly(dove.nome) : t.root.readOnlyNobody}</p>
      {#if dove.dove === 'registra' && onRegistra}<button type="button" class="reg" onclick={onRegistra}>{t.root.registerThis}</button>{/if}
      <div class="row2"><button type="button" class="ghost" onclick={rifiuta} data-testid="root-rifiuta">{t.root.refuse}</button><button type="button" class="ghost" onclick={() => dlg?.close()}>{t.root.close}</button></div>
    {:else}
    <div class="btns">
      <HoldButton label={t.root.hold} icon={FINGER} ms={1200} tone="amber" on={tenuto ? true : undefined} disabled={!sbloccato(r, letto)} said={t.root.signing} onDone={approva} testid="root-approva" />
      {#if errore}<p class="err" role="alert">{errore}</p>
      {:else}<p class="hint">{fase === 'firmo' ? t.root.signing : fase === 'mandata' ? t.root.sending : sbloccato(r, letto) ? t.root.holdHint : t.root.holdLocked}</p>{/if}
      <div class="row2"><button type="button" class="ghost" onclick={rifiuta} disabled={fase !== 'chiedi'} data-testid="root-rifiuta">{t.root.refuse}</button></div>
    </div>
    {/if}
  {:else}
    <div class="steps">
      {#if r.firmata}<div class="st"><svg class="good" viewBox="0 0 24 24" aria-hidden="true"><path d="M22 12a10 10 0 1 1-20 0 10 10 0 0 1 20 0 M9 12l2 2 4-4" /></svg>{t.root.stepSigned}<small>{hm(r.firmata, true)}</small></div>{/if}
      {#if r.iniziata}<div class="st"><svg class="good" viewBox="0 0 24 24" aria-hidden="true"><path d="M22 12a10 10 0 1 1-20 0 10 10 0 0 1 20 0 M9 12l2 2 4-4" /></svg>{t.root.stepVerified}<small>{hm(r.iniziata, true)}</small></div>{/if}
      {#if e === 'in_corso'}<div class="st run"><span class="spin" aria-hidden="true"></span>{t.root.stepRunning}</div>
      {:else if e === 'ok' || e === 'ko'}<div class="st"><svg class={e === 'ok' ? 'good' : 'bad'} viewBox="0 0 24 24" aria-hidden="true"><path d={e === 'ok' ? 'M22 12a10 10 0 1 1-20 0 10 10 0 0 1 20 0 M9 12l2 2 4-4' : 'M22 12a10 10 0 1 1-20 0 10 10 0 0 1 20 0 M15 9l-6 6 M9 9l6 6'} /></svg>{e === 'ok' ? t.root.stepDone(r.durata_s ?? 0) : t.root.stepFailed(r.exit ?? 0, r.durata_s ?? 0)}{#if fine}<small>{hm(fine, true)}</small>{/if}</div>
      {:else}<p class="err">{t.root.state[e]}</p>{/if}
    </div>
    {#if righe.length}
      <div class="lab">{t.root.outLast}{#if ultimeRighe(r.coda, 4).length > 3}<button type="button" class="cp" onclick={() => (tutta = !tutta)}>{tutta ? t.root.outLess : t.root.outAll}</button>{/if}</div>
      <pre class="out" class:tutta>{righe.join('\n')}</pre>
      {#if r.troncato}<p class="hint">{t.root.cut}</p>{/if}
    {/if}
    {#if e === 'ok' || e === 'ko'}<p class="hint">{t.root.toSession(r.sessione)}</p>{/if}
    <div class="row2"><button type="button" class="ghost" onclick={() => dlg?.close()}>{t.root.close}</button></div>
  {/if}
</dialog>

<style>
  .sheet { position: fixed; inset: auto 0 0 0; margin: 0 auto; width: 100%; max-width: 560px; max-height: calc(100dvh - 24px); overflow: auto; overscroll-behavior: contain;
    background: var(--s1); color: var(--tx); border: 1px solid var(--line); border-bottom: 0; border-radius: 20px 20px 0 0;
    padding: 10px 18px calc(22px + env(safe-area-inset-bottom)); box-shadow: 0 -12px 32px rgb(0 0 0 / .5);
    transition: transform .32s cubic-bezier(.32, .72, 0, 1), opacity .2s; }
  .sheet[open] { transform: none; opacity: 1; }
  @starting-style { .sheet[open] { transform: translateY(40px); opacity: 0; } }
  .sheet::backdrop { background: rgb(0 0 0 / .6); }
  @media (prefers-reduced-motion: reduce) { .sheet { transition: none; } }
  .grab { width: 36px; height: 4px; border-radius: 2px; background: var(--s3); margin: 0 auto 14px; }
  svg { fill: none; stroke: currentColor; stroke-width: 2; stroke-linecap: round; stroke-linejoin: round; flex: none; }
  .hd { display: flex; align-items: center; gap: 10px; }
  .hd .ic { width: 24px; height: 24px; }
  .ic.wait { color: var(--wait); } .ic.good, svg.good { color: var(--good); } .ic.bad, svg.bad { color: var(--red); }
  .hd h2 { margin: 0; font: 700 22px/1.15 var(--display); letter-spacing: .005em; }
  .exp { margin-left: auto; display: flex; align-items: center; gap: 4px; font: 500 14px var(--display); color: var(--tx2); font-variant-numeric: tabular-nums; }
  .exp svg { width: 17px; height: 17px; }
  .exit { margin-left: auto; padding: 4px 10px; border-radius: 999px; font: 600 14px var(--display); }
  .exit.ok, .exit.run { background: color-mix(in srgb, var(--good) 16%, transparent); color: var(--good); }
  .exit.ko { background: color-mix(in srgb, var(--red) 16%, transparent); color: var(--red); }
  .who { margin-top: 12px; display: flex; flex-wrap: wrap; align-items: center; gap: 6px 8px; font: 400 14px/1.3 var(--sans); color: var(--tx2); }
  .chip { display: inline-flex; align-items: center; gap: 6px; padding: 4px 10px 4px 8px; border-radius: 999px; background: var(--s3); color: var(--tx); font: 600 14px var(--display); }
  .dot { width: 8px; height: 8px; border-radius: 50%; background: var(--busy); }
  .why { margin: 10px 0 0; font: 400 16px/1.42 var(--sans); }
  .lab { margin: 16px 0 6px; display: flex; align-items: center; font: 600 13px var(--display); letter-spacing: .02em; color: var(--tx2); }
  .cp { margin-left: auto; display: inline-flex; align-items: center; gap: 4px; min-height: 32px; padding: 0 4px; background: none; border: 0; color: var(--tx2); font: 500 13px var(--display); cursor: pointer; }
  .cp svg { width: 16px; height: 16px; }
  .cmd { margin: 0; padding: 12px 14px; border-radius: 12px; background: var(--bg); border: 1px solid var(--line); font: 400 14px/1.55 var(--mono);
    white-space: pre-wrap; overflow-wrap: anywhere; max-height: 210px; overflow: auto; }
  .cmd .p { color: var(--tx3); user-select: none; }
  .note { margin: 10px 0 0; display: flex; gap: 8px; align-items: flex-start; font: 400 14px/1.35 var(--sans); color: var(--tx2); }
  .note svg { width: 18px; height: 18px; margin-top: 1px; }
  .note.ok svg { color: var(--good); } .note svg.w { color: var(--wait); }
  .warn { margin-top: 12px; padding: 12px 14px; border-radius: 12px; background: color-mix(in srgb, var(--red) 10%, var(--s1)); border: 1px solid color-mix(in srgb, var(--red) 40%, transparent); }
  .warn .t { margin: 0; display: flex; gap: 8px; align-items: flex-start; font: 400 14.5px/1.4 var(--sans); }
  .warn .t svg { width: 20px; height: 20px; color: var(--red); }
  .warn b { font: 600 15px var(--display); }
  .sw { margin-top: 10px; display: flex; align-items: center; gap: 12px; min-height: 48px; padding-top: 4px; border-top: 1px solid color-mix(in srgb, var(--red) 25%, transparent); font: 500 15px var(--sans); cursor: pointer; }
  .sw input { margin-left: auto; appearance: none; width: 52px; height: 32px; border-radius: 16px; background: var(--s3); box-shadow: inset 0 0 0 2px #5a5a5a; position: relative; cursor: pointer; transition: background-color .2s, box-shadow .2s; flex: none; }
  .sw input::after { content: ''; position: absolute; left: 8px; top: 8px; width: 16px; height: 16px; border-radius: 50%; background: #8a8a8a; transition: transform .2s cubic-bezier(.23, 1, .32, 1), width .2s, height .2s, background-color .2s; }
  .sw input:checked { background: var(--wait); box-shadow: none; }
  .sw input:checked::after { transform: translateX(18px); left: 6px; top: 4px; width: 24px; height: 24px; background: var(--bg); }
  .sw input:focus-visible { outline: 2px solid var(--tx); outline-offset: 2px; }
  .btns { margin-top: 20px; display: flex; flex-direction: column; gap: 6px; }
  .btns :global([data-testid='root-approva']) { height: 56px; font-size: 16px; }
  .hint { margin: 2px 0 0; text-align: center; font: 400 13.5px/1.35 var(--sans); color: var(--tx2); }
  .err { margin: 4px 0 0; text-align: center; font: 500 14px/1.4 var(--sans); color: var(--red); }
  .row2 { display: flex; justify-content: center; margin-top: 4px; }
  .ghost { min-height: 44px; padding: 10px 18px; border-radius: 999px; background: none; border: 0; font: 600 15px var(--display); color: var(--tx2); cursor: pointer; transition: transform .16s cubic-bezier(.23, 1, .32, 1); }
  .ghost:active { transform: scale(.97); }
  .ghost:disabled { opacity: .4; cursor: default; }
  .reg { display: block; margin: 16px auto 0; min-height: 48px; padding: 0 22px; border: 0; border-radius: 999px; background: var(--wait); color: var(--bg); font: 600 15px var(--display); cursor: pointer; }
  .steps { margin-top: 14px; display: flex; flex-direction: column; }
  .st { display: flex; gap: 12px; align-items: center; min-height: 40px; font: 400 15px var(--sans); }
  .st svg { width: 22px; height: 22px; }
  .st small { margin-left: auto; font: 400 13px var(--mono); color: var(--tx2); }
  .spin { width: 18px; height: 18px; margin: 0 2px; border-radius: 50%; border: 2px solid color-mix(in srgb, var(--good) 30%, transparent); border-top-color: var(--good); animation: spin .8s linear infinite; }
  @keyframes spin { to { transform: rotate(360deg); } }
  @media (prefers-reduced-motion: reduce) { .spin { animation-duration: 2.4s; } }
  .out { margin: 0; padding: 10px 12px; border-radius: 12px; background: var(--bg); border: 1px solid var(--line); font: 400 12.5px/1.6 var(--mono); color: var(--tx2); white-space: pre-wrap; overflow-wrap: anywhere; }
  .out.tutta { max-height: 50dvh; overflow: auto; }
</style>
