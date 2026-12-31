// app-campo-stagioni-30-12: chi muove la scena del campo. Si sveglia col mouse, con la scrittura e con l'invio, poi rallenta e si ferma: da ferma non chiede più
// fotogrammi e non disegna niente. Col movimento ridotto, la scheda nascosta o il campo fuori vista resta ferma. Arriva dopo la pagina, da stagioneCampo.ts.
import { reducedMotion } from './motion'
import { dettaglio, Ingrandimento, posto, stagioneDi, STAGIONI, vista, type Stagione } from './stagioni'
import { SCENE, type Mondo, type Scena, type Sguardo } from './stagioniScene'

/** Sotto il campo e ai lati la scena ha lo spazio della barra (12 px); un campo più stretto di così resta com'è. */
const FUORI = 12, STRETTO = 200
/** Al massimo sessanta disegni al secondo, anche su uno schermo da 120. */
const PASSO = 1000 / 60 - 3
const zoom = new Ingrandimento(devicePixelRatio || 1, innerWidth)

export type Motore = { vuota(v: boolean): void; tasto(area: HTMLTextAreaElement): void; soffio(): void; smonta(): void }

/** La stagione di oggi; `cm.stagione` nel browser ne fissa una, per le prove. */
function oggi(): Stagione { try { const s = localStorage.getItem('cm.stagione') as Stagione; if (STAGIONI.includes(s)) return s } catch { /* quella di oggi */ } return stagioneDi(new Date()) }

export function monta(campo: HTMLElement, primaVuota: boolean): Motore {
  const tela = document.createElement('canvas'), g = tela.getContext('2d')!, st = tela.style, chiaro = () => document.documentElement.classList.contains('theme-day')
  tela.className = 'stagione'; tela.setAttribute('aria-hidden', 'true'); campo.prepend(tela)
  let vuota = primaVuota, m: Mondo | null = null, scena: Scena | null = null, s: Sguardo = { x: 0, y: 0, w: 0, h: 0, k: 1, d: 0 }, nome: Stagione = 'inverno'
  let t = 0, forza = 0, fino = 0, prima = 0, giro = 0, topo = { x: 0, y: 0, o: 0 }, cambio: Animation | null = null, attesa: ReturnType<typeof setTimeout> | undefined, viva = true

  // Quanto spazio c'è: sopra il campo la conversazione, o qualcosa da non coprire (pillole, allegati, citazioni).
  function misura(): Mondo | null {
    const w = campo.offsetWidth, F = campo.offsetHeight; if (w < STRETTO || !F) return null
    const bar = campo.closest('.bar'), chat = campo.closest('.chat'), stage = chat?.querySelector(':scope > .stage'), c = campo.getBoundingClientRect(), b = stage?.getBoundingClientRect()
    const p = posto({ vuota, sopra: b ? c.top - b.bottom : 99, libero: b ? b.height : 0, vicino: !!bar && campo !== bar.firstElementChild })
    return { w, F, R: parseFloat(getComputedStyle(campo).borderTopLeftRadius) || 28, M: FUORI, T: p.alto, B: FUORI, intera: p.intera, giorno: chiaro() }
  }
  // La tela sta sopra la parte in vista, con i punti dello zoom di adesso; la sfumatura ai lati resta quella della scena intera.
  function inquadra() {
    if (!m) return
    const W = m.w + 2 * m.M, H = m.T + m.F + m.B, c = campo.getBoundingClientRect(), v = visualViewport, scala = v?.scale ?? 1, dpr = devicePixelRatio || 1
    const f = { x: v?.offsetLeft ?? 0, y: v?.offsetTop ?? 0, w: v?.width ?? innerWidth, h: v?.height ?? innerHeight, scala }
    const q = vista({ x: c.left - m.M, y: c.top - m.T, w: W, h: H }, f, dpr); s = { ...q, x: q.x - m.M, y: q.y - m.T, d: dettaglio(zoom.di(dpr, innerWidth, scala)) }
    const pw = Math.ceil(q.w * q.k), ph = Math.ceil(q.h * q.k); if (tela.width !== pw || tela.height !== ph) { tela.width = pw; tela.height = ph }
    st.width = `${pw / q.k}px`; st.height = `${ph / q.k}px`; st.left = `calc(${s.x}px - var(--orlo))`; st.top = `calc(${s.y}px - var(--orlo))`
    const su = m.intera ? 60 : 5
    st.maskImage = `linear-gradient(#0000,#000 ${su}px,#000 calc(100% - ${m.B}px),#0000),linear-gradient(90deg,#0000,#000 ${m.M}px,#000 calc(100% - ${m.M}px),#0000)`
    st.maskSize = `${W}px ${H}px`; st.maskPosition = `${-q.x}px ${-q.y}px`
  }
  function disegna() { if (!scena || !tela.width || !tela.height) return; g.setTransform(1, 0, 0, 1, 0, 0); g.clearRect(0, 0, tela.width, tela.height); g.setTransform(s.k, 0, 0, s.k, -s.x * s.k, -s.y * s.k); scena.disegna(g, t, s) }
  function prepara() {
    m = misura(); nome = oggi(); scena = m && SCENE[nome](m); tela.hidden = !m; tela.dataset.stagione = nome; tela.dataset.forma = m?.intera ? 'intera' : 'bordo'
    if (!m || !scena) { ferma(); return }
    inquadra(); disegna(); for (let i = 0; i < 90; i++) { t += 1 / 30; scena.passo(1 / 30, t) } disegna()
  }
  const uguale = (a: Mondo | null, b: Mondo | null) => !!a && !!b && a.w === b.w && a.R === b.R && a.T === b.T && a.intera === b.intera && a.giorno === b.giorno
  /** Rifà la scena se il posto è cambiato: con una dissolvenza se si vede, subito col movimento ridotto. L'altezza da sola si segue e basta. */
  function rivedi(dissolvi = true) {
    if (!viva) return
    const n = misura()
    if (uguale(m, n) && nome === oggi()) { if (m!.F !== n!.F) m!.F = n!.F; inquadra(); disegna(); return }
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
    forza += ((corre ? 1 : 0) - forza) * Math.min(1, dt * (corre ? 6 : 1.7)); t += dt * forza; scena.passo(dt * forza, t); disegna()
    if (!corre && forza < .015) { ferma(); return }
    giro = requestAnimationFrame(ciclo)
  }
  const inScena = () => !!scena && !document.hidden && !campo.closest('[inert]') && (campo.checkVisibility?.({ visibilityProperty: true, opacityProperty: true }) ?? true)
  function sveglia(sec: number) { if (reducedMotion()) return; fino = Math.max(fino, performance.now() + sec * 1000); if (!giro) { prima = performance.now(); giro = requestAnimationFrame(ciclo) } }

  function mosso(e: PointerEvent) {
    if (!m || !scena || reducedMotion()) return
    const c = campo.getBoundingClientRect(), x = e.clientX - c.left, y = e.clientY - c.top, o = performance.now(), d = Math.max(8, o - topo.o) / 1000, vx = (x - topo.x) / d, vy = (y - topo.y) / d, vecchio = o - topo.o > 150
    topo = { x, y, o }; if (vecchio || x < -m.M || x > m.w + m.M || y < -m.T || y > m.F + m.B || !inScena()) return
    const l = (a: number) => Math.min(900, Math.max(-900, a)); scena.tocca(x, y, l(vx), l(vy)); sveglia(3.5)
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
  const penna = document.createElement('canvas').getContext('2d')!

  let rifai: ReturnType<typeof setTimeout> | undefined
  const ro = new ResizeObserver(() => { if (!m || campo.offsetWidth === m.w) { rivedi(); return } clearTimeout(rifai); rifai = setTimeout(() => rivedi(false), 100) })
  const tema = new MutationObserver(() => { if (m && chiaro() !== m.giorno) rivedi(false) }), sopra = new MutationObserver(() => rivedi())
  prepara(); if (!reducedMotion()) tela.animate([{ opacity: 0 }, { opacity: 1 }], { duration: 320, easing: 'cubic-bezier(.23,1,.32,1)' })
  ro.observe(campo); tema.observe(document.documentElement, { attributes: true, attributeFilter: ['class'] })
  // Pillole, allegati e citazioni che entrano o escono sopra il campo cambiano il posto della scena.
  for (const el of [campo.parentElement, campo.closest('.chat')]) if (el) sopra.observe(el, { childList: true })
  const stage = campo.closest('.chat')?.querySelector(':scope > .stage'); if (stage) ro.observe(stage)
  addEventListener('pointermove', mosso, { passive: true }); document.addEventListener('visibilitychange', nascosta); visualViewport?.addEventListener('resize', guarda); visualViewport?.addEventListener('scroll', guarda)

  return {
    vuota(v) { if (v !== vuota) { vuota = v; rivedi() } },
    tasto(area) {
      if (!scena || !m || !inScena() || reducedMotion()) return
      const q = getComputedStyle(area); penna.font = q.font; penna.letterSpacing = q.letterSpacing
      const riga = area.value.slice(0, area.selectionStart).split('\n').pop() ?? '', dentro = area.clientWidth - parseFloat(q.paddingLeft) - parseFloat(q.paddingRight)
      const c = campo.getBoundingClientRect(), a = area.getBoundingClientRect(), x = a.left - c.left + parseFloat(q.paddingLeft) + (penna.measureText(riga).width % Math.max(40, dentro))
      scena.tasto(Math.min(m.w - 20, Math.max(20, x))); sveglia(3.5)
    },
    soffio() { if (scena && inScena() && !reducedMotion()) { scena.soffio(); sveglia(6) } },
    smonta() {
      viva = false; ferma(); clearTimeout(attesa); clearTimeout(rifai); cancelAnimationFrame(ordine); cambio?.cancel(); ro.disconnect(); tema.disconnect(); sopra.disconnect()
      removeEventListener('pointermove', mosso); document.removeEventListener('visibilitychange', nascosta); visualViewport?.removeEventListener('resize', guarda); visualViewport?.removeEventListener('scroll', guarda); tela.width = tela.height = 0; tela.remove()
    },
  }
}
