package com.smarttouch.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.smarttouch.app.navigation.SmartTouchNavGraph
import com.smarttouch.core.theme.SmartTouchTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SmartTouchTheme {
                SmartTouchNavGraph()
            }
        }
    }
}
