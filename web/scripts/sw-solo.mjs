// app-avvisi-web-31-12: il service worker costruito deve stare tutto in `sw.js` e avviarsi da solo. Con un `import` in testa la pagina non riesce a registrarlo
// («ServiceWorker script evaluation failed»), e senza di lui non ci sono avvisi né apertura senza rete. Gira dopo ogni build: se è rotto, non si pubblica.
//   node scripts/sw-solo.mjs [cartella della build]
import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import vm from 'node:vm'

const file = join(process.argv[2] ?? 'dist', 'sw.js'), code = readFileSync(file, 'utf8'), ascolta = []
const male = perche => { console.error(`${file}: ${perche}`); process.exit(1) }
const self = { addEventListener: n => ascolta.push(n), location: { origin: 'https://x' }, registration: {}, clients: {} }
// `vm.Script` legge il file come fa il browser con uno script semplice: un import o un export lo ferma qui.
try { new vm.Script(code, { filename: file }).runInNewContext({ self, addEventListener: self.addEventListener, location: self.location, URL }) } catch (e) { male(`non si avvia da solo: ${e.message}`) }
if (/\bimport\s*\(|\bimportScripts\s*\(/.test(code)) male('carica altri file')
for (const n of ['install', 'activate', 'fetch', 'push', 'notificationclick']) if (!ascolta.includes(n)) male(`non ascolta «${n}»`)
console.log(`${file}: un file solo, ${code.length} caratteri, si avvia`)
