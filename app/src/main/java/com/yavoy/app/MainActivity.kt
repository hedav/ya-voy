package com.yavoy.app

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.yavoy.app.ui.AppViewModel
import com.yavoy.app.ui.YaVoyApp
import com.yavoy.app.ui.theme.YaVoyTheme

class MainActivity : ComponentActivity() {

    private val vm: AppViewModel by viewModels()

    // Se pide solo cuando la persona dice "Sí, recuérdame" (después de explicarle para qué es).
    private val askNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            YaVoyTheme(vm.data.theme) {
                YaVoyApp(
                    vm = vm,
                    onRequestNotifications = {
                        if (Build.VERSION.SDK_INT >= 33 && !Reminders.canNotify(this)) {
                            askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onShare = { title, text ->
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, title)
                            putExtra(Intent.EXTRA_TEXT, text)
                        }
                        startActivity(Intent.createChooser(send, title))
                    },
                    onOpenAppSettings = {
                        startActivity(
                            Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, packageName)
                        )
                    },
                    onExit = { finish() },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.onResume()
    }
}
