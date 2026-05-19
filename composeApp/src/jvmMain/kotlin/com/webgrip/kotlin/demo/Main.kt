package com.webgrip.kotlin.demo

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application

fun main() =
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "kotlin-demo",
        ) {
            App()
        }
    }
