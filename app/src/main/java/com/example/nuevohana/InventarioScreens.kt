package com.example.nuevohana

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
// DATA CLASSES
// ---------------------------------------------------------------------

@Serializable
data class InventarioItem(
    val idInventario: Long? = null,
    val idProducto: Long,
    val cantidad: Int
)

@Serializable
data class MovimientoInventario(
    val idMovimiento: Long? = null,
    val idProducto: Long,
    val tipoMovimiento: String,   // ENTRADA / SALIDA / AJUSTE
    val cantidad: Int,
    val descripcion: String? = null,
    val fechaMovimiento: String? = null
)

// ---------------------------------------------------------------------
// 1) REGISTRAR MOVIMIENTO
// ---------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegistrarMovimientoScreen(client: SupabaseClient) {

    var listaProductos by remember { mutableStateOf<List<Producto>>(emptyList()) }
    var listaInventario by remember { mutableStateOf<List<InventarioItem>>(emptyList()) }

    var productoSeleccionado by remember { mutableStateOf<Producto?>(null) }
    var tipoMovimiento by remember { mutableStateOf("ENTRADA") }
    var cantidadTxt by remember { mutableStateOf("") }
    var descripcion by remember { mutableStateOf("") }

    var expandedProductos by remember { mutableStateOf(false) }
    var expandedTipo by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    var mensaje by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        listaProductos = client.postgrest["productos"]
            .select()
            .decodeList()

        listaInventario = client.postgrest["inventario"]
            .select()
            .decodeList()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        Text("Registrar movimiento de inventario", style = MaterialTheme.typography.titleMedium)

        // ---- Producto ----
        ExposedDropdownMenuBox(
            expanded = expandedProductos,
            onExpandedChange = { expandedProductos = !expandedProductos }
        ) {
            OutlinedTextField(
                value = productoSeleccionado?.nombreProducto ?: "",
                onValueChange = {},
                label = { Text("Producto") },
                readOnly = true,
                modifier = Modifier
                    .menuAnchor()
                    .fillMaxWidth()
            )

            ExposedDropdownMenu(
                expanded = expandedProductos,
                onDismissRequest = { expandedProductos = false }
            ) {
                listaProductos.forEach { prod ->
                    DropdownMenuItem(
                        text = { Text("${prod.nombreProducto} (${prod.tamanioML} ml)") },
                        onClick = {
                            productoSeleccionado = prod
                            expandedProductos = false
                        }
                    )
                }
            }
        }

        // ---- Tipo de movimiento ----
        val tipos = listOf("ENTRADA", "SALIDA", "AJUSTE")

        ExposedDropdownMenuBox(
            expanded = expandedTipo,
            onExpandedChange = { expandedTipo = !expandedTipo }
        ) {
            OutlinedTextField(
                value = tipoMovimiento,
                onValueChange = {},
                label = { Text("Tipo de movimiento") },
                readOnly = true,
                modifier = Modifier
                    .menuAnchor()
                    .fillMaxWidth()
            )

            ExposedDropdownMenu(
                expanded = expandedTipo,
                onDismissRequest = { expandedTipo = false }
            ) {
                tipos.forEach { t ->
                    DropdownMenuItem(
                        text = { Text(t) },
                        onClick = {
                            tipoMovimiento = t
                            expandedTipo = false
                        }
                    )
                }
            }
        }

        // ---- Cantidad ----
        OutlinedTextField(
            value = cantidadTxt,
            onValueChange = { cantidadTxt = it.filter { c -> c.isDigit() } },
            label = { Text("Cantidad") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )

        // ---- Descripción ----
        OutlinedTextField(
            value = descripcion,
            onValueChange = { descripcion = it },
            label = { Text("Descripción / motivo (opcional)") },
            modifier = Modifier.fillMaxWidth()
        )

        if (mensaje != null) {
            Text(
                text = mensaje!!,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Spacer(Modifier.height(8.dp))

        Button(
            onClick = {
                scope.launch {
                    try {
                        val prod = productoSeleccionado
                        val cantidad = cantidadTxt.toIntOrNull()

                        if (prod == null || cantidad == null || cantidad <= 0) {
                            mensaje = "Selecciona un producto y una cantidad válida."
                            return@launch
                        }

                        val idProd = prod.idProducto ?: run {
                            mensaje = "El producto no tiene idProducto."
                            return@launch
                        }

                        // 1) Insertar movimiento
                        val mov = MovimientoInventario(
                            idProducto = idProd,
                            tipoMovimiento = tipoMovimiento,
                            cantidad = cantidad,
                            descripcion = descripcion.ifBlank { null }
                        )

                        client.postgrest["inventariomovimientos"].insert(mov)

                        // 2) Actualizar inventario --------------------------------
                        val registros = client.postgrest["inventario"]
                            .select {
                                filter {
                                    eq("idProducto", idProd)
                                }
                            }
                            .decodeList<InventarioItem>()

                        val actual = registros.firstOrNull()
                        val cantidadActual = actual?.cantidad ?: 0

                        val delta = when (tipoMovimiento) {
                            "ENTRADA" -> cantidad
                            "SALIDA"  -> -cantidad
                            "AJUSTE"  -> cantidad   // ya defines si es suma o reemplazo
                            else      -> 0
                        }

                        val nuevaCantidad = (cantidadActual + delta).coerceAtLeast(0)

                        if (actual == null) {
                            // No había inventario, creamos registro
                            val nuevoInv = InventarioItem(
                                idProducto = idProd,
                                cantidad = nuevaCantidad
                            )
                            client.postgrest["inventario"].insert(nuevoInv)
                        } else {
                            // Ya existe inventario, actualizamos SOLO por idProducto
                            val actualizado = InventarioItem(
                                idInventario = actual.idInventario,
                                idProducto = idProd,
                                cantidad = nuevaCantidad
                            )
                            client.postgrest["inventario"].update(actualizado) {
                                filter {
                                    eq("idProducto", idProd)
                                }
                            }
                        }

                        // 3) Recargar inventario en memoria
                        listaInventario = client.postgrest["inventario"]
                            .select()
                            .decodeList()

                        // 4) Limpiar formulario
                        cantidadTxt = ""
                        descripcion = ""
                        mensaje = "Movimiento registrado correctamente."

                    } catch (e: Exception) {
                        e.printStackTrace()
                        mensaje = "Error al guardar movimiento: ${e.localizedMessage ?: e.toString()}"
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Guardar movimiento")
        }
    }
}

// ---------------------------------------------------------------------
// 2) INVENTARIO (EXISTENCIAS)
// ---------------------------------------------------------------------

@Composable
fun InventarioScreen(client: SupabaseClient) {
    var listaProductos by remember { mutableStateOf<List<Producto>>(emptyList()) }
    var listaInventario by remember { mutableStateOf<List<InventarioItem>>(emptyList()) }

    LaunchedEffect(Unit) {
        listaProductos = client.postgrest["productos"]
            .select()
            .decodeList()

        listaInventario = client.postgrest["inventario"]
            .select()
            .decodeList()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(listaProductos) { item ->
            val stock = listaInventario.firstOrNull { it.idProducto == item.idProducto }?.cantidad ?: 0

            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text("ID: ${item.idProducto}")
                    Text("Nombre: ${item.nombreProducto}")
                    Text("Tamaño: ${item.tamanioML} ml")
                    Text("Precio: $${item.precioVenta}")
                    Spacer(Modifier.height(4.dp))
                    Text("Inventario: $stock unidades")
                }
            }
        }
    }
}

// ---------------------------------------------------------------------
// 3) HISTORIAL DE MOVIMIENTOS
// ---------------------------------------------------------------------

@Composable
fun HistorialMovimientosScreen(client: SupabaseClient) {

    var listaMovimientos by remember { mutableStateOf<List<MovimientoInventario>>(emptyList()) }
    var listaProductos by remember { mutableStateOf<List<Producto>>(emptyList()) }

    LaunchedEffect(Unit) {
        listaMovimientos = client.postgrest["inventariomovimientos"]
            .select()
            .decodeList()

        listaProductos = client.postgrest["productos"]
            .select()
            .decodeList()
    }

    val mapaProductos = remember(listaProductos) {
        listaProductos.associateBy { it.idProducto }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(listaMovimientos) { mov ->
            val prod = mapaProductos[mov.idProducto]
            val nombreProd = prod?.nombreProducto ?: "Producto ${mov.idProducto}"

            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text("Producto: $nombreProd")
                    Text("Tipo: ${mov.tipoMovimiento}")
                    Text("Cantidad: ${mov.cantidad}")
                    mov.descripcion?.let { Text("Motivo: $it") }
                    mov.fechaMovimiento?.let { Text("Fecha: $it") }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------
// 4) DASHBOARD
// ---------------------------------------------------------------------

@Composable
fun InventarioDashboardScreen(client: SupabaseClient) {

    var listaProductos by remember { mutableStateOf<List<Producto>>(emptyList()) }
    var listaInventario by remember { mutableStateOf<List<InventarioItem>>(emptyList()) }

    LaunchedEffect(Unit) {
        listaProductos = client.postgrest["productos"]
            .select()
            .decodeList()

        listaInventario = client.postgrest["inventario"]
            .select()
            .decodeList()
    }

    val totalProductos = listaProductos.size
    val totalPiezas = listaInventario.sumOf { it.cantidad }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        Text("Dashboard de Inventario", style = MaterialTheme.typography.titleMedium)

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(12.dp)) {
                Text("Total de productos:")
                Text("$totalProductos", style = MaterialTheme.typography.headlineMedium)
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(12.dp)) {
                Text("Total de piezas en inventario:")
                Text("$totalPiezas", style = MaterialTheme.typography.headlineMedium)
            }
        }
    }
}
