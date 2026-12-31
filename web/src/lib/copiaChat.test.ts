import { readFileSync } from 'node:fs'
import { describe, expect, it } from 'vitest'
import { copyHtml, copyText, type CopyBlock, type Run } from './copiaChat'

// app-copia-elenchi-30-12 (Franz 30/12 12:12: «quando si copia e incolla la formattazione degli elenchi puntati e spazi non è corretta»): dai blocchi
// scelti al testo e all'HTML degli appunti. La selezione vera, nella pagina, la prova scripts/copia-chat.mjs.
const r = (text: string, x: Partial<Run> = {}): Run => ({ text, ...x })
const p = (...runs: Run[]): CopyBlock => ({ kind: 'p', runs })
const h = (t: string): CopyBlock => ({ kind: 'h', runs: [r(t)] })
const li = (t: string, depth = 0, mark = '•'): CopyBlock => ({ kind: 'li', depth, mark, runs: [r(t)] })

describe('la copia dalla chat', () => {
  it('gli stessi casi del telefono (CopiaChatTest.kt)', () => {
    const cases = JSON.parse(readFileSync(new URL('../../../core/src/test/resources/copia-cases.json', import.meta.url), 'utf8')).text
    expect(cases).toHaveLength(9)
    for (const c of cases) expect(copyText(c.blocks), c.name).toBe(c.out)
  })
  it("il pallino sta sulla riga della voce, senza righe vuote fra le voci né fra il titolo e l'elenco", () => {
    const b = [h('Che cosa è successo'), li('21:56: avvia il pagamento.'), li('21:57: la banca registra la rata.')]
    expect(copyText(b)).toBe('Che cosa è successo\n- 21:56: avvia il pagamento.\n- 21:57: la banca registra la rata.')
    expect(copyHtml(b)).toBe('<h4>Che cosa è successo</h4><ul><li>21:56: avvia il pagamento.</li><li>21:57: la banca registra la rata.</li></ul>')
  })
  it('numeri, sotto-elenchi di due spazi, e una riga vuota sola fra i paragrafi', () => {
    const b = [p(r('Prima.')), p(r('Poi:')), li('uno', 0, '1.'), li('dentro', 1), li('due', 0, '2.'), p(r('Fine.'))]
    expect(copyText(b)).toBe('Prima.\n\nPoi:\n1. uno\n  - dentro\n2. due\n\nFine.')
    expect(copyHtml(b)).toBe('<p>Prima.</p><p>Poi:</p><ol><li>uno<ul><li>dentro</li></ul></li><li>due</li></ol><p>Fine.</p>')
  })
  it('un elenco che comincia da un sotto-elenco, o da un numero più avanti', () => {
    expect(copyText([li('a', 2), li('b', 3), li('c', 1), li('d', 0)])).toBe('- a\n  - b\n- c\n- d')
    expect(copyHtml([li('tre', 0, '3.'), li('quattro', 0, '4.')])).toBe('<ol start="3"><li>tre</li><li>quattro</li></ol>')
  })
  it('una voce presa da metà non ha il segno', () => {
    expect(copyText([{ kind: 'li', depth: 0, mark: null, runs: [r('il pagamento.')] }, li('dopo')])).toBe('il pagamento.\n- dopo')
    expect(copyHtml([{ kind: 'li', depth: 0, mark: null, runs: [r('il pagamento.')] }, li('dopo')])).toBe('<p>il pagamento.</p><ul><li>dopo</li></ul>')
  })
  it('grassetto, corsivo, codice e link veri; i segni dell’HTML non diventano tag', () => {
    const b = [p(r('a <b> & '), r('forte', { bold: true }), r(' '), r('sito', { href: 'https://example.com/?a=1&b="2"' }), r(' '), r('npm i', { code: true }))]
    expect(copyText(b)).toBe('a <b> & forte sito npm i')
    expect(copyHtml(b)).toBe('<p>a &lt;b&gt; &amp; <b>forte</b> <a href="https://example.com/?a=1&amp;b=&quot;2&quot;">sito</a> <code>npm i</code></p>')
  })
  it('il codice resta identico, la tabella ha le colonne separate da tab', () => {
    const b: CopyBlock[] = [p(r('Ecco:')), { kind: 'code', text: '  if (a)\n\n    b()  ' }, { kind: 'table', rows: [[[r('Nome')], [r('Ore')]], [[r('alfa')], [r('2')]]], head: true }]
    expect(copyText(b)).toBe('Ecco:\n\n  if (a)\n\n    b()  \n\nNome\tOre\nalfa\t2')
    expect(copyHtml(b)).toBe('<p>Ecco:</p><pre>  if (a)\n\n    b()  </pre><table><tr><th>Nome</th><th>Ore</th></tr><tr><td>alfa</td><td>2</td></tr></table>')
  })
  it('due messaggi restano staccati, e una voce su due righe rientra', () => {
    const b: CopyBlock[] = [li('uno\nancora'), { kind: 'gap' }, li('due')]
    expect(copyText(b)).toBe('- uno\n  ancora\n\n- due')
    expect(copyHtml(b)).toBe('<ul><li>uno<br>ancora</li></ul><ul><li>due</li></ul>')
  })
  it('niente spazi in testa e in coda, gli a capo dentro un paragrafo restano', () => {
    expect(copyText([p(r('  uno\ndue ')), p(r(' '))])).toBe('uno\ndue')
    expect(copyHtml([p(r('uno\ndue'))])).toBe('<p>uno<br>due</p>')
  })
})
