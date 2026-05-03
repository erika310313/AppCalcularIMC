// ============================================================
// TP2 - Calculadora de IMC
// Archivo: ResultadoActivity.kt
// Descripción: Segunda pantalla. Recibe el IMC calculado, muestra la clasificación, felicitación si bajó
//              de peso, y el historial de los últimos 3 cálculos. El historial se guarda de forma persistente con
//              SharedPreferences para que no se pierda al cerrar.
// ============================================================

package com.erikaoropeza.appimc

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

// ---------------------------------------------------------------
// Data class: EntradaHistorial
// Representa un registro en el historial de cálculos. Una data class en Kotlin es una clase diseñada para guardar datos.
// ---------------------------------------------------------------
data class EntradaHistorial(
    val nombre: String,
    val imc: Double,
    val peso: Double,
    val altura: Double
)

class ResultadoActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // --- Recuperamos los datos enviados desde MainActivity ---
        // getStringExtra / getDoubleExtra leen los datos del Intent
        val nombre = intent.getStringExtra("NOMBRE") ?: "Usuario"
        val imc    = intent.getDoubleExtra("IMC", 0.0)
        val peso   = intent.getDoubleExtra("PESO", 0.0)
        val altura = intent.getDoubleExtra("ALTURA", 0.0)

        // --- SharedPreferences: almacenamiento persistente clave-valor ---
        // Es la forma más simple de guardar datos localmente en Android.
        // Los datos sobreviven al cierre de la app.
        val prefs = getSharedPreferences("imc_historial", Context.MODE_PRIVATE)

        // Cargamos el historial guardado (puede estar vacío la primera vez)
        val historialActual = cargarHistorial(prefs)

        // Verificamos si el usuario tiene un cálculo previo para comparar
        // Buscamos el último registro de este mismo usuario en el historial
        val ultimoDelUsuario = historialActual.lastOrNull { it.nombre == nombre }
        val felicitar = ultimoDelUsuario != null && imc < ultimoDelUsuario.imc

        // Creamos la nueva entrada y la agregamos al historial
        val nuevaEntrada = EntradaHistorial(nombre, imc, peso, altura)
        val historialActualizado = (historialActual + nuevaEntrada)
            .takeLast(3) // Guardamos solo los últimos 3 registros

        // Guardamos el historial actualizado en SharedPreferences
        guardarHistorial(prefs, historialActualizado)

        setContent {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                PantallaResultado(
                    nombre       = nombre,
                    imc          = imc,
                    historial    = historialActualizado,
                    felicitar    = felicitar,
                    onVolver     = { finish() } // finish() cierra esta Activity y vuelve a la anterior
                )
            }
        }
    }
}

// ---------------------------------------------------------------
// Función: clasificarIMC
// Recibe un valor de IMC y devuelve la categoría y el color
// correspondiente según los rangos estándar de la OMS.
// Retorna un Par (Pair) de: texto de categoría y color.
// ---------------------------------------------------------------
fun clasificarIMC(imc: Double): Pair<String, Color> {
    return when {
        imc < 18.5 -> Pair("⬇️ Bajo Peso",   Color(0xFF2196F3)) // Azul
        imc < 25.0 -> Pair("✅ Normal",        Color(0xFF4CAF50)) // Verde
        imc < 30.0 -> Pair("⚠️ Sobrepeso",    Color(0xFFFF9800)) // Naranja
        else       -> Pair("🔴 Obesidad",      Color(0xFFF44336)) // Rojo
    }
}

// ---------------------------------------------------------------
// Función: guardarHistorial
// Serializa la lista de EntradaHistorial a JSON y la guarda
// en SharedPreferences bajo la clave "historial".
// ---------------------------------------------------------------
fun guardarHistorial(prefs: android.content.SharedPreferences, lista: List<EntradaHistorial>) {
    val jsonArray = JSONArray()
    for (entrada in lista) {
        // JSONObject es un objeto JSON (clave-valor)
        val obj = JSONObject().apply {
            put("nombre", entrada.nombre)
            put("imc",    entrada.imc)
            put("peso",   entrada.peso)
            put("altura", entrada.altura)
        }
        jsonArray.put(obj)
    }
    // edit() abre el editor, putString guarda el JSON, apply() confirma los cambios
    prefs.edit().putString("historial", jsonArray.toString()).apply()
}

// ---------------------------------------------------------------
// Función: cargarHistorial
// Lee el JSON guardado en SharedPreferences y lo convierte
// de vuelta a una lista de EntradaHistorial.
// ---------------------------------------------------------------
fun cargarHistorial(prefs: android.content.SharedPreferences): List<EntradaHistorial> {
    val json = prefs.getString("historial", null) ?: return emptyList()

    return try {
        val jsonArray = JSONArray(json)
        val lista = mutableListOf<EntradaHistorial>()
        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.getJSONObject(i)
            lista.add(
                EntradaHistorial(
                    nombre = obj.getString("nombre"),
                    imc    = obj.getDouble("imc"),
                    peso   = obj.getDouble("peso"),
                    altura = obj.getDouble("altura")
                )
            )
        }
        lista
    } catch (e: Exception) {
        // Si el JSON está corrupto o hubo error, devolvemos lista vacía
        emptyList()
    }
}

// ---------------------------------------------------------------
// Composable: PantallaResultado
// Muestra el resultado del IMC, la clasificación, la felicitación
// (si corresponde) y el historial de los últimos 3 cálculos.
// ---------------------------------------------------------------
@Composable
fun PantallaResultado(
    nombre: String,
    imc: Double,
    historial: List<EntradaHistorial>,
    felicitar: Boolean,
    onVolver: () -> Unit
) {
    // Obtenemos la clasificación y el color según el IMC
    val (clasificacion, colorClasificacion) = clasificarIMC(imc)

    // Redondeamos el IMC a 2 decimales para mostrarlo
    val imcRedondeado = (imc * 100).roundToInt() / 100.0

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(scrollState), // Pantalla scrolleable
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Spacer(modifier = Modifier.height(16.dp))

        // --- Título ---
        Text(
            text = "Resultado de IMC",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "Hola, $nombre 👋",
            fontSize = 18.sp,
            color = Color.Gray
        )

        Spacer(modifier = Modifier.height(24.dp))

        // --- Tarjeta principal con el IMC ---
        // Card es un contenedor con sombra y bordes redondeados
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = colorClasificacion.copy(alpha = 0.12f) // Color suave de fondo
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Tu IMC es",
                    fontSize = 16.sp,
                    color = Color.Gray
                )
                Spacer(modifier = Modifier.height(8.dp))
                // Valor numérico del IMC en tamaño grande
                Text(
                    text = "$imcRedondeado",
                    fontSize = 56.sp,
                    fontWeight = FontWeight.Bold,
                    color = colorClasificacion
                )
                Spacer(modifier = Modifier.height(8.dp))
                // Clasificación con el color correspondiente
                Text(
                    text = clasificacion,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colorClasificacion
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // --- Tabla de referencia de rangos IMC ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Rangos de referencia",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                // Mostramos cada rango con su color
                FilaRango("< 18.5",     "Bajo Peso",  Color(0xFF2196F3))
                FilaRango("18.5 – 24.9","Normal",      Color(0xFF4CAF50))
                FilaRango("25.0 – 29.9","Sobrepeso",   Color(0xFFFF9800))
                FilaRango("≥ 30.0",     "Obesidad",    Color(0xFFF44336))
            }
        }

        // --- Mensaje de felicitación (solo si bajó el IMC) ---
        if (felicitar) {
            Spacer(modifier = Modifier.height(16.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF4CAF50).copy(alpha = 0.15f)
                )
            ) {
                Text(
                    text = "🎉 ¡Felicitaciones, $nombre! Tu IMC bajó con respecto al registro anterior. ¡Seguí así!",
                    modifier = Modifier.padding(16.dp),
                    fontSize = 15.sp,
                    color = Color(0xFF2E7D32),
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // --- Historial de últimos 3 cálculos ---
        Text(
            text = "📋 Historial reciente",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.Start)
        )

        Spacer(modifier = Modifier.height(10.dp))

        if (historial.isEmpty()) {
            Text(text = "No hay registros previos.", color = Color.Gray, fontSize = 14.sp)
        } else {
            // Mostramos el historial en orden inverso (el más reciente primero)
            historial.reversed().forEachIndexed { index, entrada ->
                val (clasi, color) = clasificarIMC(entrada.imc)
                val imcEntry = (entrada.imc * 100).roundToInt() / 100.0

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = entrada.nombre,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "Peso: ${entrada.peso} kg  |  Altura: ${entrada.altura} m",
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "$imcEntry",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = color
                            )
                            Text(
                                text = clasi,
                                fontSize = 11.sp,
                                color = color
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // --- Botón para volver al formulario ---
        OutlinedButton(
            onClick = onVolver, // Llama a finish() para cerrar esta Activity
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(text = "← Volver a calcular", fontSize = 16.sp)
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

// ---------------------------------------------------------------
// Composable: FilaRango
// Muestra una fila en la tabla de rangos de IMC.
// ---------------------------------------------------------------
@Composable
fun FilaRango(rango: String, etiqueta: String, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Indicador de color (rectángulo de color)
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = rango, fontSize = 13.sp, modifier = Modifier.width(90.dp))
        Text(text = etiqueta, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = color)
    }
}