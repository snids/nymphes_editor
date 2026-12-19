package com.example.nymphes

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.nymphes.ui.AppRoot
import com.example.nymphes.ui.NymphesTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        App.init(applicationContext)
        setContent { NymphesTheme { AppRoot(App.editor) } }
    }
}
