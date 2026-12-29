import { readFileSync } from 'node:fs'
import { describe, expect, it } from 'vitest'
import { ANGOLO } from './angoli'
import { anchors, band, chevron, COLUMN_TOP, CORNER, cues, FIELD_GAP, DIM_MAX, freezeAt, GAP_PX, HEAD_TOP, INSET_PX, lift, LIFT, HALF_SHARE, nearest, PLANCIA_COL, PLANCIA_GAP, planciaCols, planciaSide, progress, project, RATE, READER_CORNER, READER_GAP, readStop, RECEDE, rubber, settleAt, SHADE_MAX, SHADE_MIN, snap, tap, toRow, up } from './masterSheet'
import { landSpring } from './gesture'

// Il foglio della master (app-posizioni-sistema-27-11 gruppo 4). Gli stessi casi di MasterSheetTest in Kotlin.
describe('foglio della master', () => {
  // Un telefono da 780: sotto la barra in alto restano 700 px; la riga misura 170.
  const a = anchors(700, 170)

  it("le tre misure: la riga misurata, la metà al 62 % del posto, all'intera tutto il posto fino alla barra dell'app", () => {
    expect(HALF_SHARE).toBe(0.62)
    expect(GAP_PX).toBe(0)
    expect(a.row).toBe(170)
    expect(a.half).toBeCloseTo(434, 6)
    expect(a.full).toBe(700)
    // La colonna della home a 1280 (800 di schermo, 64 di barra).
    const col = anchors(736, 170)
    expect(col.half).toBeCloseTo(456.32, 6)
    expect(col.full).toBe(736)
  })

  it("il chevron guarda dove porta un tocco: su alla riga e a metà, giù all'intera, e gira in mezzo", () => {
    expect(chevron(a, a.row)).toBe(0)
    expect(chevron(a, a.half)).toBe(0)
    expect(chevron(a, (a.half + a.full) / 2)).toBeCloseTo(90, 6)
    expect(chevron(a, a.full)).toBe(180)
    expect(chevron(a, a.full + 40)).toBe(180)
    // In un posto basso la metà e l'intera coincidono: giù solo all'intera.
    const basso = anchors(250, 170)
    expect(chevron(basso, basso.row)).toBe(0)
    expect(chevron(basso, basso.full)).toBe(180)
  })

  // app-testata-spazi-28-11: 4 invece di 12.
  it('aperto, la riga del titolo sale di 4 px; alla riga no, e cresce coi primi 4 px di corsa', () => {
    expect(LIFT).toBe(4)
    expect(lift(a, a.row)).toBe(0)
    expect(lift(a, a.row - 20)).toBe(0)
    expect(lift(a, a.row + 2.5)).toBe(2.5)
    expect(lift(a, a.row + 4)).toBe(4)
    expect(lift(a, a.half)).toBe(4)
    expect(lift(a, a.full)).toBe(4)
  })

  // app-testata-spazi-28-11: la testata aperta su una griglia di 4, col titolo alto 20 e i tasti da 44 al centro della riga del titolo.
  // app-barra-senza-capsula-28-11: la riga della barra, alta 44 senza capsula, comincia 12 sotto il titolo; la linea le sta subito sotto.
  it('aperto 16 sopra il titolo e 12 fino alla riga della barra, e i tasti da 44 del titolo non toccano la barra', () => {
    const row = 52, title = 20, tap = 44
    const center = HEAD_TOP - LIFT + tap / 2
    expect(center - title / 2).toBe(16)
    const bar = row - LIFT
    expect(bar - (center + title / 2)).toBe(12)
    expect(center + tap / 2).toBeLessThanOrEqual(bar)
  })

  // app-anello-angoli-28-11: niente più angoli che si squadrano all'intera (prima corner(), 0 all'intera e tondi negli ultimi 22 px).
  it("il foglio sta a 8 px dai lati e dal fondo con i quattro angoli tondi da 14, e all'intera tocca la barra dell'app", () => {
    expect(INSET_PX).toBe(8)
    expect(CORNER).toBe(14)
    // Il posto di 700 px meno gli 8 del fondo: l'intera arriva in cima, alla barra, senza stacco.
    const dentro = anchors(700 - INSET_PX, 170)
    expect(dentro.full).toBe(692)
    expect(dentro.full + INSET_PX).toBe(700)
    expect(dentro.half).toBeCloseTo(692 * HALF_SHARE, 6)
  })

  // app-bordo-master-30-11 (Franz 30/11 11:35): il campo alla stessa distanza dal bordo sui tre lati. app-angoli-uniformi-03-12 (Franz 03/12):
  // foglio e colonna della master col raggio unico; il campo dal 29/12 è una pillola (app-campo-pillola-29-12, angoli.test.ts).
  it('il campo sta a 12 px dal bordo su tre lati e foglio e colonna hanno il raggio unico', () => {
    expect(FIELD_GAP).toBe(12)
    expect(CORNER).toBe(ANGOLO)
    expect(COLUMN_TOP).toBe(CORNER)
  })

  // app-player-sopra-campo-30-11 (Franz 30/11 14:56, «Sopra il campo»): il lettore sopra il campo, coi suoi angoli concentrici al foglio.
  it('il lettore della voce ha gli angoli del foglio e sta a 12 px dal campo', () => {
    expect(READER_CORNER).toBe(14)
    expect(READER_CORNER).toBe(CORNER)
    expect(READER_GAP).toBe(FIELD_GAP)
  })

  // app-master-colonna-plancia-30-11 (Franz 30/11 15:15, «Quinta colonna»): la master è l'ultima colonna della plancia senza finestre.
  it('sulla plancia la master è una colonna in più, e ogni colonna, lei compresa, è larga almeno 360 px', () => {
    expect(planciaCols(1536, 4, true)).toBe(3)
    expect(planciaCols(1871, 4, true)).toBe(3)
    expect(planciaCols(1872, 4, true)).toBe(4)
    expect(planciaCols(1920, 4, true)).toBe(4)
    expect(planciaCols(2560, 4, true)).toBe(4)
    expect(planciaCols(1440, 4, true)).toBe(2)
    expect(planciaCols(1280, 4, true)).toBe(2)
    expect(planciaCols(1024, 4, true)).toBe(1)
    expect(planciaCols(840, 4, true)).toBe(1)
    // Da 840 px (la web larga) a 2560: le colonne della home e la master, con gli stacchi, mai sotto i 360 px; una in più non ci starebbe.
    const larga = (w: number, cols: number) => (w - (cols + 1) * PLANCIA_GAP) / cols
    for (let w = 840; w <= 2560; w++) {
      const n = planciaCols(w, 4, true)
      expect(larga(w, n + 1)).toBeGreaterThanOrEqual(PLANCIA_COL)
      if (n < 4) expect(larga(w, n + 2)).toBeLessThan(PLANCIA_COL)
    }
    expect(PLANCIA_COL).toBe(360)
    // Senza master come prima: quante ne stanno a 360 px.
    expect(planciaCols(1536, 4, false)).toBe(4)
    expect(planciaCols(1280, 4, false)).toBe(3)
    expect(COLUMN_TOP).toBe(14)
  })

  it('in un posto basso la metà non scende sotto la riga e le misure coincidono', () => {
    expect(anchors(250, 170)).toEqual({ row: 170, half: 170, full: 250 })
    expect(anchors(150, 170)).toEqual({ row: 170, half: 170, full: 170 })
    expect(anchors(0, -4)).toEqual({ row: 0, half: 0, full: 0 })
  })

  it('la proiezione di iOS: la velocità per 0,499 s', () => {
    expect(RATE).toBe(0.998)
    expect(project(300, 0)).toBe(300)
    expect(project(300, 1000)).toBeCloseTo(799, 6)
    expect(project(300, -1000)).toBeCloseTo(-199, 6)
    expect(project(0, 2000)).toBeCloseTo(2 * 0.998 / 0.002, 6)
  })

  it('senza slancio scatta alla misura più vicina; a pari distanza la più bassa', () => {
    expect(nearest(a, 200)).toBe('row')
    expect(nearest(a, 320)).toBe('half')
    expect(nearest(a, 600)).toBe('full')
    expect(nearest({ row: 170, half: 350, full: 692 }, 260)).toBe('row')
    expect(snap(a, 340, 0)).toBe('half')
  })

  it('un colpo veloce salta la misura vicina, uno lento no', () => {
    // Dalla riga un colpo in su da 1000 px/s porta a 170 + 499: oltre la metà, all'intera.
    expect(snap(a, 180, 1000)).toBe('full')
    // Lo stesso tratto lento resta a metà.
    expect(snap(a, 300, 100)).toBe('half')
    // Dall'intera in giù con forza fino alla riga.
    expect(snap(a, 680, -1200)).toBe('row')
    // In giù piano dall'intera: alla metà.
    expect(snap(a, 620, -400)).toBe('half')
    // Oltre i bordi la proiezione resta sulla misura estrema.
    expect(snap(a, 120, -3000)).toBe('row')
    expect(snap(a, 720, 3000)).toBe('full')
  })

  it("l'elastico: libero fra la riga e l'intera, oltre sempre meno", () => {
    expect(rubber(400, 170, 692, 700)).toBe(400)
    const below = rubber(70, 170, 692, 700)
    expect(below).toBeLessThan(170)
    expect(below).toBeGreaterThan(70)
    expect(170 - below).toBeCloseTo(band(100, 700), 6)
    expect(rubber(800, 170, 692, 700)).toBeGreaterThan(692)
    expect(rubber(800, 170, 692, 700)).toBeLessThan(800)
    // Il doppio della corsa oltre il bordo dà meno del doppio, e mai più del posto.
    expect(band(200, 700)).toBeLessThan(2 * band(100, 700))
    expect(band(1e9, 700)).toBeLessThanOrEqual(700)
    expect(band(0, 700)).toBe(0)
    expect(band(50, 0)).toBe(0)
  })

  it('il tocco sulla riga passa alla misura dopo, ↑ sale fino all\'intera', () => {
    expect(tap('row')).toBe('half')
    expect(tap('half')).toBe('full')
    expect(tap('full')).toBe('row')
    expect([up('row'), up('half'), up('full')]).toEqual(['half', 'full', 'full'])
  })

  it('Esc riporta alla riga; ↓ solo a campo vuoto o fuori dal campo', () => {
    expect(toRow('Escape', true, false)).toBe(true)
    expect(toRow('ArrowDown', false, false)).toBe(true)
    expect(toRow('ArrowDown', true, true)).toBe(true)
    expect(toRow('ArrowDown', true, false)).toBe(false)
    expect(toRow('ArrowUp', false, true)).toBe(false)
    expect(toRow('Enter', false, true)).toBe(false)
  })

  it('la preferenza: una misura nota, altrimenti la riga', () => {
    expect(readStop('half')).toBe('half')
    expect(readStop('full')).toBe('full')
    expect(readStop('row')).toBe('row')
    expect(readStop(null)).toBe('row')
    expect(readStop('compact')).toBe('row')
  })

  // app-posizioni-sistema-27-11, prova 1447: il blocco rigido e la home che si vela e arretra.
  it("l'avanzamento va da 0 alla riga a 1 all'intera, e resta fra i due", () => {
    expect(progress(a, 170)).toBe(0)
    expect(progress(a, a.full)).toBe(1)
    expect(progress(a, (170 + a.full) / 2)).toBeCloseTo(0.5, 6)
    expect(progress(a, 90)).toBe(0)
    expect(progress(a, 900)).toBe(1)
    expect(progress(anchors(150, 170), 170)).toBe(0)
  })

  it("all'intera la home è velata al 40 % e arretra a 0,96; alla riga niente", () => {
    expect(DIM_MAX).toBe(0.4)
    expect(RECEDE).toBe(0.04)
    expect(cues(0)).toEqual({ dim: 0, scale: 1, shade: SHADE_MIN })
    const full = cues(1)
    expect(full.dim).toBeCloseTo(0.4, 6)
    expect(full.scale).toBeCloseTo(0.96, 6)
    expect(full.shade).toBeCloseTo(SHADE_MAX, 6)
    const half = cues(0.5)
    expect(half.dim).toBeCloseTo(0.2, 6)
    expect(half.scale).toBeCloseTo(0.98, 6)
    expect(cues(1.4)).toEqual(cues(1))
    expect(cues(-1)).toEqual(cues(0))
  })

  it('con il movimento ridotto la home non arretra: resta il velo', () => {
    const r = cues(1, true)
    expect(r.scale).toBe(1)
    expect(r.dim).toBeCloseTo(0.4, 6)
    expect(r.shade).toBeCloseTo(SHADE_MAX, 6)
  })

  it("dalla riga la conversazione si ferma a quanta se ne vedrà all'arrivo, e col dito a quanta alla metà", () => {
    const b = anchors(700, 170)
    expect(freezeAt(b, 170, 'row', 'half')).toBe(b.half - 170)
    expect(freezeAt(b, 170, 'row', 'full')).toBe(b.full - 170)
    expect(freezeAt(b, 170, 'row', null)).toBe(b.half - 170)
    expect(freezeAt(b, 120, 'half', 'row')).toBe(0)
  })

  it('fuori dalla riga resta quanta se ne vede adesso: scendendo rigida, salendo si allunga col foglio', () => {
    const b = anchors(700, 170)
    expect(freezeAt(b, b.half, 'half', 'full')).toBe(b.half - 170)
    expect(freezeAt(b, b.half, 'half', null)).toBe(b.half - 170)
    expect(freezeAt(b, b.full, 'full', 'row')).toBe(b.full - 170)
    expect(freezeAt(b, 300, 'row', 'full')).toBe(130)
  })

  it('la molla arriva senza superare la misura, anche partendo dalla velocità del dito', () => {
    // Da 180 px sotto l'arrivo, il dito verso l'arrivo a 4000 px/s: la molla si fa più rigida e non passa oltre.
    const from = -180, v = 4000
    const { w, v: v0 } = landSpring(from, v)
    let past = false
    for (let t = 0; t <= 1.2; t += 1 / 240) if (settleAt(from, v0, w, t).x > 0.5) past = true
    expect(past).toBe(false)
    expect(Math.abs(settleAt(from, v0, w, 1.2).x)).toBeLessThan(0.5)
    // Senza velocità parte da ferma e arriva in meno di mezzo secondo al 99 %.
    const still = landSpring(-300, 0)
    expect(settleAt(-300, still.v, still.w, 0).v).toBe(0)
    expect(Math.abs(settleAt(-300, still.v, still.w, 0.5).x)).toBeLessThan(3)
  })
})

// app-master-scorrimento-scatti-01-12 (Franz 01/12 13:42 e 13:44, «lo scorrimento della master va molto a scatti»): il disegno di ogni fotogramma
// del foglio non scrive variabili CSS, che il foglio, la home e la conversazione ereditano (12 mila nodi da ricalcolare con la chat lunga), e
// la home non le legge più. Misura in Edge a 360 × 780 con la CPU 4 volte più lenta e la master al lavoro: mediana dei movimenti da 36-125 a 18 ms.
describe('il foglio a ogni fotogramma', () => {
  const src = readFileSync(new URL('./MasterSheet.svelte', import.meta.url), 'utf8')
  const fn = (name: string) => { const i = src.indexOf(`function ${name}(`); return src.slice(i, src.indexOf('\n  }\n', i)) }

  it('paint e place scrivono stili diretti, mai variabili', () => {
    for (const name of ['paint', 'place']) {
      const body = fn(name)
      expect(body.length).toBeGreaterThan(50)
      expect(body).not.toMatch(/setProperty\(\s*['"`]--/)
    }
  })

  it('la home non legge più velo e arretramento da variabili ereditate', () => {
    const home = readFileSync(new URL('./HomePane.svelte', import.meta.url), 'utf8')
    expect(home).not.toMatch(/var\(--sheet-(dim|scale)/)
    expect(home).toMatch(/class="velo"/)
  })

  it('mentre il foglio si muove il raggio del bordo si ferma', () => {
    // app-web-animazioni-cpu-26-12: la fermata è di giroLuce.luce, provata in giroLuce.test.ts; qui che il foglio le dica quando si muove.
    expect(src).toContain('use:luce={moving}')
  })
})

// Franz 17/12 (via master, correzione): senza altre sessioni in colonna la master occupa due colonne di oggi; le altre tre restano alla
// loro misura e Lavori va sotto Bacheca, liberando il posto.
describe('planciaSide: la misura delle colonne quando la master è doppia', () => {
  it('è quella di oggi, con le quattro colonne della home e la master tutte uguali', () => {
    // 1872: quattro colonne della home più la master, 360 px l'una
    expect(planciaSide(1872, 4, true)).toBe(360)
    expect(planciaSide(1920, 4, true)).toBe((1920 - 6 * PLANCIA_GAP) / 5)
  })
  it('solo se c’è la master e tutte le colonne della home stanno: altrimenti la plancia di oggi', () => {
    // 1536: la quarta colonna della home già scende sotto la terza, non c'è un posto da liberare
    expect(planciaSide(1536, 4, true)).toBeNull()
    expect(planciaSide(1920, 4, false)).toBeNull()
  })
})
