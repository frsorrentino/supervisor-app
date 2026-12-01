<script lang="ts">
  // Il menu di un link (app-copia-url-link-01-12), uno solo per l'app: lo aprono il clic destro o la pressione lunga su un link dei
  // messaggi (Md.svelte, linkMenuState.svelte.ts). In testa l'indirizzo intero; «Copia link» lo copia e diventa «Link copiato» con la spunta,
  // poi il menu si chiude da solo dopo COPIED_MS; «Apri» apre il link come il clic. Lo stile è quello del menu della sessione sulla card
  // (Home.svelte, .cmenu): fondo s1, bordo, angoli da 14 px, voci col binario dell'icona. Come LinkMenuUi.kt dell'app.
  import { tick, untrack } from 'svelte'
  import Icon from './Icon.svelte'
  import { COPIED_MS, menuSpot } from './linkMenu'
  import { linkMenu } from './linkMenuState.svelte'
  import { clamp, molla, motore } from './molla'
  import { t } from './t'

  let dlg = $state<HTMLDialogElement>()
  let url = $state('')
  let copied = $state(false)
  let shut: ReturnType<typeof setTimeout> | undefined

  // La spunta e la parola che sale, come il tasto Copia (CopyButton.svelte): icone 420 18, rullo 260 20.
  const I = molla(0, 420, 18)
  const R = molla(0, 260, 20)
  let iCopy = $state<HTMLElement>()
  let iOk = $state<HTMLElement>()
  let col = $state<HTMLElement>()
  function render() {
    const i = clamp(I.x, -0.2, 1.2)
    const ic = clamp(i, 0, 1)
    if (iCopy) {
      iCopy.style.opacity = clamp(1 - i * 1.6, 0, 1).toFixed(3)
      iCopy.style.transform = `scale(${(1 - 0.5 * ic).toFixed(3)}) rotate(${(-40 * ic).toFixed(1)}deg)`
    }
    if (iOk) {
      iOk.style.opacity = clamp(i * 1.6 - 0.4, 0, 1).toFixed(3)
      iOk.style.transform = `scale(${(0.4 + 0.6 * i).toFixed(3)})`
    }
    if (col) col.style.transform = `translateY(${(-22 * R.x).toFixed(2)}px)`
  }
  const m = motore([I, R], render)
  function reset() {
    clearTimeout(shut)
    m.stop()
    copied = false
    for (const s of [I, R]) { s.x = 0; s.t = 0; s.v = 0 }
    render()
  }

  $effect(() => { if (linkMenu.n) untrack(open) })
  async function open() {
    reset()
    url = linkMenu.url
    await tick()
    if (!dlg) return
    // Misurato e messo al suo posto prima di aprirlo: all'apertura i dialog crescono dal punto premuto (installDialogGrow di motion.ts),
    // che si calcola sul posto del menu in quel momento. Chiuso, si misura mostrandolo un attimo nascosto; la misura non conta la scala
    // dell'apertura (offsetWidth, non getBoundingClientRect).
    const closed = !dlg.open
    if (closed) { dlg.style.visibility = 'hidden'; dlg.style.display = 'block' }
    const w = dlg.offsetWidth, h = dlg.offsetHeight
    if (closed) { dlg.style.display = ''; dlg.style.visibility = '' }
    const s = menuSpot(linkMenu.x, linkMenu.y, w, h, innerWidth, innerHeight)
    dlg.style.left = `${s.x}px`
    dlg.style.top = `${s.y}px`
    if (closed) dlg.showModal()
  }

  async function copy() {
    if (copied) return
    try { await navigator.clipboard.writeText(url) } catch { legacyCopy(url) }
    copied = true
    I.t = 1
    R.t = 1
    m.vai()
    shut = setTimeout(() => dlg?.close(), COPIED_MS)
  }
  // Senza l'API degli appunti (pagina non sicura, permesso negato) la copia di una volta, da un campo dentro il menu: fuori, con il
  // menu aperto, la pagina non si lascia selezionare.
  function legacyCopy(s: string) {
    const ta = document.createElement('textarea')
    ta.value = s
    ta.readOnly = true
    ta.style.position = 'fixed'
    ta.style.opacity = '0'
    dlg?.append(ta)
    ta.select()
    try { document.execCommand('copy') } catch { /* resta l'indirizzo in testa, da selezionare a mano */ }
    ta.remove()
  }
  $effect(() => () => { clearTimeout(shut); m.stop() })
</script>

<dialog bind:this={dlg} class="lmenu" aria-label={t.linkMenuTitle} data-testid="menu-link"
  onclick={(e) => { if (e.target === e.currentTarget) dlg?.close() }} onclose={reset}
  onkeydown={(e) => { if (e.key === 'Escape') { e.preventDefault(); e.stopPropagation(); dlg?.close() } }}>
  <p class="url" data-testid="link-indirizzo">{url}</p>
  <button class="mi" aria-label={copied ? t.linkCopied : t.linkCopy} onclick={copy} data-testid="link-copia">
    <span class="ic">
      <span class="i" bind:this={iCopy}><Icon name="copy" size={22} /></span>
      <span class="i ok" bind:this={iOk} style:opacity="0"><svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"><path d="M20 6 9 17l-5-5" /></svg></span>
    </span>
    <span class="roll" aria-hidden="true"><span class="w" bind:this={col}><b>{t.linkCopy}</b><b class="ok">{t.linkCopied}</b></span></span>
  </button>
  <a class="mi" href={url} target="_blank" rel="noopener" onclick={() => dlg?.close()} data-testid="link-apri">
    <span class="ic"><Icon name="external" size={22} /></span><b>{t.linkOpen}</b>
  </a>
  <span class="sr" aria-live="polite">{copied ? t.linkCopied : ''}</span>
</dialog>

<style>
  .lmenu {
    position: fixed; inset: auto; left: 0; top: 0; margin: 0; padding: 0;
    width: min(340px, calc(100vw - 16px)); max-width: none; max-height: calc(100dvh - 16px); overflow-y: auto;
    background: var(--s1); color: var(--tx); border: 1px solid var(--line); border-radius: 14px; box-shadow: 0 12px 40px rgb(0 0 0 / .5);
  }
  .lmenu::backdrop { background: transparent; }
  /* L'indirizzo intero, a capo a qualunque carattere come il codice (senza un «?» da solo su una riga); oltre quattro righe scorre, mai
     tagliato in silenzio. Si può anche selezionare a mano. */
  .url {
    margin: 0; padding: 12px 16px; border-bottom: 1px solid var(--line);
    font: 400 13px/1.45 var(--mono); color: var(--tx2); word-break: break-all; max-height: calc(4 * 1.45 * 13px + 24px); overflow-y: auto; overscroll-behavior: contain;
    user-select: text; -webkit-user-select: text;
  }
  .mi {
    display: flex; align-items: center; width: 100%; min-height: 52px; padding: 0 12px 0 0; text-align: left;
    color: var(--tx); text-decoration: none; border-top: 1px solid var(--line); background: transparent; touch-action: manipulation;
    font: 600 17px/1.2 var(--display); -webkit-user-select: none; user-select: none;
  }
  .url + .mi { border-top: 0; }
  .mi:active { background: var(--s2); }
  .mi:focus-visible { outline: 2px solid var(--tx); outline-offset: -2px; }
  .mi b { font-weight: 600; }
  .ic { position: relative; flex: none; width: 22px; height: 22px; margin: 0 15px; color: var(--tx2); }
  .i { position: absolute; inset: 0; display: grid; place-items: center; will-change: transform, opacity; }
  .ok { color: var(--good); }
  .roll { display: block; height: 22px; overflow: hidden; }
  .w { display: flex; flex-direction: column; will-change: transform; }
  .w b { display: block; height: 22px; line-height: 22px; font-weight: 600; white-space: nowrap; }
  .sr { position: absolute; width: 1px; height: 1px; overflow: hidden; clip-path: inset(50%); white-space: nowrap; }
  @media (hover: hover) and (pointer: fine) {
    .mi:hover { background: var(--s2); }
  }
</style>
