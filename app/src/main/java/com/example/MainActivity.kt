package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ui.WaslAppContent
import com.example.ui.WaslViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: WaslViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // Render the root of Wasl social platform compiled safely
            WaslAppContent(viewModel = viewModel)
        }
    }
}
