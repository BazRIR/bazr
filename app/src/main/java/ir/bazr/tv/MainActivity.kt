package ir.bazr.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import ir.bazr.tv.ui.BazrApp
import ir.bazr.tv.ui.theme.BazrTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BazrTheme {
                BazrApp()
            }
        }
    }
}
