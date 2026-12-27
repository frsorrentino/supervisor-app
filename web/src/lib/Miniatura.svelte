<script lang="ts">
  import type { CmdResult, WorkFile } from './contract'
  import { kindOf } from './guardare'
  import { clip } from './lavoriAree'
  import { loadWorkThumb, shownOf, type Shown } from './thumbs'
  import type { newCmd } from './transport'
  import { t } from './t'
  // Un'immagine, un mockup o un filmato dentro un lavoro aperto (app-lavori-immagini-27-12, Franz 27/12 20:09): la casella dei Risultati, con
  // la miniatura del PC (op `thumb`, al massimo 30 KB), mai col file intero. La chiede quando nasce, cioè a lavoro aperto; la casella ha già
  // la sua misura, così la riga non balla. Senza una miniatura resta l'icona del tipo. Gemella di WorkThumb in LavoriAreeUi.kt.
  let { file, run, onOpen }: { file: WorkFile; run: ((c: ReturnType<typeof newCmd>) => Promise<CmdResult | null>) | null; onOpen: () => void } = $props()
  const kind = $derived(kindOf(file.kind))
  const time = $derived(clip(file))
  const name = $derived([t.worksKind[kind], kind === 'video' && file.duration_s && file.duration_s > 0 ? t.watchSeconds(Math.max(1, Math.round(file.duration_s))) : null, file.seen === false ? t.worksNew : null].filter(Boolean).join(', '))
  let shown = $state.raw<Shown>(null)
  $effect(() => { const id = file.id; if (run) void loadWorkThumb(id, run).then(p => { if (id === file.id) shown = shownOf(p) }) })
</script>

<button class="mi" type="button" aria-label={name} data-testid="lavoro-miniatura-{file.id}" onclick={onOpen}>
  {#if kind !== 'video'}<svg class="ty" viewBox="0 0 24 24" aria-hidden="true"><path d="M4 5h16v14H4zM4 15l4.5-4.5 4 4 2.5-2.5L20 17M15.5 9.5h.01" /></svg>{/if}
  {#if shown?.kind === 'image'}<img src={shown.src} alt="" />{/if}
  {#if kind === 'video'}<span class="pl" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="M9 6.8v10.4l8.2-5.2z" /></svg></span>{/if}
  {#if time}<span class="tm" aria-hidden="true">{time}</span>{/if}
  {#if file.seen === false}<i class="dot" aria-hidden="true"></i>{/if}
</button>

<style>
  .mi { container-type: inline-size; position: relative; display: grid; place-items: center; width: 100%; aspect-ratio: 118 / 74; padding: 0; border: 0; border-radius: 10px; overflow: hidden; background: var(--s3); cursor: pointer; }
  /* Un'immagine bianca su una scheda bianca, o nera su nera, ha lo stesso un bordo. */
  .mi::after { content: ''; position: absolute; inset: 0; border: 1px solid var(--line); border-radius: inherit; pointer-events: none; }
  .mi:focus-visible { outline: 2px solid var(--tx2); outline-offset: 2px; }
  .mi img { position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover; object-position: top; }
  .ty { width: 24px; height: 24px; fill: none; stroke: var(--tx2); stroke-width: 1.7; stroke-linecap: round; stroke-linejoin: round; }
  /* Sopra un'immagine qualunque: fondo scuro fisso, di giorno e di notte. */
  .pl { position: relative; display: grid; place-items: center; width: 36px; height: 36px; border-radius: 50%; background: rgb(0 0 0 / .58); }
  .pl svg { width: 24px; height: 24px; fill: #fff; }
  /* In una colonna stretta il segno al centro finirebbe sotto la durata. */
  @container (max-width: 109px) { .pl { position: absolute; left: 6px; bottom: 5px; width: 24px; height: 24px; } .pl svg { width: 17px; height: 17px; } }
  .tm { position: absolute; right: 6px; bottom: 6px; padding: 1px 6px; border-radius: 6px; background: rgb(0 0 0 / .66); color: #fff; font: 400 12px/16px var(--mono); }
  .dot { position: absolute; right: 7px; top: 7px; width: 9px; height: 9px; border-radius: 50%; background: var(--wait); box-shadow: 0 0 0 2px rgb(0 0 0 / .55); }
</style>
