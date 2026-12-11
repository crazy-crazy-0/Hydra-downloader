package app.hydra

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.hydra.core.designsystem.theme.HydraTheme
import app.hydra.navigation.HydraNavHost
import dagger.hilt.android.AndroidEntryPoint

/** The single activity (§17.1, TR-02). */
@AndroidEntryPoint
public class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = hiltViewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            HydraTheme(
                themeMode = settings.theme,
                dynamicColor = settings.dynamicColor,
                reduceMotion = settings.reduceMotion,
            ) {
                HydraNavHost(initialUrl = intent?.getStringExtra(EXTRA_URL))
            }
        }
    }

    public companion object {
        /** Extra used by the share receiver and by `hydra://download?url=`. */
        public const val EXTRA_URL: String = "app.hydra.extra.URL"
    }
}
