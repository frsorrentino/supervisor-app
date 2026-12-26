// app-web-animazioni-cpu-26-12 (Franz 26/12 10:46, «il processore è spesso al limite»): le animazioni che non finiscono mai.
import { readdirSync, readFileSync } from 'node:fs'
import { join } from 'node:path'
import { describe, expect, it } from 'vitest'
import { ATTESE, CONTINUE, inizio, metti, PASSO_MS, passi } from './passo'

describe('il passo comune', () => {
  it('venti posizioni al secondo, un numero intero per giro', () => {
    expect(PASSO_MS).toBe(50)
    expect([800, 1400, 1600, 2000, 2400, 3200, 15_000].map(passi)).toEqual([16, 28, 32, 40, 48, 64, 300])
  })

  it("l'inizio va sul battito comune, col ritardo compreso, spostandosi al massimo di mezzo passo", () => {
    for (const [st, rit] of [[1234.5, 0], [1234.5, 70], [80_003.2, -4321], [0, 0], [26, 50]]) {
      const s = inizio(st, rit)
      expect((((s + rit) % PASSO_MS) + PASSO_MS) % PASSO_MS).toBeCloseTo(0, 6)
      expect(Math.abs(s - st)).toBeLessThanOrEqual(PASSO_MS / 2)
    }
  })

  const finta = (nome: string, easing = 'ease-in-out') => {
    const t: Record<string, unknown> = { duration: 1600, delay: 70, iterations: Infinity, easing: 'linear' }
    return { animationName: nome, startTime: 1234.5 as number | null, playState: 'running',
      effect: { getTiming: () => t, updateTiming: (x: object) => { Object.assign(t, x) }, getKeyframes: () => [{ easing }] }, t }
  }
  it('mette a passi solo le animazioni continue della lista, col nome che Svelte allunga', () => {
    const onda = finta('svelte-mqnx2g-rt-wave'), attesa = finta('svelte-abc-pvspin')
    expect(metti(onda as never)).toBe(true); expect(metti(attesa as never)).toBe(false)
    expect(onda.t.easing).toBe('steps(32)'); expect(onda.startTime).toBe(1230)
    expect(attesa.t.easing).toBe('linear'); expect(attesa.startTime).toBe(1234.5)
  })
  it('chi va già a passi nel CSS si allinea e basta: due scale di passi una sull\'altra perderebbero un fotogramma', () => {
    const tratto = finta('svelte-1wdz0nl-corre', 'steps(32)')
    metti(tratto as never)
    expect(tratto.t.easing).toBe('linear'); expect(tratto.startTime).toBe(1230)
  })
})

// La guardia: chi aggiunge un'animazione senza fine deve dire se è un'attesa breve o una che resta accesa, e in quel caso muoverla con
// proprietà che la scheda grafica applica da sola. box-shadow, stroke-dashoffset e offset-distance fanno ridipingere la pagina ogni volta.
describe('le animazioni senza fine del codice', () => {
  const radice = join(__dirname, '..')
  const file = (readdirSync(radice, { recursive: true }) as string[]).filter((f) => /\.(svelte|css)$/.test(f))
  const testi = file.map((f) => [f, readFileSync(join(radice, f), 'utf8').replace(/\/\*[\s\S]*?\*\//g, '')] as const)
  const usi = testi.flatMap(([f, s]) => [...s.matchAll(/animation:\s*([^;}]+)/g)].flatMap((m) => m[1].split(/,(?![^(]*\))/)
    .filter((a) => /\binfinite\b/.test(a)).map((a) => ({ f, s, nome: a.trim().split(/\s+/)[0] }))))

  it('sono tutte in una delle due liste', () => {
    expect(usi.length).toBeGreaterThan(15)
    expect(usi.filter((u) => !CONTINUE.includes(u.nome) && !ATTESE.includes(u.nome)).map((u) => `${u.f} ${u.nome}`)).toEqual([])
  })
  it('quelle che restano accese muovono solo transform, rotate, scale, translate, opacity e filter', () => {
    const cattive: string[] = []
    for (const u of usi.filter((x) => CONTINUE.includes(x.nome))) {
      const i = u.s.indexOf(`@keyframes ${u.nome} `); expect(i, `${u.f} ${u.nome}`).toBeGreaterThan(-1)
      let j = u.s.indexOf('{', i), n = 0
      const da = j
      do { if (u.s[j] === '{') n++; else if (u.s[j] === '}') n--; j++ } while (n)
      for (const m of u.s.slice(da + 1, j).matchAll(/([a-z-]+)\s*:/g)) if (!/^(transform|rotate|scale|translate|opacity|filter)$/.test(m[1])) cattive.push(`${u.f} ${u.nome}: ${m[1]}`)
    }
    expect(cattive).toEqual([])
  })
})
