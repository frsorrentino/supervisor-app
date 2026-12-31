import { describe, expect, it } from 'vitest'
import { readFileSync } from 'node:fs'
import type { Session, SessionState } from './contract'
import { cap, closeRefusals, closeSplash, deadlineToKeep, FORCE_S, ghostSession, goesHome, SLOW_S, Watched, type Leaving } from './closeSplash'

// Gli stessi casi di CloseSplashTest.kt.
const s = (n: string, state: SessionState, since = 100): Session => ({ id: n, name: n, account: 'personale', project: n, state, since })
const sent = (delivered = false) => ({ name: 'kb', sentAt: 1_000, delivered })

describe('closeSplash', () => {
  // app-chiudi-subito-02-12 (contratto 1.170): il tetto di una chiusura armata è closing.deadline; 180 s solo senza. Come CloseSplashTest.
  it('an armed close is slow only after its deadline', () => {
    const force: Leaving = { name: 'kb', sentAt: 1_000, delivered: true, force: true }
    const armed = { ...s('kb', 'busy'), closing: { mode: 'force' as const, at: 1_000, deadline: 1_060 } }
    expect(cap(armed, force)).toBe(60)
    const slowAt = 1_000 + 60 + SLOW_S
    expect(closeSplash('kb', [armed], force, null, slowAt - 1)).toMatchObject({ kind: 'closing', slow: false })
    expect(closeSplash('kb', [armed], force, null, slowAt)).toMatchObject({ kind: 'closing', slow: true })
    expect(cap(s('kb', 'busy'), force)).toBe(FORCE_S)
    expect(deadlineToKeep(armed, force)).toBe(1_060)
    expect(deadlineToKeep(armed, { ...force, deadline: 1_060 })).toBe(null)
    expect(closeSplash('kb', [s('kb', 'busy')], { ...force, deadline: 1_060 }, null, slowAt)).toEqual({ kind: 'refused', name: 'kb', why: '', armable: false, late: true })
  })
  it('a live session without exit shows nothing', () => expect(closeSplash('kb', [s('kb', 'idle')], null, null, 1_010)).toBeNull())
  it('after exit the session is closing until the PC confirms', () => {
    expect(closeSplash('kb', [s('kb', 'idle')], sent(), null, 1_002)).toEqual({ kind: 'closing', name: 'kb', sentAt: 1_000, delivered: false, slow: false, force: false, save: false, step: null })
    expect(closeSplash('kb', [s('kb', 'idle')], sent(true), null, 1_004)).toEqual({ kind: 'closing', name: 'kb', sentAt: 1_000, delivered: true, slow: false, force: false, save: false, step: null })
  })
  it('a closing that takes longer than usual says so', () =>
    expect(closeSplash('kb', [s('kb', 'idle')], sent(true), null, 1_000 + SLOW_S)).toMatchObject({ kind: 'closing', slow: true }))
  it('gone after my exit is closed by me at its last sighting', () =>
    expect(closeSplash('kb', [s('kb', 'gone', 1_003)], sent(), null, 1_005)).toEqual({ kind: 'closed', name: 'kb', at: 1_003, byMe: true, save: false, handoff: false, file: null, reason: null }))
  it('vanished after my exit is closed by me', () =>
    expect(closeSplash('kb', [], sent(), s('kb', 'gone', 1_003), 1_005)).toEqual({ kind: 'closed', name: 'kb', at: 1_003, byMe: true, save: false, handoff: false, file: null, reason: null }))
  it('gone on its own stays as a page', () => expect(closeSplash('kb', [s('kb', 'gone')], null, null, 1_005)).toBeNull())
  it('vanished on its own is closed not by me, now', () =>
    expect(closeSplash('kb', [], null, s('kb', 'idle', 900), 1_005)).toEqual({ kind: 'closed', name: 'kb', at: 1_005, byMe: false, save: false, handoff: false, file: null, reason: null }))
  it('a question after exit shows the question, not the panel', () =>
    expect(closeSplash('kb', [{ ...s('kb', 'waiting'), question: { id: 'q1', kind: 'ask', text: 'Background tasks are running', options: [{ n: 3, label: 'Stay' }], tier: 'low', asked_at: 1_010 } }], sent(true), null, 1_030)).toBeNull())
  it("another session's exit does not count", () => expect(closeSplash('atlas', [s('atlas', 'idle')], sent(), null, 1_005)).toBeNull())
})

// 23/10: la pagina (colonna appuntata o pagina della striscia) di una sessione che non è più nello stato né tra le viste
// faceva crollare l'app su `s.state` (App.svelte:844); la sessione fantasma esiste sempre.
describe('ghostSession', () => {
  it('a session seen before comes back as it was, gone and without question', () =>
    expect(ghostSession('kb', { kb: { ...s('kb', 'busy', 900), question: { id: 'q1', kind: 'ask', text: 'x', options: [], tier: 'low', asked_at: 1 } } }))
      .toEqual({ ...s('kb', 'gone', 900), question: null }))
  it('a session never seen is a gone placeholder, never null', () =>
    expect(ghostSession('kb', {})).toEqual({ id: 'kb', name: 'kb', account: '', project: '', state: 'gone', since: 0, question: null }))
})

// app-chiudi-esito-04-11: il Chiudi rifiutato dice perché, e il pannello resta finché non lo togli.
describe('close refused', () => {
  const texts = { busy: 'resta aperta: sta lavorando', background: 'resta aperta: ha un lavoro in sottofondo' }
  const other = (r: string) => `resta aperta: ${r}`
  it('a refused exit shows the reason instead of closing', () =>
    expect(closeSplash('kb', [s('kb', 'idle')], { ...sent(true), refused: 'resta aperta: ha un lavoro in sottofondo' }, null, 1_002))
      .toEqual({ kind: 'refused', name: 'kb', why: 'resta aperta: ha un lavoro in sottofondo', armable: false }))
  it('gone anyway after a refusal is closed', () =>
    expect(closeSplash('kb', [s('kb', 'gone', 1_003)], { ...sent(), refused: 'x' }, null, 1_005)).toMatchObject({ kind: 'closed' }))
  it('reads the background refusal the relay sends today', () =>
    expect(closeRefusals('ERR kb not closed: a job is running in the background', texts, other)).toEqual([{ name: 'kb', why: 'resta aperta: ha un lavoro in sottofondo', armable: true }]))
  it('reads only the refused lines of a close with names', () =>
    expect(closeRefusals('closed: field-notes\natlas-shop not closed: it is working', texts, other)).toEqual([{ name: 'atlas-shop', why: 'resta aperta: sta lavorando', armable: true }]))
  it('an unknown reason stays as the relay wrote it', () =>
    expect(closeRefusals('kb not closed: something else', texts, other)).toEqual([{ name: 'kb', why: 'resta aperta: something else', armable: false }]))
  it('no refusal in a plain close', () => expect(closeRefusals('closed: kb', texts, other)).toEqual([]))
  // Relay 0.8.196 (app-chiudi-scheda-20-11): l'esito in italiano, una riga per sessione dopo «chiusa: …».
  it('reads the Italian refusals of the relay', () => {
    const text = "chiusa: field-notes\natlas-shop non chiusa: sta lavorando\nkb non chiusa: c'è una domanda in attesa\n" +
      "notes non chiusa: c'è un lavoro in sottofondo\nold non chiusa: non è in esecuzione\nstuck non chiusa: non si riesce a fermarla"
    expect(closeRefusals(text, texts, other).map(r => [r.name, r.armable])).toEqual([['atlas-shop', true], ['kb', true], ['notes', true], ['old', false], ['stuck', false]])
    expect(closeRefusals('kb si chiude appena finisce', texts, other)).toEqual([])
  })
})

// Contratto 1.120: «Chiudi quando finisce» e «Chiudi comunque» solo dove il relay arma la chiusura.
describe('close armed', () => {
  const texts = { busy: 'sta lavorando', question: 'ha una domanda', background: 'sottofondo', attached: 'aperta al PC' }
  it('a question waiting can be armed, an attached session cannot', () => {
    expect(closeRefusals('kb not closed: a question is waiting', texts, x => x)[0].armable).toBe(true)
    expect(closeRefusals('kb not closed: it is attached to a terminal', texts, x => x)[0].armable).toBe(false)
  })
  it('a refused panel says whether it can be armed', () =>
    expect(closeSplash('kb', [s('kb', 'busy')], { ...sent(true), refused: 'sta lavorando', armable: true }, null, 1_002)).toMatchObject({ kind: 'refused', armable: true }))
  it('a forced close is not slow before its 180 s', () => {
    // Armata dal relay (contratto 1.120): closing force finché non si chiude.
    const busy: Session = { ...s('kb', 'busy'), closing: { mode: 'force', at: 1_001, deadline: 1_181 } }
    expect(closeSplash('kb', [busy], { ...sent(true), force: true }, null, 1_000 + FORCE_S)).toMatchObject({ kind: 'closing', slow: false, force: true })
    expect(closeSplash('kb', [busy], { ...sent(true), force: true }, null, 1_181 + SLOW_S)).toMatchObject({ slow: true })
  })
})

// Contratto 1.155 (app-chiudi-salva-19-11): «Salva e chiudi» segue i passi del relay e dice com'è finita.
describe('close with save', () => {
  const saving = { ...sent(true), save: true }
  const arm = (mode: 'save' | 'exit') => ({ ...s('kb', 'idle'), closing: { mode, at: 1_001, deadline: mode === 'save' ? 1_181 : null } })
  it('before the relay arms it, the save has no step yet', () =>
    expect(closeSplash('kb', [s('kb', 'idle')], saving, null, 1_002)).toMatchObject({ kind: 'closing', save: true, step: null }))
  it('closing.mode save is writing the handoff, exit is closing', () => {
    expect(closeSplash('kb', [arm('save')], saving, null, 1_010)).toMatchObject({ save: true, step: 'save' })
    expect(closeSplash('kb', [arm('exit')], saving, null, 1_020)).toMatchObject({ save: true, step: 'exit' })
  })
  it('a plain exit ignores closing.mode', () =>
    expect(closeSplash('kb', [arm('save')], sent(true), null, 1_010)).toMatchObject({ save: false, step: null }))
  it('a save is not slow before its 180 s', () => {
    expect(closeSplash('kb', [arm('save')], saving, null, 1_000 + FORCE_S)).toMatchObject({ slow: false })
    expect(closeSplash('kb', [arm('save')], saving, null, 1_181 + SLOW_S)).toMatchObject({ slow: true })
  })
  it('gone with a handoff says where it is', () =>
    expect(closeSplash('kb', [{ ...s('kb', 'gone', 1_050), closed: { at: 1_050, handoff: true, file: 'docs/handoff-2026-11-20.md' } }], saving, null, 1_060))
      .toEqual({ kind: 'closed', name: 'kb', at: 1_050, byMe: true, save: true, handoff: true, file: 'docs/handoff-2026-11-20.md', reason: null }))
  it('gone after the save expired carries the reason', () =>
    expect(closeSplash('kb', [{ ...s('kb', 'gone', 1_190), closed: { at: 1_190, reason: 'salvataggio scaduto' } }], saving, null, 1_200))
      .toMatchObject({ kind: 'closed', save: true, handoff: false, reason: 'salvataggio scaduto' }))
  it('vanished after the save reads the last sighting', () =>
    expect(closeSplash('kb', [], saving, { ...s('kb', 'gone', 1_050), closed: { at: 1_050, handoff: true, file: 'h.md' } }, 1_060))
      .toMatchObject({ kind: 'closed', handoff: true, file: 'h.md' }))
})

// Contratto 1.169 (issue #5 di supervisor, app-chiusura-esito-02-12): una chiusura armata che non riesce. Il relay toglie closing e
// scrive close_failed col motivo; il pannello restava su «Salvo» per sempre. Ora dice che non si è chiusa e perché, e senza motivo
// lo dice dopo la scadenza. Gli stessi casi di CloseSplashTest.kt.
describe('close failed', () => {
  // La fixture del relay porta solo `v` e la sessione, non uno stato intero.
  const failed = (JSON.parse(readFileSync(new URL('../../../contract/close-failed-sample.json', import.meta.url), 'utf8')) as { sessions: Session[] }).sessions[0]
  const at = 1_795_000_000
  const why = '«atlas-shop» è aperta in una finestra, ma da qui non posso chiudere la sua scheda (la sua scheda divide la finestra con ' +
    'altre 1, e il Terminale chiude solo finestre intere): non la chiudo. Chiudi a mano la sua scheda del Terminale.'
  const asked = (sentAt: number, more: Partial<Leaving> = { save: true }): Leaving => ({ name: 'atlas-shop', sentAt, delivered: true, ...more })
  const saving = { ...sent(true), save: true }
  it('a failed save says why instead of staying on Salvo', () =>
    expect(closeSplash('atlas-shop', [failed], asked(at - 60), null, at + 2)).toEqual({ kind: 'refused', name: 'atlas-shop', why, armable: false }))
  it('a failed force says why too', () =>
    expect(closeSplash('atlas-shop', [failed], asked(at - 30, { force: true }), null, at + 2)).toEqual({ kind: 'refused', name: 'atlas-shop', why, armable: false }))
  // Fra l'orologio del PC e quello del telefono qualche secondo di differenza: un close_failed di poco prima della richiesta conta.
  it('a failure a few seconds before the request by the PC clock counts', () =>
    expect(closeSplash('atlas-shop', [failed], asked(at + 3), null, at + 10)).toEqual({ kind: 'refused', name: 'atlas-shop', why, armable: false }))
  // Il close_failed di un tentativo di prima resta nello stato finché il relay non prende la richiesta nuova: non conta.
  it('the failure of an earlier close does not count', () =>
    expect(closeSplash('atlas-shop', [failed], asked(at + 600), null, at + 602)).toEqual({ kind: 'closing', name: 'atlas-shop', sentAt: at + 600, delivered: true, slow: false, force: false, save: true, step: null }))
  // Mai insieme a closing: riarmata dal relay, si sta chiudendo.
  it('armed again it is closing', () =>
    expect(closeSplash('atlas-shop', [{ ...failed, closing: { mode: 'save', at: at + 5, deadline: at + 185 } }], asked(at - 60), null, at + 10)).toMatchObject({ kind: 'closing', step: 'save' }))
  // Senza close_failed (un relay prima della 0.8.232, o il motivo scaduto dopo un'ora): presa dal PC e oltre la scadenza, senza
  // closing né closed, la chiusura non è riuscita.
  it('past the deadline without closing the close failed', () =>
    expect(closeSplash('kb', [s('kb', 'idle')], saving, null, 1_000 + FORCE_S + SLOW_S)).toEqual({ kind: 'refused', name: 'kb', why: '', armable: false, late: true }))
  it('before the deadline or still armed it is closing', () => {
    expect(closeSplash('kb', [s('kb', 'idle')], saving, null, 1_000 + FORCE_S)).toMatchObject({ kind: 'closing', slow: false })
    expect(closeSplash('kb', [{ ...s('kb', 'idle'), closing: { mode: 'save', at: 1_001, deadline: 1_181 } }], saving, null, 1_181 + SLOW_S)).toMatchObject({ kind: 'closing', slow: true })
  })
  // Il PC non ha mai risposto (spento, senza rete): ci mette più del solito, non è detto che non riesca.
  it('not delivered it is only slow', () =>
    expect(closeSplash('kb', [s('kb', 'idle')], { ...saving, delivered: false }, null, 1_000 + FORCE_S + SLOW_S)).toMatchObject({ kind: 'closing', slow: true }))
  // Un /exit semplice non è armato: niente scadenza, resta «più del solito».
  it('a plain exit has no deadline', () =>
    expect(closeSplash('kb', [s('kb', 'idle')], sent(true), null, 1_000 + FORCE_S + SLOW_S)).toMatchObject({ kind: 'closing', slow: true }))
  // Chiusa a mano dopo il motivo: il pannello dice che è chiusa.
  it('closed by hand after the failure is closed', () =>
    expect(closeSplash('atlas-shop', [{ ...failed, state: 'gone', since: at + 100 }], asked(at - 60), null, at + 110)).toMatchObject({ kind: 'closed', at: at + 100, byMe: true, save: true }))
})

// app-riapre-chiusa-31-12 (Franz 31/12 18:20: «dopo tempo riapro supervisor, questo si apre con la schermata della sessione che si sta chiudendo, nonostante si sia già
// chiusa da tempo»): la schermata di chiusura è per chi ha appena chiuso e sta guardando. Gli stessi casi di CloseSplashTest.kt.
describe('la schermata di chiusura è per chi guarda', () => {
  it('senza averla vista viva in questa visita non compare', () => {
    expect(closeSplash('kb', [], null, null, 5_000, false)).toBeNull()
    expect(closeSplash('kb', [], null, s('kb', 'gone', 900), 5_000, false)).toBeNull()
    expect(closeSplash('kb', [s('kb', 'gone', 900)], sent(true), null, 5_000, false)).toBeNull()
    // Vista viva, o chiusa da qui, resta com'era.
    expect(closeSplash('kb', [], null, null, 5_000, true)).toMatchObject({ kind: 'closed', at: 5_000 })
    expect(closeSplash('kb', [s('kb', 'idle')], sent(true), null, 1_002, false)).toMatchObject({ kind: 'closing' })
  })
  it('conta solo quello che è arrivato mentre si guarda', () => {
    const w = new Watched()
    w.seen(['kb'], 100); expect(w.has('kb', null)).toBe(false) // pagina non a schermo
    w.start(200); w.seen(['kb'], 150); expect(w.has('kb', null)).toBe(false) // stato di prima, tenuto da parte
    w.seen(['kb'], 200); expect(w.has('kb', null)).toBe(true)
    w.seen([], 230); expect(w.has('kb', null)).toBe(true) // uscita adesso: la schermata serve
    w.stop(); w.start(900); expect(w.has('kb', null)).toBe(false) // tornati dopo: no
  })
  it('una chiusura chiesta in questa visita conta, una di prima no', () => {
    const w = new Watched(); w.start(900)
    expect(w.has('kb', { ...sent(), sentAt: 950 })).toBe(true); expect(w.has('kb', { ...sent(), sentAt: 850 })).toBe(false); expect(w.has('blog', { ...sent(), sentAt: 950 })).toBe(false)
  })
  it('il computer sospeso con la pagina davanti è un’assenza', () => {
    const w = new Watched(); w.start(100); w.seen(['kb'], 100)
    w.tick(101); w.tick(110); expect(w.has('kb', null)).toBe(true)
    w.tick(4_000); expect(w.has('kb', null)).toBe(false); w.seen(['kb'], 4_001); expect(w.has('kb', null)).toBe(true)
  })
  it('si va alla home se è finita mentre non si guardava, mai prima di saperlo e mai da una chiusa aperta apposta', () => {
    expect(goesHome(null, true, false, false)).toBe(true)
    expect(goesHome(null, false, false, true)).toBe(false) // lo stato fresco non è ancora arrivato
    expect(goesHome(null, true, true, true)).toBe(false) // c'è la schermata di chiusura
    expect(goesHome(s('kb', 'gone'), true, false, true)).toBe(true)
    expect(goesHome(s('kb', 'gone'), true, false, false)).toBe(false) // aperta dal menu «Chiuse»
    expect(goesHome(s('kb', 'idle'), true, false, true)).toBe(false)
  })
})
