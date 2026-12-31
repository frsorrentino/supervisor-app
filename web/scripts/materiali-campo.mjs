// node scripts/materiali-campo.mjs <dist> [foto]: di che cosa è pieno il campo d'inverno, primavera e autunno (app-materiali-stagioni-31-12), nel browser vero, con e senza WebGL 2.
import { writeFileSync } from 'node:fs'
process.env.CHROME_FLAGS ??= '--use-angle=swiftshader --enable-unsafe-swiftshader'
const { base, close, ev, relay, send, sleep } = await import('./pagina-finta.mjs')
let rotte = 0; const foto = process.argv[3], N = 'storefront'
const dice = (ok, che, cosa = '') => { if (!ok) rotte++; console.log(ok ? '  ok ' : '  ROTTO', che, typeof cosa === 'string' ? cosa : JSON.stringify(cosa)) }
Object.assign(relay.demo.state.sessions.find(x => x.name === N), { needs: null, needs_you: null, question: null }); relay.demo.state.approvals = []
await send('Emulation.setDeviceMetricsOverride', { width: 860, height: 760, deviceScaleFactor: 2, mobile: false })
await send('Page.addScriptToEvaluateOnNewDocument', { source: `{const f=requestAnimationFrame;window.giri=0;window.requestAnimationFrame=c=>f(t=>{giri++;c(t)});
  if(localStorage.getItem('prova.senza'))for(const K of [HTMLCanvasElement,OffscreenCanvas]){const g=K.prototype.getContext;K.prototype.getContext=function(n,...a){return n==='webgl2'?null:g.call(this,n,...a)}}}` })
const topo = (x, y) => send('Input.dispatchMouseEvent', { type: 'mouseMoved', x, y })
const LUNGO = 'Domani alle sette apro io, tu porta il lievito madre e le ceste nuove, che le vecchie si sono rotte'
// La luminanza di ogni punto della tela sotto un rettangolo, stesa sul fondo del campo: da lì il contrasto col colore delle parole, sull'1% più sfavorevole (5% sotto i tasti, dove passano le punte di brina e i ghiaccioli).
await send('Page.addScriptToEvaluateOnNewDocument', { source: `window.misura=(sel,larga,intero)=>{const e=document.querySelector(sel),r=e.getBoundingClientRect(),t=document.querySelector('canvas.stagione'),q=t.getBoundingClientRect(),k=t.width/q.width,C=getComputedStyle(e);
  const num=s=>{const c=document.createElement('canvas').getContext('2d');c.fillStyle=s;c.fillRect(0,0,1,1);return [...c.getImageData(0,0,1,1).data]},lin=c=>(c/=255)<=.04045?c/12.92:((c+.055)/1.055)**2.4,L=([a,b,c])=>.2126*lin(a)+.7152*lin(b)+.0722*lin(c);
  const base=num(getComputedStyle(document.body).backgroundColor),x=r.left+parseFloat(C.paddingLeft),w=Math.min(larga||1e4,r.width-parseFloat(C.paddingLeft)-parseFloat(C.paddingRight)),T=e.tagName==='TEXTAREA',X=T?x:r.left+r.width/2-10,W=T?w:20,y=r.top+r.height/2-(intero?r.height/2-4:11),h=intero?r.height-8:22;
  const d=t.getContext('2d').getImageData((X-q.left)*k|0,(y-q.top)*k|0,W*k|0,h*k|0).data,l=[];let pieni=0;for(let i=0;i<d.length;i+=4){const a=d[i+3]/255;if(a>.9)pieni++;l.push(L([0,1,2].map(j=>d[i+j]*a+base[j]*(1-a))))}l.sort((a,b)=>a-b);
  const s=e.tagName==='TEXTAREA'&&!e.value?getComputedStyle(e,'::placeholder'):C,p=L(num(s.color)),c=v=>(Math.max(p,v)+.05)/(Math.min(p,v)+.05);return JSON.stringify({pieno:pieni/l.length,c:Math.min(c(l[l.length*(T?.99:.95)|0]),c(l[l.length*(T?.01:.05)|0]))})}` })
const apri = async (s, tema, senza = false) => {
  await send('Page.navigate', { url: base + '/version.json' }); await ev(`localStorage.clear();localStorage.setItem('cm.primaSeen','1');localStorage.setItem('cm.stagione','${s}');localStorage.setItem('cm.theme','${tema}');${senza ? `localStorage.setItem('prova.senza','1')` : ''};1`)
  await send('Page.navigate', { url: `${base}/?s=${N}&panel=1&wide=1&t=x` }); await sleep(3800)
  return JSON.parse(await ev(`(r=>JSON.stringify({x:r.x,y:r.y,w:r.width,h:r.height}))(document.querySelector('form.field').getBoundingClientRect())`))
}
const misura = async (sel, larga, intero = false) => JSON.parse(await ev(`misura(${JSON.stringify(sel)},${larga ?? 0},${intero})`))
const scrivi = async testo => { await ev(`document.querySelector('form.field textarea').focus();1`); await send('Input.insertText', { text: testo }); await sleep(500) }
const scatta = async n => { if (foto) writeFileSync(`${foto}-${n}.png`, Buffer.from((await send('Page.captureScreenshot', { format: 'png' })).result.data, 'base64')) }
const TESTO = 'form.field textarea', fermo = async () => { await topo(400, 60); await sleep(12500); for (let i = 0; ; i++) { await ev('giri=0'); await sleep(2000); const g = await ev('giri'); if (!g || i > 18) return g } }
for (const senza of [false, true]) for (const s of ['inverno', 'primavera', 'autunno']) {
  const c = await apri(s, 'night', senza), n = `${s}${senza ? ' senza WebGL 2' : ''}:`, m = await misura(TESTO, 0, true)
  dice(m.pieno > .99, n, `il campo scuro è pieno (${(m.pieno * 100).toFixed(0)}%)`)
  const v = await misura(TESTO, 140); dice(v.c >= 4.5, n, `il segnaposto si legge (${v.c.toFixed(1)})`)
  for (const b of await ev(`[...document.querySelectorAll('form.field button')].filter(b=>b.offsetWidth&&b.querySelector('svg')&&getComputedStyle(b).backgroundColor==='rgba(0, 0, 0, 0)').map((b,i)=>(b.dataset.prova=i,b.getAttribute('aria-label')))`).then(x => Array.isArray(x) ? x : [])) { const q = await misura(`form.field button[data-prova="${(await ev(`document.querySelector('form.field button[aria-label=${JSON.stringify(b)}]').dataset.prova`))}"]`); dice(q.c >= 3, n, `il tasto «${b.split(':')[0]}» si vede (${q.c.toFixed(1)})`) }
  await scatta(`${s}${senza ? '-senza' : ''}`)
  await scrivi(LUNGO); for (let i = 0; i < 45; i++) { await topo(c.x + 70 + i * (c.w - 200) / 45, c.y + c.h / 2 + Math.sin(i / 3) * c.h * .3); await sleep(16) }
  const p = await misura(TESTO); dice(p.c >= 4.5, n, `le parole si leggono anche col mouse sopra (${p.c.toFixed(1)})`); await scatta(`${s}-scritto${senza ? '-senza' : ''}`)
  const g = await fermo(); dice(g === 0, n, `a riposo non disegna (${g} in 2 s)`)
}
for (const s of ['inverno', 'primavera', 'autunno']) { await apri(s, 'day'); const m = await misura(TESTO, 200); dice(m.pieno < .02, `${s} chiaro:`, `il campo resta vuoto (${(m.pieno * 100).toFixed(0)}%)`) }
await send('Emulation.setEmulatedMedia', { features: [{ name: 'prefers-reduced-motion', value: 'reduce' }] })
for (const s of ['inverno', 'primavera', 'autunno']) { const c = await apri(s, 'night'); for (let a = '', b = 'x'; a !== b;) { a = b; await sleep(1200); b = await ev(`document.querySelector('canvas.stagione').toDataURL()`) } const prima = await ev(`document.querySelector('canvas.stagione').toDataURL().length`); for (let i = 0; i < 20; i++) { await topo(c.x + 300 + i * 10, c.y + 25); await sleep(16) } await sleep(400); const dopo = await ev(`document.querySelector('canvas.stagione').toDataURL().length`), q = await misura(TESTO); dice(dopo === prima && q.pieno > .99, `${s} con meno movimento:`, `pieno (${(q.pieno * 100).toFixed(1)}%) e fermo sotto il mouse (${prima}, ${dopo})`) }
console.log(rotte ? `${rotte} rotte` : 'tutto a posto'); await close(rotte ? 1 : 0)
