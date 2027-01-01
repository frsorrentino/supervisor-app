import { readFileSync } from 'node:fs'
import { describe, expect, it } from 'vitest'
import { elide } from './articolo'
import { t } from './t'

describe('articolo davanti al giorno del mese (app-articolo-date-01-01)', () => {
  it('si elide davanti all\'8 e all\'11, anche scritti «08» e dentro una data', () => {
    expect(['il 8/1', 'Del 08/01', 'dal 11 gen', 'fino al 11/1 alle 9'].map(elide)).toEqual(["l'8/1", "Dell'08/01", "dall'11 gen", "fino all'11/1 alle 9"])
    for (const s of ['il 1/1', 'il 18/1', 'del 28', 'dal 7/11', 'il 30/08', 'al 110', 'il 80', 'alle 8', 'mandato il 9 alle 11', 'on 8/1']) expect(elide(s)).toBe(s)
  })
  it('le frasi vere dell\'app', () => {
    const say = (d: string) => [
      t.nightPageTitleTwo(+d, 'gen', 1, 'feb'), t.nightPageTitle(+d, 12, 'gen'), t.tonightLast(+d, 12), t.lavoriOkOn(d, '9:30'), t.lavoriLastNight(d), t.lavoriSinceOn(d), t.lavoriUntil(d),
      t.recapSendFromRecap(d, 'blog'), t.seguitiExpires(d), t.seguitiAtTime(d), t.seguitiFired(d), t.seguitiExpired(d), t.expiresOn(d, '9:30'), t.contiDraftOn(d), t.pagellaSince(d, 8),
      t.monitorMaxOn('12', d), t.root.doneSince(d), t.sceltaOn(d, '9:30'), t.worksFrom(d),
    ]
    for (const d of ['8', '11']) {
      expect(say(d).join('\n')).not.toMatch(/\b(il|del|dal|al) (8|11)\b/i)
      expect(say(d).filter(x => !/l'(8|11)/i.test(x))).toEqual([])
    }
    expect(say('8').slice(0, 7)).toEqual(["Notte dell'8 gen-1 feb", "Notte dell'8-12 gen", "Notte dell'8-12:", "ok l'8 alle 9:30", "La notte dell'8", "dall'8", "fino all'8"])
    expect(say('9').slice(5, 9)).toEqual(['dal 9', 'fino al 9', 'Dal recap del 9 di blog', 'Scade il 9'])
  })
  it('un testo nuovo con l\'articolo davanti a un valore passa di qui; restano fuori solo le percentuali e i nomi dei dispositivi', () => {
    const src = readFileSync(new URL('./t.ts', import.meta.url), 'utf8')
    const loose = [...src.matchAll(/(.{0,12})`([^`]*?\b(?:il|del|dal|al) \$\{[^`]*)`/gi)].filter(m => !m[1].endsWith('elide(') && !/\b(il|del|dal|al) \$\{[^}]*\}%/i.test(m[2])).map(m => m[2])
    expect(loose).toEqual([])
  })
})
