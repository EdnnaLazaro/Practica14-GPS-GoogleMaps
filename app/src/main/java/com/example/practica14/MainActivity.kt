package com.example.practica14

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.example.practica14.data.AppDatabase
import com.example.practica14.ui.MapaGoogleScreen

// Inicializa la persistencia local y presenta la pantalla del mapa.
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val dao = AppDatabase.getDatabase(applicationContext).marcadorDao()

        setContent {
            MaterialTheme {
                Surface {
                    MapaGoogleScreen(marcadorDao = dao)
                }
            }
        }
    }
}
