package com.kniephos.misatv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.kniephos.misatv.theme.TvTheme
import com.kniephos.misatv.ui.AppNavigation

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TvTheme {
                AppNavigation()
            }
        }
    }
}
