package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ui.SoundLoopApp
import com.example.ui.SoundLoopViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: SoundLoopViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SoundLoopApp(viewModel = viewModel)
        }
    }
}
