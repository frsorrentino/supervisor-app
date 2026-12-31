// node scripts/immagine-doppia.mjs <dist> [foto]: una scheda con la stessa immagine in due opzioni nel browser vero (app-scheda-immagine-doppia-31-12): la chat e «Per te» si disegnano.
import { writeFileSync } from 'node:fs'
const { base, close, ev, relay, send, sleep } = await import('./pagina-finta.mjs')
let rotte = 0; const foto = process.argv[3]
const dice = (ok, che, cosa = '') => { if (!ok) rotte++; console.log(ok ? '  ok ' : '  ROTTO', che, ok ? '' : JSON.stringify(cosa)) }
const doppia = w => { for (const o of w.options ?? []) if (o.files?.length) o.files = structuredClone(w.options[0].files); if (w.files?.length) w.files = [w.files[0], structuredClone(w.files[0])]; return w }
const vera = relay.demo.send.bind(relay.demo)
relay.demo.send = async c => { const r = await vera(c); if (r.ok && (c.op === 'attesa' || c.op === 'attese')) { const p = JSON.parse(r.text); if (c.op === 'attesa') doppia(p); else for (const k in p) if (Array.isArray(p[k])) p[k].forEach(w => w?.options && doppia(w)); return { ...r, text: JSON.stringify(p) } } return r }
await send('Emulation.setDeviceMetricsOverride', { width: 860, height: 760, deviceScaleFactor: 1.5, mobile: false })
const scatta = async n => { if (foto) writeFileSync(`${foto}-${n}.png`, Buffer.from((await send('Page.captureScreenshot', { format: 'png' })).result.data, 'base64')) }
await send('Page.navigate', { url: base + '/version.json' }); await ev(`localStorage.clear(); localStorage.setItem('cm.primaSeen','1'); 1`)
await send('Page.navigate', { url: `${base}/?s=storefront&panel=1&wide=1&t=x` }); await sleep(4500)
const errori = async () => (await ev(`localStorage.getItem('cm.page_errors') ?? ''`)).includes('each_key_duplicate')
const M = `[...document.querySelectorAll('[data-testid^=scelta-scheda-] .tf')]`
dice(await ev(`!!document.querySelector('.lines')`) && !(await errori()), 'la chat si apre', await ev(`document.body.innerText.slice(0, 160)`))
dice((await ev(`${M}.length`)) >= 2, 'la scheda in chat ha tutte e due le miniature', await ev(`${M}.length`))
dice(/A[\s\S]*B/.test(await ev(`${M}.map(x => x.innerText).join(' ')`)), 'con le due lettere', await ev(`${M}.map(x => x.innerText)`)); await scatta('chat')
await ev(`document.querySelector('[data-testid^=scelta-scheda-]')?.click(); 1`); await sleep(1500); dice(!(await errori()) && (await ev(`document.body.innerText.includes('Carrello')`)), 'la scheda aperta si disegna'); await scatta('aperta')
await send('Page.navigate', { url: `${base}/?t=x` }); await sleep(4500)
dice((await ev(`document.querySelectorAll('[data-testid=voce-immagini] .tf').length`)) >= 2 && !(await errori()), 'in «Per te» ci sono tutte e due le miniature', [await ev(`document.querySelectorAll('[data-testid=voce-immagini] .tf').length`), await errori()]); await scatta('perte')
console.log(rotte ? `${rotte} rotte` : 'tutto a posto'); await close(rotte ? 1 : 0)
