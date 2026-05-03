// ============================================================
// TP2 - Calculadora de IMC
// Archivo: MainActivity.kt
// Descripción: Primera pantalla. El usuario ingresa su nombre, peso y altura.
// Se validan los datos y se navega a la segunda pantalla con los resultados.
// ============================================================

package com.erikaoropeza.appimc

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            // Surface aplica el fondo del tema
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                // Llamamos al composable principal de esta pantalla
                FormularioIMC(
                    // Lambda que se ejecuta cuando el usuario presiona "Calcular".
                    // Recibe nombre (String), peso y altura (Double) validados.
                    onCalcular = { nombre, peso, altura ->

                        // Fórmula del IMC: peso en kg / (altura en metros)^2
                        val imc = peso / (altura * altura)

                        // Intent: objeto que permite abrir otra Activity y enviarle datos
                        val intent = Intent(this, ResultadoActivity::class.java).apply {
                            putExtra("NOMBRE", nombre)   // Enviamos el nombre
                            putExtra("IMC", imc)         // Enviamos el IMC calculado
                            putExtra("PESO", peso)       // Enviamos el peso
                            putExtra("ALTURA", altura)   // Enviamos la altura
                        }
                        startActivity(intent) // Abrimos la segunda pantalla
                    }
                )
            }
        }
    }
}

// ---------------------------------------------------------------
// Composable: FormularioIMC
// Muestra el formulario con campos Nombre, Peso y Altura.
// Parámetro: onCalcular → función que se llama con los datos válidos.
// ---------------------------------------------------------------
@Composable
fun FormularioIMC(onCalcular: (String, Double, Double) -> Unit) {

    // rememberSaveable conserva el valor aunque se rote la pantalla
    // (a diferencia de remember, que se pierde al recrear la Activity)
    var nombre by rememberSaveable { mutableStateOf("") }
    var peso   by rememberSaveable { mutableStateOf("") }
    var altura by rememberSaveable { mutableStateOf("") }

    // Mensaje de error para mostrar debajo del botón
    var errorMensaje by rememberSaveable { mutableStateOf("") }

    // scrollState permite que la columna sea desplazable si no entra en pantalla
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp)
            .verticalScroll(scrollState), // Hace el contenido scrolleable
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {

        // --- Ícono y título ---
        Text(text = "⚖️", fontSize = 56.sp)
        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Calculadora de IMC",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Ingresá tus datos para calcular\ntu Índice de Masa Corporal",
            fontSize = 14.sp,
            color = Color.Gray,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(32.dp))

        // --- Campo: Nombre ---
        OutlinedTextField(
            value = nombre,
            onValueChange = { nombre = it; errorMensaje = "" },
            label = { Text("Nombre") },
            // isError pone el borde en rojo si hay error y el campo está vacío
            isError = errorMensaje.isNotEmpty() && nombre.isBlank(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        // --- Campo: Peso ---
        // KeyboardType.Decimal muestra teclado numérico con soporte de punto decimal
        OutlinedTextField(
            value = peso,
            onValueChange = { peso = it; errorMensaje = "" },
            label = { Text("Peso (kg)") },
            placeholder = { Text("Ej: 70.5") },
            isError = errorMensaje.isNotEmpty() && peso.isBlank(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        // --- Campo: Altura ---
        OutlinedTextField(
            value = altura,
            onValueChange = { altura = it; errorMensaje = "" },
            label = { Text("Altura (m)") },
            placeholder = { Text("Ej: 1.75") },
            isError = errorMensaje.isNotEmpty() && altura.isBlank(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(24.dp))

        // --- Botón Calcular ---
        Button(
            onClick = {
                // Validamos todos los campos antes de calcular
                // 'when' en Kotlin es como un switch pero más potente
                when {
                    nombre.isBlank() ->
                        errorMensaje = "Por favor, ingresá tu nombre."

                    peso.isBlank() ->
                        errorMensaje = "Por favor, ingresá tu peso."

                    altura.isBlank() ->
                        errorMensaje = "Por favor, ingresá tu altura."

                    else -> {
                        // toDoubleOrNull: convierte texto a Double, o null si no es válido
                        val pesoNum   = peso.toDoubleOrNull()
                        val alturaNum = altura.toDoubleOrNull()

                        when {
                            pesoNum == null || pesoNum <= 0 ->
                                errorMensaje = "El peso debe ser un número mayor a 0."

                            alturaNum == null || alturaNum <= 0 || alturaNum > 3 ->
                                errorMensaje = "La altura debe ser válida (ej: 1.75)."

                            else -> {
                                errorMensaje = ""
                                onCalcular(nombre.trim(), pesoNum, alturaNum)
                            }
                        }
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(text = "Calcular IMC", fontSize = 16.sp)
        }

        // --- Mensaje de error (solo se muestra si hay error) ---
        if (errorMensaje.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = errorMensaje,
                color = MaterialTheme.colorScheme.error,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}