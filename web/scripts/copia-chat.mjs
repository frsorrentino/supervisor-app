// Copiando dalla chat, elenchi e spazi restano a posto (app-copia-elenchi-30-12, Franz 30/12 12:12). Seleziona davvero nella pagina costruita, copia, legge i
// due formati dell'evento e incolla nel campo: il testo dev'essere quello atteso, carattere per carattere. Sul codice del 30/12 i casi con un elenco sono rossi.
//   npx vite build --outDir <dist> && node scripts/copia-chat.mjs <dist> [file.html]       exit 1 se qualcosa non torna; file.html = l'HTML del primo messaggio
import { writeFileSync } from 'node:fs'
import { base, close, ev, fresh, send, sleep } from './pagina-finta.mjs'

const UNO = `Ho controllato il pagamento.

## Che cosa è successo

- 21:56: avvia il **pagamento**.
- 21:57: la banca registra la rata.
  - rata del *mese*
  - ricevuta su [il sito](https://example.com/ricevuta?a=1&b=2)
- 21:58: fine.

## Che cosa fare

1. Apri la pagina.
2. Premi Riprova.

Poi aspetta \`due\` minuti.

\`\`\`
if (ok) {
    riprova()
}
\`\`\`

| Nome | Ore |
|---|---|
| alfa | 2 |
| beta | 3 |

Finito.

Esito: rata registrata.
Tipo: fatto`
const DUE = `Secondo messaggio:

- prima voce
- seconda voce

| Servizio provato oggi | Tempo di risposta | Nota |
|---|---|---|
| pagamenti | 120 millisecondi | tutto regolare da ieri |
| ricevute | 340 millisecondi | da rivedere con calma |`
const T1 = `Ho controllato il pagamento.

Che cosa è successo
- 21:56: avvia il pagamento.
- 21:57: la banca registra la rata.
  - rata del mese
  - ricevuta su il sito
- 21:58: fine.

Che cosa fare
1. Apri la pagina.
2. Premi Riprova.

Poi aspetta due minuti.

if (ok) {
    riprova()
}

Nome\tOre
alfa\t2
beta\t3

Finito.

rata registrata.`
const T2 = `Secondo messaggio:
- prima voce
- seconda voce

Servizio provato oggi\tTempo di risposta\tNota
pagamenti\t120 millisecondi\ttutto regolare da ieri
ricevute\t340 millisecondi\tda rivedere con calma`
const H1 = '<p>Ho controllato il pagamento.</p><h4>Che cosa è successo</h4><ul><li>21:56: avvia il <b>pagamento</b>.</li><li>21:57: la banca registra la rata.<ul><li>rata del <i>mese</i></li>'
  + '<li>ricevuta su <a href="https://example.com/ricevuta?a=1&amp;b=2">il sito</a></li></ul></li><li>21:58: fine.</li></ul><h4>Che cosa fare</h4><ol><li>Apri la pagina.</li><li>Premi Riprova.</li></ol>'
  + '<p>Poi aspetta <code>due</code> minuti.</p><pre>if (ok) {\n    riprova()\n}</pre><table><tr><th>Nome</th><th>Ore</th></tr><tr><td>alfa</td><td>2</td></tr><tr><td>beta</td><td>3</td></tr></table>'
  + '<p>Finito.</p><p>rata registrata.</p>'

fresh((p, n) => {
  if (n !== 'storefront') return
  const mine = p.entries.find(e => e.role === 'user'), its = p.entries.findLast(e => e.role === 'assistant' && e.kind === 'text')
  const at = Math.floor(Date.now() / 1000)
  p.entries = [{ ...mine, id: 'd1', at: at - 90, text: 'Che cosa è successo?' }, { ...its, id: 'r1', at: at - 80, text: UNO }, { ...mine, id: 'd2', at: at - 70, text: 'E poi?' }, { ...its, id: 'r2', at: at - 60, text: DUE }]
  p.more = false
})
await send('Browser.grantPermissions', { origin: base, permissions: ['clipboardReadWrite', 'clipboardSanitizedWrite'] })
// Due volte: alla prima la demo apre il benvenuto sopra la chat.
for (let i = 0; i < 2; i++) { await send('Page.navigate', { url: `${base}/?s=storefront&panel=1&wide=1&t=x` }); await sleep(2500) }

// Le selezioni si scrivono coi testi: dal primo carattere di `from` all'ultimo di `to`, cercati nei messaggi.
await ev(`(() => {
  const q = id => document.querySelector('[data-entry="' + id + '"][data-quote], [data-entry="' + id + '"] [data-quote]')
  const find = (id, s) => { const w = document.createTreeWalker(q(id), NodeFilter.SHOW_TEXT); for (let n = w.nextNode(); n; n = w.nextNode()) { const i = n.data.indexOf(s); if (i >= 0 && !n.parentElement.closest('.idx')) return [n, i] } throw new Error('manca: ' + s) }
  window.scegli = (a, from, b, to) => { const r = document.createRange(), [n, i] = find(a, from), [m, j] = find(b, to); r.setStart(n, i); r.setEnd(m, j + to.length); const s = getSelection(); s.removeAllRanges(); s.addRange(r) }
  window.tutto = id => { const s = getSelection(); s.removeAllRanges(); const r = document.createRange(); r.selectNodeContents(q(id)); s.addRange(r) }
  addEventListener('copy', e => { window.copiato = e.defaultPrevented ? { text: e.clipboardData.getData('text/plain'), html: e.clipboardData.getData('text/html') } : { text: null, html: null } })
})()`)
const key = async k => { for (const type of ['keyDown', 'keyUp']) await send('Input.dispatchKeyEvent', { type, modifiers: 2, key: k, code: 'Key' + k.toUpperCase(), windowsVirtualKeyCode: k.toUpperCase().charCodeAt(0), commands: type === 'keyDown' ? [k === 'c' ? 'copy' : 'paste'] : [] }) }
const FIELD = `document.querySelector('[data-panel]:not([inert]) textarea')`
const paste = async () => { await ev(`(() => { const a = ${FIELD}; a.focus(); a.value = ''; a.dispatchEvent(new Event('input', { bubbles: true })) })()`); await key('v'); await sleep(300); return ev(`${FIELD}.value`) }
let bad = 0
const same = (what, got, want) => { const ok = got === want; if (!ok) bad++; console.log(ok ? 'ok' : 'NO', what); if (!ok) console.log('   atteso', JSON.stringify(want), '\n   uscito', JSON.stringify(got)) }
const copy = async (what, select, want, html) => {
  await ev(`${FIELD}.blur(); window.copiato = null; ${select}; 1`); await sleep(150); await key('c'); await sleep(150)
  const c = await ev('window.copiato')
  same(what, await paste(), want)
  if (html) same(what + ', formattato', c?.html, html)
}

await copy('un messaggio intero', `tutto('r1')`, T1, H1)
if (process.argv[3]) writeFileSync(process.argv[3], '<meta charset="utf-8">' + ((await ev('window.copiato'))?.html ?? ''))
await copy('titolo e il suo elenco', `scegli('r1', 'Che cosa è successo', 'r1', 'registra la rata.')`, 'Che cosa è successo\n- 21:56: avvia il pagamento.\n- 21:57: la banca registra la rata.')
await copy('elenco numerato', `scegli('r1', 'Apri la', 'r1', 'Riprova.')`, '1. Apri la pagina.\n2. Premi Riprova.')
await copy('da metà di una voce a metà di un’altra', `scegli('r1', 'avvia il', 'r1', 'la banca')`, 'avvia il pagamento.\n- 21:57: la banca')
await copy('una voce sola, senza il segno', `scegli('r1', '21:58', 'r1', 'fine.')`, '21:58: fine.')
await copy('solo il codice', `scegli('r1', 'if (ok)', 'r1', '()\\n}')`, 'if (ok) {\n    riprova()\n}')
await copy('due celle della tabella', `scegli('r1', 'beta', 'r1', '3')`, 'beta\t3')
await copy('due messaggi insieme, senza ore né tasti', `scegli('r1', 'Finito.', 'r2', 'seconda voce')`, 'Finito.\n\nrata registrata.\n\nE poi?\n\nSecondo messaggio:\n- prima voce\n- seconda voce')
await copy('una tabella larga, disegnata a schede', `tutto('r2')`, T2)

// La barra della selezione: «Copia» e «Cita» danno lo stesso testo.
const LISTA = `scegli('r1', '21:56', 'r1', 'registra la rata.')`, VOCI = '- 21:56: avvia il pagamento.\n- 21:57: la banca registra la rata.'
await ev(`${FIELD}.blur(); ${LISTA}; 1`); await sleep(300); await ev(`document.querySelector('[data-panel]:not([inert]) [data-testid=copia-selezione]').click()`); await sleep(1500)
same('«Copia» della barra', await paste(), VOCI)
await ev(`${FIELD}.blur(); ${LISTA}; 1`); await sleep(300); await ev(`document.querySelector('[data-panel]:not([inert]) [data-testid=cita]').click()`); await sleep(400)
same('«Cita» della barra', await ev(`JSON.parse(localStorage.getItem('cm.panel_drafts') ?? '{}').storefront?.quotes?.at(-1)?.text ?? null`), VOCI)
console.log(bad ? `${bad} controlli non tornano` : 'tutto torna')
await close(bad ? 1 : 0)
