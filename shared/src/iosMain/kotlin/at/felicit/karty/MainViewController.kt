package at.felicit.karty

import androidx.compose.runtime.remember
import androidx.compose.ui.window.ComposeUIViewController

fun MainViewController() = ComposeUIViewController {
    val container = remember { createAppContainer() }
    App(container)
}
