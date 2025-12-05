package com.example.nuevohana

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import io.github.jan.supabase.SupabaseClient

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                AppHome(SupabaseClientInstance.client)
            }
        }
    }
}

@Composable
fun AppHome(client: SupabaseClient) {
    var selectedTab by remember { mutableStateOf(0) }

    Scaffold(
        bottomBar = {
            NavigationBar {

                // TAB 0 – PRODUCTOS
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.ShoppingCart,
                            contentDescription = "Productos"
                        )
                    },
                    label = { Text(text = "Productos") }
                )

                // TAB 1 – MOVIMIENTO
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Movimiento"
                        )
                    },
                    label = { Text(text = "Mov.") }
                )

                // TAB 2 – INVENTARIO
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.List,
                            contentDescription = "Inventario"
                        )
                    },
                    label = { Text(text = "Inventario") }
                )

                // TAB 3 – HISTORIAL
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.List,
                            contentDescription = "Historial"
                        )
                    },
                    label = { Text(text = "Historial") }
                )

                // TAB 4 – DASHBOARD
                NavigationBarItem(
                    selected = selectedTab == 4,
                    onClick = { selectedTab == 4 },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.List,
                            contentDescription = "Dashboard"
                        )
                    },
                    label = { Text(text = "Dash") }
                )
            }
        }
    ) { innerPadding ->
        Box(Modifier.padding(innerPadding)) {
            when (selectedTab) {
                0 -> ProductosScreen(client)
                1 -> RegistrarMovimientoScreen(client)
                2 -> InventarioScreen(client)
                3 -> HistorialMovimientosScreen(client)
                4 -> InventarioDashboardScreen(client)
            }
        }
    }
}
