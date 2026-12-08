package com.prism.music

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.prism.music.ui.navigation.AppRoot
import kotlinx.coroutines.launch
import androidx.lifecycle.lifecycleScope

/**
 * Single-activity Compose app. Requests the music-library permission on
 * first launch and rescans MediaStore whenever it is granted.
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as PrismApp).container

        setContent {
            var hasAudioPermission by remember {
                mutableStateOf(container.musicRepository.hasAudioPermission())
            }
            val permissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions()
            ) { grants ->
                hasAudioPermission = grants.values.any { it }
                if (hasAudioPermission) {
                    lifecycleScope.launch { container.musicRepository.rescan() }
                }
            }

            LaunchedEffect(Unit) {
                if (hasAudioPermission) {
                    container.musicRepository.rescan()
                } else {
                    permissionLauncher.launch(requiredAudioPermissions())
                }
            }

            AppRoot(container = container)
        }
    }

    private fun requiredAudioPermissions(): Array<String> =
        if (Build.VERSION.SDK_INT >= 33) {
            arrayOf(
                Manifest.permission.READ_MEDIA_AUDIO,
                Manifest.permission.POST_NOTIFICATIONS,
            )
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
}
