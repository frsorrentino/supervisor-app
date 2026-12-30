// Il pannello del desktop non resta su una chat vecchia (app-pannello-chat-ferma-30-12, Franz 30/12 12:00). Serve la pagina costruita da un relay finto,
// con i dati della demo, e cambia chat con `location.hash` come fa il pannello, mentre una sessione si chiude. In ogni passo l'indirizzo, la chat davanti e chi
// riceve il messaggio devono essere la stessa sessione. Sul codice del 30/12 il caso «voce doppia» si ferma: indirizzo e letture vanno alla sessione
// scelta, la chat davanti resta quella di prima per tutti i cambi che seguono.
//   npx vite build --outDir <dist> && node scripts/pannello-chat.mjs <dist>       exit 1 se qualcosa non torna
import { base, close, ev, fresh, push, relay, send, sleep } from './pagina-finta.mjs'

const FRONT = `[...document.querySelectorAll('[data-panel]')].find(e => !e.inert)`
const look = async () => JSON.parse(await ev(`(() => { const f = ${FRONT}; return JSON.stringify({ url: new URLSearchParams(location.search).get('s'), front: f?.dataset.panel ?? null, broken: !!f?.querySelector('[data-testid=chat-rotta] button'), field: !!f?.querySelector('textarea') }) })()`) ?? '{}')
const go = n => ev(`location.hash = ${JSON.stringify(encodeURIComponent(n))}; 1`)
const type = async text => {
  await ev(`(() => { const a = ${FRONT}?.querySelector('textarea'); if (!a) return; a.focus(); a.value = ${JSON.stringify(text)}; a.dispatchEvent(new Event('input', { bubbles: true })) })()`); await sleep(250)
  await ev(`${FRONT}?.querySelector('.psend')?.click()`); await sleep(500)
}
let bad = 0
const say = (ok, what, x) => { if (!ok) bad++; console.log(ok ? 'ok' : 'NO', what.padEnd(58), x ? JSON.stringify(x) : '') }
const start = async spoiled => { fresh(spoiled); await send('Page.navigate', { url: 'about:blank' }); await send('Page.navigate', { url: `${base}/?s=storefront&panel=1&wide=1&t=x` }); await ev('localStorage.clear()'); await send('Page.navigate', { url: `${base}/?s=storefront&panel=1&wide=1&t=x` }); await sleep(2500) }
// Al quinto passo si torna su una chat che non è più montata (restano le ultime tre), e intanto un'altra sessione si chiude.
const TOUR = ['admin-panel', 'payments-api', 'storefront', 'pricing-page', 'admin-panel', 'payments-api', 'storefront']
const tour = async (what, broken = () => false) => {
  for (const [i, n] of TOUR.entries()) {
    await go(n); if (i === 4) { relay.gone.add('blog'); push() }
    await sleep(broken(n) ? 1500 : 900)
    const x = await look(); say(x.url === n && x.front === n && x.broken === broken(n) && x.field === !broken(n), `${what}: ${n}${i === 4 ? ', mentre blog si chiude' : ''}`, x)
  }
}

await start(null); await tour('chat sane')
await start(p => { if (p.entries?.length) p.entries.push(p.entries.at(-1)) }); await tour('voce doppia')
await type('ciao'); say(relay.log.filter(c => c.op === 'prompt').map(c => c.session).join() === 'storefront', 'voce doppia: il messaggio va a chi si vede', relay.log.filter(c => c.op === 'prompt').map(c => c.session))
await start((p, n) => { if (n === 'admin-panel') for (const e of p.entries) e.text = { rotto: 1 } }); await tour('voce illeggibile', n => n === 'admin-panel')

// La chat davanti messa sbagliata a mano, come se il disegno si fosse fermato per un altro motivo.
await start(null); await go('pricing-page'); await sleep(900); await go('storefront'); await sleep(900)
await ev(`window.prima = 1; for (const e of document.querySelectorAll('[data-panel]')) { e.inert = e.dataset.panel !== 'pricing-page'; e.classList.toggle('pback', e.inert) }`)
await type('messaggio fermato'); await sleep(2500)
say(!relay.log.some(c => c.op === 'prompt'), 'chat davanti sbagliata: il messaggio non parte')
say(await ev('window.prima') == null, 'chat davanti sbagliata: la pagina si ricarica')
const x = await look(); say(x.front === 'storefront' && await ev(`${FRONT}.querySelector('textarea').value`) === 'messaggio fermato', 'il testo resta nel campo della sessione scelta', x)
console.log(bad ? `${bad} controlli non tornano` : 'tutto torna')
await close(bad ? 1 : 0)
