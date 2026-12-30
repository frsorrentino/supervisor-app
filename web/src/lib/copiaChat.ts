import { isWebLink } from './linkMenu'

// app-copia-elenchi-30-12 (Franz 30/12 12:12: «quando si copia e incolla la formattazione degli elenchi puntati e spazi non è corretta»): una regola sola
// per Ctrl+C, tasto destro, «Copia» e «Cita». La pagina disegna il segno di una voce in un elemento suo, e il browser ne fa una riga a sé: qui la
// selezione si legge a blocchi (paragrafi, voci, tabelle, codice), e dai blocchi escono il testo semplice e l'HTML. Ore, tasti ed etichette restano fuori.

export type Run = { text: string; bold?: boolean; italic?: boolean; code?: boolean; href?: string }
export type CopyBlock =
  | { kind: 'p' | 'h'; runs: Run[] }
  /** `mark` null: la voce è presa da metà, e il suo segno non è stato scelto. */
  | { kind: 'li'; depth: number; mark: string | null; runs: Run[] }
  | { kind: 'code'; text: string }
  | { kind: 'table'; head: boolean; rows: Run[][][] }
  /** Il confine fra due messaggi: un elenco non continua in quello dopo. */
  | { kind: 'gap' }

type Li = Extract<CopyBlock, { kind: 'li' }>
const raw = (runs: Run[]) => runs.map(r => r.text).join('')

/** I pezzi senza spazi in testa e in coda. */
function trimmed(runs: Run[]): Run[] {
  const out = runs.map(r => ({ ...r }))
  while (out.length && !(out[0].text = out[0].text.trimStart())) out.shift()
  while (out.length && !(out[out.length - 1].text = out[out.length - 1].text.trimEnd())) out.pop()
  return out
}

/** I blocchi con qualcosa dentro, già puliti; il codice resta com'è. */
function tidy(blocks: CopyBlock[]): CopyBlock[] {
  const out: CopyBlock[] = []
  for (const b of blocks) {
    if (b.kind === 'gap') { if (out.length && out.at(-1)!.kind !== 'gap') out.push(b) }
    else if (b.kind === 'code') { if (b.text.trim()) out.push(b) }
    else if (b.kind === 'table') { if (b.rows.length) out.push({ ...b, rows: b.rows.map(r => r.map(trimmed)) }) }
    else { const runs = trimmed(b.runs); if (runs.length) out.push({ ...b, runs }) }
  }
  if (out.at(-1)?.kind === 'gap') out.pop()
  return out
}

/** Il rientro di ogni voce dentro il suo elenco: la prima sta a zero, e nessuna scende di più di un gradino alla volta. */
function levels(items: Li[]): number[] {
  const open: number[] = []
  return items.map(x => {
    while (open.length && open[open.length - 1] >= x.depth) open.pop()
    open.push(x.depth)
    return open.length - 1
  })
}

/** Le voci di fila col loro segno, a gruppi; gli altri blocchi da soli. */
function groups(blocks: CopyBlock[]): (CopyBlock | Li[])[] {
  const out: (CopyBlock | Li[])[] = []
  for (const b of tidy(blocks)) {
    const last = out.at(-1)
    if (b.kind !== 'li' || b.mark == null) out.push(b)
    else if (Array.isArray(last)) last.push(b)
    else out.push([b])
  }
  return out
}

const cellText = (c: Run[]) => raw(c).replace(/\s+/g, ' ')

export function copyText(blocks: CopyBlock[]): string {
  let out = '', prev: CopyBlock | Li[] | null = null
  for (const g of groups(blocks)) {
    if (!Array.isArray(g) && g.kind === 'gap') { prev = g; continue }
    let text: string
    if (Array.isArray(g)) {
      const at = levels(g)
      text = g.map((x, i) => {
        const mark = x.mark === '•' ? '- ' : `${x.mark} `, pad = '  '.repeat(at[i])
        return pad + mark + raw(x.runs).split('\n').map(l => l.trimEnd()).join('\n' + pad + ' '.repeat(mark.length))
      }).join('\n')
    } else if (g.kind === 'code') text = g.text
    else if (g.kind === 'table') text = g.rows.map(r => r.map(cellText).join('\t')).join('\n')
    else text = raw(g.runs).split('\n').map(l => l.trimEnd()).join('\n')
    // Un elenco sta attaccato al titolo o al paragrafo che lo presenta; ogni altro blocco ha una riga vuota sola.
    const close = prev && Array.isArray(g) && !Array.isArray(prev) && (prev.kind === 'p' || prev.kind === 'h' || prev.kind === 'li')
    out += (out ? (close ? '\n' : '\n\n') : '') + text
    prev = g
  }
  return out
}

const esc = (s: string) => s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;')
function runHtml(r: Run): string {
  let h = esc(r.text).replace(/\n/g, '<br>')
  if (r.code) h = `<code>${h}</code>`
  if (r.italic) h = `<i>${h}</i>`
  if (r.bold) h = `<b>${h}</b>`
  return r.href ? `<a href="${esc(r.href)}">${h}</a>` : h
}
const html = (runs: Run[]) => runs.map(runHtml).join('')

function listHtml(items: Li[]): string {
  const at = levels(items), open: string[] = []
  let out = ''
  const shut = () => { out += `</li></${open.pop()}>` }
  items.forEach((x, i) => {
    const n = parseInt(x.mark!, 10), tag = Number.isNaN(n) ? 'ul' : 'ol'
    while (open.length > at[i] + 1) shut()
    if (open.length === at[i] + 1) { if (open.at(-1) === tag) out += '</li>'; else shut() }
    if (open.length < at[i] + 1) { open.push(tag); out += tag === 'ol' && n !== 1 ? `<ol start="${n}">` : `<${tag}>` }
    out += `<li>${html(x.runs)}`
  })
  while (open.length) shut()
  return out
}

/** L'HTML per Gmail, Word e simili: elenchi, grassetti, tabelle e link veri, senza classi né stili dell'app. */
export function copyHtml(blocks: CopyBlock[]): string {
  return groups(blocks).map(g => {
    if (Array.isArray(g)) return listHtml(g)
    if (g.kind === 'gap') return ''
    if (g.kind === 'code') return `<pre>${esc(g.text)}</pre>`
    if (g.kind === 'table') return `<table>${g.rows.map((r, i) => { const c = g.head && i === 0 ? 'th' : 'td'; return `<tr>${r.map(x => `<${c}>${html(x)}</${c}>`).join('')}</tr>` }).join('')}</table>`
    return g.kind === 'h' ? `<h4>${html(g.runs)}</h4>` : `<p>${html(g.runs)}</p>`
  }).join('')
}

// --- Dalla selezione ai blocchi ---

/** I pezzi scelti dentro `el`, con lo stile e il link di chi li contiene; `skip` lascia fuori un'etichetta. */
function runsOf(range: Range, el: Element, skip = ''): Run[] {
  const out: Run[] = []
  const walk = document.createTreeWalker(el, NodeFilter.SHOW_TEXT)
  for (let n = walk.nextNode() as Text | null; n; n = walk.nextNode() as Text | null) {
    if (!range.intersectsNode(n)) continue
    const a = n === range.startContainer ? range.startOffset : 0, z = n === range.endContainer ? range.endOffset : n.data.length
    const p = n.parentElement!
    if (z <= a || p.closest('svg, button:not(.rp)') || (skip && p.closest(skip))) continue
    const has = (sel: string) => { const x = p.closest(sel); return !!x && x !== el && el.contains(x) }
    const url = p.closest('a')?.getAttribute('href')
    out.push({ text: n.data.slice(a, z), ...(has('.b, b') && { bold: true }), ...(has('.i') && { italic: true }), ...(has('.c') && { code: true }), ...(url && isWebLink(url) && { href: url }) })
  }
  return out
}

/** Se il testo di `el` è scelto dal suo primo carattere. */
function fromStart(range: Range, el: Element): boolean {
  const first = document.createTreeWalker(el, NodeFilter.SHOW_TEXT).nextNode() as Text | null
  return !!first && range.intersectsNode(first) && (first !== range.startContainer || range.startOffset === 0)
}

/** Le celle scelte, dalla prima all'ultima colonna toccata; una sola è un pezzo di testo. */
function tableOf(cells: { row: number; col: number; runs: Run[] }[], head: boolean): CopyBlock[] {
  const got = cells.filter(c => raw(c.runs).trim())
  if (got.length < 2) return got.map(c => ({ kind: 'p', runs: c.runs }))
  const cols = got.map(c => c.col), from = Math.min(...cols), to = Math.max(...cols)
  const rows = [...new Set(got.map(c => c.row))].map(r => Array.from({ length: to - from + 1 }, (_, i) => got.find(c => c.row === r && c.col === from + i)?.runs ?? []))
  return [{ kind: 'table', head: head && got.some(c => c.row === 0), rows }]
}

function gridOf(range: Range, el: Element): CopyBlock[] {
  const n = el.querySelectorAll(':scope > .th').length || 1
  return tableOf([...el.children].map((c, i) => ({ row: Math.floor(i / n), col: i % n, runs: runsOf(range, c) })), true)
}

/** Una tabella larga è disegnata a schede, una per riga: torna tabella, con i titoli se se ne è scelto almeno uno. */
function cardsOf(range: Range, el: HTMLElement): CopyBlock[] {
  const names: string[] = JSON.parse(el.dataset.head ?? '[]'), cells: { row: number; col: number; runs: Run[] }[] = []
  let titled = false
  ;[...el.children].forEach((card, i) => {
    for (const x of card.children) {
      const k = x.querySelector(':scope > .k')
      if (k && raw(runsOf(range, k)).trim()) titled = true
      cells.push({ row: i + 1, col: k ? names.indexOf((k.textContent ?? '').replace(/: $/, '')) : 0, runs: x.matches('b') ? runsOf(range, x) : runsOf(range, x, '.k') })
    }
  })
  const got = cells.filter(c => c.col >= 0)
  if (titled && got.filter(c => raw(c.runs).trim()).length > 1) {
    const cols = got.filter(c => raw(c.runs).trim()).map(c => c.col)
    for (let c = Math.min(...cols); c <= Math.max(...cols); c++) got.unshift({ row: 0, col: c, runs: [{ text: names[c] }] })
  }
  return tableOf(got.sort((a, b) => a.row - b.row || a.col - b.col), titled)
}

const BLOCKS = 'h4, p, .li, .fyh b, .cmd > code, .grid, .cards, .rp, pre'
/** I pezzi dell'app dentro un messaggio: l'indice, i tasti, le schede, l'ora. */
const APP = '.idx, .cbar, .sbtn, .meta, .m, [role="button"], [data-testid^="prova-scheda"]'

/** I blocchi scelti nella chat `list`. Contano i testi dei messaggi (`data-quote`) e il testo aperto di un passo (`pre`). */
export function selectedBlocks(range: Range, list: Element): CopyBlock[] {
  const out: CopyBlock[] = []
  let was: Element | null = null
  for (const el of list.querySelectorAll<HTMLElement>(BLOCKS)) {
    if (!range.intersectsNode(el) || el.closest(APP)) continue
    const root: Element | null = el.closest('[data-quote]') ?? (el.matches('pre') ? el : null)
    if (!root || el.parentElement?.closest(BLOCKS)) continue
    const now: CopyBlock[] = []
    if (el.matches('.grid')) now.push(...gridOf(range, el))
    else if (el.matches('.cards')) now.push(...cardsOf(range, el))
    else if (el.matches('pre, .cmd > code, .rp.code, .rp.text')) now.push({ kind: 'code', text: raw(runsOf(range, el)) })
    else if (el.matches('.li')) {
      const mk = el.querySelector('.mk')!, p = el.querySelector('p')!
      now.push({ kind: 'li', depth: Number(el.style.getPropertyValue('--d')) || 0, mark: fromStart(range, p) ? mk.textContent : null, runs: runsOf(range, p) })
    } else if (el.matches('.rp.bullet')) now.push({ kind: 'li', depth: 0, mark: fromStart(range, el) ? '•' : null, runs: runsOf(range, el) })
    else now.push({ kind: el.matches('h4, .fyh b, .rp.heading') ? 'h' : 'p', runs: runsOf(range, el) })
    if (!tidy(now).length) continue
    if (was && was !== root) out.push({ kind: 'gap' })
    was = root
    out.push(...now)
  }
  // Una voce sola, scelta senza il suo segno, è solo il suo testo.
  const one = out.length === 1 ? out[0] : null
  if (one?.kind === 'li' && one.mark != null) {
    const mk = [...list.querySelectorAll('.li > .mk')].find(m => range.intersectsNode(m) && raw(runsOf(range, m)).trim())
    if (!mk) one.mark = null
  }
  return out
}
