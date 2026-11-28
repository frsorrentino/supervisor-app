import { describe, expect, it } from 'vitest'
import type { WaitItem } from './contract'
import { answeredLater, settle, withLeaving } from './attese.svelte'

// app-va-dopo-animazione-28-11 (Franz 28/11 20:05): una voce toccata resta finché la spunta del tasto non è finita, anche se il PC rilegge
// la lista prima; poi esce.
describe('la voce in uscita', () => {
  const w = (id: string) => ({ id }) as WaitItem
  it('resta al suo posto finché la spunta non è finita, poi esce', () => {
    const now = Date.now()
    answeredLater('b', 800)
    expect(withLeaving([w('a'), w('b'), w('c')], [w('a'), w('c')], now).map((x) => x.id)).toEqual(['a', 'b', 'c'])
    expect(withLeaving([w('a'), w('b'), w('c')], [w('a'), w('c')], now + 900).map((x) => x.id)).toEqual(['a', 'c'])
  })
  it('senza attesa esce subito, e una voce che la pagina ha ancora non si raddoppia', () => {
    answeredLater('x', 0)
    expect(withLeaving([w('x')], [], Date.now())).toEqual([])
    answeredLater('y', 800)
    expect(withLeaving([w('y')], [w('y')], Date.now()).map((x) => x.id)).toEqual(['y'])
  })
  it('chi chiama aspetta solo il resto del tempo', async () => {
    const t0 = Date.now()
    await settle(t0 - 700, 800)
    expect(Date.now() - t0).toBeLessThan(400)
  })
})
