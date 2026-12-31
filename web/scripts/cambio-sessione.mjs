// Il cambio di sessione nel pannello del desktop (app-cambio-sessione-30-12): barra e campo fermi, la conversazione nuova entra dalla parte giusta,
// dieci cambi di fila finiscono su una chat sola, una chat lenta mostra le sagome col campo spento. Registra ogni fotogramma della pagina costruita.
//   npx vite build --outDir <dist> && node scripts/cambio-sessione.mjs <dist>       exit 1 se qualcosa non torna
import { base, close, ev, fresh, relay, send, sleep } from './pagina-finta.mjs'

let bad = 0
const say = (ok, what, x) => { if (!ok) bad++; console.log(ok ? 'ok' : 'NO', what.padEnd(66), x == null ? '' : JSON.stringify(x)) }
const LETTE = ['admin-panel', 'pricing-page', 'payments-api', 'storefront']
async function start() {
  fresh()
  for (let i = 0; i < 2; i++) { await send('Page.navigate', { url: `${base}/?s=storefront&panel=1&wide=1&t=x` }); await sleep(2200) }
  await ev(`(() => {
    // Il pannello chiama la funzione se c'è, se no cambia l'indirizzo come il 30/12.
    window.vai = (n, verso, mosso) => window.supervisorPassa ? window.supervisorPassa(n, { verso, mosso }) : (location.hash = encodeURIComponent(n), null)
    const y = e => e ? new DOMMatrix(getComputedStyle(e).transform).m42 : 0
    window.foto = () => [...document.querySelectorAll('[data-panel]')].filter(v => getComputedStyle(v).visibility !== 'hidden').map(v => {
      const st = v.querySelector('.stage'), li = v.querySelector('.lines'), b = v.querySelector('.bar'), r = b?.getBoundingClientRect(), sag = v.querySelector('[data-testid=sagome]')
      const o = e => e ? Number(getComputedStyle(e).opacity) : 0
      return { n: v.dataset.panel, front: !v.inert, chat: getComputedStyle(li).visibility === 'hidden' ? 0 : o(st) * o(li), y: y(li), field: [r.left, r.top, r.width, r.height].map(Math.round).join(), off: b.inert, sag: o(sag) * o(st) }
    })
    window.registra = () => { window.film = []; const t0 = performance.now(); const f = () => { film.push({ t: Math.round(performance.now() - t0), v: foto() }); window.giro = requestAnimationFrame(f) }; f() }
    window.basta = () => { cancelAnimationFrame(giro); return film }
  })()`)
}
/** Registra, fa `js` e aspetta: i fotogrammi, col tempo da quando `js` è stato chiamato. */
const film = async (js, ms) => { await ev(`registra(); window.esito = ${js}; 1`); await sleep(ms); return ev('basta()') }
const front = f => f.v.find(x => x.front)
const readable = f => f.v.filter(x => x.chat > .5)

await start()
for (const n of ['pricing-page', 'payments-api', 'storefront']) { await ev(`vai('${n}', 0, false)`); await sleep(700) }

let f = await film(`(() => { const r = vai('payments-api', 1, true); return { r, s: new URLSearchParams(location.search).get('s'), davanti: [...document.querySelectorAll('[data-panel]:not([inert])')].map(e => e.dataset.panel) } })()`, 700)
const e = await ev('esito')
say(e.r === true && e.s === 'payments-api' && e.davanti.join() === 'payments-api', 'al ritorno il cambio è già fatto', e)
say(new Set(f.flatMap(x => x.v.map(v => v.field))).size === 1, 'il campo non si sposta di un punto', [...new Set(f.flatMap(x => x.v.map(v => v.field)))])
say(f.every(x => front(x)?.n), 'in ogni fotogramma c’è una chat davanti')
say(f.every(x => readable(x).length < 2), 'mai due chat leggibili insieme')
const inn = f.filter(x => front(x).n === 'payments-api').map(x => ({ t: x.t, o: front(x).chat, y: front(x).y }))
say(inn.some(x => x.y > 2) && inn.every(x => x.y >= -.01 && x.y <= 18.1) && inn.at(-1).y === 0, 'chi sta più in basso entra dal basso, 18 px', { max: Math.max(...inn.map(x => x.y)) })
const full = inn.find(x => x.o > .99)?.t
say(full > 150 && full < 430, 'il passaggio finisce in circa 350 ms', { full })
say(f.some(x => x.v.some(v => v.n === 'storefront' && !v.front && v.chat > .02 && v.chat < .98)), 'quella di prima si dissolve')
f = await film(`vai('storefront', -1, true)`, 700)
say(f.some(x => front(x).y < -2) && f.every(x => front(x).y <= .01), 'chi sta più in alto entra dall’alto')
f = await film(`vai('payments-api', 1, false)`, 500)
say(f.some(x => front(x).chat < .98) && f.every(x => x.v.every(v => v.y === 0)), 'con le frecce solo una dissolvenza', { fine: f.find(x => front(x).chat > .99 && front(x).n === 'payments-api')?.t })
say(await ev(`supervisorPassa?.('payments-api', { verso: 1, mosso: true })`) === true && (await ev('foto()')).length === 1, 'la sessione già davanti: vero, e non si muove niente')
say(await ev(`supervisorPassa?.('')`) === false && await ev(`supervisorPassa?.(7)`) === false, 'senza un nome dice di no')

// A metà si cambia idea.
f = await film(`(vai('storefront', -1, true), setTimeout(() => vai('payments-api', 1, true), 90), 1)`, 800)
const jumps = f.slice(1).flatMap((x, i) => x.v.map(v => { const w = f[i].v.find(z => z.n === v.n); return w ? Math.abs(v.chat - w.chat) / Math.max(1, (x.t - f[i].t) / 16) : 0 }))
say(front(f.at(-1)).n === 'payments-api' && f.at(-1).v.length === 1 && Math.max(...jumps) < .55, 'a metà si riparte da dove si è, senza scatti', { scatto: Math.max(...jumps).toFixed(2) })

// Dieci cambi in un secondo, anche verso chat smontate.
f = await film(`(() => { const L = ${JSON.stringify(LETTE)}; for (let i = 0; i < 10; i++) setTimeout(() => vai(L[i % 4], i % 2 ? 1 : -1, true), i * 100); return 1 })()`, 2300)
const end = f.at(-1)
say(end.v.length === 1 && end.v[0].n === 'pricing-page' && end.v[0].chat === 1 && end.v[0].y === 0, 'dieci cambi in un secondo: una chat sola, quella giusta', end.v)
say(f.every(x => readable(x).length < 2), 'dieci cambi: mai due chat leggibili insieme')
say(await ev(`document.querySelector('.panelpage').getAnimations({ subtree: true }).filter(a => !(a instanceof CSSAnimation) && a.playState === 'running').length`) === 0, 'dieci cambi: nessun passaggio resta in coda')

// La chat lenta, mai letta prima.
await start(); relay.slow['payments-api'] = 900
f = await film(`vai('payments-api', 1, true)`, 2000)
const wait = f.filter(x => front(x).n === 'payments-api' && front(x).off), shown = f.find(x => front(x).n === 'payments-api' && front(x).chat > .5)
say(wait.length > 10 && f.every(x => front(x).chat < .05 || !front(x).off), 'chat lenta: il campo è spento finché non c’è', { ms: wait.at(-1)?.t })
say(f.filter(x => x.t < 100).every(x => front(x).sag < .05) && f.some(x => x.t > 300 && front(x).sag > .9), 'chat lenta: le sagome dopo 120 ms')
say(f.every(x => x.t < 200 || !x.v.some(v => v.n === 'storefront')), 'chat lenta: quella di prima esce comunque')
say(shown && f.some(x => x.t > (wait.at(-1)?.t ?? 1e9) && front(x).y > 2) && f.at(-1).v.length === 1 && !front(f.at(-1)).off, 'chat lenta: poi entra dalla sua parte e il campo si accende', { ms: shown?.t })
say(new Set(f.flatMap(x => x.v.map(v => v.field))).size === 1, 'chat lenta: il campo non si sposta')
say(await ev(`document.activeElement?.closest('[data-panel]')?.dataset.panel`) === 'payments-api', 'chat lenta: il campo prende la tastiera')

// Movimento ridotto dal sistema.
await send('Emulation.setEmulatedMedia', { features: [{ name: 'prefers-reduced-motion', value: 'reduce' }] })
f = await film(`vai('storefront', -1, true)`, 500)
say(f.every(x => x.v.every(v => v.y === 0)) && f.some(x => front(x).chat < .98), 'movimento ridotto: solo la dissolvenza')
console.log(bad ? `${bad} controlli non tornano` : 'tutto torna')
await close(bad ? 1 : 0)
