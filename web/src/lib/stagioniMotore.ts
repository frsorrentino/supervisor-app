// app-campo-stagioni-30-12: chi muove la scena del campo. Si sveglia col mouse, con la scrittura e con l'invio, poi rallenta e si ferma: da ferma non chiede più
// fotogrammi e non disegna niente. Col movimento ridotto, la scheda nascosta o il campo fuori vista resta ferma. Arriva dopo la pagina, da stagioneCampo.ts.
import { reducedMotion } from './motion'
import { gradi, Ingrandimento, stagioneDi, vista, type Posto, type Stagione } from './stagioni'
import { righe, scoperte, sopra, type Riga } from './stagioniTesto'
import { SCENE, type Mondo, type Scena, type Sguardo } from './stagioniScene'

/** Sotto il campo e ai lati la scena ha lo spazio della barra (12 px); un campo più stretto di così resta com'è. */
const FUORI = 12, STRETTO = 200
/** Al massimo sessanta disegni al secondo, anche su uno schermo da 120. */
const PASSO = 1000 / 60 - 3
const zoom = new Ingrandimento(devicePixelRatio || 1, innerWidth)

export type Motore = { rivedi(p: Posto, scelta: Stagione | null): void; tasto(area: HTMLTextAreaElement): void; soffio(): void; smonta(): void }

export function monta(campo: HTMLElement, primoPosto: Posto, primaScelta: Stagione | null): Motore {
  const tela = document.createElement('canvas'), g = tela.getContext('2d')!, st = tela.style, chiaro = () => document.documentElement.classList.contains('theme-day')
  tela.className = 'stagione'; tela.setAttribute('aria-hidden', 'true'); campo.prepend(tela)
  let luogo = primoPosto, scelta = primaScelta, m: Mondo | null = null, scena: Scena | null = null, testi: Riga[] = [], vecchi = true, letti = 0
  const coperto = (x: number, y: number) => sopra(testi, x, y), oggi = () => scelta ?? stagioneDi(new Date())
  const area = campo.querySelector('textarea'), penna = document.createElement('canvas').getContext('2d')!
  let parole = { x0: 0, x1: 0 }, tasti = { sx: 0, dx: 1e4 }
  let s: Sguardo = { x: 0, y: 0, w: 0, h: 0, k: 1, ...gradi(1), coperto, parole, tasti }, nome: Stagione = 'inverno'
  let t = 0, forza = 0, fino = 0, prima = 0, giro = 0, topo = { x: 0, y: 0, o: 0 }, cambio: Animation | null = null, attesa: ReturnType<typeof setTimeout> | undefined, viva = true

  function misura(): Mondo | null {
    const w = campo.offsetWidth, F = campo.offsetHeight; if (w < STRETTO || !F) return null
    return { w, F, R: parseFloat(getComputedStyle(campo).borderTopLeftRadius) || 28, M: FUORI, T: luogo.alto, B: FUORI, intera: luogo.intera, basso: luogo.basso, giorno: chiaro() }
  }
  /** Dove arrivano le parole, scritte o segnaposto, e dove stanno i tasti. */
  function scritto() {
    if (!area) return
    const q = getComputedStyle(area), c = campo.getBoundingClientRect(), a = area.getBoundingClientRect(), z = c.width / campo.offsetWidth || 1, sx = parseFloat(q.paddingLeft), dentro = area.clientWidth - sx - parseFloat(q.paddingRight)
    penna.font = q.font; penna.letterSpacing = q.letterSpacing; const l = Math.max(...(area.value || area.placeholder).split('\n').map(r => penna.measureText(r).width)), x0 = (a.left - c.left) / z + sx
    parole = { x0, x1: x0 + Math.min(dentro, l) }; tasti = { sx: (a.left - c.left) / z - 4, dx: (a.right - c.left) / z + 4 }; s.parole = parole; s.tasti = tasti
  }
  // La tela sta sopra la parte in vista, con i punti dello zoom di adesso; la sfumatura ai lati resta quella della scena intera.
  function inquadra() {
    if (!m) return
    const W = m.w + 2 * m.M, H = m.T + m.F + m.B, c = campo.getBoundingClientRect(), v = visualViewport, scala = v?.scale ?? 1, dpr = devicePixelRatio || 1
    const f = { x: v?.offsetLeft ?? 0, y: v?.offsetTop ?? 0, w: v?.width ?? innerWidth, h: v?.height ?? innerHeight, scala }
    const q = vista({ x: c.left - m.M, y: c.top - m.T, w: W, h: H }, f, dpr); s = { ...q, x: q.x - m.M, y: q.y - m.T, ...gradi(zoom.di(dpr, innerWidth, scala)), coperto, parole, tasti }
    const pw = Math.ceil(q.w * q.k), ph = Math.ceil(q.h * q.k); if (tela.width !== pw || tela.height !== ph) { tela.width = pw; tela.height = ph }
    st.width = `${pw / q.k}px`; st.height = `${ph / q.k}px`; st.left = `calc(${s.x}px - var(--orlo))`; st.top = `calc(${s.y}px - var(--orlo))`
    const su = m.intera ? 60 : 5
    st.maskImage = `linear-gradient(#0000,#000 ${su}px,#000 calc(100% - ${m.B}px),#0000),linear-gradient(90deg,#0000,#000 ${m.M}px,#000 calc(100% - ${m.M}px),#0000)`
    st.maskSize = `${W}px ${H}px`; st.maskPosition = `${-q.x}px ${-q.y}px`
  }
  /** Le righe di testo dietro cui passano neve e foglie: lì si attenuano. Torna vero se un testo è arrivato dove prima non c'era. */
  function leggi(): boolean { vecchi = false; letti = performance.now(); const n = m?.intera && chat ? righe(chat, campo.getBoundingClientRect(), m.w + m.M, m.T) : [], nuove = scoperte(testi, n); testi = n; return nuove }
  function disegna() { if (!scena || !tela.width || !tela.height) return; g.setTransform(1, 0, 0, 1, 0, 0); g.clearRect(0, 0, tela.width, tela.height); g.setTransform(s.k, 0, 0, s.k, -s.x * s.k, -s.y * s.k); scena.disegna(g, t, s) }
  function prepara() {
    m = misura(); nome = oggi(); scena = m && SCENE[nome](m); tela.hidden = !m; tela.dataset.stagione = nome; tela.dataset.forma = m?.intera ? 'intera' : 'bordo'
    if (!m || !scena) { ferma(); return }
    leggi(); scritto(); inquadra(); disegna(); for (let i = 0; i < 90; i++) { t += 1 / 30; scena.passo(1 / 30, t) } disegna()
  }
  const uguale = (a: Mondo | null, b: Mondo | null) => !!a && !!b && a.w === b.w && a.R === b.R && a.T === b.T && a.intera === b.intera && a.basso === b.basso && a.giorno === b.giorno
  /** Rifà la scena se il posto è cambiato: con una dissolvenza se si vede, subito col movimento ridotto. L'altezza da sola si segue e basta. */
  function rivedi(dissolvi = true) {
    if (!viva) return
    const n = misura()
    if (uguale(m, n) && nome === oggi()) { if (m!.F !== n!.F) m!.F = n!.F; leggi(); scritto(); inquadra(); disegna(); return }
    if (!dissolvi || !m || !n || reducedMotion() || document.hidden) { cambio?.cancel(); cambio = null; prepara(); return }
    if (cambio) return
    cambio = tela.animate([{ opacity: 1 }, { opacity: 0 }], { duration: 120, easing: 'ease-out', fill: 'forwards' })
    cambio.onfinish = () => { cambio?.cancel(); cambio = null; if (!viva) return; prepara(); tela.animate([{ opacity: 0 }, { opacity: 1 }], { duration: 260, easing: 'cubic-bezier(.23,1,.32,1)' }) }
  }

  function ferma() { cancelAnimationFrame(giro); giro = 0; forza = 0; fino = 0 }
  function ciclo(ora: number) {
    if (!scena) { giro = 0; return }
    if (ora - prima < PASSO) { giro = requestAnimationFrame(ciclo); return }
    const dt = Math.min(.033, Math.max(0, ora - prima) / 1000), corre = ora < fino; prima = ora
    forza += ((corre ? 1 : 0) - forza) * Math.min(1, dt * (corre ? 6 : 1.7)); t += dt * forza; if (vecchi && ora - letti > 200) leggi(); scena.passo(dt * forza, t); disegna()
    if (!corre && forza < .015) { ferma(); return }
    giro = requestAnimationFrame(ciclo)
  }
  const inScena = () => !!scena && !document.hidden && !campo.closest('[inert]') && (campo.checkVisibility?.({ visibilityProperty: true, opacityProperty: true }) ?? true)
  function sveglia(sec: number) { if (reducedMotion()) return; fino = Math.max(fino, performance.now() + sec * 1000); if (!giro) { prima = performance.now(); giro = requestAnimationFrame(ciclo) } }

  function mosso(e: PointerEvent) {
    if (!m || !scena || reducedMotion()) return
    const c = campo.getBoundingClientRect(), x = e.clientX - c.left, y = e.clientY - c.top, o = performance.now(), d = Math.max(8, o - topo.o) / 1000, vx = (x - topo.x) / d, vy = (y - topo.y) / d, vecchio = o - topo.o > 150
    topo = { x, y, o }; if (vecchio || x < -m.M || x > m.w + m.M || y < -m.T || y > m.F + m.B || !inScena()) return
    const l = (a: number) => Math.min(900, Math.max(-900, a)); scena.tocca(x, y, l(vx), l(vy)); sveglia(scena.dopo ?? 3.5)
  }
  // Durante il gesto la tela resta e il browser la ingrandisce; si rifà quando il gesto si ferma, o subito se scopre una parte non disegnata.
  let ordine = 0
  function guarda() {
    clearTimeout(attesa); attesa = setTimeout(() => { inquadra(); disegna() }, 90)
    if (ordine) return
    ordine = requestAnimationFrame(() => {
      ordine = 0; const v = visualViewport; if (!m || !v) return
      const c = campo.getBoundingClientRect(), x = Math.max(-m.M, v.offsetLeft - c.left), y = Math.max(-m.T, v.offsetTop - c.top), x1 = Math.min(m.w + m.M, v.offsetLeft + v.width - c.left), y1 = Math.min(m.F + m.B, v.offsetTop + v.height - c.top)
      if (x1 > x && y1 > y && (x < s.x - 1 || y < s.y - 1 || x1 > s.x + s.w + 1 || y1 > s.y + s.h + 1)) { inquadra(); disegna() }
    })
  }
  const nascosta = () => { if (document.hidden) ferma(); else rivedi(false) }

  let rifai: ReturnType<typeof setTimeout> | undefined
  const tema = new MutationObserver(() => { if (m && chiaro() !== m.giorno) rivedi(false) }), chat = campo.closest<HTMLElement>('.chat'), lista = chat?.querySelector<HTMLElement>(':scope > .stage')
  // La conversazione che scorre o che cresce sposta le righe. In moto si rileggono da sole; da ferma si ridisegna una volta, e solo se un testo è finito su un fiocco.
  let calma: ReturnType<typeof setTimeout> | undefined
  const mosse = () => { vecchi = true; if (!m?.intera || giro) return; clearTimeout(calma); calma = setTimeout(() => { if (viva && !giro && inScena() && leggi()) disegna() }, 120) }
  const testo = new MutationObserver(mosse)
  prepara(); if (!reducedMotion()) tela.animate([{ opacity: 0 }, { opacity: 1 }], { duration: 320, easing: 'cubic-bezier(.23,1,.32,1)' })
  tema.observe(document.documentElement, { attributes: true, attributeFilter: ['class'] })
  if (lista) { testo.observe(lista, { childList: true, subtree: true, characterData: true }); lista.addEventListener('scroll', mosse, { passive: true, capture: true }) }
  addEventListener('pointermove', mosso, { passive: true }); document.addEventListener('visibilitychange', nascosta); visualViewport?.addEventListener('resize', guarda); visualViewport?.addEventListener('scroll', guarda)

  return {
    rivedi(p, nuova) {
      const largo = campo.offsetWidth; luogo = p; scelta = nuova
      // Mentre la finestra si allarga la scena aspetta che si fermi, poi si rifà una volta.
      if (m && largo !== m.w) { clearTimeout(rifai); rifai = setTimeout(() => rivedi(false), 100) } else rivedi()
    },
    tasto(area) {
      if (!scena || !m || !inScena() || reducedMotion()) return
      const q = getComputedStyle(area); penna.font = q.font; penna.letterSpacing = q.letterSpacing
      const riga = area.value.slice(0, area.selectionStart).split('\n').pop() ?? '', dentro = area.clientWidth - parseFloat(q.paddingLeft) - parseFloat(q.paddingRight)
      const c = campo.getBoundingClientRect(), a = area.getBoundingClientRect(), x = a.left - c.left + parseFloat(q.paddingLeft) + (penna.measureText(riga).width % Math.max(40, dentro))
      scritto(); scena.tasto(Math.min(m.w - 20, Math.max(20, x))); sveglia(scena.dopo ?? 3.5)
    },
    soffio() { if (scena && inScena() && !reducedMotion()) { scritto(); scena.soffio(); sveglia(Math.max(6, scena.dopo ?? 0)) } },
    smonta() {
      viva = false; ferma(); clearTimeout(attesa); clearTimeout(rifai); cancelAnimationFrame(ordine); cambio?.cancel(); clearTimeout(calma); tema.disconnect(); testo.disconnect(); lista?.removeEventListener('scroll', mosse, { capture: true })
      removeEventListener('pointermove', mosso); document.removeEventListener('visibilitychange', nascosta); visualViewport?.removeEventListener('resize', guarda); visualViewport?.removeEventListener('scroll', guarda); tela.width = tela.height = 0; tela.remove()
    },
  }
}
