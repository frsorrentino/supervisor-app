package it.pixelbox.cmwatch.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.material.icons.rounded.Close
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.android.resources.Keyboard
import com.android.resources.KeyboardState
import com.android.resources.ScreenOrientation
import it.pixelbox.cmwatch.contract.*
import it.pixelbox.cmwatch.mobile.ui.*
import it.pixelbox.cmwatch.rules.ChatFeed
import it.pixelbox.cmwatch.rules.DiffRules
import it.pixelbox.cmwatch.rules.DayBars
import it.pixelbox.cmwatch.rules.MasterSheet
import it.pixelbox.cmwatch.rules.PhoneOverview
import it.pixelbox.cmwatch.rules.QuotaHistory
import it.pixelbox.cmwatch.rules.Summary
import it.pixelbox.cmwatch.rules.Tablet
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.time.ZoneId

/**
 * Il tablet (piano 04/10, mockup in docs/mockup/2026-10-04-tablet/): la plancia a 1440×900 dp in orizzontale, la stessa con
 * il carattere grande, e una finestra da 1000 dp senza ispettore. Solo i dati demo della fixture: il repo è pubblico.
 */
class TabletShellTest {
    // I golden con l'anello e i grafici della quota escono in due versioni a seconda della macchina della CI, diverse solo
    // nell'antialiasing (0,03-0,05% dei pixel, 27/11): la tolleranza dello 0,1% le accetta tutte e due.
    @get:Rule val paparazzi = Paparazzi(deviceConfig = TABLET, theme = "android:Theme.Material.NoActionBar", maxPercentDifference = 0.1)

    private val base = ContractJson.decodeState(File("../contract/state-1-question.json").readText())
    private val ts = base.ts
    private val zone = ZoneId.systemDefault()
    private val master = base.sessions.first { it.state == SessionState.IDLE }.copy(
        id = "demo-master", name = "master", project = "personal/master", question = null, context = 31, since = ts - 18 * 60,
        outcome = Outcome("Tablet plan written", "Tablet plan written and handed to atlas-shop", ts - 18 * 60),
    )
    private val st = base.copy(
        sessions = base.sessions.map {
            if (it.name == "atlas-shop") it.copy(tool = "Bash", toolNote = "Run the checkout tests", context = 61, turnStarted = ts - 6 * 60, since = ts - (5 * 3600 + 12 * 60)) else it
        } + master,
        quota = base.quota + ("personal" to base.quota.getValue("personal").copy(h5 = 9, w7 = 24, resetH5 = ts + 2 * 3600 + 40 * 60)),
    )
    private val selected = st.sessions.first { it.name == "atlas-shop" }
    private val none = SheetActions({}, {}, { _, _ -> }, {}, {}, {}, {}, {}, {})

    private val samples = mapOf(
        "personal" to listOf(
            QuotaHistory.Sample(ts - 2 * 3600, 2), QuotaHistory.Sample(ts - 3600, 4), QuotaHistory.Sample(ts - 1800, 6), QuotaHistory.Sample(ts, 9),
        ),
    )

    private val timeline = TimelinePage(
        since = ts - 6 * 3600,
        sessions = listOf(
            TimelineSession("atlas-shop", live = true, project = "personal/atlas-shop", events = listOf(
                TimelineEvent(ts - 110 * 60, "commit", "fix the cart totals", ref = "4be1c2a"),
                TimelineEvent(ts - 95 * 60, "prompt", "ok, run the checkout tests", ref = "phone"),
                TimelineEvent(ts - 80 * 60, "test", "checkout suite", ok = true, ref = "48 passed"),
                TimelineEvent(ts - 62 * 60, "commit", "tag the release candidate", ref = "91d0e7f"),
                TimelineEvent(ts - 40 * 60, "test", "payment suite", ok = false, ref = "2 failed"),
                TimelineEvent(ts - 25 * 60, "outcome", "release candidate tagged, payments to fix"),
                TimelineEvent(ts - 8 * 60, "prompt", "yes, fix the payments", ref = "phone"),
            )),
        ),
    )

    private val feed = ChatFeed.merge(
        listOf(
            TranscriptEntry("u1.0", "user", text = "Tag the release candidate and run the checkout tests", at = ts - 70 * 60, origin = "phone"),
            TranscriptEntry("a1.0", "assistant", text = "I'll run the checkout suite first.", at = ts - 69 * 60),
            TranscriptEntry("a1.1", "tool", text = "./gradlew checkoutTest", at = ts - 68 * 60, tool = "Bash", note = "Run the checkout tests"),
            TranscriptEntry("a1.2", "assistant", text = "Checkout suite green: 48 passed. The release candidate is tagged as 2.4.0-rc1; the payment suite still has two failures in the refund path.\n\nEsito: release candidate tagged, payments to fix", at = ts - 25 * 60, turn = TranscriptTurn(ts - 70 * 60, ts - 25 * 60, 52_000, 1_900)),
            TranscriptEntry("u2.0", "user", text = "yes, fix the payments", at = ts - 8 * 60, origin = "phone"),
            TranscriptEntry("a2.0", "assistant", text = "Looking at the refund path now.", at = ts - 7 * 60),
            TranscriptEntry("a2.1", "tool", text = "./gradlew paymentTest", at = ts - 6 * 60, tool = "Bash", note = "Run the checkout tests"),
        ),
        emptyList(),
    )

    private fun shortFeed(name: String) = ChatFeed.merge(
        when (name) {
            "master" -> listOf(
                TranscriptEntry("m1", "user", text = "I'd like to see the tablet version of the app", at = ts - 40 * 60, origin = "phone"),
                TranscriptEntry("m2", "assistant", text = "Tablet plan written and handed to atlas-shop: board first, then the columns.", at = ts - 18 * 60),
            )
            else -> listOf(
                TranscriptEntry("l1", "user", text = "Prepare the deploy of 2.4 and wait for my ok", at = ts - 20 * 60, origin = "pc"),
                TranscriptEntry("l2", "assistant", text = "The build is ready and the migration notes are checked. I'm waiting for the client's ok before the deploy.", at = ts - 6 * 60),
            )
        },
        emptyList(),
    )

    private val agenda = AgendaPage(listOf(
        AgendaRow("aperto", "agenzia", "franz", "Confirm the 6 client ids with a candidate", ".claude/to-decide-client-id.md"),
        AgendaRow("aperto", "personale", "franz", "Renew the domain of the docs site", "orbit-docs"),
        AgendaRow("aperto", "personale", "claude", "Move the docs site to the new host", "orbit-docs"),
        AgendaRow("aperto", "agenzia", "terzi", "Client answer on the domain", ""),
        AgendaRow("fatto", "postazione", "nessuno", "Backups of the workstation every night", "crontab"),
    ), owner = "franz")
    private val today = listOf(7 to 2, 8 to 5, 9 to 9, 10 to 7, 11 to 4, 12 to 3, 13 to 6, 14 to 8, 15 to 11, 16 to 6).map { (h, c) -> DayBars.Bar(h, c) } +
        (0..6).map { DayBars.Bar(it, 0) }

    /**
     * La vista unica (Franz, 04/10 16:36): la home del telefono di lato, le colonne, i dettagli se accesi. Con `sheet` la home sta a destra
     * e ha sopra il foglio della master a quella misura, senza ⇄ (app-posizioni-sistema-27-11 gruppo 6).
     */
    @Composable
    private fun desk(cols: List<String>, shares: List<Int>, homeRight: Boolean = false, details: Boolean = false, changes: Boolean = false, swap: Boolean = false, strips: Boolean = false, day: Boolean = false, sheet: MasterSheet.Stop? = null, override: (@Composable () -> Unit)? = null) = CmPhoneTheme(still = true, day = day) {
        val summary = Summary.build(st, emptyList(), emptyList(), ts, zone, emptySet())
        val rows = Tablet.groups(summary).flatMap { it.second }
        val rings = PhoneOverview.build(st, emptyList(), samples, ts, zone, stale = false).rings
        val list: @Composable () -> Unit = {
            SummaryList(summary, {}, { _, _ -> }, { _, _ -> }, {}, {}, now = ts, showLavori = cols.isNotEmpty(), showUsage = cols.isNotEmpty(), footer = if (cols.isEmpty()) null else ({
                androidx.compose.foundation.layout.Column(
                    androidx.compose.ui.Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
                ) { rings.forEach { TabletQuotaPanel(it, ts) } }
            }))
        }
        TabletDesk(
            // Senza la master la lista della home sfuma in fondo, come in MainActivity; col foglio sfuma la sua (SessionSheet).
            home = { if (sheet != null) masterSheet(sheet) { _, _ -> list() } else androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize().homeFadeEnd()) { list() } },
            homeRight = homeRight || sheet != null, onHomeSide = if (sheet != null) null else ({}), columns = cols, shares = shares, onSwap = { _, _ -> }, onShares = {},
            strip = if (strips) ({ name, open -> DeskStrip(rows.first { it.session.name == name }.session, name, open) {} }) else null,
            column = { name, drag ->
                val r = rows.first { it.session.name == name }
                SessionSheet(
                    r.session, ts, emptyList(), 120, if (changes) none.copy(changes = { DiffRules.Load.Failed(DiffRules.Why.DOWN) }) else none,
                    ops = st.ops, canAttach = true, header = true, choices = st.choices,
                    feed = if (name == selected.name) feed else shortFeed(name),
                    appBar = { TabletColumnHeader(r, ts, onClose = {}, drag = drag) },
                    changesShown = if (changes && name == selected.name) DiffRules.Load.Ok(ContractJson.decodeChanges(File("../contract/changes-sample.json").readText())) else null,
                )
            },
            // Variante B (Franz, 09/10 16:17): senza colonne il cruscotto, Recap e Utilizzo larghi.
            empty = {
                TabletDashboard(
                    recap = {
                        it.pixelbox.cmwatch.mobile.ui.LavoriScreen(
                            st, agenda, emptyList(), ts, {}, { _, _, _ -> }, {}, {}, {}, {}, {}, {}, {},
                            header = it.pixelbox.cmwatch.mobile.ui.LavoriHeader.DESK, today = java.time.LocalDate.of(2026, 10, 9), zone = zone,
                        )
                    },
                    usage = { rings.forEach { TabletQuotaPanel(it, ts) }; TodayPanel(today) },
                )
            },
            inspector = if (details) ({ TabletInspector(Tablet.inspect(selected, timeline, ts, zone), st.quota[selected.account]?.h5, loading = false) }) else null,
            swap = if (swap) SwapPills(cols, {}, {}) else null,
            override = override,
        )
    }

    private val menu = MenuActions(null, "", false, {}, {}, {}, {}, {})

    /**
     * Il foglio della master sul tablet (app-posizioni-sistema-27-11 gruppo 6), lo stesso del telefono: la riga della master col suo stato e
     * ▶ in testa, il campo sotto, la conversazione fra i due da metà in su. Sopra la home della colonna con la testata della home; sopra la
     * plancia senza testata, con la pagina trasparente fuori dal foglio e al posto della home una lista vuota, come in MainActivity.
     */
    @Composable
    private fun masterSheet(stop: MasterSheet.Stop, over: Boolean = false, home: @Composable androidx.compose.foundation.layout.ColumnScope.((String) -> Unit, (String) -> Unit) -> Unit) {
        val m = st.sessions.first { it.name == "master" }
        val feed = shortFeed("master")
        val entries = feed.mapNotNull { (it as? ChatFeed.Item.Claude)?.entry }
        val sheet: @Composable () -> Unit = {
            SessionSheet(
                m, ts, emptyList(), 120, none, ops = st.ops, canAttach = true, choices = st.choices,
                home = home, homeOpen = stop == MasterSheet.Stop.ROW, sheetAt = stop,
                appBar = if (over) null else ({ PageHeader(null, st.sessions, 3, ts, {}, {}, menu) }),
                dock = { MasterSheetHead(m, it.pixelbox.cmwatch.rules.MasterHome.hero(entries, m), {}, closed = stop == MasterSheet.Stop.ROW) },
                feed = feed,
            )
        }
        if (over) androidx.compose.runtime.CompositionLocalProvider(LocalPageBg provides androidx.compose.ui.graphics.Color.Transparent) { sheet() } else sheet()
    }

    // La home a sinistra e due colonne, la prima larga due terzi (8 dodicesimi).
    @Test fun tabletDesk() = paparazzi.snapshot { desk(listOf("atlas-shop", "ledger-api"), listOf(8, 4)) }
    // app-superfici-plancia-07-11: un solo fondo su tutta la tela e il pannello della sessione come le schede, anche di giorno.
    @Test fun tabletDeskDay() = paparazzi.snapshot { desk(listOf("atlas-shop", "ledger-api"), listOf(8, 4), day = true) }
    @org.junit.After fun night() { it.pixelbox.cmwatch.mobile.ui.V3.day = false }
    // app-scheda-ti-aspetta-07-11: la scheda «Ti aspetta» nella colonna di destra, la carta e «Da dove viene» affiancate (mockup del 07/11 21:04).
    @Test fun tabletTiAspetta() {
        val fake = it.pixelbox.cmwatch.transport.FakeTransport(load = { File("../contract/$it.json").readText() })
        val all = ContractJson.decodeWaits(fake.sampleText("attese")).items
        val chat = all.first { w -> w.type == "chat" }
        val one = ContractJson.decodeWait(fake.sampleResult("attesa", "wd2f87e85e2").second)
        paparazzi.snapshot { desk(emptyList(), emptyList(), override = {
            it.pixelbox.cmwatch.mobile.ui.TiAspettaColumn {
                it.pixelbox.cmwatch.mobile.ui.TiAspettaPage(it.pixelbox.cmwatch.rules.TiAspetta.pageOf(chat.copy(msg = one.msg), all), chat.at + 300, wide = true, onBack = {}, onJump = {}, onOther = {}) {
                    it.pixelbox.cmwatch.mobile.ui.WaitCardBody(chat) { _, _ -> }
                }
            }
        }) }
    }

    // La home a destra (un clic su ⇄), i dettagli dall'altro lato, due colonne uguali.
    @Test fun tabletDeskHomeRightDetails() = paparazzi.snapshot { desk(listOf("atlas-shop", "ledger-api"), listOf(6, 6), homeRight = true, details = true) }

    // Carattere grande, tre colonne uguali.
    @Test fun tabletDeskLargeFont() {
        paparazzi.unsafeUpdateConfig(deviceConfig = TABLET.copy(fontScale = 1.5f))
        paparazzi.snapshot { desk(listOf("atlas-shop", "ledger-api", "master"), listOf(4, 4, 4)) }
    }

    // Nessuna colonna ancora: l'invito a toccare una sessione nella home.
    @Test fun tabletDeskEmpty() = paparazzi.snapshot { desk(emptyList(), emptyList()) }
    /**
     * La plancia senza sessioni aperte come la PWA larga (app-tablet-come-pwa-03-11): le colonne per categoria con la cifra in testa.
     * app-colonne-master-aperta-02-12 (Franz 02/12 18:34): la master è l'ultima colonna, il suo foglio la riempie all'intera; le colonne della
     * home sono quante ne stanno con lei a 360 dp l'una (Plancia.withMaster), le altre categorie scendono in fondo all'ultima. Prima era il
     * foglio sopra le colonne, a destra, e copriva la terza.
     */
    @Composable
    private fun plancia(width: Int = 1440) = CmPhoneTheme(still = true) {
        val summary = Summary.build(st, emptyList(), emptyList(), ts, zone, emptySet())
        val head = it.pixelbox.cmwatch.rules.Kpi.head(st, null, ts, zone)
        Plancia(
            // Come MainActivity (app-home-sessioni-a-se-08-11): Sessioni, Dalla master, Lavori in una colonna sua, Risorse; con la master a
            // 1440 e a 1280 dp due colonne e lei.
            width, listOf("sessions", "you", "work", "tools"), head = {},
            column = { parts ->
                SummaryList(summary, {}, { _, _ -> }, { _, _ -> }, {}, {}, parts = parts, now = ts, kpiState = st,
                    partHead = { p -> DeskHead(if (p == "sessions") "work" else p, head, st, ts, open = summary.open.takeIf { p == "sessions" }, master = (0 to 0).takeIf { p == "you" }, progress = 0.takeIf { p == "work" }) {} },
                    partFoot = { p ->
                        androidx.compose.foundation.layout.Column {
                            if (p == "tools") DeskTools(st) {}
                        }
                    },
                )
            },
            sheet = { masterSheet(MasterSheet.Stop.FULL, over = true) { _, _ -> androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize()) } },
        )
    }
    /**
     * A 1440 dp la colonna delle sessioni, Dalla master con Lavori e Risorse sotto, e la master (app-colonne-master-aperta-02-12): il nome di
     * ogni sessione resta su una riga, come nelle altre viste (app-home-sessioni-a-se-08-11: prima «ledger-api» andava a capo a metà).
     */
    @Test fun planciaEmpty() {
        val lines = mutableMapOf<String, Int>()
        paparazzi.snapshot { androidx.compose.runtime.CompositionLocalProvider(LocalNameLines provides { n, c -> lines[n] = c }) { plancia() } }
        org.junit.Assert.assertTrue(lines.keys.containsAll(listOf("ledger-api", "atlas-shop", "field-notes")))
        org.junit.Assert.assertEquals(lines.keys.associateWith { 1 }, lines)
    }

    // + e › accanto alle sessioni della home che non sono in colonna; il filo bianco su quella già aperta (atlas-shop).
    @Test fun deskSwapPills() = paparazzi.snapshot { desk(listOf("atlas-shop"), listOf(12), swap = true) }

    // app-colonne-strette-05-11 (scelta A): a 1280 dp, accanto alla home da 400, stanno due colonne leggibili; la terza è una striscia col
    // pallino, il nome in verticale e la X (app-posizioni-sistema-27-11 gruppo 6: prima le stringeva la master larga di lato).
    @Test fun deskStrips() {
        paparazzi.unsafeUpdateConfig(deviceConfig = TABLET.copy(screenWidth = 2560))
        paparazzi.snapshot { desk(listOf("atlas-shop", "ledger-api", "field-notes"), listOf(4, 4, 4), strips = true) }
    }

    // app-posizioni-sistema-27-11 gruppo 6: con le sessioni aperte la master è il foglio sopra la colonna della home, a destra e larga quanto
    // lei; a metà la home sopra resta da toccare, le colonne a sinistra non si spostano.
    @Test fun deskSheetHalf() = paparazzi.snapshot { desk(listOf("atlas-shop", "ledger-api"), listOf(6, 6), sheet = MasterSheet.Stop.HALF) }

    // app-colonne-master-aperta-02-12 (Franz 02/12 18:34, «da correggere le colonne con master aperta e home»): a 1280 dp, come il suo tablet,
    // la master è la terza colonna e non copre più niente; la terza categoria scende sotto la seconda.
    @Test fun planciaMasterOpen() {
        paparazzi.unsafeUpdateConfig(deviceConfig = TABLET.copy(screenWidth = 2560))
        paparazzi.snapshot { plancia(1280) }
    }

    // Contratto 1.72: la vista «Modifiche» si apre nella colonna della sessione; la home e l'altra colonna restano.
    @Test fun tabletDeskChanges() = paparazzi.snapshot { desk(listOf("atlas-shop", "ledger-api"), listOf(6, 6), changes = true) }

    // La barra del titolo nostra sul Pixel Tablet in finestra (Franz, 05/10 11:21): schede delle colonne, quota a destra, i
    // tasti di sistema lasciati liberi (qui 140 dp a destra, come quelli di Android).
    @Test fun captionBar() = paparazzi.snapshot {
        CmPhoneTheme(still = true) {
            androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.background(it.pixelbox.cmwatch.mobile.ui.V3.Bg)) {
                androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxWidth().height(40.dp)) {
                    it.pixelbox.cmwatch.mobile.ui.CaptionStrip(androidx.compose.ui.Modifier.padding(end = 140.dp)) {
                        st.sessions.take(2).forEach { ses -> it.pixelbox.cmwatch.mobile.ui.CaptionTab(ses, onFocus = {}, onClose = {}) }
                        androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.weight(1f))
                        androidx.compose.material3.Text("personale · 5h 11%", style = it.pixelbox.cmwatch.mobile.ui.MonoSmall)
                    }
                }
            }
        }
    }

    companion object {
        /** Tablet in orizzontale, 1440×900 dp. */
        val TABLET = DeviceConfig.PIXEL_5.copy(
            screenWidth = 2880, screenHeight = 1800, xdpi = 320, ydpi = 320, density = Density.XHIGH,
            orientation = ScreenOrientation.LANDSCAPE, locale = "it",
            // Con la tastiera fisica, come il Chromebook: Invio manda. Il promemoria «Invio manda» nel campo non c'è più (app-posizioni-sistema-27-11
            // gruppo 3).
            keyboard = Keyboard.QWERTY, keyboardState = KeyboardState.EXPOSED,
        )
    }
}
