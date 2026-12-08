package com.ultracode.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import com.ultracode.app.ui.UltraApp
import com.ultracode.app.ui.theme.Ultra
import com.ultracode.app.ui.theme.UltraCodeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContent {
            UltraCodeTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = Ultra.bg) {
                    UltraApp()
                }
            }
        }
    }
}
