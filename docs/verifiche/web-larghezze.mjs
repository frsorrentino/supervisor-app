// app-web-responsiva-02-12 (03/12/2026): la web alle larghezze tipiche, con la master chiusa e aperta, nella demo del server di sviluppo.
// Telefono 360, 412 e 430; tablet 600, 800 e 1024 (verticale e orizzontale); PC 1280, 1440 e 1920. Sotto 840 px: la home, il foglio della
// master a metà e in alto, una sessione aperta. Da 840 px: le colonne di sessione, la master aperta dalla maniglia a metà e in alto, poi
// tutte le colonne chiuse (il cruscotto, con la master in colonna). Per ogni scena uno screenshot e tre misure: lo scorrimento orizzontale
// della pagina, i pannelli tagliati dal bordo destro e i tasti tondi che coprono un testo che si vede.
// Uso: (cd web && npx vite --port 5177) e poi node docs/verifiche/web-larghezze.mjs <cartella> [larghezze]; BROWSER per un altro Chromium,
// WEB per un altro indirizzo. Esito del 03/12 in web-larghezze.md.
import { spawn } from 'node:child_process'
import { mkdirSync, mkdtempSync, rmSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'

const out = process.argv[2] || 'web-larghezze'
const widths = (process.argv[3] || '360,412,430,600,800,1024,1280,1440,1920').split(',').map(Number)
const WEB_URL = process.env.WEB || 'http://localhost:5177/?demo&lang=it'
const HEIGHTS = { 360: 800, 412: 915, 430: 932, 600: 960, 800: 1280, 1024: 768, 1280: 800, 1440: 900, 1920: 1080 }
mkdirSync(out, { recursive: true })

const sleep = (ms) => new Promise((r) => setTimeout(r, ms))
const BROWSER = process.env.BROWSER || (process.platform === 'win32' ? 'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe' : 'chromium')

async function open({ width = 360, height = 780, port = 9400 } = {}) {
  const prof = mkdtempSync(join(tmpdir(), 'web-larghezze-'))
  const proc = spawn(BROWSER, ['--headless=new', `--remote-debugging-port=${port}`, `--user-data-dir=${prof}`, '--no-first-run', '--no-default-browser-check',
    '--disable-extensions', '--hide-scrollbars', `--window-size=${width},${height}`, 'about:blank'], { stdio: 'ignore' })
  let tgt = null
  for (let i = 0; i < 150 && !tgt; i++) {
    try { tgt = (await (await fetch(`http://127.0.0.1:${port}/json/list`)).json()).find((t) => t.type === 'page') } catch { /* non ancora */ }
    if (!tgt) await sleep(100)
  }
  if (!tgt) { proc.kill(); throw new Error('Edge non risponde sulla porta ' + port) }
  const ws = new WebSocket(tgt.webSocketDebuggerUrl)
  await new Promise((r, j) => { ws.onopen = r; ws.onerror = j })
  let id = 0
  const pending = new Map()
  const events = []
  ws.onmessage = (m) => {
    const d = JSON.parse(m.data)
    if (d.id && pending.has(d.id)) { pending.get(d.id)(d); pending.delete(d.id) } else if (d.method) events.push(d)
  }
  const send = (method, params = {}) => new Promise((res, rej) => {
    const i = ++id
    pending.set(i, (d) => (d.error ? rej(new Error(method + ': ' + d.error.message)) : res(d.result)))
    ws.send(JSON.stringify({ id: i, method, params }))
  })
  await send('Page.enable'); await send('Runtime.enable')
  await send('Emulation.setDeviceMetricsOverride', { width, height, deviceScaleFactor: 1, mobile: false })
  const b = {
    events, send,
    async go(url, wait = 6000) { await send('Page.navigate', { url }); await sleep(wait) },
    async eval(expr) {
      const r = await send('Runtime.evaluate', { expression: expr, awaitPromise: true, returnByValue: true })
      if (r.exceptionDetails) throw new Error(JSON.stringify(r.exceptionDetails).slice(0, 600))
      return r.result.value
    },
    async shot(path) { const r = await send('Page.captureScreenshot', { format: 'png' }); writeFileSync(path, Buffer.from(r.data, 'base64')) },
    async mouse(type, x, y, buttons = 0) {
      await send('Input.dispatchMouseEvent', { type, x, y, button: type === 'mouseMoved' && !buttons ? 'none' : 'left', buttons, clickCount: type === 'mouseMoved' ? 0 : 1, pointerType: 'mouse' })
    },
    async click(x, y) { await b.mouse('mouseMoved', x, y); await b.mouse('mousePressed', x, y, 1); await b.mouse('mouseReleased', x, y, 0) },
    async key(key, code, keyCode) {
      const text = key === 'Enter' ? '\r' : key === ' ' ? ' ' : undefined
      await send('Input.dispatchKeyEvent', { type: 'keyDown', key, code, windowsVirtualKeyCode: keyCode, ...(text ? { text } : {}) })
      await send('Input.dispatchKeyEvent', { type: 'keyUp', key, code, windowsVirtualKeyCode: keyCode })
    },
    async close() { try { ws.close() } catch { /* già chiuso */ } proc.kill(); await sleep(400); try { rmSync(prof, { recursive: true, force: true }) } catch { /* Edge tiene ancora un file */ } },
  }
  return b
}

const MEASURE = `JSON.stringify((() => {
  const W = innerWidth, H = innerHeight
  const shown = (e) => { for (let p = e; p && p !== document.body; p = p.parentElement) { const cs = getComputedStyle(p); if (cs.display === 'none' || cs.visibility === 'hidden' || Number(cs.opacity) === 0) return false } return true }
  const name = (e) => (typeof e.className === 'string' && e.className.trim() ? '.' + e.className.trim().split(/\\s+/).filter(c => !c.startsWith('svelte-')).slice(0, 2).join('.') : e.tagName.toLowerCase())
  const cut = []
  for (const e of document.querySelectorAll('section, .pg, .page, .col, .mcol, [data-col], .msheet, .sheet, .pane, .card')) {
    const r = e.getBoundingClientRect(); if (r.width < 120 || r.height < 60 || !shown(e)) continue
    if (r.bottom < 0 || r.top > H) continue
    if (r.left < W - 2 && r.right > W + 1) { const y = Math.min(H - 4, Math.max(4, (Math.max(r.top, 0) + Math.min(r.bottom, H)) / 2)); const top = document.elementFromPoint(W - 3, y); if (top && (e === top || e.contains(top))) cut.push(name(e) + '@' + Math.round(r.left) + '-' + Math.round(r.right)) }
  }
  const covers = []
  for (const b of document.querySelectorAll('button')) {
    const r = b.getBoundingClientRect(); if (r.width < 30 || r.width > 64 || r.height < 30 || !shown(b)) continue
    if (r.right < 0 || r.left > W || r.bottom < 0 || r.top > H) continue
    let fl = false; for (let p = b; p && p !== document.body; p = p.parentElement) { const ps = getComputedStyle(p).position; if (ps === 'absolute' || ps === 'fixed' || ps === 'sticky') { fl = true; break } }
    if (!fl) continue
    const hit = document.elementFromPoint(r.left + r.width / 2, r.top + r.height / 2); if (!hit || !(b === hit || b.contains(hit))) continue
    for (const t of document.querySelectorAll('p, span, small, time, div, b, i')) {
      if (t === b || b.contains(t) || t.contains(b) || ![...t.childNodes].some(n => n.nodeType === 3 && n.textContent.trim().length > 2)) continue
      const q = t.getBoundingClientRect(); if (q.width < 4 || !shown(t)) continue
      const ix = Math.min(r.right, q.right) - Math.max(r.left, q.left), iy = Math.min(r.bottom, q.bottom) - Math.max(r.top, q.top)
      if (!(ix > 6 && iy > 6)) continue
      const yc = Math.min(q.bottom - 2, Math.max(q.top + 2, (Math.max(q.top, r.top) + Math.min(q.bottom, r.bottom)) / 2)); let seen = false
      for (let x = q.left + 2; x < q.right - 2 && !seen; x += 4) { if (x >= r.left - 2 && x <= r.right + 2) continue; if (x < 0 || x > W) continue; const top = document.elementFromPoint(x, yc); if (top && (t === top || t.contains(top))) seen = true }
      if (seen) covers.push((b.getAttribute('aria-label') || name(b)) + ' su «' + t.textContent.trim().slice(0, 30) + '»')
    }
  }
  return { W, H, scrollW: document.scrollingElement.scrollWidth, cut: [...new Set(cut)].slice(0, 8), covers: [...new Set(covers)].slice(0, 8) }
})())`
const report = {}
const grip = `JSON.stringify((() => { const e = [...document.querySelectorAll('[data-testid=foglio-maniglia]')].find(x => { const r = x.getBoundingClientRect(); return r.width > 0 && r.left >= 0 && r.right <= innerWidth && r.top >= 0 && r.bottom <= innerHeight }); if (!e) return null; const r = e.getBoundingClientRect(); return { x: r.left + r.width / 2, y: r.top + r.height / 2 } })())`
const cards = `JSON.stringify([...document.querySelectorAll('.card.r[data-sess]')].filter(e => { const r = e.getBoundingClientRect(); return r.width > 0 && r.left >= 0 && r.right <= innerWidth }).map(e => e.dataset.sess))`
for (const w of widths) {
  const h = HEIGHTS[w] ?? 900
  const b = await open({ width: w, height: h, port: 9592 })
  await b.send('Emulation.setDeviceMetricsOverride', { width: w, height: h, deviceScaleFactor: w <= 430 ? 2 : 1, mobile: w <= 1024 })
  await b.go(WEB_URL, 7000)
  await b.eval(`document.fonts.ready.then(() => true)`)
  await sleep(800)
  const scene = async (k) => { await sleep(1100); const m = JSON.parse(await b.eval(MEASURE)); report[`${w}-${k}`] = m; console.log(w, k, JSON.stringify(m)); await b.shot(`${out}/${w}-${k}.png`) }
  const tapGrip = async () => { const g = JSON.parse(await b.eval(grip)); if (!g) return false; await b.click(g.x, g.y); return true }
  if (w < 840) {
    await scene('home')
    if (await tapGrip()) { await scene('master-meta'); if (await tapGrip()) await scene('master-alto') } else console.log(w, 'nessuna maniglia')
    await b.go(WEB_URL, 6000)
    const c = JSON.parse(await b.eval(cards))
    if (c.length) { await b.eval(`document.querySelector('.card.r[data-sess="${c[0]}"]').click(), true`); await scene('sessione') }
  } else {
    await scene('colonne')
    if (await tapGrip()) { await scene('colonne-master-meta'); if (await tapGrip()) await scene('colonne-master-alto') } else console.log(w, 'nessuna maniglia in colonna')
    for (let i = 0; i < 8; i++) {
      const x = JSON.parse(await b.eval(`JSON.stringify((() => { const e = [...document.querySelectorAll('button.x[aria-label^="Togli "]')].find(x => { const r = x.getBoundingClientRect(); return r.width > 0 && r.left >= 0 && r.right <= innerWidth && r.top >= 0 && r.bottom <= innerHeight }); if (!e) return null; const r = e.getBoundingClientRect(); return { x: r.left + r.width / 2, y: r.top + r.height / 2 } })())`))
      if (!x) break
      await b.click(x.x, x.y); await sleep(4200)
    }
    await scene('cruscotto')
  }
  await b.close()
}
writeFileSync(`${out}/misure.json`, JSON.stringify(report, null, 1))
