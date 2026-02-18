package com.optoutnow

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.optoutnow.ui.OptOutNowNavHost
import com.optoutnow.ui.theme.OptOutNowTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OptOutNowTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    OptOutNowNavHost()
                }
            }
        }
    }
}
