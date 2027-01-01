<script lang="ts">
  import { t } from './t'
  import Blocco from './Blocco.svelte'
  // Un box sopra il campo, «Prossimi» o «Ricorrenti» (PromptBox dell'app): una riga per voce; il clic la porta nel campo,
  // a campo vuoto ↗ la manda subito, con del testo nel campo + la accoda. L'intestazione apre e chiude; chiuso resta una
  // riga col numero delle voci, e si apre verso l'alto.
  /** `wid`: la scheda della voce (app-prossimi-scheda-01-01): il clic la apre, con `onPick`, e non c'è niente da mandare. */
  /** `blocking`: un Prossimo che sblocca un lavoro fermo (contratto 1.38): riga ambra a sinistra e lucchetto. */
  export type Row = { label: string; text: string; direct: boolean; blocking?: boolean; wid?: string | null }
  // `pill` (app-riquadri-chiusi-16-11): chiuso è una pillola col numero, nella riga dei riquadri sopra il campo.
  let { title, rows, open, onOpen, draftBlank, onPick, onSend, pill = false }: {
    title: string; rows: Row[]; open: boolean; onOpen: (open: boolean) => void; draftBlank: boolean; pill?: boolean
    onPick: (r: Row) => void; onSend: (r: Row) => void
  } = $props()
</script>

<!-- Dal formato unico (app-formato-unico-12-11, blocchi B): ridotto è una riga con la prima voce, come «Per te» e «Risultati». -->
<Blocco icon="bolt" {pill} {title} n={rows.length} first={rows[0]?.label ?? null} {open} cls="box" testid="chat-box" onToggle={() => onOpen(!open)}>
    {#each rows as r ((r.wid ?? '') + r.text)}
      <div class="row" class:unblock={r.blocking}>
        <button class="label" onclick={() => onPick(r)}>{#if r.blocking}<svg class="lock" viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="var(--wait)" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect width="18" height="11" x="3" y="11" rx="2" /><path d="M7 11V7a5 5 0 0 1 9.9-1" /></svg>{/if}{r.label}</button>
        {#if r.wid}<!-- apre la sua scheda: niente da mandare né da accodare -->
        {:else if draftBlank && r.direct}
          <button class="act" aria-label={t.send} title={t.send} onclick={() => onSend(r)}><svg viewBox="0 0 24 24" width="20" height="20"><path d="M7 17 17 7M8 7h9v9" fill="none" stroke="var(--icon)" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" /></svg></button>
        {:else}
          <button class="act" aria-label={t.boxAppend} title={t.boxAppend} onclick={() => onPick(r)}><svg viewBox="0 0 24 24" width="20" height="20"><path d="M12 5v14M5 12h14" fill="none" stroke="var(--icon)" stroke-width="2" stroke-linecap="round" /></svg></button>
        {/if}
      </div>
    {/each}
</Blocco>

<style>
  .row { display: flex; align-items: center; border-top: 1px solid var(--line); }
  .row.unblock { box-shadow: inset 3px 0 0 var(--wait); }
  .row.unblock .label { display: flex; align-items: center; gap: 8px; }
  .label { flex: 1; text-align: left; padding: 10px 0 10px 14px; font-size: 15.5px; letter-spacing: .03em; }
  .act { width: 48px; height: 44px; display: grid; place-items: center; }
  .row:hover { background: rgb(255 255 255 / .03); }
</style>
