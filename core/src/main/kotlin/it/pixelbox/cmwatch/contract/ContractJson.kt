package it.pixelbox.cmwatch.contract

import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

object ContractJson {
    val json = Json { ignoreUnknownKeys = true; explicitNulls = true; encodeDefaults = true }
    fun decodeState(raw: String): State = json.decodeFromString(State.serializer(), raw)
    fun decodeEvents(raw: String): List<Event> = json.decodeFromString(ListSerializer(Event.serializer()), raw)
    fun encode(cmd: Cmd): String = json.encodeToString(Cmd.serializer(), cmd)
    fun decodeResult(raw: String): CmdResult = json.decodeFromString(CmdResult.serializer(), raw)
    /** Contratto 1.22: il `text` di un risultato `transcript` è a sua volta JSON. */
    fun decodeTranscript(raw: String): TranscriptPage = json.decodeFromString(TranscriptPage.serializer(), raw)
    /** Contratto 1.72: il `text` dell'op `changes` (la vista «Modifiche») e quello dell'op `diff` (un passaggio intero). */
    fun decodeChanges(raw: String): ChangesView = json.decodeFromString(ChangesView.serializer(), raw)
    fun decodeDiff(raw: String): StepDiff = json.decodeFromString(StepDiff.serializer(), raw)
    /** Contratto 1.198: il `text` dell'op `notes` e quello di `note_put` e `note_delete`. */
    fun decodeNotes(raw: String): NotesPage = json.decodeFromString(NotesPage.serializer(), raw)
    fun decodeNoteAck(raw: String): NoteAck = json.decodeFromString(NoteAck.serializer(), raw)
    /** Contratto 1.44: il rapporto della notte, il `text` dell'op `night`. */
    fun decodeSeguiti(raw: String): SeguitiPage = json.decodeFromString(SeguitiPage.serializer(), raw)
    fun decodeConti(raw: String): ContiPage = json.decodeFromString(ContiPage.serializer(), raw)
    /** Contratto 1.153: la risposta dell'op `favicon`. */
    fun decodeFavicon(raw: String): FaviconImage = json.decodeFromString(FaviconImage.serializer(), raw)
    fun decodeResults(raw: String): ResultsPage = json.decodeFromString(ResultsPage.serializer(), raw)
    /** Op `works`: i lavori di una sessione (app-lavori-per-aree-27-12). */
    fun decodeWorks(raw: String): WorksPage = json.decodeFromString(WorksPage.serializer(), raw)
    /** Op `works_all`: i lavori di tutte le sessioni (app-lavori-insieme-28-12). */
    fun decodeWorksAll(raw: String): WorksAll = json.decodeFromString(WorksAll.serializer(), raw)
    /** Op `film_words`: le parole di un filmato (app-filma-28-12). */
    fun decodeFilmWords(raw: String): FilmWords = json.decodeFromString(FilmWords.serializer(), raw)
    fun decodePrimaRaccolta(raw: String): PrimaRaccoltaPage = json.decodeFromString(PrimaRaccoltaPage.serializer(), raw)
    fun decodeProve(raw: String): ProvePage = json.decodeFromString(ProvePage.serializer(), raw)
    fun decodeDecisions(raw: String): DecisionsPage = json.decodeFromString(DecisionsPage.serializer(), raw)
    /** Contratto 1.130: `attese` (la pagina) e `attesa` (una voce con `msg`). */
    fun decodeWaits(raw: String): WaitsPage = json.decodeFromString(WaitsPage.serializer(), raw)
    fun decodeWait(raw: String): WaitItem = json.decodeFromString(WaitItem.serializer(), raw)
    /** Contratto 1.132: l'op `monitors`, senza arg l'elenco e con arg una scheda. */
    fun decodeMonitors(raw: String): MonitorsPage = json.decodeFromString(MonitorsPage.serializer(), raw)
    fun decodeMonitor(raw: String): MonitorCard = json.decodeFromString(MonitorCard.serializer(), raw)
    fun decodeNightReport(raw: String): NightReport = json.decodeFromString(NightReport.serializer(), raw)
    /** Contratto 1.74: il `text` dell'op `nights`, i rapporti salvati. */
    fun decodeNights(raw: String): NightList = json.decodeFromString(NightList.serializer(), raw)
    fun decodeAgenda(raw: String): AgendaPage = json.decodeFromString(AgendaPage.serializer(), raw)
    fun decodeAgendaSet(raw: String): AgendaSetResult = json.decodeFromString(AgendaSetResult.serializer(), raw)
    /** Contratto 1.77: il `text` di un `done` riuscito. */
    fun decodeDone(raw: String): DonePage = json.decodeFromString(DonePage.serializer(), raw)
    fun decodeProjects(raw: String): ProjectsPage = json.decodeFromString(ProjectsPage.serializer(), raw)
    fun decodeSearch(raw: String): SearchPage = json.decodeFromString(SearchPage.serializer(), raw)
    fun decodeTimeline(raw: String): TimelinePage = json.decodeFromString(TimelinePage.serializer(), raw)
    fun decodePlugins(raw: String): PluginsPage = json.decodeFromString(PluginsPage.serializer(), raw)
    /** Contratto 1.96: il `text` di un `kpi` riuscito. */
    fun decodeKpi(raw: String): KpiData = json.decodeFromString(KpiData.serializer(), raw)
    /** Contratto 1.158: la risposta dell'op `subagents` (`{"subagents": {...}}` o `{"subagents": null}`). */
    fun decodeSubagents(raw: String): Subagents? = json.decodeFromString(SubagentsAnswer.serializer(), raw).subagents
    fun decodePairAdd(raw: String): PairAddInvite =
        json.decodeFromString(PairAddOffer.serializer(), raw).let { PairAddInvite(it.qr?.toString(), it.code, it.exp) }
}
