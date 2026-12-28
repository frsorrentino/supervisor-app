import { describe, expect, it } from 'vitest'
import { readFileSync } from 'node:fs'
import type { WaitAction, WaitItem } from './contract'
import { adviceOf, groupOf, groupsOf, mainOf, picksOf, splitBlocking, splitReplies, voceOf, voci } from './perTe'

// Gli stessi casi di PerTeTest.kt.
const file = JSON.parse(readFileSync(new URL('../../../core/src/test/resources/per-te-cases.json', import.meta.url), 'utf8')) as {
  main: { name: string; actions: Pick<WaitAction, 'label' | 'style' | 'recommended' | 'text_field'>[]; out: unknown }[]
  voci: { name: string; session: string; waits: Partial<WaitItem>[]; out: unknown[] }[]
  picks: { name: string; wait: WaitItem; out: unknown[]; advice: string | null }[]
}

describe('formato unico: il tasto sulla voce', () => {
  for (const c of file.main) it(c.name, () => expect(mainOf(c.actions)).toEqual(c.out))
  it('senza elenco di tasti (un relay di prima)', () => expect(mainOf(null)).toBeNull())
})

describe('formato unico: le voci della sessione', () => {
  for (const c of file.voci) it(c.name, () => {
    const got = voci(c.waits as WaitItem[], c.session)
    expect(got.map(v => ({ key: v.key, group: v.group, title: v.title, context: v.context }))).toEqual(c.out)
  })
  it('una voce porta la sua richiesta e il tasto', () => {
    const got = voci([{ id: 'w1', label: 'reply', session: 'a', text: 'Sì?', at: 1, actions: [{ label: 'sì', style: 'option', cmd: { op: 'answer' } }] } as WaitItem], 'a')
    expect(got[0].wait?.id).toBe('w1'); expect(got[0].main).toEqual({ index: 0, label: '1 · sì', direct: true, recommended: false }); expect(got[0].picks).toEqual([])
  })
  it('le etichette', () => expect(['reply', 'decide', 'choose', 'verify', 'altro'].map(groupOf)).toEqual(['aspetta', 'decidi', 'decidi', 'prova', 'decidi']))
})

// app-per-te-solo-scelte-26-12 (Franz 26/12 10:35: «in per te dovrebbero esserci i tasti della scelta da effettuare»): un tasto per
// ogni opzione, gli stessi casi di PerTeTest.kt.
describe('i tasti della scelta sulla riga', () => {
  for (const c of file.picks) it(c.name, () => {
    expect(picksOf(c.wait)).toEqual(c.out)
    expect(voceOf(c.wait).picks).toEqual(c.out)
    expect(voceOf(c.wait).advice?.option ?? null).toBe(c.advice)
  })
})

// Lo stato aperto o chiuso dei blocchi ora è per sessione: riquadri.test.ts (app-riquadri-chiusi-16-11).

// app-riall-2-viste-16-11 (direzione A): Dalla master per sessione, con le stesse voci di «Per te»; la fixture del relay (contratto
// 1.151), letta anche da PerTeTest.kt. Ogni gruppo ha tante voci quante ne conta `sessions[].tocca` della sua sessione.
describe('Dalla master per sessione e il consiglio sulla riga', () => {
  const rd = JSON.parse(readFileSync(new URL('../../../contract/attese-rd-sample.json', import.meta.url), 'utf8')) as {
    attese: { items: WaitItem[] }; state: { sessions: { name: string; tocca: { prove: number; decidi: number; rispondi: number } }[] }
  }
  const items = rd.attese.items
  it('un gruppo per sessione, prima chi aspetta da più tempo, in fondo le voci senza sessione', () => {
    const g = groupsOf(items)
    expect(g.map(x => x.session)).toEqual(['win:alfa', 'delta', null])
    expect(g.flatMap(x => x.voci).length).toBe(items.length)
    for (const s of rd.state.sessions) expect(g.find(x => x.session === s.name)?.voci.length).toBe(s.tocca.prove + s.tocca.decidi + s.tocca.rispondi)
    // Le righe sono quelle di «Per te» nella sessione.
    expect(g[0].voci).toEqual(voci(items, 'win:alfa'))
  })
  it('le voci risposte escono, e un gruppo vuoto con loro', () => {
    expect(groupsOf(items, new Set(['w17f9a258a0', 'wdd48019c59'])).map(x => x.session)).toEqual(['delta', null])
    expect(groupsOf([])).toEqual([])
  })
  it('il consiglio: approvare su un ok, la scelta consigliata col numero del tasto, niente senza', () => {
    const ok = voceOf(items.find(w => w.id === 'w17f9a258a0')!)
    expect(ok.advice).toEqual({ approve: true, option: null })
    // app-tieni-premuto-28-11: l'ok di «pubblica 1.4» pubblica, quindi si tiene premuto nella sua scheda e la riga la apre.
    expect(ok.main).toEqual({ index: 0, label: '1 · Approva', direct: false, recommended: true })
    // Il Va di una prova resta un tocco sulla riga, col finale del cerchio verde.
    expect(voceOf(items.find(w => w.id === 'wdd48019c59')!).main).toEqual({ index: 0, label: 'Va', direct: true, recommended: false, tap: true })
    expect(voceOf(items.find(w => w.id === 'wdd48019c59')!).advice).toBeNull()
    const pick = mainOf([{ label: 'no', style: 'option' }, { label: 'sì', style: 'option', recommended: true }])
    expect(adviceOf({ advice: { text: 'già provato' } }, pick)).toEqual({ approve: null, option: '2 · sì' })
    expect(adviceOf({ advice: { text: 'x', approve: false } }, pick)).toEqual({ approve: false, option: null })
    expect(adviceOf({ advice: { text: 'x', option: '  Domani   mattina ' } }, null)).toEqual({ approve: null, option: 'Domani mattina' })
    expect(adviceOf({ advice: { text: 'solo il motivo' } }, null)).toBeNull()
    expect(adviceOf({ advice: null }, pick)).toBeNull()
  })
})

// app-riall-2-viste-16-11: le due viste collegate, dal sorgente come gli altri test di questo tipo.
describe("le due viste: «Per te» nella sessione e Dalla master per sessione", () => {
  const read = (f: string) => readFileSync(new URL(f, import.meta.url), 'utf8')
  // app-per-te-solo-scelte-26-12: i risultati non visti non stanno in «Per te»; nella home la voce `prove` è «Risultati», grigia, coi soli
  // lavori da guardare, e le due viste non hanno più il tasto Visto.
  it('i risultati non visti stanno solo in Risultati, che in home ha la sua voce', () => {
    const home = read('./Home.svelte'), app = read('../App.svelte')
    expect(home).toMatch(/k === 'prove' && unified && st\.results\?\.n_unseen\}\{@render sec\('prove', proveSec\(true\)\.name, proveSec\(true\)\.icon, String\(st\.results\.n_unseen\), 'home-risultati'/)
    expect(home).toMatch(/homeVerifyLook\(look\), mute: true/)
    expect(app).not.toMatch(/readResults|VoceList/)
    for (const f of ['./PerTe.svelte', './PerTeGruppi.svelte', './voceRow.ts', './Voce.svelte']) expect(read(f), f).not.toMatch(/watchSeen|result_seen|onOpenResult|verifica'/)
  })
  it('le due viste danno alla riga le immagini e i tasti della richiesta', () => {
    for (const f of ['./PerTe.svelte', './PerTeGruppi.svelte']) expect(read(f), f).toMatch(/wait=\{v\.wait\} picks=\{v\.picks\}/)
  })
  it("con la lista unica Decidi è «Per te» per sessione e Verifica non c'è più", () => {
    const home = read('./Home.svelte'), app = read('../App.svelte')
    expect(home).toMatch(/k === 'prove' && !unified/)
    // app-standby-per-te-26-11: la sezione c'è anche coi soli compiti in stand by, senza numero.
    expect(home).toMatch(/k === 'decisioni' && unified && \(perTeN > 0 \|\| standbyN > 0\)\}\{@render sec\('decisioni', perTeSec\(\)\.name, perTeSec\(\)\.icon, perTeN > 0 \? String\(perTeN\) : null/)
    expect(app).toMatch(/standby=\{standbyList\} canResume=\{standbyOk\}/)
    expect(app).toMatch(/<PerTeGruppi \{run\} groups=\{perTeG\}/)
  })
  it('nella sessione il rimando a Dalla master, e sullo schermo largo solo il numero', () => {
    expect(read('../App.svelte')).toMatch(/<PerTe \{run\} session=\{name\} items=\{uItems\} wide=\{wide && unified\} onMaster=\{unified \? toMaster : null\}/)
    expect(read('./PerTe.svelte')).toMatch(/data-testid="per-te-in-master"/)
  })
  it('le due viste usano la stessa riga e lo stesso tasto', () => {
    for (const f of ['./PerTe.svelte', './PerTeGruppi.svelte']) expect(read(f)).toMatch(/actVoce\(run, v, /)
  })
})

// app-per-te-ordine-23-11 (contratto 1.160): le carte che bloccano un compito in alto, il resto nei gruppi. Come PerTeTest.kt.
describe('Per te in ordine', () => {
  const w = (id: string, session: string, at: number, blocking?: boolean): WaitItem =>
    ({ id, type: 'carta', kind: 'ok', label: 'decide', label_text: 'Decidi', session, task: id, text: id, at, card: null, link: '', state: 'open', ...(blocking ? { blocking } : {}) }) as WaitItem
  it('in alto le bloccanti dalla più vecchia, con la loro sessione; i gruppi tengono il resto', () => {
    const groups = groupsOf([w('a1', 'albo', 100), w('a2', 'albo', 200), w('s1', 'shop', 300, true), w('a3', 'albo', 50, true)])
    const { top, groups: rest } = splitBlocking(groups)
    expect(top.map(v => [v.key, v.session])).toEqual([['a3', 'albo'], ['s1', 'shop']])
    expect(rest.map(g => [g.session, g.voci.map(v => v.key)])).toEqual([['albo', ['a1', 'a2']]])
  })
  it('un relay prima della 1.160: niente in alto, tutto nei gruppi', () => {
    const groups = groupsOf([w('a1', 'albo', 100), w('s1', 'shop', 300)])
    expect(splitBlocking(groups)).toEqual({ urgent: [], top: [], groups })
  })
})

// Franz 16/12 pomeriggio (via master): una sessione sta solo in Sessioni. La sua domanda (reply) esce da «Per te» e va sotto la sua
// riga; in «Per te» restano Decidi, Prova, Verifica e le reply senza sessione, che una riga non ce l'hanno.
describe('un ok con altri compiti (app-scheda-compresi-24-12)', () => {
  it('la riga non li mostra: il suo tasto apre la scheda che li elenca', () => {
    const w = (also: { task: string }[] | null) => ({ id: 'w1', type: 'carta', kind: 'ok', label: 'decide', label_text: 'Decidi', task: 'a', text: 'Sì?', at: 1, also,
      actions: [{ label: 'Approva', style: 'primary' as const, recommended: true, cmd: { op: 'approve', arg: 'a' } }] })
    expect(voceOf(w(null)).main?.direct).toBe(true)
    expect(voceOf(w([{ task: 'b' }])).main).toMatchObject({ direct: false })
    expect(voceOf(w([{ task: 'b' }])).main?.tap).toBeFalsy()
  })
})

describe('splitReplies', () => {
  const w = (id: string, session: string | null, at: number, label = 'decide'): WaitItem =>
    ({ id, type: 'carta', kind: 'ok', label, label_text: label, session, task: id, text: id, at, card: null, link: '', state: 'open' }) as WaitItem
  const gs = () => groupsOf([w('a1', 'albo', 100, 'reply'), w('a2', 'albo', 200), w('s1', 'shop', 300, 'reply'), w('s2', 'shop', 50, 'reply'), w('x1', 'xeno', 150, 'verify'), w('l1', null, 120, 'reply')])
  it('le reply di una sessione vanno sotto la sua riga, la più vecchia prima', () => {
    const r = splitReplies(gs())
    expect(Object.fromEntries(Object.entries(r.replies).map(([k, v]) => [k, v.map(x => x.key)]))).toEqual({ albo: ['a1'], shop: ['s2', 's1'] })
  })
  it('in «Per te» restano le altre voci; un gruppo rimasto vuoto sparisce', () => {
    const r = splitReplies(gs())
    expect(r.groups.map(g => [g.session, g.voci.map(v => v.key)])).toEqual([['albo', ['a2']], ['xeno', ['x1']], [null, ['l1']]])
  })
  it('le reply senza sessione restano in «Per te»', () => {
    expect(splitReplies(gs()).groups.find(g => g.session == null)?.voci.map(v => v.group)).toEqual(['aspetta'])
  })
  it('senza reply non cambia niente', () => {
    const g = groupsOf([w('a2', 'albo', 200), w('x1', 'xeno', 150, 'verify')])
    expect(splitReplies(g)).toEqual({ groups: g, replies: {} })
  })
})
