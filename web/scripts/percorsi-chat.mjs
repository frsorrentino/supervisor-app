// node scripts/percorsi-chat.mjs <dist> [foto]: i percorsi in chat nel browser vero (app-percorsi-in-dolphin-31-12): clic, tastiera, selezione, avvisi; senza la op restano testo.
import { writeFileSync } from 'node:fs'
const { base, close, ev, fresh, relay, send, sleep } = await import('./pagina-finta.mjs')
const N = 'storefront', foto = process.argv[3]; let rotte = 0
const dice = (ok, che, cosa = '') => { if (!ok) rotte++; console.log(ok ? '  ok ' : '  ROTTO', che, ok ? '' : JSON.stringify(cosa)) }
const TESTO = 'Le immagini sono qui, in `/home/anna/Progetti/rifugio` e nel blocco. Con `/clear` si riparte.\n\n```\n/home/anna/Progetti/rifugio/proposte/2026-12-31-stagioni/1-quattro stagioni.png\ncd /home/anna\n~/Scaricati/perché no.pdf\n```\n\nEsito: immagini pronte'
let shown = { ok: true, shown: 'file', text: '' }
async function apri(op, tema = 'night') {
  fresh((p, n) => { if (n === N && p.entries) { const u = p.entries.findLast(e => e.kind === 'assistant' || e.role === 'assistant' || e.who === 'assistant') ?? p.entries.at(-1); if (u) u.text = TESTO } })
  const s = relay.demo.state; s.ops = [...(s.ops ?? []).filter(o => o !== 'show_path'), ...(op ? ['show_path'] : [])]; Object.assign(s.sessions.find(x => x.name === N), { state: 'idle', question: null, needs: null, needs_you: null, steps: null })
  const vera = relay.demo.send.bind(relay.demo); relay.demo.send = async c => c.op === 'show_path' ? { id: c.id, at: 0, ...shown } : vera(c)
  await send('Page.navigate', { url: base + '/version.json' }); await ev(`localStorage.clear(); localStorage.setItem('cm.primaSeen','1'); localStorage.setItem('cm.stagione','spenta'); localStorage.setItem('cm.theme','${tema}'); 1`)
  await send('Page.navigate', { url: `${base}/?s=${N}&panel=1&wide=1&t=x` }); await sleep(3500)
}
const L = `[...document.querySelectorAll('[data-testid=percorso]')]`, mandati = () => relay.log.filter(c => c.op === 'show_path').map(c => c.arg)
const punto = async (i, dx) => JSON.parse(await ev(`(r => JSON.stringify([r.left + ${dx}, r.top + r.height / 2]))(${L}[${i}].getClientRects()[0])`))
const mouse = (type, [x, y], b = 'left') => send('Input.dispatchMouseEvent', { type, x, y, button: b, buttons: type === 'mouseReleased' ? 0 : 1, clickCount: 1 })
await send('Emulation.setDeviceMetricsOverride', { width: 860, height: 620, deviceScaleFactor: 2, mobile: false })

await apri(true)
dice(JSON.stringify(await ev(`${L}.map(a => a.textContent)`)) === JSON.stringify(['/home/anna/Progetti/rifugio', '/home/anna/Progetti/rifugio/proposte/2026-12-31-stagioni/1-quattro stagioni.png', '~/Scaricati/perché no.pdf']), 'tre percorsi sono link, /clear e cd no', await ev(`${L}.map(a => a.textContent)`))
dice((await ev(`${L}[1].closest('code').textContent`)) === TESTO.split('```')[1].trim(), 'il blocco ha lo stesso testo', await ev(`${L}[1].closest('code').textContent`))
if (foto) writeFileSync(foto + '-notte.png', Buffer.from((await send('Page.captureScreenshot', { format: 'png' })).result.data, 'base64'))
let p = await punto(1, 60); await mouse('mousePressed', p); await mouse('mouseReleased', p); await sleep(400)
dice(mandati().length === 1 && mandati()[0].endsWith('1-quattro stagioni.png'), 'un clic manda il percorso intero', mandati())
dice(!(await ev(`document.body.innerText.includes('Non c’è più')`)) && (await ev('location.hash')) === '', 'nessun avviso, la pagina resta dov\'è', await ev('location.href'))
p = await punto(1, 60); const q = [p[0] + 180, p[1]]
await mouse('mousePressed', p); for (let k = 1; k <= 6; k++) { await send('Input.dispatchMouseEvent', { type: 'mouseMoved', x: p[0] + 30 * k, y: p[1], button: 'left', buttons: 1 }); await sleep(30) } await mouse('mouseReleased', q); await sleep(400)
dice((await ev('getSelection().toString().length')) > 5 && mandati().length === 1, 'trascinando si seleziona e non si apre niente', [await ev('getSelection().toString()'), mandati().length])
await ev(`getSelection().removeAllRanges(); ${L}[2].focus(); 1`)
dice(await ev(`document.activeElement === ${L}[2] && ${L}[2].tabIndex === 0`), 'si raggiunge col tabulatore')
for (const type of ['keyDown', 'keyUp']) await send('Input.dispatchKeyEvent', { type, key: 'Enter', code: 'Enter', windowsVirtualKeyCode: 13, text: type === 'keyDown' ? '\r' : undefined }); await sleep(400)
dice(mandati().at(-1) === '~/Scaricati/perché no.pdf', 'Invio lo mostra', mandati())
for (const [r, frase] of [[{ ok: true, shown: 'parent', text: '' }, 'Non c’è più: ho aperto la cartella'], [{ ok: false, shown: 'none', text: 'x' }, 'Non c’è più'], [{ ok: false, text: 'rifiutato dal PC' }, 'rifiutato dal PC']]) {
  shown = r; await ev(`${L}[0].click(); 1`); await sleep(500); dice(await ev(`document.body.innerText.includes(${JSON.stringify(frase)})`), `avviso: ${frase}`)
}
if (foto) { await apri(true, 'day'); writeFileSync(foto + '-giorno.png', Buffer.from((await send('Page.captureScreenshot', { format: 'png' })).result.data, 'base64')) }
await apri(false)
dice((await ev(`${L}.length`)) === 0 && (await ev(`document.body.innerText.includes('1-quattro stagioni.png')`)), 'senza la op (telefono) resta testo', await ev(`${L}.length`))
console.log(rotte ? `${rotte} rotte` : 'tutto a posto'); await close(rotte ? 1 : 0)
