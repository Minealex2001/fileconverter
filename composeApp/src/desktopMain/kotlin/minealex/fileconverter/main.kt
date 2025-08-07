package minealex.fileconverter

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import minealex.fileconverter.ui.FileConverterTheme

fun main() = application {
    val windowState = rememberWindowState(size = DpSize(900.dp, 800.dp))
    
    Window(
        onCloseRequest = ::exitApplication,
        title = "File Converter Pro",
        state = windowState,
        resizable = true
    ) {
        FileConverterTheme {
            App()
        }
    }
}