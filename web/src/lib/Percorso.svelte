<script lang="ts">
  import { t } from './t'
  import { mostraPercorso } from './percorsiPc.svelte'
  // Un percorso di questo PC (app-percorsi-in-dolphin-31-12): il clic lo mostra in Dolphin, col file selezionato. Non è un <a>: in Chrome
  // dentro un link non può cominciare una selezione, e qui il testo si seleziona come nel codice attorno. Una selezione appena fatta non apre niente.
  let { p }: { p: string } = $props()
  function clic(e: MouseEvent) {
    const s = getSelection()
    if (s && !s.isCollapsed && s.containsNode(e.currentTarget as Node, true)) return
    mostraPercorso(p)
  }
  const tasto = (e: KeyboardEvent) => { if (e.key === 'Enter' && !e.repeat) { e.preventDefault(); mostraPercorso(p) } }
</script>

<span role="link" tabindex="0" class="pc" data-testid="percorso" title={t.pathShow} onclick={clic} onkeydown={tasto}><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M20 20a2 2 0 0 0 2-2V8a2 2 0 0 0-2-2h-7.9a2 2 0 0 1-1.7-.9l-.8-1.2A2 2 0 0 0 7.9 3H4a2 2 0 0 0-2 2v13a2 2 0 0 0 2 2Z" /></svg>{p}</span>

<style>
  .pc { color: var(--icon); text-decoration: underline; cursor: pointer; }
  svg { display: inline-block; width: 1.05em; height: 1.05em; margin-right: .35em; vertical-align: -.16em; fill: none; stroke: currentColor; stroke-width: 2; stroke-linecap: round; stroke-linejoin: round; }
</style>
