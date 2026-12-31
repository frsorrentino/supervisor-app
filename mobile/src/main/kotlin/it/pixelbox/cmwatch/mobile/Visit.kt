package it.pixelbox.cmwatch.mobile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleStartEffect
import it.pixelbox.cmwatch.contract.Session
import it.pixelbox.cmwatch.contract.SessionState
import it.pixelbox.cmwatch.data.Snapshot
import it.pixelbox.cmwatch.rules.CloseSplash
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

// app-riapre-chiusa-31-12: la schermata di chiusura solo per chi guarda. Sta fuori da MainActivity.Main, che è al limite dei 64 KB per metodo.

/** La visita in corso: da quando l'app è a schermo, e le sessioni che ci si sono viste vive. */
@Stable
class Visit {
    val watched = CloseSplash.Watched()
    /** Millisecondi; 0 finché l'app non è a schermo. */
    var since by mutableLongStateOf(0L)
}

@Composable
fun rememberVisit(snap: Snapshot): Visit {
    val visit = remember { Visit() }
    LifecycleStartEffect(Unit) {
        visit.since = System.currentTimeMillis(); visit.watched.start(visit.since / 1000)
        onStopOrDispose { visit.watched.stop() }
    }
    LaunchedEffect(visit.since, snap.receivedAt, snap.state) {
        visit.watched.seen(snap.state?.sessions?.filter { it.state != SessionState.GONE }?.map { it.name }.orEmpty(), snap.receivedAt)
    }
    return visit
}

/**
 * La sessione aperta è finita mentre l'app non si vedeva: [onHome] porta alla home, con la card «chiusa alle» se l'ora è nota. Prima si
 * aspetta uno stato di questa visita, perché la copia salvata può non conoscere una sessione nata da poco; senza rete, dieci secondi.
 */
@Composable
fun EndedUnseen(visit: Visit, snap: Snapshot, open: String?, leaving: CloseSplash.Leaving?, skip: Boolean, onHome: (Pair<Session, String>?) -> Unit) {
    var openedAlive by rememberSaveable { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val closing by rememberUpdatedState(leaving)
    val home by rememberUpdatedState(onHome)
    LaunchedEffect(visit.since, snap.receivedAt, snap.state?.sessions, open, skip) {
        if (open == null) { openedAlive = null; return@LaunchedEffect }
        val state = snap.state
        if (visit.since == 0L || state == null || state.guest != null || skip) return@LaunchedEffect
        val s = state.sessions.firstOrNull { it.name == open }
        if (s != null && s.state != SessionState.GONE) { openedAlive = open; return@LaunchedEffect }
        if (!visit.watched.informed(snap.receivedAt)) delay(10_000)
        if (!CloseSplash.goesHome(s, informed = true, watched = visit.watched.has(open, closing), openedAlive = openedAlive == open)) return@LaunchedEffect
        home(s?.let {
            val at = DateTimeFormatter.ofPattern("HH:mm").format(Instant.ofEpochSecond(it.since).atZone(ZoneId.systemDefault()))
            it.copy(question = null) to context.getString(R.string.just_closed_line, at)
        })
    }
}
