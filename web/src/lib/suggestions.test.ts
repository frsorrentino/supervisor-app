import { readFileSync } from 'node:fs'
import { describe, expect, it } from 'vitest'
import type { State, Suggestion } from './contract'
import { HEADS_UP, KINDS, accept, bandOpen, bandSeen, carousel, known, options, others, remedy, visible, who } from './suggestions'

const sg = (id: string, at: number, expires_at: number | null = null): Suggestion => ({ id, kind: 'cleanup', key: `k-${id}`, text: id, prompt: `p ${id}`, at, expires_at })
const st = (suggestions?: Suggestion[]) => ({ suggestions } as unknown as State)

describe('Suggerimenti della master (contratto 1.84, scheda A)', () => {
  it('al massimo tre, dal più recente, senza i toccati e gli scaduti; il totale per «3 di N»', () => {
    const v = visible(st([sg('a', 10), sg('b', 40), sg('c', 30), sg('d', 20), sg('e', 50, 90), sg('f', 60)]), new Set(['f']), 100)
    expect(v.shown.map(s => s.id)).toEqual(['b', 'c', 'd'])
    expect(v.total).toBe(4)
    expect(visible(st(), new Set(), 100)).toEqual({ shown: [], total: 0, all: [] })
  })
  it('i dieci tipi; un tipo sconosciuto non è fra i noti', () => {
    expect(KINDS.length).toBe(13)
    // Contratto 1.172: le note «Heads up» hanno il loro nome, «Avviso di Claude Code», non il neutro.
    expect(known('heads_up')).toBe(true)
    // Contratto 1.94: le note di claude-observe di un plugin, «Note del plugin».
    expect(known('observe')).toBe(true)
    expect(known('unsaved')).toBe(true)
    expect(known('zzz')).toBe(false)
  })
  // Contratto 1.88: la coda per rank (assente o fuori 0-9 = 5), poi dalla più recente; al massimo due dello stesso tipo.
  const q = (id: string, rank: number | null, at: number, kind = 'cleanup', options: string[] | null = null): Suggestion => ({ id, kind, key: `k-${id}`, text: id, at, rank, options })
  it('rank prima di at', () => {
    const v = visible(st([q('a', 6, 50), q('b', 2, 10, 'idea'), q('c', 4, 40, 'unsaved'), q('d', null, 60, 'waiting')]), new Set(), 0)
    expect(v.shown.map(s => s.id)).toEqual(['b', 'c', 'd'])
    expect(v.total).toBe(4)
  })
  it('rank assente o fuori 0-9 vale 5', () => {
    const v = visible(st([q('a', 6, 90, 'idea'), q('x', 12, 80, 'waiting'), q('d', null, 60, 'unsaved'), q('c', 4, 10, 'choice')]), new Set(), 0)
    expect(v.shown.map(s => s.id)).toEqual(['c', 'x', 'd'])
  })
  it('al massimo due dello stesso tipo fra le tre', () => {
    const v = visible(st([q('u1', 4, 30, 'unsaved'), q('u2', 4, 20, 'unsaved'), q('u3', 4, 10, 'unsaved'), q('i', 6, 5, 'idea')]), new Set(), 0)
    expect(v.shown.map(s => s.id)).toEqual(['u1', 'u2', 'i'])
    expect(v.total).toBe(4)
  })
  it('una coda di un tipo solo ne mostra comunque tre', () => {
    const v = visible(st([1, 2, 3, 4, 5].map(i => q(`u${i}`, 4, 100 - i, 'unsaved'))), new Set(), 0)
    expect(v.shown.map(s => s.id)).toEqual(['u1', 'u2', 'u3'])
    expect(v.total).toBe(5)
  })
  it('le opzioni solo sulle choice con 2-4 etichette', () => {
    expect(options(q('c', 2, 0, 'choice', ['A', 'B']))).toEqual(['A', 'B'])
    expect(options(q('c', 2, 0, 'choice', ['A']))).toEqual([])
    expect(options(q('c', 2, 0, 'choice', ['A', 'B', 'C', 'D', 'E']))).toEqual([])
    expect(options(q('i', 2, 0, 'idea', ['A', 'B']))).toEqual([])
  })
  // app-suggerimento-scelta-24-12 (22/12: accettata senza opzione, nel prompt restava {choice}). Come acceptOnAChoiceNeedsItsOption.
  it("Accetta su una scelta manda l'opzione selezionata; senza non manda niente", () => {
    const c = q('c', 2, 0, 'choice', ['A', 'B'])
    expect(accept(c, null)).toBeNull()
    expect(accept(c, 'Z')).toBeNull()
    expect(accept(c, 'B')).toEqual({ action: 'choose', choice: 'B' })
    expect(accept(q('c', 2, 0, 'choice'), null)).toBeNull()
    expect(accept(q('c', 2, 0, 'choice', ['A']), 'A')).toBeNull()
    expect(accept(q('i', 2, 0, 'idea'), null)).toEqual({ action: 'accept' })
  })
  // app-avvisi-posizione-02-12, proposta B: la fascia in cima alla home apre la voce toccata, altrimenti la prima.
  it("la fascia apre la voce toccata finché c'è, se no la prima", () => {
    const v = visible(st([q('a', 2, 30), q('b', 4, 20, 'idea'), q('c', 6, 10, 'waiting')]), new Set(), 0)
    expect(bandOpen(v, null)).toBe('a')
    expect(bandOpen(v, 'b')).toBe('b')
    // La voce toccata non c'è più (risposta da un altro dispositivo, scaduta): si apre la prima.
    expect(bandOpen(v, 'andata')).toBe('a')
    expect(bandOpen(visible(st(), new Set(), 0), 'a')).toBe(null)
  })
  // app-avvisi-posizione-02-12 (03/12): chiusa, la sottosezione si riapre per un avviso Heads up nuovo, non per un suggerimento nuovo.
  it('la sottosezione si riapre solo per un avviso Heads up nuovo', () => {
    const note = q('n1', 2, 30, HEADS_UP)
    const idea = q('i1', 4, 20, 'idea')
    expect(bandSeen([note, idea], [])).toEqual({ reopen: true, seen: ['n1'] })
    expect(bandSeen([note, idea, q('i2', 4, 40, 'idea')], ['n1'])).toEqual({ reopen: false, seen: ['n1'] })
    expect(bandSeen([note, q('n2', 2, 50, HEADS_UP)], ['n1'])).toEqual({ reopen: true, seen: ['n1', 'n2'] })
    // Una nota uscita si dimentica; senza note non si riapre niente.
    expect(bandSeen([idea], ['n1'])).toEqual({ reopen: false, seen: [] })
  })
  // Il carosello (03/12 11:57): prima gli avvisi Heads up, poi i suggerimenti, ognuno dal più recente; tutta la coda.
  it('il carosello mette prima gli avvisi Heads up, poi i più recenti', () => {
    const xs = [q('i1', 4, 10, 'idea'), q('n1', 2, 20, HEADS_UP), q('c1', 5, 40), q('n2', 2, 30, HEADS_UP), q('r1', 6, 50, 'recurring')]
    expect(carousel(xs).map(s => s.id)).toEqual(['n2', 'n1', 'r1', 'c1', 'i1'])
    expect(carousel([])).toEqual([])
  })
  // Contratto 1.172: una nota heads_up dice la sua sessione e il rimedio; le altre voci no, anche con quei campi.
  it('una nota heads_up ha la sua sessione e il rimedio', () => {
    const list = (JSON.parse(readFileSync(new URL('../../../contract/suggestion-heads-up.json', import.meta.url), 'utf8')) as { suggestions: Suggestion[] }).suggestions
    expect(list.map(who)).toEqual(['atlas-shop', 'orbit-docs'])
    expect(remedy(list[0])).toBe('Ask atlas-shop to review this choice: if a way avoids the risk it takes it, otherwise it says why it keeps it.')
    expect(who({ ...list[0], kind: 'idea' })).toBe(null)
    expect(remedy({ ...list[0], kind: 'idea' })).toBe(null)
    expect(remedy({ ...list[0], remedy: '  ' })).toBe(null)
    expect(remedy({ ...list[0], remedy: 'Ask it\n again' })).toBe('Ask it again')
    // Nella coda le due note (rank 2) stanno prima di un'idea (rank 4), la più recente in cima.
    const v = visible(st([...list, q('i', 4, 1789217099, 'idea')]), new Set(), 0)
    expect(v.shown.map(s => s.id)).toEqual(['s-022b61c0ad', 's-5211a7ea43', 'i'])
  })
  // In Bacheca i suggerimenti si aprono da soli coi primi tre; «Altri N» conta il resto.
  it('«Altri N» conta le voci oltre le prime tre', () => {
    expect(others(visible(st([1, 2, 3, 4, 5].map(i => q(`u${i}`, 4, 100 - i, 'unsaved'))), new Set(), 0))).toBe(2)
    expect(others(visible(st([q('a', 2, 3)]), new Set(), 0))).toBe(0)
  })
})
