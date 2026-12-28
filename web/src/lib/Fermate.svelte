<script lang="ts">
  import { steps } from './lavoriAree'
  import './segni.css'
  // La linea di fermate di un'area (app-lavori-aspetto-27-12, Franz 27/12 21:13, «Griglia»), una per lavoro: verde fatto, rosso non riuscito,
  // ambra aspetta te, anello blu in corso (con la spunta: in verifica), grigio fermo, vuota in coda; la linea è verde fino all'ultima che non è in coda. Decorativa: chi ascolta sente i
  // conteggi. `names`: i nomi del passaggio, quando la linea si apre e le fermate scendono nell'elenco. Gemella di StopsLine in LavoriAreeUi.kt.
  let { line, step = 12, names = [] }: { line: string; step?: number; names?: (string | null)[] } = $props()
  const x = $derived(steps(line).map(n => 5 + n * step))
  const end = $derived(x[x.length - 1] ?? 5)
  const live = $derived(Math.max(5, ...x.filter((_, i) => line[i] !== 'p' && line[i] !== '-')))
</script>

<span class="linea" style:width="{end + 6}px" aria-hidden="true">
  {#if line}<span class="lr" style:left="{live}px" style:width="{end - live}px"></span><span class="lg" style:left="5px" style:width="{live - 5}px"></span>{/if}
  {#each line as k, i (i)}{#if k !== '-'}<i class="segno {k}" style:left="{x[i]}px" style:view-transition-name={names[i] ?? null} style:view-transition-class={names[i] ? 'lv-stop' : null}></i>{/if}{/each}
</span>

<style>
  .linea { position: relative; display: block; flex: none; height: 16px; }
  .lg, .lr { position: absolute; top: 50%; height: 2.5px; margin-top: -1.25px; border-radius: 2px; background: var(--good); }
  .lr { height: 2px; margin-top: -1px; background: color-mix(in srgb, var(--tx3) 40%, var(--fondo, var(--bg))); }
</style>
