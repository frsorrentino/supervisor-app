<script lang="ts">
  import type { Pagella } from './conti'
  import { adviceText, effortText, modelName, pagellaRows, ratePct } from './conti'
  import { locale } from './lang'
  import { t } from './t'
  import LongText from './LongText.svelte'
  // app-rendiconti-2-02-11 (contratto 1.103): la pagella in Utilizzo, per modello e tipo di lavoro, solo le righe da `min` casi (10)
  // in su; le altre non si mostrano. I consigli del relay sotto, come li scrive.
  let { pagella }: { pagella: Pagella } = $props()
  const rows = $derived(pagellaRows(pagella))
  const since = $derived(new Date(pagella.since * 1000).toLocaleDateString(locale, { day: 'numeric', month: 'numeric' }))
</script>

<div class="pag" data-testid="pagella">
  <p class="dim">{t.pagellaSince(since, pagella.min)}</p>
  {#each rows as r (r.model + r.kind)}
    <div class="row">
      <span class="nm">{modelName(r.model)}</span><span class="k">{t.pagellaKind[r.kind] ?? r.kind}</span>
      <span class="v">{t.pagellaCases(r.n)}{#if ratePct(r) != null}{' · '}<b class:bad={ratePct(r)! >= 20}>{t.pagellaDefects(ratePct(r)!)}</b>{/if}</span>
    </div>
    <!-- app-pagella-effort-28-11 (contratto 1.167): gli effort della riga coi casi e, da 10 casi in su, i difetti. -->
    {#if effortText(r, t.pagellaEffortNone)}<p class="eff" data-testid="pagella-effort">{effortText(r, t.pagellaEffortNone)}</p>{/if}
  {/each}
  <!-- app-play-lettura-ovunque-27-11: ogni consiglio col ▶ accanto, se va oltre una riga. -->
  {#each pagella.advice ?? [] as a}<div class="adv"><LongText text={adviceText(a, t)} /></div>{/each}
</div>

<style>
  .pag { display: flex; flex-direction: column; padding: 4px 0 8px; }
  .dim { color: var(--tx2); font-size: 14px; padding: 0 14px 6px; }
  /* app-pagella-sovrapposta-19-11: i casi stanno a destra sulla riga del nome quando ci stanno interi, se no vanno sotto, allineati a
     destra; prima .k si stringeva sotto la sua parola e a 360 px «correzioni» finiva sotto «14 casi». */
  .row { display: flex; flex-wrap: wrap; align-items: baseline; gap: 2px 10px; min-height: 40px; padding: 8px 14px; border-top: 1px solid var(--line); }
  .nm { font: 600 15px var(--display); flex: none; }
  .k { color: var(--tx2); font-size: 14px; flex: 1 1 auto; overflow-wrap: anywhere; }
  .v { font: 500 14px var(--mono); color: var(--tx); flex: none; max-width: 100%; margin-left: auto; text-align: right; }
  .v b { font-weight: 500; }
  .v b.bad { color: var(--wait); }
  .adv { font-size: 14px; color: var(--wait); padding: 6px 14px 0; }
  .eff { margin: 0; padding: 0 14px 8px; font-size: 13px; color: var(--tx2); }
</style>
