package io.github.mashishiii.wifigod

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.mashishiii.wifigod.ui.MainScreen
import io.github.mashishiii.wifigod.ui.WifiViewModel
import io.github.mashishiii.wifigod.ui.theme.WifiGodTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WifiGodTheme {
                val vm: WifiViewModel = viewModel()
                MainScreen(vm)
            }
        }
    }
}
