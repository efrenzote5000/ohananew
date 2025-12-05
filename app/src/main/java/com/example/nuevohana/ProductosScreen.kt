package com.example.nuevohana

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.*
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

// ---------------------------------------------------------------------
// DATA CLASS PRODUCTO
// ---------------------------------------------------------------------

@Serializable
data class Producto(
    val idProducto: Long? = null,
    val nombreProducto: String,
    val tamanioML: Int,
    val precioVenta: Double
)

// ---------------------------------------------------------------------
// PANTALLA PRODUCTOS
// ---------------------------------------------------------------------

@Composable
fun ProductosScreen(client: SupabaseClient) {

    val scope = rememberCoroutineScope()

    var listaProductos by remember { mutableStateOf<List<Producto>>(emptyList()) }

    var nombreProducto by remember { mutableStateOf("") }
    var tamanioMLTxt by remember { mutableStateOf("") }
    var precioVentaTxt by remember { mutableStateOf("") }

    var productoEnEdicion by remember { mutableStateOf<Producto?>(null) }
    var mensaje by remember { mutableStateOf<String?>(null) }

    // Función para recargar lista desde Supabase
    suspend fun cargarProductos() {
        listaProductos = client.postgrest["productos"]
            .select()
            .decodeList()
    }

    LaunchedEffect(Unit) {
        try {
            cargarProductos()
        } catch (e: Exception) {
            e.printStackTrace()
            mensaje = "Error al cargar productos: ${e.message}"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        Text("Catálogo de productos", style = MaterialTheme.typography.titleMedium)

        // ------------------- FORMULARIO -------------------

        OutlinedTextField(
            value = nombreProducto,
            onValueChange = { nombreProducto = it },
            label = { Text("Nombre del producto") },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = tamanioMLTxt,
            onValueChange = { tamanioMLTxt = it.filter { c -> c.isDigit() } },
            label = { Text("Tamaño (ml)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = precioVentaTxt,
            onValueChange = { precioVentaTxt = it.replace(",", ".") },
            label = { Text("Precio de venta") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )

        mensaje?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Button(
            onClick = {
                scope.launch {
                    try {
                        mensaje = null

                        val tamanio = tamanioMLTxt.toIntOrNull()
                        val precio = precioVentaTxt.toDoubleOrNull()

                        if (nombreProducto.isBlank() || tamanio == null || precio == null) {
                            mensaje = "Completa nombre, tamaño y precio correctamente."
                            return@launch
                        }

                        // Objeto a enviar
                        val obj = Producto(
                            idProducto = productoEnEdicion?.idProducto,
                            nombreProducto = nombreProducto,
                            tamanioML = tamanio,
                            precioVenta = precio
                        )

                        if (productoEnEdicion == null) {
                            // INSERTAR
                            client.postgrest["productos"].insert(obj)
                            mensaje = "Producto guardado correctamente."
                        } else {
                            // ACTUALIZAR
                            val idProd = productoEnEdicion?.idProducto
                            if (idProd == null) {
                                mensaje = "No se puede actualizar: idProducto nulo."
                                return@launch
                            }

                            client.postgrest["productos"].update(obj) {
                                filter {
                                    eq("idProducto", idProd)
                                }
                            }
                            mensaje = "Producto actualizado correctamente."
                        }

                        // Recargar lista
                        cargarProductos()

                        // Limpiar formulario
                        productoEnEdicion = null
                        nombreProducto = ""
                        tamanioMLTxt = ""
                        precioVentaTxt = ""

                    } catch (e: Exception) {
                        e.printStackTrace()
                        mensaje = "Error al guardar: ${e.message}"
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (productoEnEdicion == null) "Guardar producto" else "Actualizar producto")
        }

        Divider(Modifier.padding(vertical = 8.dp))

        // ------------------- LISTA -------------------

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(listaProductos) { prod ->
                Card(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("ID: ${prod.idProducto}")
                            Text("Nombre: ${prod.nombreProducto}")
                            Text("Tamaño: ${prod.tamanioML} ml")
                            Text("Precio: $${prod.precioVenta}")
                        }
                        Row {
                            IconButton(
                                onClick = {
                                    // Cargar datos al formulario para editar
                                    productoEnEdicion = prod
                                    nombreProducto = prod.nombreProducto
                                    tamanioMLTxt = prod.tamanioML.toString()
                                    precioVentaTxt = prod.precioVenta.toString()
                                    mensaje = "Editando producto ID ${prod.idProducto}"
                                }
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Editar")
                            }
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        try {
                                            val idProd = prod.idProducto
                                            if (idProd == null) {
                                                mensaje = "No se puede eliminar: idProducto nulo."
                                                return@launch
                                            }

                                            client.postgrest["productos"].delete {
                                                filter {
                                                    eq("idProducto", idProd)
                                                }
                                            }
                                            cargarProductos()
                                            mensaje = "Producto eliminado."
                                            if (productoEnEdicion?.idProducto == idProd) {
                                                productoEnEdicion = null
                                                nombreProducto = ""
                                                tamanioMLTxt = ""
                                                precioVentaTxt = ""
                                            }
                                        } catch (e: Exception) {
                                            e.printStackTrace()
                                            mensaje = "Error al eliminar: ${e.message}"
                                        }
                                    }
                                }
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Eliminar")
                            }
                        }
                    }
                }
            }
        }
    }
}
