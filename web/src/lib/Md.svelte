<script lang="ts">
  import { parse } from './markdown'
  import { findLinks } from './links'
  import { provaLink, provaRefs } from './provaLinks'
  import { bozzeRefs, type Bozze } from './bozzeLinks'
  import { TASK_URL } from './chatLabels'
  import { isWebLink } from './linkMenu'
  import { linkPress } from './linkMenuState.svelte'
  import { percorso } from './percorsi'
  import { percorsiPc } from './percorsiPc.svelte'
  import Percorso from './Percorso.svelte'
  // Il testo con il markdown dell'app (`linked` di SessionSheet.kt): grassetto, corsivo, codice, link con testo, poi i link
  // nudi che non stanno già dentro un link. Pezzi di testo semplice, niente HTML iniettato. I link del web hanno il loro menu col clic
  // destro o la pressione lunga: l'indirizzo intero, «Copia link» e «Apri» (app-copia-url-link-01-12, LinkMenu.svelte).
  let { text, onTask = null, bozze = null }: { text: string; onTask?: ((code: string) => void) | null; bozze?: Bozze | null } = $props()
  type Piece = { s: string; bold?: boolean; italic?: boolean; code?: boolean; url?: string; bozza?: number; path?: string }
  const pieces = $derived.by(() => {
    const md = parse(text)
    const plain = md.text
    const marks: { start: number; end: number; set: Partial<Piece> }[] = md.spans.map(sp => ({
      start: sp.start, end: sp.end, set: sp.kind === 'link' ? { url: sp.url } : { [sp.kind]: true },
    }))
    const linked = md.spans.filter(sp => sp.kind === 'link')
    for (const [a, b] of findLinks(plain)) if (!linked.some(l => a < l.end && l.start < b)) marks.push({ start: a, end: b, set: { url: plain.slice(a, b) } })
    // Dal PC il codice che è tutto un percorso si mostra in Dolphin (app-percorsi-in-dolphin-31-12).
    if (percorsiPc.attivi) for (const sp of md.spans) if (sp.kind === 'code' && !marks.some(m => m.set.url && sp.start < m.end && m.start < sp.end)) {
      const p = percorso(plain.slice(sp.start, sp.end))
      if (p) marks.push({ start: sp.start, end: sp.end, set: { path: p } })
    }
    // Le prove citate (app-prova-link-10-11): «prova #518» apre la scheda di quella prova, col link `#/prova/<n>` che App porta lì.
    const taken = marks.filter(m => m.set.url || m.set.path)
    for (const r of provaRefs(plain)) if (!taken.some(l => r.start < l.end && l.start < r.end)) marks.push({ start: r.start, end: r.end, set: { url: provaLink(r.n) } })
    // Le bozze citate (app-bozze-link-19-11): «le tre bozze», «bozza A», «A, riepilogo:» aprono il file del turno.
    if (bozze) for (const r of bozzeRefs(plain, bozze.files)) if (!marks.some(l => (l.set.url || l.set.path) && r.start < l.end && l.start < r.end)) marks.push({ start: r.start, end: r.end, set: { bozza: r.file } })
    const cuts = [...new Set([0, plain.length, ...marks.flatMap(m => [m.start, m.end])])].sort((x, y) => x - y)
    const out: Piece[] = []
    for (let i = 0; i < cuts.length - 1; i++) {
      const [a, b] = [cuts[i], cuts[i + 1]]
      if (a === b) continue
      out.push(Object.assign({ s: plain.slice(a, b) }, ...marks.filter(m => m.start <= a && b <= m.end).map(m => m.set)))
    }
    return out
  })
</script>

{#each pieces as p}{#if p.path}<span class:b={p.bold} class:i={p.italic} class="c"><Percorso p={p.path} /></span>{:else if p.bozza != null && bozze}<a href="#bozza" class="bz" onclick={(ev) => { ev.preventDefault(); bozze.open(p.bozza!) }} class:b={p.bold} class:i={p.italic}>{p.s}</a>{:else if p.url?.startsWith(TASK_URL) && onTask}<a href={p.url} onclick={(ev) => { ev.preventDefault(); onTask(p.url!.slice(TASK_URL.length)) }} class:b={p.bold} class:i={p.italic}>{p.s}</a>{:else if p.url}<a href={p.url} target="_blank" rel="noopener" class:b={p.bold} class:i={p.italic} class:c={p.code} class:w={isWebLink(p.url)} {...(isWebLink(p.url) ? linkPress(p.url) : {})}>{p.s}</a>{:else if p.bold || p.italic || p.code}<span class:b={p.bold} class:i={p.italic} class:c={p.code}>{p.s}</span>{:else}{p.s}{/if}{/each}

<style>
  a { color: var(--icon); text-decoration: underline; }
  /* Sull'iPhone la pressione lunga apre il menu dell'app, non l'anteprima del sistema. */
  a.w { -webkit-touch-callout: none; }
  .b { font-weight: 600; }
  .i { font-style: italic; }
  .c { font-family: var(--mono); font-size: .9em; background: var(--high); border-radius: 4px; padding: 0 3px; }
</style>
