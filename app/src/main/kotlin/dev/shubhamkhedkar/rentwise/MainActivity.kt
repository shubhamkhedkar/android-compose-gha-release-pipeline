package dev.shubhamkhedkar.rentwise

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.shubhamkhedkar.rentwise.ui.QuoteScreen
import dev.shubhamkhedkar.rentwise.ui.theme.RentwiseTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RentwiseTheme {
                QuoteScreen(viewModel = viewModel { QuoteViewModel() })
            }
        }
    }
}
