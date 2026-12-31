<script lang="ts">
  import { LANG_KEY } from './lang'
  // L'informativa, la stessa dell'app (privacy_url).
  const PRIVACY = 'https://supervisor.francescosorrentino.com/privacy'
  let chosenLang = $state((() => { try { return localStorage.getItem(LANG_KEY) ?? '' } catch { return '' } })())
  // La lingua vale da subito: la pagina si ricarica, come l'app che ricrea l'attività.
  function setLang(v: string) { chosenLang = v; try { if (v) localStorage.setItem(LANG_KEY, v); else localStorage.removeItem(LANG_KEY) } catch { /* resta questa */ } location.reload() }
  // Il tema (app-tema-giorno-notte-11-11): vale subito, senza ricaricare, e resta nel browser.
  import { loadTheme, setTheme, type ThemeChoice } from './theme'
  import { accendi, stagioni } from './stagioniAccese.svelte'
  let theme = $state<ThemeChoice>(loadTheme())
  const themeName = (c: ThemeChoice) => (c === 'day' ? t.themeDay : c === 'night' ? t.themeNight : t.themeAuto)
  // «Sessioni al massimo»: mentre il PC risponde il selettore aspetta; un rifiuto si legge sotto il titolo.
  let maxBusy = $state(false), maxFail = $state<string | null>(null)
  async function pickMax(n: number) { if (!onMaxSessions) return; maxBusy = true; maxFail = await onMaxSessions(n); maxBusy = false }
  import { DAY } from './durations'
  import { locale } from './lang'
  import type { DevicesModel, Linked, Tone } from './devices'
  import type { PushStatus } from './push'
  import RateSlider from './RateSlider.svelte'
  import { speech, toggle } from './speech.svelte'
  import { fold } from './motion'
  import { t } from './t'
  import { choices as maxChoices } from './maxSessions'

  // Impostazioni (SettingsScreen dell'app, mockup A): sezioni con l'etichetta e il filo. Collegamento: lo schema dei
  // dispositivi da toccare (schema B, contratto 1.32); Lettura ad alta voce: voce e velocità; Informazioni: la versione.
  let { m, devices, now, channel, onRate, onVoice, timeZone, details = null, onDetails = () => {}, push = 'hidden', onPush = () => {}, onAdd = null, onRevoke = null, demo = false, onHomeOrder = null, onFeatures = null, onRoot = null, onShares = null, maxSessions = null, onMaxSessions = null }: {
    /** Contratto 1.145: il massimo di sessioni (`kpi_health.sessions_max`), null se il relay non lo dice; `onMaxSessions` lo cambia e
     *  torna l'errore del relay o null, ed è null se il relay non ha `max_sessions_set`: allora la voce si legge e basta. */
    maxSessions?: number | null; onMaxSessions?: ((n: number) => Promise<string | null>) | null
    onFeatures?: (() => void) | null
    /** app-root-approva-07-12: «Comandi di root», la registrazione del dispositivo; null se il PC non ha il servizio approva-root. */
    onRoot?: (() => void) | null
    /** Contratto 1.177 (app-ospite-12-12): «Accessi condivisi»; null se il relay non ha `shares`. */
    onShares?: (() => void) | null
    /** «Riordina la home» (contratto 1.97); null se il relay non ha `home_order`. */
    onHomeOrder?: (() => void) | null
    /** La demo (Modalità demo dell'app): l'interruttore porta dentro e fuori dai dati di prova. */
    demo?: boolean
    m: DevicesModel; devices: Linked[]; now: number; channel: string
    onRate: (r: number) => void; onVoice: (v: string | null) => void; timeZone?: string
    /** Sulla plancia: i dettagli della sessione accanto alle colonne, spenti di default; null altrove. */
    details?: boolean | null; onDetails?: (on: boolean) => void
    /** Le notifiche web push della strada remota (fase 4); 'hidden' sulla strada locale e nella demo. */
    push?: PushStatus; onPush?: (on: boolean) => void | Promise<void>
    /** «Aggiungi un dispositivo» (pair_add, 1.31); null se il relay non lo fa o nella demo. */
    onAdd?: (() => void) | null
    /** Contratto 1.89: Revoca accanto a ogni dispositivo dell'elenco (op `unpair`); null se il relay non la fa o nella demo. */
    onRevoke?: ((uid: string) => void) | null
  } = $props()

  const PC = 'pc'
  let selected = $state(PC)
  let voiceDlg: HTMLDialogElement | undefined = $state()
  const toneColor = (x: Tone) => (x === 'live' ? 'var(--b-good)' : x === 'stale' ? 'var(--wait)' : 'var(--b-track)')
  const kindLabel = (k: string | null) => ({ phone: t.devPhone, watch: t.devWatch, tablet: t.devTablet, chromebook: t.devChromebook, web: t.devWeb } as Record<string, string>)[k ?? ''] ?? t.devOther
  const ICONS: Record<string, string[]> = {
    phone: ['M7 2h10a2 2 0 0 1 2 2v16a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2z', 'M12 18h.01'],
    watch: ['M12 9v3l1.5 1.5', 'M16.51 17.35l-.35 3.83a2 2 0 0 1-2 1.82H9.83a2 2 0 0 1-2-1.82l-.35-3.83m.01-10.7.35-3.83A2 2 0 0 1 9.83 1h4.35a2 2 0 0 1 2 1.82l.35 3.83', 'M18 12a6 6 0 1 1-12 0 6 6 0 0 1 12 0'],
    tablet: ['M6 2h12a2 2 0 0 1 2 2v16a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2z', 'M12 18h.01'],
    chromebook: ['M20 16V7a2 2 0 0 0-2-2H6a2 2 0 0 0-2 2v9m16 0H4m16 0 1.28 2.55a1 1 0 0 1-.9 1.45H3.62a1 1 0 0 1-.9-1.45L4 16'],
    pc: ['M4 4h16a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z', 'M8 21h8', 'M12 17v4'],
    other: ['M10 4H6a2 2 0 0 0-2 2v8a2 2 0 0 0 2 2h4', 'M14 8h6a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2h-6a2 2 0 0 1-2-2v-8a2 2 0 0 1 2-2z', 'M4 20h6'],
  }
  const icon = (k: string | null) => ICONS[k ?? ''] ?? ICONS.other
  function seenShort(seen: number | null) {
    if (seen == null) return t.devSeenNever
    const s = Math.max(0, now - seen)
    return s < 120 ? t.devSeenNow : s < 3600 ? `${Math.floor(s / 60)} min` : s < 86400 ? `${Math.floor(s / 3600)} h` : `${Math.floor(s / 86400)} ${DAY}`
  }
  const dayTime = (at: number) => new Date(at * 1000).toLocaleString(locale, { weekday: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit', timeZone }).replace(',', '')
  const anyLive = $derived(devices.some(d => d.tone !== 'off'))
  const pick = $derived(devices.find(d => d.uid === selected) ?? null)
  // Contratto 1.89: «visto 5 min fa», «visto ora», «mai visto», o «questo dispositivo» per quello in uso.
  const lastSeenLine = (d: Linked) => d.self ? t.devThisDevice : d.seen == null ? t.devNeverSeen : now - d.seen < 120 ? t.devLastSeenNow : t.devLastSeen(seenShort(d.seen))
  let revokeDlg: HTMLDialogElement | undefined = $state()
  let revoking = $state<Linked | null>(null)
  // Franz 30/10 21:46: le sezioni come nella home, tutte chiuse all'apertura, il riassunto a destra.
  let opened = $state<Record<string, boolean>>({})
  const rate = (r: number) => `${r.toLocaleString(locale, { maximumFractionDigits: 2 })}×`
</script>

{#snippet node(kind: string, size: number, dot: string, ring: string, dashed: boolean, name: string, status: string, onClick: () => void)}
  <button class="node" style="--s:{size}px" onclick={onClick} aria-label={t.devDetails(name)}>
    <span class="circle" class:dashed style="border-color:{dashed ? 'transparent' : ring}">
      <svg viewBox="0 0 24 24" width={size * 0.42} height={size * 0.42} fill="none" stroke={dashed ? 'var(--stale)' : 'var(--icon)'} stroke-width="2" stroke-linecap="round" stroke-linejoin="round">{#each icon(kind) as d}<path {d} />{/each}</svg>
      {#if !dashed}<i class="dot" style="background:{dot}"></i>{/if}
    </span>
    <b class:dim={dashed}>{name}</b>
    {#if status}<small>{status}</small>{/if}
  </button>
{/snippet}

<div class="settings v3">
  <button class="gh" data-testid="impostazioni-sezioni-link" aria-expanded={!!opened.link} onclick={() => (opened = { ...opened, link: !opened.link })}><span class="gic"><svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M10 14a4 4 0 0 0 6 0l3-3a4 4 0 0 0-6-6l-1 1M14 10a4 4 0 0 0-6 0l-3 3a4 4 0 0 0 6 6l1-1" /></svg></span><span>{t.secLink}</span><span class="grt">{#if !opened.link}{devices.length ? t.devCount(devices.length) : (m.pc.host ?? '')}{/if}</span><svg class="gtog" class:up={opened.link} viewBox="0 0 24 24" width="20" height="20"><path d="M7 10l5 5 5-5" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" /></svg></button>
  {#if opened.link}<div class="fold" in:fold out:fold={{ ms: 150 }}><div class="foldin">
  {#if !devices.length}<div class="scheme">
    <div class="pc">{@render node('pc', 84, toneColor(m.pc.tone), selected === PC ? 'var(--icon)' : 'var(--line)', false, m.pc.host ?? t.devPc,
      [m.pc.ageMinutes != null ? t.devUpdatedAgo(m.pc.ageMinutes) : t.devUpdatedNow, t.devCount(devices.length)].join(' · '), () => (selected = PC))}</div>
    {#if devices.length}
      <svg class="wires" viewBox="0 0 {devices.length * 100} 34" preserveAspectRatio="none" height="34">
        <line x1={devices.length * 50} y1="0" x2={devices.length * 50} y2="12" stroke={toneColor(anyLive ? 'live' : 'off')} stroke-width="2" vector-effect="non-scaling-stroke" />
        {#if devices.length > 1}<line x1="50" y1="12" x2={devices.length * 100 - 50} y2="12" stroke={toneColor(anyLive ? 'live' : 'off')} stroke-width="2" vector-effect="non-scaling-stroke" />{/if}
        {#each devices as d, i}<line x1={i * 100 + 50} y1="12" x2={i * 100 + 50} y2="34" stroke={toneColor(d.tone)} stroke-width="2" stroke-dasharray={d.tone === 'off' ? '8 6' : undefined} vector-effect="non-scaling-stroke" />{/each}
      </svg>
      <div class="row" style="grid-template-columns: repeat({devices.length}, 1fr)">
        {#each devices as d (d.uid)}
          {@render node(d.kind ?? 'other', 60, toneColor(d.tone), d.self || selected === d.uid ? 'var(--icon)' : 'var(--line)', d.tone === 'off', kindLabel(d.kind), d.self ? t.devThis : seenShort(d.seen), () => (selected = d.uid))}
        {/each}
      </div>
    {/if}
    <div class="card">
      {#if pick}
        {@const chip = pick.self ? t.devThis : pick.seen == null ? t.devSeenNeverLong : t.devSeenAgo(seenShort(pick.seen))}
        <div class="ctop"><b>{pick.name}</b><span class="chip" style="color:{toneColor(pick.tone)};background:color-mix(in srgb, {toneColor(pick.tone)} 14%, transparent)">{chip}</span></div>
        <div class="fact"><span>{t.factKind}</span><span>{kindLabel(pick.kind)}</span></div>
        <div class="fact"><span>{t.factSeen}</span><span>{pick.seen != null ? dayTime(pick.seen) : t.devSeenNeverLong}</span></div>
        <div class="fact"><span>{t.factPairedTo}</span><span>{m.pc.host ?? '–'}</span></div>
      {:else}
        <div class="ctop"><b>{m.pc.host ?? t.devPc}</b><span class="chip" style="color:{toneColor(m.pc.tone)};background:color-mix(in srgb, {toneColor(m.pc.tone)} 14%, transparent)">{m.pc.tone === 'live' ? t.chipConnected : t.quotaOldWord}</span></div>
        <div class="fact"><span>{t.factUpdated}</span><span>{m.pc.ageMinutes != null ? t.devUpdatedAgo(m.pc.ageMinutes) : t.factUpdatedNow}</span></div>
        <div class="fact"><span>{t.factOpen}</span><span>{m.pc.open}</span></div>
        {#each m.pc.accounts as a}
          {@const q = a.pct != null ? t.quota5h(a.pct) : null}
          <div class="fact"><span>{a.account}</span><span>{q == null ? (a.stale ? t.quotaOldWord : t.factQuotaNone) : a.stale ? t.factQuotaStale(q) : q}</span></div>
        {/each}
        <div class="fact"><span>{t.factChannel}</span><span>{channel}</span></div>
      {/if}
    </div>
    <p class="hint">{t.devHint}</p>
  </div>{/if}

  {#if devices.length}
    <div class="sec">
      {#each devices as d (d.uid)}
        <div class="srow">
          <span class="sic"><svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke={toneColor(d.tone)} stroke-width="2" stroke-linecap="round" stroke-linejoin="round">{#each icon(d.kind) as p}<path d={p} />{/each}</svg></span>
          <span class="st"><b>{d.name}</b><small>{lastSeenLine(d)}</small></span>
          {#if onRevoke && !d.self}<button class="revoke" onclick={() => { revoking = d; revokeDlg?.showModal() }}>{t.devRevoke}</button>{/if}
        </div>
      {/each}
    </div>
  {/if}

  <dialog class="revdlg" bind:this={revokeDlg} onclick={(e) => e.target === e.currentTarget && revokeDlg?.close()}>
    {#if revoking}
      <h3>{t.devRevokeTitle(revoking.name)}</h3>
      <p>{t.devRevokeWhat}</p>
      <div class="btns">
        <button class="keep" onclick={() => revokeDlg?.close()}>{t.devKeep}</button>
        <button class="danger" onclick={() => { const u = revoking!.uid; revokeDlg?.close(); onRevoke?.(u) }}>{t.devRevoke}</button>
      </div>
    {/if}
  </dialog>

  {#if onAdd}
    <div class="sec">
      <button class="srow" onclick={onAdd}>
        <span class="sic"><svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="var(--icon)" stroke-width="2" stroke-linecap="round"><path d="M12 5v14M5 12h14" /></svg></span>
        <span class="st"><b>{t.addDevice}</b><small>{t.addDeviceSub}</small></span>
        <svg viewBox="0 0 24 24" width="22" height="22"><path d="M10 7l5 5-5 5" fill="none" stroke="var(--text2)" stroke-width="2" stroke-linecap="round" /></svg>
      </button>
    </div>
  {/if}

  {#if push !== 'hidden'}
    <div class="sec">
      <label class="srow">
        <span class="sic"><svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="var(--icon)" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M18 8a6 6 0 0 0-12 0c0 7-3 9-3 9h18s-3-2-3-9M13.73 21a2 2 0 0 1-3.46 0" /></svg></span>
        <span class="st"><b>{t.pushTitle}</b><small>{t.pushSub(push)}</small></span>
        <input class="switch" type="checkbox" role="switch" checked={push === 'on'} disabled={!['on', 'off', 'stuck', 'refused', 'unsaved'].includes(push)} data-testid="impostazioni-notifiche"
          onchange={async (e) => { const sw = e.currentTarget as HTMLInputElement; await onPush(sw.checked); sw.checked = push === 'on' }} />
      </label>
    </div>
  {/if}

  {#if details != null}
    <div class="sec">
      <label class="srow">
        <span class="sic"><svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="var(--icon)" stroke-width="2" stroke-linecap="round"><circle cx="12" cy="12" r="10" /><path d="M12 16v-4M12 8h.01" /></svg></span>
        <span class="st"><b>{t.tabletDetails}</b><small>{t.tabletDetailsSub}</small></span>
        <input class="switch" type="checkbox" role="switch" checked={details} onchange={(e) => onDetails((e.currentTarget as HTMLInputElement).checked)} />
      </label>
    </div>
  {/if}

  </div></div>{/if}

  <button class="gh" data-testid="impostazioni-sezioni-reading" aria-expanded={!!opened.reading} onclick={() => (opened = { ...opened, reading: !opened.reading })}><span class="gic"><svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M3 10v4M7 7v10M11 4v16M15 8v8M19 6v12" /></svg></span><span>{t.secReading}</span><span class="grt">{#if !opened.reading}{rate(speech.rate)}{/if}</span><svg class="gtog" class:up={opened.reading} viewBox="0 0 24 24" width="20" height="20"><path d="M7 10l5 5 5-5" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" /></svg></button>
  {#if opened.reading}<div class="fold" in:fold out:fold={{ ms: 150 }}><div class="foldin">
  <div class="sec">
    <button class="srow" onclick={() => voiceDlg?.showModal()}>
      <span class="sic"><svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="var(--icon)" stroke-width="2" stroke-linecap="round"><path d="M2 10v3M6 6v11M10 3v18M14 8v7M18 5v13M22 10v3" /></svg></span>
      <span class="st"><b>{t.voice}</b><small>{speech.voice ?? speech.voices[0] ?? t.voiceDefault}</small></span>
      <svg viewBox="0 0 24 24" width="22" height="22"><path d="M10 7l5 5-5 5" fill="none" stroke="var(--text2)" stroke-width="2" stroke-linecap="round" /></svg>
    </button>
    <div class="srow plain">
      <span class="sic"><svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="var(--icon)" stroke-width="2" stroke-linecap="round"><path d="m12 14 4-4M3.34 19a10 10 0 1 1 17.32 0" /></svg></span>
      <span class="st"><b>{t.speechRate}</b><small>{t.rateHint}</small></span>
      <b class="rv">{rate(speech.rate)}</b>
    </div>
    <!-- Lo stesso slider della barra di lettura (Franz, 07/10, approvato alle 22:06): vale al rilascio. -->
    <div class="rates"><RateSlider value={speech.rate} onDone={onRate} /></div>
  </div>

  </div></div>{/if}

  <button class="gh" data-testid="impostazioni-sezioni-app" aria-expanded={!!opened.app} onclick={() => (opened = { ...opened, app: !opened.app })}><span class="gic"><svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4 7h10M18 7h2M4 17h2M10 17h10M16 5v4M8 15v4" /></svg></span><span>{t.secApp}</span><span class="grt">{#if !opened.app}{chosenLang === 'it' ? t.languageIt : chosenLang === 'en' ? t.languageEn : t.languageSystem}{/if}</span><svg class="gtog" class:up={opened.app} viewBox="0 0 24 24" width="20" height="20"><path d="M7 10l5 5 5-5" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" /></svg></button>
  {#if opened.app}<div class="fold" in:fold out:fold={{ ms: 150 }}><div class="foldin">
  <div class="sec">
    <label class="srow">
      <span class="sic"><svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="var(--icon)" stroke-width="2" stroke-linecap="round"><circle cx="12" cy="12" r="10" /><path d="M2 12h20M12 2a15 15 0 0 1 0 20M12 2a15 15 0 0 0 0 20" /></svg></span>
      <span class="st"><b>{t.language}</b><small>{chosenLang === 'it' ? t.languageIt : chosenLang === 'en' ? t.languageEn : t.languageSystem}</small></span>
      <select class="pick" value={chosenLang} onchange={(e) => setLang((e.currentTarget as HTMLSelectElement).value)}>
        <option value="">{t.languageSystem}</option><option value="it">{t.languageIt}</option><option value="en">{t.languageEn}</option>
      </select>
    </label>
    <label class="srow">
      <span class="sic"><svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="var(--icon)" stroke-width="2" stroke-linecap="round"><circle cx="12" cy="12" r="10" /><path d="M12 2a10 10 0 0 1 0 20z" fill="var(--icon)" /></svg></span>
      <span class="st"><b>{t.theme}</b><small>{themeName(theme)}</small></span>
      <select class="pick" data-testid="impostazioni-tema" value={theme} onchange={(e) => { theme = (e.currentTarget as HTMLSelectElement).value as ThemeChoice; setTheme(theme) }}>
        <option value="auto">{t.themeAuto}</option><option value="day">{t.themeDay}</option><option value="night">{t.themeNight}</option>
      </select>
    </label>
    <!-- app-campo-stagioni-30-12: vale subito, in questo browser. -->
    <label class="srow">
      <span class="sic"><svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="var(--icon)" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 2v20M4 7l16 10M20 7 4 17M9 4l3 3 3-3M9 20l3-3 3 3" /></svg></span>
      <span class="st"><b>{t.seasons}</b><small>{t.seasonsSub}</small></span>
      <input class="switch" type="checkbox" role="switch" data-testid="impostazioni-stagioni" checked={stagioni.accese} onchange={(e) => accendi((e.currentTarget as HTMLInputElement).checked)} />
    </label>
    {#if maxSessions != null}
      <!-- Contratto 1.145 (app-tabellone-frazioni-13-11): si sceglie da 1 a 20 se il relay ha il comando; se no si legge e basta. -->
      <label class="srow" data-testid="impostazioni-max-sessioni">
        <span class="sic"><svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="var(--icon)" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3 3 8l9 5 9-5-9-5zM3 13l9 5 9-5M3 18l9 5 9-5" /></svg></span>
        <span class="st"><b>{t.maxSessions}</b><small class:bad={!!maxFail}>{maxFail ?? (onMaxSessions ? t.maxSessionsSub : t.maxSessionsOld)}</small></span>
        {#if onMaxSessions}
          <select class="pick" value={String(maxSessions)} disabled={maxBusy} onchange={(e) => pickMax(Number((e.currentTarget as HTMLSelectElement).value))}>
            {#each maxChoices(maxSessions) as n}<option value={String(n)}>{n}</option>{/each}
          </select>
        {:else}<span class="pick ro">{maxSessions}</span>{/if}
      </label>
    {/if}
    <label class="srow">
      <span class="sic"><svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="var(--icon)" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.8-3.8a6 6 0 0 1-7.9 7.9l-6.9 6.9a2.1 2.1 0 0 1-3-3l6.9-6.9a6 6 0 0 1 7.9-7.9z" /></svg></span>
      <span class="st"><b>{t.demoMode}</b><small>{t.demoModeSub}</small></span>
      <input class="switch" type="checkbox" role="switch" checked={demo} onchange={(e) => location.assign((e.currentTarget as HTMLInputElement).checked ? '/?demo' : '/')} />
    </label>
    {#if onHomeOrder}
      <button class="srow" onclick={onHomeOrder}>
        <span class="sic"><svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="var(--icon)" stroke-width="2" stroke-linecap="round"><path d="M4 7h16M4 12h16M4 17h16" /></svg></span>
        <span class="st"><b>{t.reorderTitle}</b><small>{t.reorderRowSub}</small></span>
        <svg viewBox="0 0 24 24" width="22" height="22"><path d="M10 7l5 5-5 5" fill="none" stroke="var(--text2)" stroke-width="2" stroke-linecap="round" /></svg>
      </button>
    {/if}
  </div>

  </div></div>{/if}

  {#if onRoot}<div class="sec plain">
      <button class="srow" data-testid="impostazioni-root" onclick={onRoot}>
        <span class="sic"><svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="var(--icon)" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 10a2 2 0 0 0-2 2c0 1.02-.1 2.51-.26 4 M14 13.12c0 2.38 0 6.38-1 8.88 M17.29 21.02c.12-.6.43-2.3.5-3.02 M2 12a10 10 0 0 1 18-6 M2 16h.01 M21.8 16c.2-2 .131-5.354 0-6 M5 19.5C5.5 18 6 15 6 12a6 6 0 0 1 .34-2 M8.65 22c.21-.66.45-1.32.57-2 M9 6.8a6 6 0 0 1 9 5.2v2" /></svg></span>
        <span class="st"><b>{t.root.setupRow}</b><small>{t.root.setupRowSub}</small></span>
        <svg viewBox="0 0 24 24" width="22" height="22"><path d="M10 7l5 5-5 5" fill="none" stroke="var(--text2)" stroke-width="2" stroke-linecap="round" /></svg>
      </button>
  </div>{/if}
  <!-- Una riga come le voci sopra, non un riquadro fra le righe (app-audit-superfici-luci-04-11). -->
  {#if onShares}<div class="sec plain">
      <button class="srow" data-testid="impostazioni-accessi" onclick={onShares}>
        <span class="sic"><svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="var(--icon)" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="3" y="3" width="7" height="7" rx="1" /><rect x="14" y="3" width="7" height="7" rx="1" /><rect x="3" y="14" width="7" height="7" rx="1" /><path d="M14 14h3v3h-3z M20 14v.01 M14 20h.01 M17 20h4 M20 17v4" /></svg></span>
        <span class="st"><b>{t.aclsTitle}</b><small>{t.aclsRowSub}</small></span>
        <svg viewBox="0 0 24 24" width="22" height="22"><path d="M10 7l5 5-5 5" fill="none" stroke="var(--text2)" stroke-width="2" stroke-linecap="round" /></svg>
      </button>
  </div>{/if}
  {#if onFeatures}<div class="sec plain">
      <button class="srow" data-testid="impostazioni-cosa-sa-fare" onclick={onFeatures}>
        <span class="sic"><span class="ms" aria-hidden="true">auto_awesome</span></span>
        <span class="st"><b>{t.featuresTitle}</b><small>{t.featuresSub}</small></span>
        <svg viewBox="0 0 24 24" width="22" height="22"><path d="M10 7l5 5-5 5" fill="none" stroke="var(--text2)" stroke-width="2" stroke-linecap="round" /></svg>
      </button>
  </div>{/if}
  <button class="gh" data-testid="impostazioni-sezioni-info" aria-expanded={!!opened.info} onclick={() => (opened = { ...opened, info: !opened.info })}><span class="gic"><svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18zM12 11v5M12 8v.5" /></svg></span><span>{t.secInfo}</span><span class="grt">{#if !opened.info}{__APP_VERSION__}{/if}</span><svg class="gtog" class:up={opened.info} viewBox="0 0 24 24" width="20" height="20"><path d="M7 10l5 5 5-5" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" /></svg></button>
  {#if opened.info}<div class="fold" in:fold out:fold={{ ms: 150 }}><div class="foldin">
  <div class="sec">
    <a class="srow" href={PRIVACY} target="_blank" rel="noopener">
      <span class="sic"><svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="var(--icon)" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z" /></svg></span>
      <span class="st"><b>{t.privacy}</b><small>{t.privacySub}</small></span>
      <svg viewBox="0 0 24 24" width="22" height="22"><path d="M10 7l5 5-5 5" fill="none" stroke="var(--text2)" stroke-width="2" stroke-linecap="round" /></svg>
    </a>
    <div class="srow plain">
      <span class="sic"><svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="var(--icon)" stroke-width="2" stroke-linecap="round"><circle cx="12" cy="12" r="10" /><path d="M12 16v-4M12 8h.01" /></svg></span>
      <span class="st"><b>{t.versionTitle}</b><small>{t.webVersion(__APP_COMMIT__ ? `${__APP_VERSION__} · ${__APP_COMMIT__}` : __APP_VERSION__)}</small></span>
    </div>
  </div>
  <div class="srow plain crediti" data-testid="info-crediti">
    <span class="sic"></span>
    <span class="st"><b>{t.creditsTitle}</b><small>{t.creditsAuthor}</small><small>{t.creditsFonts}</small><small>{t.creditsLibs}</small></span>
  </div>
  </div></div>{/if}
</div>

<dialog bind:this={voiceDlg} onclick={(e) => e.target === e.currentTarget && voiceDlg?.close()}>
  <h3>{t.voice}</h3>
  <div class="voices">
    {#each [null, ...speech.voices] as v}
      <label class="radio"><input type="radio" name="voice" checked={v === speech.voice} onchange={() => onVoice(v)} />{v ?? t.voiceDefault}</label>
    {/each}
  </div>
  <div class="btns">
    <button class="link" onclick={() => toggle(t.voiceSample)}>{t.voiceTry}</button>
    <button class="link" onclick={() => voiceDlg?.close()}>{t.closeWord}</button>
  </div>
</dialog>

<style>
  .pick { background: var(--high); color: var(--text); border: 0; border-radius: 10px; padding: 8px 10px; font: inherit; font-size: 14px; }
  a.srow { color: inherit; text-decoration: none; }
  .pick.ro { background: none; font-variant-numeric: tabular-nums; }
  .st small.bad { color: var(--gone-dim); }
  .settings { display: flex; flex-direction: column; gap: 14px; padding: 0 16px 24px; max-width: 760px; }
  .gh { display: flex; align-items: center; gap: 10px; margin: 6px 8px 0; font: 12.5px var(--mono); letter-spacing: .06em; color: var(--text2); }
  .gh i { flex: 1; height: 1px; background: color-mix(in srgb, var(--text2) 25%, transparent); }
  .scheme { border-radius: 24px; background: var(--low); padding: 20px 10px 16px; display: flex; flex-direction: column; gap: 16px;
    background-image: radial-gradient(rgb(255 255 255 / .07) 1px, transparent 1.4px); background-size: 16px 16px; }
  .pc { display: flex; justify-content: center; }
  .pc .node { width: 260px; }
  .wires { width: 100%; display: block; margin-bottom: -16px; }
  .row { display: grid; container-type: inline-size; }
  /* In fila stretta un nome lungo («Chromebook») scende di corpo finché entra, invece di tagliarsi. */
  .row .node b { font-size: clamp(9px, 2.9cqi, 13px); }
  .row .node small { font-size: clamp(9px, 2.6cqi, 12px); }
  .node { display: flex; flex-direction: column; align-items: center; gap: 6px; min-width: 0; }
  .circle { position: relative; width: var(--s); height: var(--s); border-radius: 50%; background: var(--surface); border: 2px solid; display: grid; place-items: center; }
  .circle.dashed { background: none; outline: 2px dashed var(--b-track); outline-offset: -2px; }
  .dot { position: absolute; top: 3px; right: 3px; width: 14px; height: 14px; border-radius: 50%; border: 3px solid var(--low); }
  .node b { font-size: 12.5px; font-weight: 500; white-space: nowrap; overflow: hidden; max-width: 100%; }
  .pc .node b { font-size: 15.5px; }
  .node b.dim { color: var(--text2); }
  .node small { font-size: 12.5px; color: var(--text2); white-space: nowrap; overflow: hidden; max-width: 100%; }
  .card { background: var(--surface); border-radius: 20px; padding: 16px; display: flex; flex-direction: column; gap: 12px; }
  .ctop { display: flex; align-items: center; gap: 12px; }
  .ctop b { flex: 1; font-size: 15.5px; font-weight: 600; }
  .chip { border-radius: 12px; padding: 4px 10px; font-size: 12.5px; font-weight: 500; }
  .fact { display: flex; gap: 16px; font-size: 14px; }
  .fact span:first-child { color: var(--text2); }
  .fact span:last-child { flex: 1; text-align: right; }
  .hint { text-align: center; font-size: 12.5px; color: var(--text2); }
  .sec { background: var(--low); border-radius: 20px; padding: 6px 0; display: flex; flex-direction: column; }
  .srow { display: flex; align-items: center; gap: 14px; min-height: 64px; padding: 10px 16px; text-align: left; width: 100%; }
  button.srow:hover { background: var(--surface); }
  .sic { width: 40px; height: 40px; border-radius: 50%; background: var(--surface); display: grid; place-items: center; flex: none; }
  .st { flex: 1; display: flex; flex-direction: column; gap: 2px; min-width: 0; }
  .st b { font-size: 15.5px; font-weight: 500; }
  .st small { font-size: 12.5px; color: var(--text2); }
  label.srow { cursor: pointer; }
  .revoke { color: var(--gone); font-weight: 500; font-size: 14px; padding: 10px 14px; border-radius: 999px; flex: none; }
  .revoke:hover { background: var(--surface); }
  .revdlg p { color: var(--text2); font-size: 14px; margin: 0 0 8px; }
  .revdlg .btns button { padding: 10px 16px; border-radius: 999px; font-weight: 500; font-size: 14px; }
  .keep { color: var(--icon); }
  .keep:hover { background: var(--high); }
  .danger { background: var(--gone); color: #fff; }
  label.srow:hover { background: var(--surface); }
  .switch { appearance: none; width: 52px; height: 32px; border-radius: 16px; background: var(--high); border: 2px solid var(--stale); position: relative; cursor: pointer; flex: none; transition: background .15s; }
  .switch::after { content: ''; position: absolute; top: 6px; left: 6px; width: 16px; height: 16px; border-radius: 50%; background: var(--stale); transition: all .15s; }
  .switch:checked { background: var(--icon); border-color: var(--icon); }
  .switch:checked::after { left: 24px; top: 2px; width: 24px; height: 24px; background: var(--on-primary); }
  .rates { display: flex; padding: 0 16px 14px 70px; }
  .rv { flex: none; font-weight: 600; }
  dialog { margin: auto; border: 0; color: var(--text); background: var(--surface); padding: 20px 22px; width: min(440px, 92vw); max-height: 80vh; border-radius: 28px; }
  dialog::backdrop { background: rgb(0 0 0 / .55); }
  dialog h3 { font-size: 22px; font-weight: 600; margin-bottom: 8px; }
  .voices { display: flex; flex-direction: column; max-height: 50vh; overflow-y: auto; }
  .radio { display: flex; align-items: center; gap: 12px; padding: 10px 4px; cursor: pointer; font-size: 15px; }
  .radio input { width: 20px; height: 20px; accent-color: var(--primary); margin: 0; }
  .btns { display: flex; justify-content: flex-end; gap: 8px; margin-top: 12px; }
  .link { color: var(--icon); padding: 10px 14px; border-radius: 20px; font-weight: 500; }
  .link:hover { background: var(--high); }
  /* Le impostazioni nella forma della v3 (mockup approvato da Franz il 30/10 alle 19:25, compito app-menu-v3-30-10). */
  .settings { gap: 8px; padding: 0 12px 24px; }
  .gh { margin: 12px 0 2px; gap: 8px; font: 700 18px/1.2 var(--display); letter-spacing: 0; color: var(--tx); }
  .gh { width: 100%; text-align: left; align-items: center; }
  /* Area di tocco allargata dentro il margine sopra, senza cambiare l'aspetto (app-bug-notte-03-11); 48 dp pieni chiederebbero spaziature nuove. */
  button.gh { position: relative; } button.gh::after { content: ''; position: absolute; inset: -10px 0 -2px; }
  .gtog { transition: transform 200ms cubic-bezier(0.23, 1, 0.32, 1); }
  .gtog.up { transform: rotate(180deg); }
  @media (prefers-reduced-motion: reduce) { .gtog { transition: none; } }
  .fold { display: grid; grid-template-columns: minmax(0, 1fr); grid-template-rows: 1fr; }
  .foldin { min-height: 0; display: flex; flex-direction: column; gap: inherit; }
  .foldin > :global(*) { flex-shrink: 0; }
  .grt { margin-left: auto; font: 400 14px var(--sans); color: var(--tx2); }
  .gtog { flex: none; color: var(--tx3); }
  .gic { width: 52px; display: flex; justify-content: center; color: var(--tx2); flex: none; }
  .sec { background: var(--s1); border: 1px solid var(--line); border-radius: 14px; padding: 0; overflow: hidden; }
  .srow { gap: 8px; min-height: 58px; padding: 9px 12px 9px 0; border-top: 1px solid var(--line); }
  .sec.plain { background: none; border: 0; }
  .srow:first-child { border-top: 0; }
  button.srow:hover, label.srow:hover { background: var(--s2); }
  .sic { width: 52px; height: auto; background: none; border-radius: 0; }
  .st b { font: 600 17px/1.2 var(--display); }
  .st small { font-size: 14px; line-height: 1.3; color: var(--tx2); }
  .revoke { min-height: 38px; padding: 0 16px; background: var(--s3); color: var(--tx); font: 600 15px var(--display); border-radius: 19px; }
  .revoke:hover { background: var(--s3); }
</style>
