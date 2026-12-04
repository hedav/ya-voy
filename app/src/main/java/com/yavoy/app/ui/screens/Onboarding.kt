package com.yavoy.app.ui.screens

import android.app.TimePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.yavoy.app.R
import com.yavoy.app.ui.AppViewModel
import com.yavoy.app.ui.components.BigButton
import com.yavoy.app.ui.components.BigTextField
import com.yavoy.app.ui.components.LinkButton
import com.yavoy.app.ui.components.SoftButton
import com.yavoy.app.ui.theme.LocalReduceMotion

fun hhmm(h: Int, m: Int) = "%d:%02d".format(h, m)

@Composable
fun OnboardingScreen(vm: AppViewModel, onRequestNotifications: () -> Unit) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    var pattern by rememberSaveable { mutableStateOf("") }
    var hour by rememberSaveable { mutableIntStateOf(19) }
    var minute by rememberSaveable { mutableIntStateOf(0) }
    val total = 5
    val ctx = LocalContext.current

    BackHandler(enabled = page > 0) { page-- }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().padding(24.dp)) {
            // Puntos de página
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                repeat(total) { i ->
                    Box(
                        Modifier.size(if (i == page) 24.dp else 8.dp, 8.dp).background(
                            if (i <= page) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                            CircleShape,
                        )
                    )
                }
            }
            val reduce = LocalReduceMotion.current
            AnimatedContent(
                targetState = page,
                transitionSpec = { if (reduce) fadeIn(snap()) togetherWith fadeOut(snap()) else fadeIn() togetherWith fadeOut() },
                modifier = Modifier.weight(1f),
                label = "onboarding",
            ) { p ->
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    when (p) {
                        0 -> InfoPage(Icons.Rounded.Refresh, stringResource(R.string.ob1_title), stringResource(R.string.ob1_body))
                        1 -> InfoPage(Icons.Rounded.Star, stringResource(R.string.ob2_title), stringResource(R.string.ob2_body))
                        2 -> InfoPage(Icons.Rounded.Favorite, stringResource(R.string.ob3_title), stringResource(R.string.ob3_body))
                        3 -> {
                            Title(stringResource(R.string.ob_pattern_title))
                            Text(stringResource(R.string.ob_pattern_body), style = MaterialTheme.typography.bodyLarge)
                            BigTextField(pattern, { pattern = it }, stringResource(R.string.ob_pattern_hint), minLines = 4)
                        }
                        else -> {
                            Bubble(Icons.Rounded.Notifications)
                            Title(stringResource(R.string.ob_reminder_title))
                            Text(stringResource(R.string.ob_reminder_body), style = MaterialTheme.typography.bodyLarge)
                            Text(
                                stringResource(R.string.ob_reminder_time, hhmm(hour, minute)),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            LinkButton(stringResource(R.string.ob_reminder_change)) {
                                TimePickerDialog(ctx, { _, h, m -> hour = h; minute = m }, hour, minute, true).show()
                            }
                        }
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (page) {
                    in 0..2 -> BigButton(stringResource(R.string.next), { page++ })
                    3 -> BigButton(stringResource(R.string.next), { page++ }, enabled = pattern.isNotBlank())
                    else -> {
                        BigButton(stringResource(R.string.ob_reminder_yes), {
                            onRequestNotifications()
                            vm.finishOnboarding(pattern, true, hour, minute)
                        })
                        SoftButton(stringResource(R.string.ob_reminder_no), { vm.finishOnboarding(pattern, false, hour, minute) })
                    }
                }
                if (page in 1..4) LinkButton(stringResource(R.string.previous)) { page-- }
            }
        }
    }
}

private fun <T> snap() = androidx.compose.animation.core.snap<T>()

@Composable
private fun InfoPage(icon: ImageVector, title: String, body: String) {
    Bubble(icon)
    Title(title)
    Text(body, style = MaterialTheme.typography.bodyLarge)
}

@Composable
private fun Title(text: String) =
    Text(text, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })

@Composable
private fun Bubble(icon: ImageVector) {
    Box(
        Modifier.size(88.dp).background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(40.dp))
    }
}
