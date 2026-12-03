<script lang="ts">
  import type { Snippet } from 'svelte'
  import { PLANCIA_GAP, planciaCols } from './masterSheet'
  // La plancia della web larga senza sessioni aperte (pwa2, approvata da Franz il 30/10 alle 10:5x, stile «Studio e Diretta»):
  // la testata fuori dalla griglia, quattro colonne per argomento con la loro cifra in testa (Richiede te, Attività e code,
  // Esiti, Numeri e strumenti). Le colonne sono quante ne stanno a 360 px l'una (320 fino alle sessioni a sé,
  // app-home-sessioni-a-se-08-11: nella colonna delle sessioni nome, tasto e scelta devono starci); quelle che non stanno scendono
  // in fondo all'ultima.
  // L'ordine delle colonne è quello delle categorie della home (app-home-categorie-02-11), lo stesso di Riordina.
  // `sessions` (app-home-sessioni-a-se-08-11): la colonna delle sessioni, che stanno a sé; `work` è quella di Lavori.
  // app-posizioni-sistema-27-11 gruppo 5: via il pannello di lato e la barra in fondo, le posizioni di prima.
  // app-master-colonna-plancia-30-11 (Franz 30/11 15:15, «Quinta colonna»; prima il foglio della master galleggiava a destra sopra Lavori,
  // a metà altezza e fuori dai bordi delle colonne): la master (`sheet`) è l'ultima colonna, con la cima, l'altezza, la larghezza e la
  // distanza delle altre (masterSheet.planciaCols, Franz 30/11 19:02, «Almeno 360 px»: ogni colonna almeno 360 px, la master compresa; le
  // colonne della home che non stanno scendono in fondo all'ultima). Lo stacco fra le colonne e dai bordi è PLANCIA_GAP.
  let { width, head, sessions, you, work, out, tools, top = null, order = ['sessions', 'you', 'work', 'tools'], sheet = null }: {
    width: number; head: Snippet; top?: Snippet | null; sessions: Snippet; you: Snippet; work: Snippet; out: Snippet; tools: Snippet; order?: string[]
    /** La master, l'ultima colonna (MasterSheet in colonna). */
    sheet?: Snippet | null
  } = $props()
  const all = $derived(order.map(id => ({ sessions, you, work, out, tools } as Record<string, Snippet>)[id]).filter(Boolean))
  const n = $derived(planciaCols(width, all.length, !!sheet))
  // Le colonne che non stanno: in fondo all'ultima che si vede.
  const shownCols = $derived(all.slice(0, n).map((c, i) => (i === n - 1 ? all.slice(i) : [c])))
</script>

<div class="plancia v3">
  <div class="stage">
    {@render head()}
    <!-- Lo spazio in cima della home (app-home-in-cima-02-11): le sue voci, a tutta larghezza sopra le colonne. -->
    {#if top}<div class="topband">{@render top()}</div>{/if}
    <div class="body">
      <div class="cols" style:--n={n + (sheet ? 1 : 0)} style:--gap="{PLANCIA_GAP}px">
        {#each shownCols as parts, i (i)}
          <section class="col lit">{#each parts as p, k (k)}{@render p()}{/each}</section>
        {/each}
        {#if sheet}<div class="mcol" data-testid="plancia-master">{@render sheet()}</div>{/if}
      </div>
    </div>
  </div>
</div>

<style>
  .plancia { height: 100%; display: flex; min-height: 0; }
  .stage { flex: 1; min-width: 0; display: flex; flex-direction: column; min-height: 0; }
  /* Le colonne sono pannelli staccati sullo sfondo illuminato (app-luci-02-11, luci2-web-largo). */
  .body { position: relative; flex: 1; min-height: 0; display: flex; flex-direction: column; }
  .cols { flex: 1; min-height: 0; display: grid; grid-template-columns: repeat(var(--n), minmax(0, 1fr)); gap: var(--gap, 12px); padding: var(--gap, 12px); }
  /* app-master-colonna-plancia-30-11: il posto della master nella griglia, alto e largo quanto le altre colonne; il foglio lo riempie. */
  .mcol { position: relative; min-width: 0; min-height: 0; }
  .topband { flex: none; max-height: 40%; overflow-y: auto; border-top: 1px solid var(--line); }
  .col { min-width: 0; min-height: 0; overflow-y: auto; padding-bottom: 24px; border-radius: var(--angolo); --lit-bg: var(--s1); --lit-angle: 150deg; }
</style>
