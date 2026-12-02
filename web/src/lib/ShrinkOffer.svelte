<script lang="ts">
  import { t } from './t'
  // app-file-originali-02-12 (Franz 02/12 19:06, «L'app deve accettare i file originali. Se sono troppo grandi, puoi proporre di ridurli, ma
  // non puoi ridurli all'insaputa dell'utente o senza che lo voglia lui»): un'immagine allegata oltre il limite del relay (shareLimits,
  // 'shrinkOffer'). La carta in fondo come la domanda di chiusura (CloseDialog), senza velo: il nome, il peso e il limite; «Manda ridotta»
  // (il pieno ambra dei Tasti B) la riduce a 1600 px in JPEG, «Non mandarla» la lascia. Chiusa senza scegliere è un no. Come ShrinkOffer.kt.
  let dlg: HTMLDialogElement | undefined = $state()
  let item = $state<{ name: string; size: string; limit: string; incoming: boolean } | null>(null)
  let done: ((yes: boolean) => void) | null = null

  /**
   * Apre la carta e aspetta la scelta; una domanda nuova chiude quella di prima con un no. `incoming` (app-file-originali-ricevuti-02-12,
   * contratto 1.171): un'immagine che arriva dal PC oltre il limite, «Ricevila ridotta» e «Non ora».
   */
  export function ask(name: string, size: string, limit: string, incoming = false): Promise<boolean> {
    done?.(false)
    item = { name, size, limit, incoming }
    dlg?.showModal()
    return new Promise((ok) => { done = ok })
  }

  function answer(yes: boolean) {
    const d = done
    done = null
    if (dlg?.open) dlg.close()
    d?.(yes)
  }
</script>

<dialog bind:this={dlg} data-testid="proposta-riduzione" onclose={() => answer(false)} onclick={(e) => e.target === e.currentTarget && answer(false)}>
  {#if item}
    <h3>{item.incoming ? t.fitTitle : t.shrinkTitle}</h3>
    <p>{item.incoming ? t.fitText(item.name, item.size, item.limit) : t.shrinkText(item.name, item.size, item.limit)}</p>
    <div class="ck-keys">
      <div class="ck-pair">
        <button class="ck" onclick={() => answer(false)}>{item.incoming ? t.fitNo : t.shrinkNo}</button>
        <button class="ck main" onclick={() => answer(true)}>{item.incoming ? t.fitYes : t.shrinkYes}</button>
      </div>
    </div>
  {/if}
</dialog>

<style>
  /* In fondo, al posto del campo di scrittura, sopra la barra dei gesti; la pagina resta leggibile, senza velo (come CloseDialog). */
  dialog { margin: auto auto max(12px, env(safe-area-inset-bottom)); border: 1px solid var(--line); color: var(--text); background: var(--s2); padding: 18px 18px 14px;
    width: min(560px, calc(100vw - 24px)); max-width: none; border-radius: 20px; box-shadow: 0 -8px 32px rgb(0 0 0 / .45); }
  dialog::backdrop { background: transparent; }
  h3 { font-size: 21px; margin: 0 0 4px; }
  p { color: var(--text2); font-size: 14px; line-height: 1.45; margin: 0 0 12px; overflow-wrap: anywhere; }
  @media (prefers-reduced-motion: no-preference) { dialog[open] { animation: up 250ms cubic-bezier(.23, 1, .32, 1); } }
  @keyframes up { from { opacity: 0; translate: 0 16px; } }
</style>
