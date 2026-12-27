<script lang="ts">
  import type { ExitShow } from './uscita'
  // Il tasto «Pubblica» dopo l'ok (app-pubblica-avanzamento-27-12): resta al suo posto e dice a che punto è l'uscita. Blu col pieno delle
  // tappe finite, verde con la spunta, rosso con che cosa si è fermato e, sotto, chi lo corregge. Gemello di UscitaBar in UscitaUi.kt.
  // `born`: arriva dal cerchio verde del tasto appena tenuto premuto, e da lì si allarga; riaperta la scheda è già com'è. Con il moto
  // ridotto cambia senza scorrere.
  let { show, born = false }: { show: ExitShow; born?: boolean } = $props()
</script>

<div class="exit" role="status" data-testid="uscita-tasto">
  <div class="bar {show.tone}" class:born>
    <span class="fill" style:transform="scaleX({show.tone === 'run' && show.all ? show.done / show.all : 0})" aria-hidden="true"></span>
    <span class="lbl">
      {#if show.tone !== 'run'}<svg viewBox="0 0 24 24" aria-hidden="true"><path d={show.tone === 'ok' ? 'M5 12.5l4.5 4.5L19 7.5' : 'M6 6l12 12M18 6L6 18'} /></svg>{/if}
      <span>{show.text}</span>
    </span>
  </div>
  {#if show.note}<p>{show.note}</p>{/if}
</div>

<style>
  .exit { display: flex; flex-direction: column; gap: 8px; width: 100%; }
  /* La stessa pillola del tasto (alta 52, raggio 26); a 320 px la frase può andare a capo e la pillola cresce. */
  .bar { --c: var(--busy); position: relative; overflow: hidden; display: flex; align-items: center; justify-content: center; min-height: 52px; padding: 8px 20px; border-radius: 26px;
    background: color-mix(in srgb, var(--c) 12%, transparent); box-shadow: inset 0 0 0 1px color-mix(in srgb, var(--c) 45%, transparent); color: var(--tx);
    transition: background-color .25s ease, box-shadow .25s ease; }
  .bar.ok { --c: var(--good); }
  .bar.ko { --c: var(--red, var(--gone)); }
  .fill { position: absolute; inset: 0; background: color-mix(in srgb, var(--c) 32%, transparent); transform-origin: left; transition: transform .4s cubic-bezier(.77, 0, .175, 1); }
  .lbl { position: relative; display: flex; align-items: center; gap: 8px; font: 600 15px/20px var(--display); letter-spacing: .01em; text-align: center; overflow-wrap: anywhere; }
  .lbl svg { flex: none; width: 20px; height: 20px; fill: none; stroke: var(--c); stroke-width: 2.4; stroke-linecap: round; stroke-linejoin: round; }
  p { font-size: 14px; line-height: 20px; color: var(--tx2); }
  .born { animation: born .32s cubic-bezier(.23, 1, .32, 1); }
  .born .lbl { animation: say .24s ease-out .08s backwards; }
  @keyframes born { from { clip-path: inset(0 calc(50% - 26px) round 26px); background-color: var(--good); } to { clip-path: inset(0 0 round 26px); } }
  @keyframes say { from { opacity: 0; } }
  @media (prefers-reduced-motion: reduce) {
    .bar, .fill { transition: none; }
    .born { animation: none; }
  }
</style>
