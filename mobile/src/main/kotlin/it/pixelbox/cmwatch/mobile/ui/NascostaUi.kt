package it.pixelbox.cmwatch.mobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.pixelbox.cmwatch.mobile.R

/** app-nascosta-condivisa-28-12: in cima mentre lo schermo è condiviso o registrato. «Mostra» la fa vedere anche a chi guarda. */
@Composable
fun NascostaBand(onMostra: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(V3.WaitFill).heightIn(min = 56.dp).padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 6.dp).testTag("nascosta"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.VisibilityOff, null, tint = V3.Wait, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Text(stringResource(R.string.hidden_band), style = V3.Name, color = V3.Tx, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Text(
            stringResource(R.string.hidden_show), style = TextStyle(fontFamily = V3.Display, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = V3.Bg),
            modifier = Modifier.clip(CircleShape).background(V3.Wait).clickable(role = Role.Button, onClick = onMostra).padding(horizontal = 18.dp, vertical = 12.dp).testTag("nascosta-mostra"),
        )
    }
}

/** La pagina sotto la riga: la barra di stato la occupa la riga, e sotto non si riserva due volte. La pagina non si rifà quando la riga arriva. */
@Composable
fun ConNascosta(nascosta: Boolean, onMostra: () -> Unit, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().background(V3.Bg)) {
        if (nascosta) NascostaBand(onMostra, Modifier.statusBarsPadding().padding(horizontal = 12.dp, vertical = 6.dp))
        Box(Modifier.fillMaxWidth().weight(1f).then(if (nascosta) Modifier.consumeWindowInsets(WindowInsets.statusBars) else Modifier)) { content() }
    }
}
