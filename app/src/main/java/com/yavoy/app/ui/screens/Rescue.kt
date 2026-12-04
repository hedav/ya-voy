package com.yavoy.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yavoy.app.R
import com.yavoy.app.data.PlanLogic
import com.yavoy.app.ui.AppViewModel
import com.yavoy.app.ui.components.BigButton
import com.yavoy.app.ui.components.OverlayScaffold
import com.yavoy.app.ui.components.SectionTitle
import com.yavoy.app.ui.components.SoftButton
import com.yavoy.app.ui.components.SoftCard
import com.yavoy.app.ui.theme.LocalReduceMotion
import kotlinx.coroutines.delay

private enum class Phase { MENU, BREATHE }

@Composable
fun RescueScreen(vm: AppViewModel, onClose: () -> Unit) {
    val d = vm.data
    var phase by rememberSaveable { mutableStateOf(Phase.MENU) }
    var minutes by rememberSaveable { mutableIntStateOf(if (vm.week >= 4 && d.timerMinutes < 20) 20 else d.timerMinutes) }
    val phrases = stringArrayResource(R.array.compassion)
    val phrase = rememberSaveable { phrases.random() }
    val running = d.timerEnd > 0

    fun close() { vm.clearTimerFinished(); onClose() }
    BackHandler { if (phase == Phase.BREATHE) phase = Phase.MENU else close() }

    when {
        vm.timerJustFinished -> OverlayScaffold(
            title = stringResource(R.string.app_name), onBack = { close() },
            bottom = {
                BigButton(stringResource(R.string.timer_more), { vm.clearTimerFinished(); vm.startTimer(minutes) })
                SoftButton(stringResource(R.string.timer_rest), { close() })
            },
        ) {
            Text(stringResource(R.string.timer_done_title), style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
            Text(stringResource(R.string.timer_done_body), style = MaterialTheme.typography.bodyLarge)
        }

        running -> TimerRunning(vm, onClose = { close() })

        phase == Phase.BREATHE -> Breathing(
            onDone = { phase = Phase.MENU; vm.startTimer(minutes) },
            onBack = { phase = Phase.MENU },
        )

        else -> OverlayScaffold(
            title = stringResource(R.string.app_name), onBack = { close() },
            bottom = {
                BigButton(stringResource(R.string.rescue_start, minutes), { vm.startTimer(minutes) })
                SoftButton(stringResource(R.string.rescue_breathe), { phase = Phase.BREATHE })
            },
        ) {
            Text(phrase, style = MaterialTheme.typography.headlineSmall)
            SoftCard(color = MaterialTheme.colorScheme.primaryContainer) {
                SectionTitle(stringResource(R.string.rescue_rule_title))
                Text(vm.rule(), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            val balanced = PlanLogic.balancedThoughts(d)
            if (balanced.isNotEmpty()) SoftCard {
                SectionTitle(stringResource(R.string.rescue_balanced_title))
                balanced.take(5).forEach { Text("“$it”", style = MaterialTheme.typography.bodyLarge) }
            }
            SectionTitle(stringResource(R.string.rescue_minutes_title))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(5, 10, 20).forEach { m ->
                    FilterChip(
                        selected = minutes == m,
                        onClick = { minutes = m },
                        label = { Text(stringResource(R.string.rescue_minutes, m), style = MaterialTheme.typography.titleMedium) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primaryContainer),
                    )
                }
            }
        }
    }
}

@Composable
private fun TimerRunning(vm: AppViewModel, onClose: () -> Unit) {
    val end = vm.data.timerEnd
    val total = vm.data.timerStartedMinutes.coerceAtLeast(1) * 60_000L
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(end) {
        while (System.currentTimeMillis() < end) { now = System.currentTimeMillis(); delay(500) }
        vm.checkTimer()
    }
    // Pantalla encendida mientras corre.
    val view = LocalView.current
    DisposableEffect(Unit) { view.keepScreenOn = true; onDispose { view.keepScreenOn = false } }

    val left = ((end - now).coerceAtLeast(0) + 999) / 1000
    val text = "%d:%02d".format(left / 60, left % 60)
    OverlayScaffold(
        title = stringResource(R.string.timer_running), onBack = onClose,
        bottom = { SoftButton(stringResource(R.string.timer_stop), { vm.stopTimer(); onClose() }) },
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = { 1f - (end - now).coerceAtLeast(0).toFloat() / total },
                modifier = Modifier.size(260.dp),
                strokeWidth = 14.dp,
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.primaryContainer,
            )
            Text(text, style = MaterialTheme.typography.displaySmall)
        }
        Text(vm.rule(), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

/** 1 minuto de respiración lenta: inhala 4 s, exhala 6 s (6 respiraciones). */
@Composable
private fun Breathing(onDone: () -> Unit, onBack: () -> Unit) {
    val reduce = LocalReduceMotion.current
    val size = remember { Animatable(0.55f) }
    var inhale by remember { mutableStateOf(true) }
    var secondsLeft by remember { mutableIntStateOf(60) }
    LaunchedEffect(Unit) {
        val start = System.currentTimeMillis()
        while (System.currentTimeMillis() - start < 60_000) {
            inhale = true
            if (reduce) delay(4000) else size.animateTo(1f, tween(4000, easing = LinearEasing))
            inhale = false
            if (reduce) delay(6000) else size.animateTo(0.55f, tween(6000, easing = LinearEasing))
        }
        onDone()
    }
    LaunchedEffect(Unit) { while (secondsLeft > 0) { delay(1000); secondsLeft-- } }

    OverlayScaffold(
        title = stringResource(R.string.breath_title), onBack = onBack,
        bottom = { SoftButton(stringResource(R.string.breath_skip), onDone) },
    ) {
        Box(Modifier.fillMaxWidth().size(300.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(280.dp).scale(size.value)
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            )
            Text(
                stringResource(if (inhale) R.string.breath_in else R.string.breath_out),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        Text(
            stringResource(R.string.breath_left, secondsLeft),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
