<script lang="ts">
  import type { Snippet } from 'svelte'
  import { untrack } from 'svelte'
  import { locale } from './lang'
  import type { Session } from './contract'
  import { hero as heroOf, type Entry } from './masterHome'
  import { anchors, chevron, COLUMN_TOP, CORNER, cues, freezeAt, INSET_PX, lift, progress, READER_CORNER, READER_GAP, ROW_PX, rubber, settleAt, snap, STIFFNESS, tap, toRow, up, type Anchors, type Stop } from './masterSheet'
  import { DRAG_PX, landSpring, velocity } from './gesture'
  import { ridotto } from './molla'
  import { OPENING_MS } from './arrivo'
  import { DOCK_PEEK_MS } from './animazioni'
  import RollTime from './RollTime.svelte'
  import StateGlyph from './StateGlyph.svelte'
  import { glyphOf } from './rail'
  import { prefersReducedMotion } from 'svelte/motion'
  import { anello, gira, GIRO_MS, posizione, SFUMA_MS } from './bordoMaster'
  import { reflowAt } from './director'
  import { personal } from './badge'
  import { speech } from './speech.svelte'
  import { heads } from './headMore.svelte'
  import { t } from './t'

  // app-posizioni-sistema-27-11 gruppo 4 (B «Foglio»): la master è un foglio che sale dal basso e prende il posto della sua barra di prima,
  // in tre misure (masterSheet.ts): riga, cioè maniglia, la riga della master col suo stato e ▶, e il campo; metà; intera. Dal gruppo 6 è
  // anche la master dentro Studio (DockEmbed, a tutta larghezza).
  // Sta sopra la pagina e non la sposta mai: chi lo contiene gli dà il posto (`position: relative`) e lascia sotto la riga lo spazio
  // `rowH`. Trascinato dalla maniglia o dalla riga segue il dito, con l'elastico oltre la riga e l'intera; al rilascio scatta alla misura
  // più vicina al punto proiettato, con la molla senza rimbalzo che parte dalla velocità del dito (anche con le animazioni ridotte:
  // smorzamento critico, niente oltre la misura). Il tocco sulla riga passa alla misura dopo; Esc, e ↓ a campo vuoto o fuori dal campo,
  // tornano alla riga. Dentro, la conversazione della master com'è (`chat`).
  // app-posizioni-sistema-27-11, prova 1447 (Franz: «sembra quasi che si sta alzando solo l'header», «si confonde con il testo della home»):
  // testata e conversazione sono un blocco solo, opaco e rigido, che sale e scende insieme; il campo resta fermo in fondo e la copre. Mentre
  // si muove l'altezza della conversazione è ferma (masterSheet.freezeAt: dalla riga quanta se ne vedrà all'arrivo; scendendo resta rigida;
  // salendo si allunga col foglio), e i chip delle Azioni le stanno sotto e salgono con lei; da fermo torna alta quanto si vede, e se si era
  // in fondo una corsa breve riporta l'ultimo messaggio appena sopra i chip e il campo. Dietro, la home si vela e arretra con l'avanzamento del foglio (masterSheet.cues), e sopra il
  // bordo c'è un'ombra che sfuma verso il nero; con le animazioni ridotte la home non arretra.
  let { master, entries, stop, onStop, onSpeak, chat, flush = false, column = false, rowH = $bindable(ROW_PX), screen = false, onHeight = null }: {
    master: Session; entries: Entry[]; stop: Stop; onStop: (s: Stop) => void; onSpeak: (text: string) => void
    /** La conversazione della master (Chat), o il posto dove arriva quella spostata (la web larga ne ha una sola). */
    chat: Snippet
    /**
     * app-anello-angoli-28-11: il foglio sta a 8 px dai lati e dal fondo (INSET_PX), con i quattro angoli tondi, al telefono e sulla colonna
     * della web larga. Dentro Studio no (DockEmbed): il riquadro è alto quanto il foglio e lo tiene a tutta larghezza, gli angoli in basso
     * diritti sul fondo.
     */
    flush?: boolean
    /**
     * app-master-colonna-plancia-30-11 (Franz 30/11 15:15, «Quinta colonna»): sulla plancia senza finestre di sessione la master è una colonna
     * come le altre. Riempie il suo posto (niente stacco), sempre aperta all'intera: niente trascinamento, chevron, Esc o velo sulle colonne
     * accanto; in alto gli angoli delle colonne (COLUMN_TOP), in basso concentrici al campo (CORNER).
     */
    column?: boolean
    /** L'altezza della riga, misurata, con lo stacco dal fondo (app-anello-angoli-28-11): chi contiene il foglio la lascia libera sotto la pagina. */
    rowH?: number
    /**
     * app-posizioni-sistema-27-11 gruppo 6, dentro Studio (`/embed?dock=1`): il riquadro cresce e cala col dito, quindi il gesto si misura
     * sullo schermo (screenY), come la barra di prima; nella pagina la posizione del dito si sposterebbe col riquadro.
     */
    screen?: boolean
    /** L'altezza di adesso a ogni disegno, con la misura dove sta ('move' mentre il dito o la molla lo portano): DockEmbed la dice a Studio. */
    onHeight?: ((h: number, at: Stop | 'move') => void) | null
  } = $props()

  let el = $state<HTMLElement>()
  let grab = $state<HTMLElement>()
  // app-anello-angoli-28-11: lo stacco del foglio dai lati e dal fondo del posto; le misure stanno dentro, e chi lo contiene lascia sotto la
  // pagina la riga più lo stacco.
  const inset = $derived(flush || column ? 0 : INSET_PX)
  let body = $state<HTMLElement>()
  // app-master-scorrimento-scatti-01-12: gli elementi che a ogni fotogramma ricevono uno stile diretto (l'ombra sopra il bordo, la riga del
  // titolo, il segno del chevron), al posto delle variabili ereditate sul foglio.
  let shadeEl = $state<HTMLElement>()
  let mhEl = $state<HTMLElement>()
  let chevEl = $state<SVGSVGElement>()
  // La misura a cui il foglio va o sta; `moving` mentre il dito lo tiene o la molla lo porta. In colonna sempre l'intera.
  let shown = $state<Stop>(untrack(() => (column ? 'full' : stop)))
  let moving = $state(false)
  // Fuori dalla reattività, scritti a ogni fotogramma: l'altezza di adesso, il posto, le misure.
  let h = 0
  let avail = 0
  let a: Anchors = anchors(0, ROW_PX)
  let ready = false
  let raf = 0
  let anim: { from: number; v: number; w: number; t0: number } | null = null
  // Prova 1447: le parti misurate (la riga in alto, il campo coi suoi pezzi fermi, i chip), la conversazione rigida durante il movimento
  // (`frozen`, null da fermo), la misura da cui il movimento è partito, se la chat era in fondo; il posto dove velare la home.
  let grabH = 0, fieldH = 0, azH = 0, barH = 0
  let frozen: number | null = null
  let base: Stop = untrack(() => stop)
  let wasEnd = true
  let conv = -1
  let host: HTMLElement | null = null
  let under: HTMLElement | null = null
  let veil: HTMLElement | null = null
  // L'ultimo valore scritto di ogni stile del fotogramma: si riscrive solo quando cambia.
  const last: Record<string, string> = {}
  const put = (k: string, v: string, set: (v: string) => void) => { if (last[k] !== v) { last[k] = v; set(v) } }
  // Il chevron rinasce passando dalla colonna al foglio: la sua rotazione si riscrive.
  $effect(() => { if (chevEl) { delete last.chev; untrack(() => paint()) } })
  let pinRO: ResizeObserver | null = null
  // app-bordo-foglio-28-11 (Franz, variante B): l'anello e il raggio della master attorno a tutto il foglio, alla riga, a metà e intero, con
  // gli angoli tondi del foglio (app-anello-angoli-28-11: tutti e quattro, a ogni misura, e il campo dentro). Le regole in bordoMaster.ts: anello di 1,5 px al 12 %; mentre la
  // master lavora (il suo glifo «al lavoro») un raggio di 320 px fa il giro in 15 s verso antiorario, partendo dal punto che dice l'orologio
  // (il ritardo negativo è la parte di giro già fatta), e si accende e si spegne in 240 ms; con «riduci movimento» niente giro, anello al 35 %.
  const lavora = $derived(glyphOf(master) === 'busy')
  const fermo = $derived(prefersReducedMotion.current)
  const giroDa = () => -Math.round((1 - posizione(Date.now())) * GIRO_MS)
  const sfuma = (_: Element) => ({ duration: SFUMA_MS, easing: reflowAt, css: (k: number) => `opacity: ${k}` })

  // Prova 1447: la conversazione appesa sotto la riga, alta `conv` (quanto se ne vede, o ferma durante il movimento), sotto la barra di stato,
  // e i chip delle Azioni subito sotto di lei. app-master-scorrimento-scatti-01-12: altezza e posti scritti su .stage e .az, e solo quando
  // cambiano; prima erano variabili sul corpo del foglio, che tutta la chat ereditava, e ogni inizio e fine di movimento ricalcolava gli stili
  // di ogni voce. .az nasce e sparisce coi chip: il suo posto si riscrive quando cambia l'elemento.
  const placed: { stage: HTMLElement | null; az: HTMLElement | null; s: string; a: string } = { stage: null, az: null, s: '', a: '' }
  function place() {
    if (conv < 0) return
    const sec = body?.querySelector<HTMLElement>('section.chat')
    const stage = sec?.querySelector<HTMLElement>(':scope > .stage') ?? null
    const az = sec?.querySelector<HTMLElement>(':scope > .az') ?? null
    const sv = `${Math.round(barH)}|${Math.max(0, Math.round(conv - azH - barH))}`
    if (stage && (stage !== placed.stage || sv !== placed.s)) {
      const [top, hh] = sv.split('|')
      stage.style.top = `${top}px`; stage.style.height = `${hh}px`
      placed.stage = stage; placed.s = sv
    }
    const av = `${Math.round(conv - azH)}`
    if (az && (az !== placed.az || av !== placed.a)) { az.style.top = `${av}px`; placed.az = az; placed.a = av }
  }
  // Quanta conversazione si vede con il foglio alto `hh`, o a una misura.
  const visOf = (hh: number) => Math.max(0, hh - grabH - fieldH)
  function paint() {
    if (!el) return
    el.style.height = `${Math.max(0, h).toFixed(1)}px`
    // La conversazione rigida: da fermo quanto si vede; in movimento ferma, e cresce solo se il foglio la supera (un trascinamento oltre).
    const vis = visOf(h)
    if (frozen != null && vis > frozen) frozen = vis
    // app-barra-ibrida-28-11: aperto, la riga del titolo si stringe (masterSheet.lift) e la parte che si muove sale di tanto sotto di lei:
    // la conversazione si vede per altrettanto in più.
    // app-master-scorrimento-scatti-01-12 (Franz 01/12 13:42 e 13:44, «lo scorrimento della master va molto a scatti»): ogni valore del
    // fotogramma va come stile diretto sull'elemento che lo usa, e solo quando cambia. Prima erano variabili scritte sul foglio e sull'host a
    // ogni fotogramma: ereditate, facevano ricalcolare gli stili di tutta la conversazione e della home (12 mila nodi con la chat lunga), e
    // la chat in fondo si rimetteva in fondo leggendo scrollHeight a ogni fotogramma, un layout forzato in più.
    const ov = lift(a, h)
    put('ov', ov.toFixed(1), (v) => {
      if (mhEl) { mhEl.style.paddingTop = `calc(8px - ${v}px)`; mhEl.style.paddingBottom = `${v}px` }
      if (body) body.style.marginTop = `-${v}px`
    })
    const c = Math.round((frozen ?? vis) + ov)
    if (c !== conv) {
      conv = c
      place()
      // Ferma e in fondo, la conversazione mostra già quello che si vedrà all'arrivo: quando la sua altezza cambia la si rimette in fondo; le
      // voci che prendono la misura vera dopo il disegno (content-visibility) le riporta in fondo pinRO, senza leggere niente qui.
      if (frozen != null && wasEnd) { const l = body?.querySelector<HTMLElement>('section.chat .lines'); if (l) l.scrollTop = l.scrollHeight }
    }
    // Il velo e l'arretramento della home, l'ombra sopra il bordo (masterSheet.cues); a scala 1 niente trasformazione, così la home non
    // diventa il riferimento dei suoi menu fissi.
    const k = cues(progress(a, h), ridotto())
    put('shade', k.shade.toFixed(3), (v) => { if (shadeEl) shadeEl.style.opacity = v })
    // app-maniglia-28-11: il chevron in fondo alla riga del titolo guarda dove porta un tocco e gira con l'altezza (masterSheet.chevron).
    put('chev', chevron(a, h).toFixed(1), (v) => { if (chevEl) chevEl.style.transform = `rotate(${v}deg)` })
    if (host) {
      put('dim', k.dim.toFixed(3), (v) => { if (veil) veil.style.opacity = v })
      put('scale', k.scale > 0.9999 ? '' : k.scale.toFixed(4), (v) => { if (under) under.style.scale = v })
    }
    onHeight?.(Math.max(0, h), moving ? 'move' : shown)
  }
  // Prova 1447: all'inizio di un movimento la conversazione si ferma (masterSheet.freezeAt); durante, paint la allunga se il foglio la supera.
  function freeze(to: Stop | null) {
    if (frozen == null) {
      const lines = body?.querySelector<HTMLElement>('section.chat .lines')
      wasEnd = !lines || lines.dataset.atEnd !== 'false'
      body?.setAttribute('data-sheet-frozen', '')
      // Le voci che entrano nella conversazione ferma prendono la loro misura vera dopo il disegno (content-visibility): appena cambia, e
      // prima che il fotogramma si veda, la si riporta in fondo; se no per un fotogramma l'ultimo messaggio finirebbe sotto il campo.
      if (wasEnd && lines) {
        pinRO = new ResizeObserver(() => { if (frozen != null) lines.scrollTop = lines.scrollHeight })
        for (const c of lines.children) pinRO.observe(c)
      }
    }
    frozen = Math.max(frozen ?? 0, freezeAt(a, h, base, to))
  }
  // A foglio fermo torna alta quanto si vede; se la chat era in fondo, una corsa breve riporta l'ultimo messaggio appena sopra il campo.
  function unfreeze() {
    base = shown
    if (frozen == null) return
    frozen = null
    paint()
    const lines = body?.querySelector<HTMLElement>('section.chat .lines')
    const gap = () => (lines ? lines.scrollHeight - lines.scrollTop - lines.clientHeight : 0)
    // La chat resta ferma (data-sheet-frozen) finché la corsa non è finita: da sola salterebbe in fondo d'un colpo. Dopo, ancora due
    // fotogrammi in fondo: le voci appena disegnate prendono lì la loro misura vera (content-visibility), anche con un foglio arrivato in
    // pochi fotogrammi.
    const pin = () => { if (frozen == null && wasEnd && lines && gap() > 1) lines.scrollTop = lines.scrollHeight }
    const done = () => requestAnimationFrame(() => { pin(); requestAnimationFrame(() => { pin(); if (frozen == null) { body?.removeAttribute('data-sheet-frozen'); pinRO?.disconnect(); pinRO = null } }) })
    if (!wasEnd || !lines || gap() <= 1 || ridotto()) { pin(); done(); return }
    lines.scrollTo({ top: lines.scrollHeight, behavior: 'smooth' })
    const stopIt = () => { clearTimeout(timer); lines.removeEventListener('scrollend', stopIt); done() }
    const timer = setTimeout(stopIt, 600)
    lines.addEventListener('scrollend', stopIt)
  }
  // La posizione del dito: nella pagina, o sullo schermo dentro Studio (`screen`).
  const yOf = (e: PointerEvent) => (screen ? e.screenY : e.clientY)

  // La riga è la maniglia con la riga della master più il fondo della conversazione (il campo, o la barra dei miei messaggi, con le
  // ricorrenti aperte sopra); `--chat-min` è la conversazione senza la lista: sotto quella misura se ne vede solo il fondo.
  function measure() {
    if (!el?.isConnected || !el.parentElement) return
    avail = Math.max(0, el.parentElement.clientHeight - inset)
    const hostNow = el.closest<HTMLElement>('[data-sheet-host]')
    if (hostNow !== host) {
      host = hostNow
      under = host?.querySelector<HTMLElement>(':scope > .under') ?? null
      veil = host?.querySelector<HTMLElement>(':scope > .velo') ?? null
      delete last.dim; delete last.scale
    }
    const sec = body?.querySelector<HTMLElement>('section.chat')
    // Prova 1447: fermi in fondo il campo e i suoi pezzi (le ricorrenti aperte, la lettura, la barra dei miei messaggi); i chip delle
    // Azioni stanno col blocco che si muove, sotto la conversazione.
    let block = 0, chips = 0, bar = 0, jumping = false
    if (sec) for (const c of sec.children) {
      if (!(c instanceof HTMLElement)) continue
      const cs = getComputedStyle(c)
      if (cs.display === 'none' || cs.position === 'fixed' || c.matches('.stage, dialog')) continue
      const outer = c.offsetHeight + (parseFloat(cs.marginTop) || 0) + (parseFloat(cs.marginBottom) || 0)
      // app-barra-stato-28-11: la barra di stato in cima alla parte che si muove, subito sotto la riga; la conversazione sotto di lei.
      if (c.classList.contains('sbar')) { bar = outer; continue }
      if (c.classList.contains('az')) { chips = outer; continue }
      if (cs.position === 'absolute') continue
      block += outer
      if (c.classList.contains('mjbar')) jumping = true
    }
    grabH = grab?.offsetHeight ?? 0
    fieldH = block || ROW_PX - grabH
    if (Math.abs(chips - azH) > 0.5) azH = chips
    if (Math.abs(bar - barH) > 0.5) barH = bar
    place()
    const row = grabH + fieldH
    if (Math.abs(row + inset - rowH) > 0.5) rowH = row + inset
    a = anchors(avail, row)
    if (!ready && avail > 0) { ready = true; h = a[shown] }
    if (!drag && !anim) h = a[shown]
    paint()
    // I miei messaggi si scorrono nella conversazione: aperti dalla riga, il foglio sale a metà.
    if (jumping && shown === 'row' && !drag) go('half')
  }

  // La molla d'arrivo senza rimbalzo (gesture.landSpring, MasterGestures.land), calcolata e non integrata: segue la misura anche se
  // questa cambia a metà corsa (la finestra, la tastiera, il campo che va a capo).
  function animate(v: number) {
    cancelAnimationFrame(raf)
    const from = h - a[shown]
    if (!ready || (Math.abs(from) < 0.5 && Math.abs(v) < 1)) { anim = null; h = a[shown]; moving = false; paint(); unfreeze(); return }
    freeze(shown)
    const s = landSpring(from, v, STIFFNESS)
    anim = { from, v: s.v, w: s.w, t0: performance.now() }
    moving = true
    raf = requestAnimationFrame(frame)
  }
  function frame(now: number) {
    if (!anim) return
    const s = settleAt(anim.from, anim.v, anim.w, Math.max(0, now - anim.t0) / 1000)
    h = a[shown] + s.x
    paint()
    if (Math.abs(s.x) < 0.5 && Math.abs(s.v) < 8) { anim = null; h = a[shown]; moving = false; paint(); unfreeze(); return }
    raf = requestAnimationFrame(frame)
  }
  function go(to: Stop, v = 0) {
    shown = to
    if (to !== stop) onStop(to)
    animate(v)
  }
  // Una misura chiesta da fuori (aprire la master da una scheda, Indietro, la preferenza): ci va con la molla, da fermo.
  $effect(() => { const s = stop; untrack(() => { if (!column && s !== shown) { shown = s; animate(0) } }) })

  // Il dito: oltre DRAG_PX è un trascinamento, 1:1 fra la riga e l'intera e con l'elastico oltre; fermo, al rilascio è un tocco.
  let drag: { id: number; y0: number; h0: number; moved: boolean; speed: ReturnType<typeof velocity> } | null = null
  function down(e: PointerEvent) {
    if (column || !e.isPrimary || e.button !== 0) return
    // Il ▶ e il ⋮ col suo menu tengono i loro tocchi.
    // app-maniglia-28-11: anche il chevron, che fa da solo il suo tocco.
    if ((e.target as Element | null)?.closest?.('button, .more')) return
    cancelAnimationFrame(raf); anim = null
    // Il puntatore resta alla riga anche se esce subito di lì (un mouse veloce): i tasti dentro sono già fuori da qui.
    try { grab?.setPointerCapture(e.pointerId) } catch { /* il puntatore è già andato */ }
    drag = { id: e.pointerId, y0: yOf(e), h0: h, moved: false, speed: velocity() }
    drag.speed.add(yOf(e), e.timeStamp)
  }
  function move(e: PointerEvent) {
    if (!drag || e.pointerId !== drag.id) return
    drag.speed.add(yOf(e), e.timeStamp)
    const dy = yOf(e) - drag.y0
    if (!drag.moved) {
      if (Math.abs(dy) <= DRAG_PX) return
      drag.moved = true; moving = true
      freeze(null)
      try { grab?.setPointerCapture(e.pointerId) } catch { /* il puntatore è già andato */ }
      document.body.style.userSelect = 'none'
    }
    h = rubber(drag.h0 - dy, a.row, a.full, avail)
    paint()
  }
  function release(e: PointerEvent, cancelled = false) {
    if (!drag || e.pointerId !== drag.id) return
    const d = drag
    drag = null
    document.body.style.userSelect = ''
    if (!d.moved) { if (!cancelled) go(tap(shown)); else animate(0); return }
    if (cancelled) { go(shown); return }
    d.speed.add(yOf(e), e.timeStamp)
    const v = -d.speed.speed()
    go(snap(a, h, v), v)
  }
  // Dalla tastiera: Invio e spazio sulla maniglia come il tocco, ↑ una misura più su; Esc, e ↓ a campo vuoto o fuori dal campo, alla riga.
  function keys(e: KeyboardEvent) {
    if (column || e.defaultPrevented || e.isComposing) return
    const tgt = e.target as HTMLElement
    // Dentro il menu del ⋮ Esc chiude il menu, non il foglio.
    if (tgt.closest?.('.more')) return
    const onGrip = !!grab?.contains(tgt)
    const field = tgt instanceof HTMLTextAreaElement ? tgt : null
    if (onGrip && e.key === 'ArrowUp') { e.preventDefault(); go(up(shown)); return }
    // ↓ nella lista la fa scorrere: vale solo sulla riga del foglio e nel campo.
    if (e.key === 'ArrowDown' && !onGrip && !field) return
    if (shown !== 'row' && toRow(e.key, !!field, !field?.value.trim())) { e.preventDefault(); go('row') }
  }
  // Col fuoco fuori da tutto (dopo un tocco sulla pagina) Esc e ↓ valgono lo stesso, per il foglio che si vede.
  function windowKeys(e: KeyboardEvent) {
    if (column || e.defaultPrevented || !el?.isConnected || shown === 'row') return
    const f = document.activeElement
    if (f && f !== document.body) return
    if (toRow(e.key, false, true)) { e.preventDefault(); go('row') }
  }

  $effect(() => {
    if (!el || !body || !grab) return
    const ro = new ResizeObserver(() => measure())
    const watched = new Set<Element>()
    const watch = () => {
      for (const x of watched) ro.unobserve(x)
      watched.clear()
      for (const x of [el!.parentElement, grab!, ...(body!.querySelector('section.chat')?.children ?? [])]) {
        if (!x || x.classList?.contains('stage')) continue
        ro.observe(x); watched.add(x)
      }
      measure()
    }
    // La conversazione arriva dopo (la web larga la sposta qui) e cambia i suoi pezzi (le ricorrenti, la barra dei miei messaggi):
    // si guarda solo chi entra ed esce attorno a lei, non i messaggi.
    let queued = 0
    const mo = new MutationObserver((list) => {
      if (queued || !list.some(m => m.target === body || (m.target as Element).parentElement === body || (m.target as Element).matches?.('section.chat'))) return
      queued = requestAnimationFrame(() => { queued = 0; watch() })
    })
    mo.observe(body, { childList: true, subtree: true })
    // Fuori dalla reattività: la misura legge `shown`, e rifare questo effetto a ogni cambio di misura fermerebbe la molla.
    untrack(watch)
    return () => { ro.disconnect(); mo.disconnect(); pinRO?.disconnect(); cancelAnimationFrame(queued); cancelAnimationFrame(raf) }
  })

  // La riga della master: il glifo dello stato, il nome, l'ora dell'ultima risposta che scorre e il suo titolo, ▶ per ascoltarla.
  const hh = $derived(heroOf(entries, master))
  const hm = (at: number) => new Date(at * 1000).toLocaleTimeString(locale, { hour: '2-digit', minute: '2-digit' })
  const when = $derived(hh?.at ? hm(hh.at) : null)
  const attention = $derived(master.state === 'waiting' || master.state === 'gone')
  const label = $derived([t.dockMaster, when, master.context != null ? t.ctx(master.context) : null].filter(Boolean).join(' · '))
  const said = $derived(hh ? [hh.headline, hh.body].filter(Boolean).join('\n') : '')
  const reading = $derived(!!said && speech.text === said && !speech.paused)
  // Una risposta nuova a foglio sulla riga: il punto ambra per DOCK_PEEK_MS, l'ora che scorre e il titolo che entra, come la barra di prima.
  let fresh = $state(false)
  let seenAt: number | null | undefined = undefined
  let freshTimer: ReturnType<typeof setTimeout> | undefined
  $effect(() => {
    const at = hh?.at ?? null
    untrack(() => {
      if (seenAt !== undefined && at != null && at !== seenAt && shown === 'row') { fresh = true; clearTimeout(freshTimer); freshTimer = setTimeout(() => (fresh = false), DOCK_PEEK_MS) }
      seenAt = at
    })
  })
  $effect(() => () => clearTimeout(freshTimer))
  let roll = $state(false)
  $effect(() => { const id = setTimeout(() => (roll = true), OPENING_MS); return () => clearTimeout(id) })
  function nuova(node: HTMLElement, at: number | null | undefined) {
    let last = at
    return { update(x: number | null | undefined) { if (x !== last && x != null && last != null && roll && !ridotto()) node.animate([{ opacity: 0 }, { opacity: 1 }], { duration: 150, easing: 'cubic-bezier(.3, 0, .2, 1)' }); last = x } }
  }
  const clean = (s: string) => s.replace(/\*\*|__|`/g, '')
  // Il ⋮ della master (gruppo 4): quello della sua testata, che nel foglio non c'è; lo presta Header (`inSheet`, headMore.svelte.ts).
  const more = $derived(heads.more[master.name] ?? null)
</script>

<svelte:window onkeydown={windowKeys} />

<!-- svelte-ignore a11y_no_noninteractive_element_interactions -->
<section class="msheet v3" class:flush class:column class:moving class:open={shown !== 'row'} data-at={moving ? 'move' : shown} style:--inset="{inset}px" style:--corner="{CORNER}px" style:--col-top={column ? `${COLUMN_TOP}px` : null} style:--reader-r="{READER_CORNER}px" style:--reader-gap="{READER_GAP}px" bind:this={el} aria-label={t.summaryTitle} onkeydown={keys}>
  <!-- Il dito sulla maniglia e sulla riga; dalla tastiera fa lo stesso il tasto della maniglia. -->
  <!-- svelte-ignore a11y_no_static_element_interactions -->
  <!-- Prova 1447: sopra il bordo un'ombra che sfuma verso il nero, più scura mentre il foglio sale (masterSheet.cues): l'opacità la scrive paint. -->
  <span class="ombra" aria-hidden="true"><i bind:this={shadeEl}></i></span>
  <div class="grab" bind:this={grab} onpointerdown={down} onpointermove={move} onpointerup={(e) => release(e)} onpointercancel={(e) => release(e, true)}>
    <div class="mh" bind:this={mhEl}>
      <StateGlyph kind={glyphOf(master)} ctx={master.context} size={20} square={!personal(master.account, master.account_kind)} label={attention ? master.state : label} />
      <span class="tt">
        <span class="l1"><b>{t.summaryTitle}</b>{#if fresh}<i class="nd" aria-hidden="true" data-testid="master-nuova"></i>{/if}</span>
        {#if when || hh}<small class="st">{#if when}<span class="mono"><RollTime value={when} {roll} /></span>{/if}{#if when && hh}<span aria-hidden="true">{' · '}</span>{/if}{#if hh}<span use:nuova={hh.at}>{clean(hh.headline)}</span>{/if}</small>{/if}
      </span>
      {#if hh}
        <button class="ib" type="button" aria-label={reading ? t.stopReading : t.readAloud} title={reading ? t.stopReading : t.readAloud} onclick={() => onSpeak(said)}>
          {#if reading}<svg viewBox="0 0 24 24" width="20" height="20" aria-hidden="true"><rect x="7" y="7" width="10" height="10" rx="1.5" fill="currentColor" /></svg>
          {:else}<svg viewBox="0 0 24 24" width="20" height="20" aria-hidden="true"><path d="M8 5.5v13l10.5-6.5z" fill="currentColor" stroke="currentColor" stroke-width="1.5" stroke-linejoin="round" /></svg>{/if}
        </button>
      {/if}
      {#if more}<span class="more" data-testid="foglio-altro">{@render more()}</span>{/if}
      <!-- app-maniglia-28-11 (Franz 17:09, «ok, chevron nella riga del titolo»): al posto della maniglia, l'ultimo tasto della riga. Un tocco
           (Invio e spazio dalla tastiera) porta alla misura dopo, riga → metà → intera → riga; guarda dove porta. -->
      <!-- app-master-colonna-plancia-30-11: in colonna la master resta aperta, e il chevron non c'è. -->
      {#if !column}<button class="ib chev" type="button" aria-label={t.sheetTap[shown]} title={t.sheetGrip} aria-expanded={shown !== 'row'} data-testid="foglio-maniglia"
        onclick={() => go(tap(shown))}>
        <svg bind:this={chevEl} viewBox="0 0 24 24" width="26" height="26" aria-hidden="true"><path d="M7.41 15.41 12 10.83l4.59 4.58L18 14l-6-6-6 6z" fill="currentColor" /></svg>
      </button>{/if}
    </div>
  </div>
  <div class="sbody" bind:this={body}>{@render chat()}</div>
  <span class="bordo" style:--anello="{Math.round(anello(lavora, fermo) * 100)}%" aria-hidden="true" data-testid="bordo-master">
    {#if gira(lavora, fermo)}<i style:animation-delay="{giroDa()}ms" transition:sfuma></i>{/if}
  </span>
  <!-- app-home-affectui-15-12: l'alone caldo attorno al foglio mentre la master lavora (bordoMaster.ALONE), insieme al raggio. -->
  {#if gira(lavora, fermo)}<span class="alone" aria-hidden="true" data-testid="alone-master" transition:sfuma></span>{/if}
</section>

<style>
  /* Il foglio sta sopra la pagina, ancorato in fondo al posto che lo contiene; cambia altezza, mai posto: niente transform, così i
     menu e la scelta di «Cita» dentro la conversazione restano dove li mette il dito. */
  /* app-anello-angoli-28-11 (Franz 28/11 17:45): a 8 px dai lati e dal fondo (--inset, masterSheet.INSET_PX) e coi quattro angoli tondi
     (--corner, CORNER) a ogni misura, anche all'intera, dove tocca la barra dell'app; dentro Studio (`flush`) a tutta larghezza, gli angoli
     in basso diritti.
     app-bordo-master-30-11 (Franz 30/11 11:35, «equidistante dal bordo del campo di testo, con la curvatura giusta»; 12:40, «lo stesso grado
     di arrotondamento anche agli angoli sopra»): gli angoli sono concentrici alla pillola del campo, che sta a 12 px dal bordo su tre lati
     (Composer `.bar`): dal 03/12 il raggio unico, 14 (masterSheet.CORNER, app-angoli-uniformi-03-12), tutti e quattro; l'intestazione sta dentro la curva. */
  .msheet { position: absolute; left: var(--inset, 8px); right: var(--inset, 8px); bottom: var(--inset, 8px); z-index: 6; display: flex;
    flex-direction: column; min-height: 0; height: 170px; background: var(--s1); border-radius: var(--corner, var(--angolo));
    --giro: var(--corner, var(--angolo)); }
  .msheet.flush { border-radius: var(--corner, var(--angolo)) var(--corner, var(--angolo)) 0 0; --giro: var(--corner, var(--angolo)) var(--corner, var(--angolo)) 0 0; }
  /* app-master-colonna-plancia-30-11 (Franz 30/11 15:15, «Quinta colonna»): in colonna riempie il suo posto della plancia; in alto gli angoli
     delle colonne accanto (COLUMN_TOP), in basso concentrici al campo come altrove (CORNER); il raggio della master gira su quegli angoli. Niente
     ombra sopra (non sta sopra niente) e la riga non si trascina. */
  .msheet.column { border-radius: var(--col-top, var(--angolo)) var(--col-top, var(--angolo)) var(--corner, var(--angolo)) var(--corner, var(--angolo));
    --giro: var(--col-top, var(--angolo)) var(--col-top, var(--angolo)) var(--corner, var(--angolo)) var(--corner, var(--angolo)); }
  .msheet.column .ombra { display: none; }
  .msheet.column .grab { cursor: default; touch-action: auto; }
  /* app-bordo-foglio-28-11, il bordo della master attorno al foglio (bordo-foglio-28-11.html, variante B; i valori in bordoMaster.ts), al posto
     della riga sottile in cima. L'anello di 1,5 px, sempre acceso e fermo, è l'identità della master: --anello è la sua opacità (30 %, 50 %
     mentre lavora con «riduci movimento»). Il raggio, come Border Beam di Magic UI: una luce di 320 × 24 px che corre su offset-path rect()
     verso antiorario («reverse»), un giro in 15 s, coi raggi degli angoli del foglio, e il mascheramento la lascia vedere solo sull'anello;
     da 0 sale al 50 % in un terzo della lunghezza e torna a 0 negli altri due. Sopra tutto il contenuto, senza prendere tocchi. */
  .bordo { position: absolute; inset: 0; z-index: 3; border-radius: inherit; padding: 1.5px; pointer-events: none;
    background: color-mix(in srgb, #93A696 var(--anello, 30%), transparent); transition: background-color 240ms cubic-bezier(.23, 1, .32, 1);
    -webkit-mask: linear-gradient(#000 0 0) content-box, linear-gradient(#000 0 0); mask: linear-gradient(#000 0 0) content-box, linear-gradient(#000 0 0);
    -webkit-mask-composite: xor; mask-composite: exclude; }
  .bordo i { position: absolute; width: 320px; height: 24px; offset-path: rect(0 auto auto 0 round var(--giro, var(--angolo))); offset-anchor: 35% 50%;
    /* app-home-affectui-15-12 (decisioni del 15/12, bordoMaster.RAGGIO_COLORI): la stessa luce, rosa → bianco → ambra al posto del salvia. */
    background: linear-gradient(to right, transparent, color-mix(in srgb, #fb7185 45%, transparent) 18%, color-mix(in srgb, #ffffff 70%, transparent) 35%,
      color-mix(in srgb, #FFB23F 55%, transparent) 62%, transparent);
    animation: bordo-giro 15s linear infinite reverse; }
  @keyframes bordo-giro { from { offset-distance: 0%; } to { offset-distance: 100%; } }
  /* app-master-scorrimento-scatti-01-12: mentre il foglio si muove il raggio si ferma dov'è e riparte da lì all'arrivo. Il bordo mascherato è
     grande quanto il foglio: col raggio che corre andava ridisegnato a ogni fotogramma, e col foglio che cambia misura anche ricalcolato. */
  .msheet.moving .bordo i { animation-play-state: paused; }
  /* app-home-affectui-15-12 (stile tab-overload): l'alone caldo fuori dal bordo, sotto il foglio, fisso; c'è solo mentre il raggio gira. */
  .alone { position: absolute; inset: 0; z-index: -1; border-radius: inherit; pointer-events: none;
    box-shadow: 0 0 24px 2px color-mix(in srgb, #FFB23F 35%, transparent), 0 0 2px 0 color-mix(in srgb, #FFB23F 30%, transparent); }
  /* Prova 1447: sopra il bordo un'ombra che sfuma verso il nero, più scura mentre il foglio sale (masterSheet.cues): l'opacità del gradiente
     la scrive paint sull'elemento interno; di giorno tutta l'ombra resta al 35 %. */
  .ombra { position: absolute; left: 0; right: 0; bottom: 100%; height: 40px; pointer-events: none; border-radius: var(--corner, var(--angolo)) var(--corner, var(--angolo)) 0 0; overflow: hidden; }
  .ombra i { position: absolute; inset: 0; background: linear-gradient(to top, #000, rgb(0 0 0 / 0)); opacity: .3; }
  :global(html.theme-day) .ombra { opacity: .35; }
  /* La maniglia e la riga della master: si trascinano insieme, e un tocco passa alla misura dopo. */
  .grab { flex: none; touch-action: none; cursor: grab; user-select: none; -webkit-user-select: none; }
  .msheet.moving .grab { cursor: grabbing; }
  /* app-foglio-master-testata-28-11 (Franz 14:37, «il padding esiguo tra testo e bordo»): titolo, ultimo esito e barra a 16 dal bordo, come
     le schede dell'app. */
  /* app-maniglia-28-11: niente più maniglia né la sua fascia da 24 px; la riga del titolo sta in cima al foglio e si trascina tutta. Il chevron
     da 40, grigio come i testi secondari, gira con l'altezza (la rotazione la scrive paint sul segno). */
  .ib.chev { width: 40px; height: 40px; border-radius: 20px; color: var(--tx2); }
  .chev:focus-visible { outline: 2px solid var(--tx2); outline-offset: -2px; }
  /* app-barra-ibrida-28-11 (Franz 16:41): aperto, una riga sola al centro («Master», ▶ e ⋮); la riga resta alta 52, così la misura «riga»
     del foglio non cambia, e la parte che si muove le sale sotto di quanto si stringe (lift: margine del corpo scritto da paint).
     app-testata-spazi-28-11 (Franz 20:02, «aggiungiamo un po' di padding?»): il contenuto della riga è alto 44 come i tasti e comincia 8 sotto
     la cima (masterSheet.HEAD_TOP), aperto 4 (fino a LIFT, padding scritto da paint): alla riga titolo ed esito a 12 dalla cima e dal campo, aperto il titolo a 16
     dalla cima e la capsula 12 sotto di lui. A destra 9: il chevron, largo 40 col segno da 26, a 16 dal bordo come la capsula. */
  .mh { display: flex; align-items: center; gap: 10px; box-sizing: border-box; height: 52px; padding: 8px 9px 0 16px; }
  .tt { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 1px; }
  .l1 { display: flex; align-items: center; gap: 8px; min-width: 0; }
  .l1 b { font: 700 15.5px/1.2 var(--display); color: var(--tx); }
  /* Lo stato su una riga: quello che non ci sta sfuma sul bordo, senza puntini. */
  .st { display: block; white-space: nowrap; overflow: hidden; font-size: 13px; line-height: 1.3; color: var(--tx2);
    -webkit-mask-image: linear-gradient(to right, #000 calc(100% - 24px), transparent); mask-image: linear-gradient(to right, #000 calc(100% - 24px), transparent); }
  .st .mono { font: 400 12.5px var(--mono); letter-spacing: 0; }
  /* app-barra-stato-28-11 (Franz 14:01): l'ultimo esito sotto il titolo solo col foglio alla riga; aperto (o diretto a metà o all'intera),
     al suo posto c'è la barra di stato, e «Master» va al centro della riga. La riga resta alta 52: la misura «riga» del foglio non cambia. */
  .st { max-height: 20px; transition: max-height .18s cubic-bezier(.4, 0, .2, 1), opacity .18s; }
  .msheet.open .st { max-height: 0; opacity: 0; }
  @media (prefers-reduced-motion: reduce) { .st { transition: none; } }
  .nd { flex: none; width: 8px; height: 8px; border-radius: 4px; background: var(--wait); animation: nd-in var(--spring-bounce-t) var(--spring-bounce) both; }
  @keyframes nd-in { from { transform: scale(.4); opacity: 0; } }
  .ib { flex: none; width: 44px; height: 44px; border-radius: 22px; display: grid; place-items: center; color: var(--tx); position: relative; transition: transform 140ms cubic-bezier(.23, 1, .32, 1); }
  .ib::after { content: ''; position: absolute; inset: -2px; }
  .ib:hover { background: var(--s2); }
  .ib:active { transform: scale(.97); }
  /* Il ⋮ prestato dalla testata della master: il suo menu sale dal fondo della finestra, sopra il foglio, e scorre se è lungo. */
  .more { flex: none; display: flex; }
  .more :global(.anchor > .panel) { position: fixed; top: auto; left: auto; right: 12px; bottom: calc(12px + env(safe-area-inset-bottom, 0px));
    width: min(380px, calc(100vw - 24px)); max-height: calc(100dvh - 24px); overflow-y: auto; overscroll-behavior: contain; }
  @media (prefers-reduced-motion: reduce) { .ib:active { transform: none; } .nd { animation: none; } }
  /* Prova 1447: la conversazione è appesa sotto la riga e sale con lei, alta quanto se ne vede, o ferma durante il movimento (place);
     i chip delle Azioni le stanno subito sotto e salgono con lei. Il campo e i suoi pezzi stanno fermi in fondo, opachi, e la coprono; il
     resto lo taglia il bordo. Niente dissolvenze: il foglio è opaco a ogni misura. */
  .sbody { position: relative; flex: 1; min-height: 0; overflow: hidden; }
  /* app-anello-angoli-28-11: il campo e i suoi pezzi, opachi, si tagliano sugli angoli tondi in basso del foglio. */
  .msheet:not(.flush) .sbody { border-radius: 0 0 var(--corner, var(--angolo)) var(--corner, var(--angolo)); }
  .sbody :global(section.chat) { position: absolute; inset: 0; height: auto; justify-content: flex-end; background: transparent; }
  /* app-barra-stato-28-11: aperto, la barra di stato sta subito sotto la riga, in cima alla parte che si muove, e la conversazione sotto di
     lei; le tendine scendono dalla barra e restano sotto il campo (la conversazione è un piano suo, sotto il campo). */
  .sbody :global(section.chat > .sbar) { position: absolute; left: 0; right: 0; top: 0; z-index: 1; }
  .sbody :global(section.chat > .stage .td) { background: var(--s1); }
  .sbody :global(section.chat > .stage) { position: absolute; left: 0; right: 0; top: 0; z-index: 0; flex: none; --fade-bg: var(--s1); height: 0; }
  .sbody :global(section.chat > .az) { position: absolute; left: 0; right: 0; top: 0; }
  .sbody :global(section.chat > :is(.bar, .mjbar, .blk.box, .pill)) { position: relative; z-index: 1; background: var(--s1); }
  .sbody :global(section.chat.master > .bar) { margin-top: 0; border-radius: 0; }
  /* app-player-sopra-campo-30-11 (Franz 30/11 14:56, «Sopra il campo»): il lettore della voce subito sopra il campo, nel suo posto (measure
     lo conta col campo e la conversazione sale), a 12 dal bordo ai lati come il campo e a READER_GAP da lui (i 10 sopra il campo della master,
     Chat.svelte, più questi); 8 sotto i chip o la conversazione, prima li toccava; gli angoli concentrici a quelli del foglio (READER_CORNER). */
  .sbody :global(section.chat > .pill) { margin: 8px 12px calc(var(--reader-gap, 12px) - 10px); border-radius: var(--reader-r, 24px); }
</style>
