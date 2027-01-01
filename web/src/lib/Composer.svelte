<script lang="ts">
  import { reducedMotion } from './motion'
  import { later } from './undo.svelte'
  import { growFromPress } from './motion'
  import CloseDialog from './CloseDialog.svelte'
  import type { Session, State } from './contract'
  import { locked, mode as modeOf, target, suggestionKey, slashConfirm, slashParse, slashSuggest } from './composer'
  import { textArg } from './questionRules'
  import { incoming } from './shareLimits'
  import { type as takesText } from './vociAssenti'
  import { markdown, type Quote } from './quotes'
  import { t } from './t'
  import { sendAtEpoch } from './chatRules'
  import { parseMention, suggestMention } from './mention'
  import Badge from './Badge.svelte'
  import Icon from './Icon.svelte'
  import { getContext, onDestroy, tick } from 'svelte'
  import { FILMATO, isFilm, segna, type Foglio, type Origine } from './filmato'
  import { crescita, invio, saltaLettere } from './molla'
  import { lang } from './lang'
  import { batti, ospite, soffia, stagione } from './stagioneCampo'
  import { stagioneDi } from './stagioni'
  import { avanti, stagioni } from './stagioniAccese.svelte'
  import MenuStagioni from './MenuStagioni.svelte'
  import SegnoStagione from './SegnoStagione.svelte'
  import { dictate, dictLang, speechCtor, type Dictation, type DictError } from './dictation'

  // La barra di scrittura (Composer dell'app): + per allegati (e le azioni ricorrenti nella master), il suggerimento
  // attenuato nel campo vuoto con «Usa», i comandi slash scrivendo «/», a destra Invia, Invia tonale o Stop.
  // app-posizioni-sistema-27-11 gruppo 3: in una sessione l'anellino del contesto nel campo, accanto al microfono; il promemoria dei
  // tasti sotto il campo non c'è più, resta come suggerimento del tasto Invia.
  let { st, s, draft = $bindable(), field, toMaster, onSend, onAnswerText, onSlash, onStop, onReopen, onAttach, onRecurring, onMineJump = null, onSendAt = null, onSendTo = null, onCloseSave = null, quotes = $bindable([]), oneLine = false, waiting = false, vuota = false }: {
    /** La conversazione è nuova, senza messaggi: sopra il campo c'è posto per tutta la scena della stagione (app-campo-stagioni-30-12). */
    vuota?: boolean
    /** La chat davanti non è ancora arrivata: il campo c'è ma è spento. */
    waiting?: boolean
    st: State; s: Session; draft: string; field: string | null; toMaster: boolean
    onSend: (text: string) => void; onAnswerText: (arg: string) => void; onSlash: (cmd: string, args: string | null) => void
    onStop: () => void; onReopen: () => void; onAttach: (files: File[], text: string) => void; onRecurring: (() => void) | null
    /** «Vai ai tuoi messaggi», l'ultima voce del + (app-fumetto-menu-file-25-11); null senza messaggi miei nella chat. */
    onMineJump?: (() => void) | null
    /** Contratto 1.37: «Salva una decisione» nel + della master. */
    /** Contratto 1.63, «Manda alle…»: il testo e l'ora (epoch s); null = il relay non lo sa fare. */
    onSendAt?: ((text: string, at: number) => void) | null
    /** Contratto 1.155: «Salva e chiudi» dalla domanda di /exit; null = solo il /exit di prima (la master, un relay vecchio). */
    onCloseSave?: (() => void) | null
    /** «@nome» nella chat della master: il messaggio a quella sessione (Franz, 14/10 21:55). */
    onSendTo?: ((name: string, text: string) => void) | null
    /** I pezzi citati dalla trascrizione, sopra il campo; partono con la risposta in Markdown (app-citazione-trascrizione-07-11). */
    quotes?: Quote[]
    /**
     * Il suggerimento su una riga sola anche verso la master (il foglio della master). app-barra-stato-28-11: l'anellino del contesto del
     * gruppo 3 è uscito dal campo, sta nella barra di stato; il campo torna largo per scrivere.
     */
    oneLine?: boolean
  } = $props()
  let picking = $state(false)
  let when = $state(`${String((new Date().getHours() + 1) % 24).padStart(2, '0')}:00`)
  function scheduleSend() {
    if (!onSendAt || !draft.trim() || !when) return
    onSendAt(draft.trim(), sendAtEpoch(when, new Date()))
    draft = ''; picking = false
  }

  const MAX_FILES = 5
  let files = $state<{ file: File; url: string | null }[]>([])
  // «@nome testo» dalla master va a un'altra sessione: la domanda di questa non lo ferma.
  const altrove = $derived(!!(toMaster && onSendTo && !files.length && parseMention(draft, st.sessions, s.name)))
  const md = $derived(files.length && modeOf(s, draft, st.ops) !== 'reopen' ? (s.question?.options.length ? 'send_tonal' : 'send') : modeOf(s, draft, st.ops, altrove))
  // app-note-supervisor-01-01: il testo resta nel campo e sotto si legge perché «Invia» è spento.
  const chiuso = $derived(!!draft.trim() && !files.length && !altrove && locked(s))
  const hints = $derived(s.question ? [] : slashSuggest(draft, st.slash))
  const mentions = $derived(toMaster && onSendTo ? suggestMention(draft, st.sessions, s.name) : [])
  const canFiles = $derived(!!st.share?.any)
  let confirm = $state<{ cmd: string; args: string | null } | null>(null)
  let confirmDlg: HTMLDialogElement | undefined = $state()
  let closer: CloseDialog | undefined = $state()
  let exitArgs: string | null = null
  let menu = $state(false)
  let plus: HTMLButtonElement | undefined = $state()
  // app-posizioni-sistema-27-11: il menu del + esce dal foglio della master. Il foglio taglia quello che sporge (overflow: hidden) e alla
  // riga il menu, che sale dal +, restava quasi tutto fuori, nella web e dentro Studio. Ora il suo strato (la tela che lo chiude e il menu)
  // va nello strato in cima della pagina, come le finestre (Popover API): sopra il foglio e la pagina, a ogni misura del foglio. Il menu sta
  // 8 px sopra il + e parte dal suo bordo sinistro, come prima; le misure si prendono dal riquadro dello strato, così valgono anche dove
  // la Popover API manca e lo strato resta fisso sulla finestra. Si rifanno quando la finestra cambia: dentro Studio, con un menu aperto,
  // il riquadro si allunga verso l'alto (DockEmbed).
  function inCima(node: HTMLElement) {
    const place = () => {
      if (!plus) return
      const r = plus.getBoundingClientRect(), box = node.getBoundingClientRect()
      node.style.setProperty('--mx', `${Math.round(r.left - box.left)}px`)
      node.style.setProperty('--my', `${Math.round(box.bottom - r.top + 8)}px`)
    }
    try { node.showPopover() } catch { /* senza Popover API lo strato resta fisso sulla finestra */ }
    place()
    addEventListener('resize', place)
    return { destroy: () => removeEventListener('resize', place) }
  }
  let images: HTMLInputElement | undefined = $state()
  let camera: HTMLInputElement | undefined = $state()
  let any: HTMLInputElement | undefined = $state()
  let area: HTMLTextAreaElement | undefined = $state()
  let campo: HTMLElement | undefined = $state()

  // app-filma-28-12: un filmato non va fra gli allegati in attesa ma nel suo foglio, dove si rileggono le parole; «Manda» parte da lì, col
  // testo scritto nel campo. Più filmati, uno alla volta. Con un PC che non legge le parole resta un file come gli altri.
  const foglio = getContext<Foglio | undefined>(FILMATO)
  const films = $derived(canFiles && !!st.ops?.includes('film_words') && !!foglio)
  // Girando il telefono questo campo viene rifatto mentre la fotocamera o il foglio sono aperti: nome e testo si leggono prima, e manda l'app.
  const filma = () => { const to = s.name, text = draft; foglio!.shoot(list => void filmati(list, 'film', to, text)) }
  async function filmati(list: File[], from: Origine, to = s.name, text = draft) {
    for (const f of list) {
      const p = await foglio!.ask(f, { to, text, from })
      if (p === 'again') { if (from === 'film') foglio!.shoot(again => void filmati(again, 'film', to, text)); else (from === 'gallery' ? images : any)?.click(); return }
      if (!p) continue
      segna(f, p)
      foglio!.send(to, f, withQuotes(text.trim())); draft = ''; text = ''
    }
  }
  function picked(e: Event) {
    const el = e.currentTarget as HTMLInputElement
    addFiles([...(el.files ?? [])], el === images ? 'gallery' : 'file')
    el.value = ''
  }
  /**
   * Allegati anche incollati nel campo e trascinati sulla chat (Franz, 05/10 22:29): le immagini se il relay accetta
   * allegati, gli altri file solo con `share.any` (contratto 1.28). Torna quanti ne ha presi.
   */
  export function addFiles(all: File[], from: Origine = null): number {
    // app-note-supervisor-01-01: un file di 0 byte si dice qui, prima di mandarlo, e non si allega.
    vuoti = all.filter(f => incoming(f.type, f.size, st.share) === 'empty').map(f => f.name)
    const tutti = all.filter(f => f.size > 0)
    const shots = films ? tutti.filter(f => isFilm(f.type, f.name)) : []
    if (shots.length) void filmati(shots, from)
    const list = tutti.filter(f => !shots.includes(f))
    const ok = list.filter(f => (f.type.startsWith('image/') ? !!st.share : canFiles))
    if (!ok.length) return shots.length
    files = [...files, ...ok.map(file => ({ file, url: file.type.startsWith('image/') ? URL.createObjectURL(file) : null }))].slice(0, MAX_FILES)
    return ok.length + shots.length
  }
  function paste(e: ClipboardEvent) {
    const list = [...(e.clipboardData?.files ?? [])]
    if (list.length && (addFiles(list) || vuoti.length)) e.preventDefault()
  }
  /** I nomi dei file vuoti appena scelti, da dire sotto il campo. */
  let vuoti = $state<string[]>([])
  function drop(i: number) { const f = files[i]; if (f.url) URL.revokeObjectURL(f.url); files = files.filter((_, j) => j !== i) }
  // Il microfono (Franz, 16/10 23:09): detta nel campo, mai invio da solo; senza API nel browser il tasto non c'è.
  const Speech = speechCtor()
  let dictation = $state<Dictation | null>(null)
  let micErr = $state<DictError | null>(null)
  function mic() {
    if (dictation) { dictation.stop(); return }
    if (!Speech) return
    micErr = null
    dictation = dictate(Speech, dictLang(lang), draft, {
      text: (v) => { draft = v },
      end: (err) => { dictation = null; micErr = err },
    })
    area?.focus()
  }
  onDestroy(() => dictation?.cancel())
  const hm = (at: number) => new Date(at * 1000).toLocaleTimeString('it-IT', { hour: '2-digit', minute: '2-digit' })
  const withQuotes = (text: string) => { if (!quotes.length) return text; const out = markdown(quotes.map(q => q.text), text); quotes = []; return out }
  function send() {
    dictation?.cancel()
    const text = draft.trim()
    // Un testo che comincia con un comando consentito parte come comando (contratto 1.25); clear ed exit chiedono prima.
    // «@nome testo» dalla master va a quella sessione, come prompt.
    const to = toMaster && onSendTo && !files.length ? parseMention(draft, st.sessions, s.name) : null
    if (to) { onSendTo!(to[0], to[1]); draft = ''; soffia(campo); return }
    const cmd = !files.length && !s.question ? slashParse(draft, st.slash) : null
    // /exit passa dalla stessa domanda di ogni chiusura, col nome e lo stato (Franz, 06/10 12:25).
    if (cmd?.cmd === 'exit') { exitArgs = cmd.args; closer?.ask(s); return }
    if (cmd && slashConfirm(cmd.cmd)) { confirm = cmd; confirmDlg?.showModal(); return }
    if (cmd) onSlash(cmd.cmd, cmd.args)
    else if (files.length) { onAttach(files.map(f => f.file), withQuotes(text)); files.forEach(f => f.url && URL.revokeObjectURL(f.url)); files = [] }
    else {
      const dove = target(s, text)
      if (!dove) return
      if (dove === 'answer_text') onAnswerText(textArg(withQuotes(text)))
      else onSend(withQuotes(text))
    }
    draft = ''; vuoti = []
    soffia(campo)
  }
  // Invio manda, Maiusc+Invio va a capo, come sul tablet con la tastiera fisica. Tab con un suggerimento visibile e il campo
  // vuoto lo mette nel campo come testo, pronto per l'invio, e il fuoco resta qui (Franz, 22/10 13:32: come nel terminale).
  function key(e: KeyboardEvent) {
    if (e.isComposing) return
    const text = suggestionKey(e, draft, field)
    if (text !== null) { e.preventDefault(); draft = text; took(); return }
    if (e.key !== 'Enter' || e.shiftKey) return
    e.preventDefault()
    if (md === 'send' || md === 'send_tonal') send()
  }
  // Voce 6a (Suggerimento nel campo), col moto fedele di `saltaLettere` in molla.ts: preso, le lettere vere del suggerimento, sopra il
  // campo, passano dal grigio al colore pieno e fanno un piccolo salto da sinistra a destra. Con le animazioni ridotte è subito pieno.
  function took() { if (!area || reducedMotion()) return; const a = area; void tick().then(() => saltaLettere(a)) }
  export function focus() { area?.focus(); area?.setSelectionRange(draft.length, draft.length) }
  // In un campo stretto (le colonne della plancia) il suggerimento accanto a «Usa» e all'invio andava a frammenti: lì sta
  // su una riga sua sopra il campo, intero, e il clic lo mette nel campo (come l'app sotto i 320 dp).
  let barW = $state(0)
  const narrow = $derived(barW > 0 && barW < 320)
  const inField = $derived(narrow ? null : field)
  // Il tasto della stagione (app-stagioni-bozza-31-12): un tocco passa a quella dopo, tenuto premuto o col tasto destro apre il menu. Sotto i 420 px sta nel «+»; dentro
  // Studio, dove la scena non c'è, non c'è nemmeno lui.
  const conStagione = !ospite(), larga = $derived(barW >= 420), vista = $derived(stagioni.scelta ?? stagioneDi(new Date()))
  let tastoStagione: HTMLElement | undefined = $state(), scelta: HTMLElement | null = $state(null), tenuto: ReturnType<typeof setTimeout> | undefined, lungo = false
  const premi = (e: PointerEvent) => { if (e.button) return; lungo = false; clearTimeout(tenuto); tenuto = setTimeout(() => { lungo = true; scelta = tastoStagione ?? null }, 450) }
  const lascia = () => clearTimeout(tenuto)
  onDestroy(lascia)
  const placeholder = $derived(inField ?? (s.question && takesText(s.question) ? t.answerFree : toMaster ? t.masterPlaceholder : t.writeTo(s.name)))
  // app-posizioni-sistema-27-11 gruppo 4: con l'anellino del contesto (le sessioni, e la master nel suo foglio) il segnaposto sta su una riga.
</script>

  <div class="bar" class:waiting inert={waiting} bind:clientWidth={barW}>
    {#if files.length}
      <div class="thumbs">
        {#each files as f, i}
          <div class="thumb">
            {#if f.url}<img src={f.url} alt={f.file.name} />{:else}<span class="fname"><Icon name="file" color="var(--icon)" />{f.file.name}</span>{/if}
            <button class="x" aria-label={t.removeImage} onclick={() => drop(i)}><svg viewBox="0 0 24 24" width="16" height="16"><path d="M18 6 6 18M6 6l12 12" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" /></svg></button>
          </div>
        {/each}
      </div>
    {/if}
    {#if mentions.length}
      <div class="chips">{#each mentions as m (m.name)}<button class="chip" onclick={() => { draft = `@${m.name} `; area?.focus() }}><Badge s={m} size={16} />@{m.name}{#if m.tool_note ?? m.tool} · {m.tool_note ?? m.tool}{/if}</button>{/each}</div>
    {/if}
    {#if hints.length}
      <div class="chips">{#each hints as c}<button class="chip" onclick={() => { draft = `/${c} `; area?.focus() }}>/{c}</button>{/each}</div>
    {/if}
    {#if quotes.length}
      <div class="quotes" data-testid="citazioni">
        {#each quotes as q (q.id)}
          <div class="quote" data-testid="citazione-{q.id}">
            <span class="qt">{#if q.at}<small>{t.quoteFrom(hm(q.at))}</small>{/if}<span>{q.text}</span></span>
            <button type="button" class="qx" aria-label={t.quoteRemove} data-testid="citazione-togli-{q.id}" onclick={() => (quotes = quotes.filter(x => x.id !== q.id))}><svg viewBox="0 0 24 24" width="18" height="18"><path d="M6 6l12 12M18 6L6 18" fill="none" stroke="var(--text2)" stroke-width="2" stroke-linecap="round" /></svg></button>
          </div>
        {/each}
      </div>
    {/if}
    {#if narrow && field && !draft.trim()}
      <button type="button" class="sugrow" onclick={() => { draft = field ?? ''; area?.focus(); took() }}><i>{field}</i><span>{t.use}</span></button>
    {/if}
    <form class="field" class:master={toMaster} bind:this={campo} use:stagione={{ accese: stagioni.accese, scelta: stagioni.scelta, vuota: vuota && !waiting, attaccati: !!files.length || !!quotes.length }} onsubmit={(e) => { e.preventDefault(); send() }}>
      <span class="anchor">
        <button type="button" class="plus" bind:this={plus} aria-label={t.attach} aria-expanded={menu} onclick={() => (menu = !menu)}>
          <svg viewBox="0 0 24 24" width="24" height="24"><path d="M12 5v14M5 12h14" fill="none" stroke="var(--icon)" stroke-width="2" stroke-linecap="round" /></svg>
        </button>
        {#if menu}
          <!-- Lo strato in cima (inCima): fuori dal taglio del foglio della master, la tela copre tutta la finestra. -->
          <div class="pop" popover="manual" use:inCima>
            <button type="button" class="scrim" aria-label={t.closeWord} onclick={() => (menu = false)}></button>
            <div class="menu" transition:growFromPress role="menu">
              <button type="button" role="menuitem" onclick={() => { menu = false; images?.click() }}><Icon name="image" color="var(--icon)" size={22} />{films ? t.attachGalleryFilm : t.attachGallery}</button>
              <button type="button" role="menuitem" onclick={() => { menu = false; camera?.click() }}><svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="var(--icon)" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M14.5 4h-5L7 7H4a2 2 0 0 0-2 2v9a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2V9a2 2 0 0 0-2-2h-3z" /><circle cx="12" cy="13" r="3" /></svg>{t.attachCamera}</button>
              {#if films}<button type="button" role="menuitem" data-testid="allega-filma" onclick={() => { menu = false; filma() }}><svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="var(--icon)" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="6" width="12.5" height="12" rx="2.5" /><path d="m15.5 11 5.5-3v8l-5.5-3" /></svg>{t.attachFilm}</button>{/if}
              {#if canFiles}<button type="button" role="menuitem" onclick={() => { menu = false; any?.click() }}><Icon name="file" color="var(--icon)" size={22} />{t.attachFile}</button>{/if}
              {#if onRecurring}
                <hr />
                <button type="button" role="menuitem" onclick={() => { menu = false; onRecurring?.() }}><svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="var(--icon)" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M21 12a9 9 0 0 0-9-9 9.75 9.75 0 0 0-6.74 2.74L3 8M3 3v5h5M3 12a9 9 0 0 0 9 9 9.75 9.75 0 0 0 6.74-2.74L21 16M16 16h5v5" /></svg>{t.recurringOpen}</button>
              {/if}
              {#if onMineJump}
                {#if !onRecurring}<hr />{/if}
                <button type="button" role="menuitem" data-testid="chat-miei" onclick={() => { menu = false; onMineJump?.() }}><svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="var(--icon)" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 5h16v10H9l-5 4z" /></svg>{t.mineJumpOpen}</button>
              {/if}
              {#if conStagione && !larga}
                <hr />
                <button type="button" role="menuitem" data-testid="stagione-nel-piu" onclick={() => { menu = false; scelta = plus ?? null }}><span class="icona"><SegnoStagione s={vista} size={22} spenta={!stagioni.accese} /></span>{t.seasonMenu}</button>
              {/if}
            </div>
          </div>
        {/if}
      </span>
      <input bind:this={images} type="file" accept={films ? 'image/*,video/*' : 'image/*'} multiple hidden onchange={picked} />
      <input bind:this={camera} type="file" accept="image/*" capture="environment" hidden onchange={picked} />
      <input bind:this={any} type="file" multiple hidden onchange={picked} />
      <textarea bind:this={area} use:crescita={draft} data-fix="sugg-focus" rows="1" class:sug={!!inField} class:one={(!toMaster || oneLine) && !draft && !inField} bind:value={draft} onkeydown={key} oninput={() => { vuoti = []; batti(campo, area) }} onpaste={paste} {placeholder}></textarea>
      {#if conStagione && larga && !draft.trim()}
        <button type="button" class="stag" bind:this={tastoStagione} data-testid="tasto-stagione" aria-label={t.seasonButton(stagioni.accese ? t.seasonName(vista) : null)} title={t.seasonButton(stagioni.accese ? t.seasonName(vista) : null)}
          aria-haspopup="menu" aria-expanded={scelta === tastoStagione && !!scelta} onpointerdown={premi} onpointerup={lascia} onpointerleave={lascia} onpointercancel={lascia}
          oncontextmenu={(e) => { e.preventDefault(); lascia(); lungo = true; scelta = tastoStagione ?? null }} onkeydown={(e) => { if (e.key === 'ArrowUp' || e.key === 'ArrowDown') { e.preventDefault(); scelta = tastoStagione ?? null } }}
          onclick={(e) => { if (lungo && e.detail) { lungo = false; return } lungo = false; avanti() }}><SegnoStagione s={vista} spenta={!stagioni.accese} /></button>
      {/if}
      {#if scelta}<MenuStagioni ancora={scelta} onClose={() => (scelta = null)} />{/if}
      {#if Speech && md !== 'reopen'}
        <button type="button" class="round mic" class:on={!!dictation} aria-label={t.micStart} aria-pressed={!!dictation} title={dictation ? t.micStop : t.micStart} onclick={mic}>
          <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="9" y="3" width="6" height="11" rx="3" /><path d="M5 11a7 7 0 0 0 14 0M12 18v3" /></svg>
        </button>
      {/if}
      {#if inField && !draft.trim()}<button type="button" class="use" onclick={() => { draft = field ?? ''; area?.focus(); took() }}>{t.use}</button>{/if}
      {#if onSendAt && draft.trim() && !files.length && (md === 'send' || md === 'send_tonal' || chiuso)}
        <!-- Contratto 1.63: «Manda alle…» accanto a Invia. -->
        <span class="atwrap">
          <button type="button" class="round" aria-label={t.sendAt} title={t.sendAt} onclick={() => (picking = !picking)}>
            <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><circle cx="12" cy="12" r="9" /><path d="M12 7v5l3 2" /></svg>
          </button>
          {#if picking}
            <span class="atpop">
              <b>{t.sendAtTitle(s.name)}</b>
              <input type="time" bind:value={when} onkeydown={(e) => { if (e.key === 'Enter') { e.preventDefault(); scheduleSend() } }} />
              <button type="button" class="atok" onclick={scheduleSend}>{t.sendAtOk}</button>
            </span>
          {/if}
        </span>
      {/if}
      {#if md === 'reopen'}
        <!-- Contratto 1.65: anche una chiusa ha il campo; a campo vuoto «Riapri», scrivendo Invia la riapre e consegna. -->
        <button type="button" class="reopen small" onclick={onReopen}>{t.reopen}</button>
      {:else}
        <!-- Voce 4 del terzo giro (Prompt box; app-animazioni-terzo-c-26-11): un tasto solo, la freccia che diventa lo Stop con
             `invio` in molla.ts, fondo e colore in 200 ms. -->
        <button type={md === 'stop' ? 'button' : 'submit'} class="round psend" class:filled={md === 'send' || md === 'stop'} class:tonal={md === 'send_tonal'} disabled={md === 'none'}
          aria-label={md === 'stop' ? t.stop : t.send} title={md === 'stop' ? t.stop : chiuso ? t.onlyItsOptions : t.enterSends} onclick={md === 'stop' ? onStop : undefined} use:invio={md === 'stop'}>
          <svg class="ar" viewBox="0 0 24 24" width="22" height="22"><path d="M3.4 20.4 21 12 3.4 3.6 3.4 10.2 15 12 3.4 13.8z" fill="currentColor" /></svg>
          <svg class="sq" viewBox="0 0 24 24" width="20" height="20"><rect x="6.5" y="6.5" width="11" height="11" rx="2" fill="currentColor" /></svg>
        </button>
      {/if}
    </form>
    {#if chiuso}<div class="micerr" role="status" data-testid="campo-solo-voci">{t.onlyItsOptions}</div>{/if}
    {#if vuoti.length}<div class="micerr" role="status" data-testid="file-vuoto">{t.fileEmpty(vuoti)}</div>{/if}
    {#if micErr}<div class="micerr" role="status">{micErr === 'denied' ? t.micDenied : micErr === 'no_speech' ? t.micNoSpeech : t.micFailed}</div>{/if}
  </div>

<CloseDialog bind:this={closer} canSave={!!onCloseSave} onConfirm={(_, save) => { if (save) onCloseSave?.(); else { const a = exitArgs; later(t.undoClose(s.name), () => onSlash('exit', a)) } draft = '' }} />
<dialog bind:this={confirmDlg} onclose={() => (confirm = null)}>
  {#if confirm}
    <h3>{t.slashConfirmTitle(confirm.cmd, s.name)}</h3>
    <p>{t.slashConfirmClear}</p>
    <div class="btns">
      <button class="text2" onclick={() => confirmDlg?.close()}>{t.cancel}</button>
      <button class="link" onclick={() => { if (confirm) onSlash(confirm.cmd, confirm.args); draft = ''; confirmDlg?.close() }}>{t.slashConfirmOk}</button>
    </div>
  {/if}
</dialog>

<style>
  .bar { transition: opacity 120ms; }
  .bar.waiting { opacity: .35; }
  /* app-bordo-master-30-11 (Franz 30/11 11:35): la pillola sta a 12 dal bordo a sinistra, a destra e in fondo, a ogni larghezza, per la
     master e per le sessioni (masterSheet.FIELD_GAP; prima la master in fondo 4 oltre i 760 px); gli angoli in basso del riquadro attorno
     sono concentrici ai suoi (MasterSheet.svelte, Desk.svelte). */
  .bar { padding: 8px 12px 12px; display: flex; flex-direction: column; gap: 8px; }
  .reopen { height: 56px; border-radius: 28px; background: var(--primary); color: var(--on-primary); font-weight: 500; font-size: 15px; margin-bottom: 8px; }
  .reopen.small { height: 40px; padding: 0 18px; border-radius: 20px; margin: 0; flex: none; }
  .thumbs, .chips { display: flex; gap: 8px; overflow-x: auto; }
  .thumb { position: relative; flex: none; }
  .thumb img { width: 72px; height: 72px; object-fit: cover; border-radius: 14px; display: block; }
  .fname { display: flex; align-items: center; gap: 6px; height: 72px; padding: 0 30px 0 12px; border-radius: 14px; background: var(--surface); font-size: 12.5px; max-width: 220px; }
  .x { position: absolute; top: 2px; right: 2px; width: 26px; height: 26px; border-radius: 50%; background: rgb(0 0 0 / .6); color: #fff; display: grid; place-items: center; }
  .chip { font: 14px var(--mono); padding: 6px 12px; border-radius: 8px; border: 1px solid var(--line); white-space: nowrap; }
  .chip:hover { background: var(--surface); }
  /* Le citazioni sopra il campo, come le sottoschede: bordo tenue, la riga a sinistra, tre righe al più (app-citazione-trascrizione-07-11). */
  .quotes { display: flex; flex-direction: column; gap: 6px; margin-bottom: 8px; }
  .quote { display: flex; align-items: flex-start; border: 1px solid var(--s3); border-left: 3px solid var(--tx3); border-radius: 10px; padding: 8px 4px 8px 10px; }
  .qt { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 2px; }
  .qt small { font: 12.5px var(--mono); color: var(--tx2); }
  .qt span { font-size: 14px; line-height: 19px; color: var(--tx); display: -webkit-box; -webkit-line-clamp: 3; line-clamp: 3; -webkit-box-orient: vertical; overflow: hidden; white-space: pre-wrap; }
  .qx { flex: none; width: 36px; height: 36px; display: grid; place-items: center; border-radius: 50%; }
  .qx:hover { background: var(--s2); }
  /* app-bordo-master-27-11: il campo è una pillola con gli angoli da 24 px, per la master e per le sessioni, come nel mockup. */
  /* app-campo-pillola-29-12 (Franz 29/12 13:23): il bordo alla stessa distanza dal tasto di destra, 8 sopra, sotto, a destra e nell'angolo; il +
     da 44 è concentrico a sinistra, a 6. I tasti stanno in basso, così con più righe la distanza dall'angolo non cambia. `--orlo` è lo spessore
     del bordo: più spesso col fuoco, e i margini scendono di altrettanto, così niente si sposta. Lo misura scripts/campo-pillola.mjs. */
  .field { --orlo: 1px; position: relative; display: flex; align-items: flex-end; gap: 4px; border: var(--orlo) solid rgb(255 255 255 / .25); border-radius: var(--angolo-campo); padding: 0 calc(8px - var(--orlo)) 0 calc(6px - var(--orlo)); min-height: 56px; }
  .field:focus-within { --orlo: 2px; border-color: var(--icon); }
  /* app-campo-stagioni-30-12: la tela della stagione (stagioniMotore.ts) sta sul bordo del campo, sotto il testo e i tasti; non prende i tocchi. */
  .field > :global(canvas.stagione) { position: absolute; pointer-events: none; mask-repeat: no-repeat; mask-composite: intersect; }
  .field > :not(:global(canvas)):not(:global(.pop)) { position: relative; }
  /* app-stagioni-bozza-31-12: con la scena intera i 70 px sopra il campo (questi 62 e gli 8 della barra) sono solo suoi: pillole e messaggi stanno sopra, e
     davanti alla tela. */
  :global(.chat[data-scena=intera]) .field { margin-top: 62px; }
  :global(.chat[data-scena=intera]) .bar > :not(.field) { position: relative; z-index: 1; }
  .stag { width: 32px; height: 32px; margin-bottom: calc(12px - var(--orlo)); border-radius: 50%; display: grid; place-items: center; flex: none; color: var(--text2); touch-action: manipulation; -webkit-touch-callout: none; user-select: none; transition: color .15s ease; }
  .stag:is(:hover, :focus-visible, [aria-expanded=true]) { color: var(--icon); background: var(--surface); --fondo-segno: var(--surface); }
  .icona { color: var(--icon); display: grid; --fondo-segno: var(--surface); }
  .field > .anchor { margin-bottom: calc(6px - var(--orlo)); }
  .field > :is(.round, .atwrap, .use, .reopen) { margin-bottom: calc(8px - var(--orlo)); }
  .field > textarea { align-self: center; }
  /* Il campo della master nel corallo di Claude, come il filo della sua barra (Franz, 06/10 09:45). */
  /* app-bordo-foglio-28-11: il campo della master è la pillola delle sessioni; l'anello e il raggio della master corrono attorno al suo foglio
     (MasterSheet.svelte). Resta il cursore nel corallo di Claude. */
  .field.master { caret-color: var(--opus); }
  .anchor { position: relative; flex: none; }
  .plus { width: 44px; height: 44px; border-radius: 50%; display: grid; place-items: center; }
  .plus:hover { background: var(--surface); }
  /* app-posizioni-sistema-27-11: lo strato del menu del + a tutta finestra, senza gli stili del popover del browser (bordo, fondo, misura
     sul contenuto, margini) e visibile anche prima di showPopover. Il menu sta sopra il + (--mx, --my da inCima) e, se sopra non c'è posto,
     scorre. */
  .pop { position: fixed; inset: 0; z-index: 9; display: block; width: auto; height: auto; margin: 0; padding: 0; border: 0; background: none; color: inherit; overflow: visible; }
  .scrim { position: fixed; inset: 0; z-index: 9; cursor: default; }
  .menu { position: absolute; left: var(--mx, 0px); bottom: var(--my, 0px); z-index: 10; max-height: calc(100% - var(--my, 0px) - 8px); overflow-y: auto; overscroll-behavior: contain;
    min-width: 240px; background: var(--surface); border-radius: 12px; padding: 8px 0; box-shadow: 0 12px 40px rgb(0 0 0 / .5); border: 1px solid var(--line); }
  .menu button { display: flex; align-items: center; gap: 12px; width: 100%; padding: 12px 16px; font-size: 15px; text-align: left; }
  .menu button:hover { background: var(--high); }
  .menu hr { border: 0; height: 1px; background: var(--line); margin: 4px 0; }
  .psend { position: relative; transition: background-color .2s ease, color .2s ease; }
  .psend svg { position: absolute; inset: 0; margin: auto; }
  textarea { flex: 1; resize: none; background: none; border: 0; outline: 0; color: var(--text); font: inherit; font-size: 16px; letter-spacing: .03em; field-sizing: content; max-height: 5lh; padding: 14px 0 14px 12px; min-width: 0; }
  .field:has(.anchor) textarea { padding-left: 4px; }
  textarea::placeholder { color: var(--text2); }
  /* In corsivo e attenuato solo il suggerimento, come dopo ❯ nel terminale. */
  textarea.sug::placeholder { font-style: italic; color: var(--stale); }
  /* Gruppo 3: il campo vuoto di una sessione resta su una riga anche accanto all'anellino: «Scrivi a storefront» si taglia sfumato,
     senza puntini, invece di andare a capo. Scrivendo il testo va a capo come sempre. */
  textarea.one { white-space: nowrap; overflow: hidden; -webkit-mask-image: linear-gradient(to right, #000 calc(100% - 16px), transparent); mask-image: linear-gradient(to right, #000 calc(100% - 16px), transparent); }
  textarea.one::placeholder { white-space: nowrap; }
  .sugrow { display: flex; align-items: center; gap: 10px; padding: 6px 12px; border-radius: 12px; text-align: left; }
  .sugrow i { flex: 1; color: var(--stale); }
  .sugrow span { color: var(--icon); font-weight: 500; font-size: 14px; }
  .sugrow:hover { background: var(--surface); }
  .use { color: var(--icon); padding: 8px 10px; font-weight: 500; border-radius: 16px; }
  .use:hover { background: var(--surface); }
  .atwrap { position: relative; display: flex; }
  .atpop { position: absolute; bottom: 48px; right: 0; z-index: 20; display: flex; flex-direction: column; gap: 8px; padding: 14px; width: 220px; background: var(--surface); border: 1px solid var(--line); border-radius: 18px; box-shadow: 0 12px 40px rgb(0 0 0 / .5); }
  .atpop input { font: inherit; padding: 8px 10px; border-radius: 10px; background: var(--low); color: var(--text); border: 1px solid var(--line); }
  .atok { padding: 8px 14px; border-radius: 20px; background: var(--primary); color: var(--on-primary); font-weight: 500; }
  .round { width: 40px; height: 40px; border-radius: 50%; display: grid; place-items: center; flex: none; background: var(--surface); color: var(--text2); }
  .round.filled { background: var(--primary); color: var(--on-primary); }
  .round.tonal { background: var(--high); color: var(--icon); }
  .round:disabled { cursor: default; }
  .round.mic { background: none; color: var(--icon); }
  .round.mic:hover { background: var(--surface); }
  .round.mic.on { background: var(--primary); color: var(--on-primary); }
  .micerr { padding: 0 22px; font-size: 12.5px; color: var(--text2); }
  dialog { margin: auto; border: 0; color: var(--text); background: var(--surface); padding: 20px 22px; width: min(400px, 92vw); border-radius: 28px; }
  dialog::backdrop { background: rgb(0 0 0 / .55); }
  dialog h3 { font-size: 22px; font-weight: 600; margin-bottom: 8px; }
  dialog p { color: var(--text2); font-size: 14px; }
  .btns { display: flex; justify-content: flex-end; gap: 8px; margin-top: 20px; }
  .btns button { padding: 10px 14px; border-radius: 20px; font-weight: 500; }
  .text2 { color: var(--text2); }
  .link { color: var(--icon); }
  .btns button:hover { background: var(--high); }
</style>
