package com.dutrilla.familyevents.ui

import android.util.Patterns
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dutrilla.familyevents.ui.theme.FamilyEventsTheme

// Mínimo que exige Firebase Authentication para contraseñas
private const val LONGITUD_MINIMA_PASSWORD = 6

@Composable
fun LoginScreen(
    onLogin: (email: String, password: String) -> Unit,
    onLoginGoogle: () -> Unit,
    modifier: Modifier = Modifier,
    cargando: Boolean = false,
    errorLogin: String? = null
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Family Events", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(32.dp))
        OutlinedTextField(
            value = email,
            onValueChange = { email = it; emailError = null },
            label = { Text("Email") },
            isError = emailError != null,
            supportingText = emailError?.let { { Text(it) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it; passwordError = null },
            label = { Text("Contraseña") },
            isError = passwordError != null,
            supportingText = passwordError?.let { { Text(it) } },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth()
        )
        // Error que devuelve Firebase (credenciales, red...)
        errorLogin?.let {
            Text(
                it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = {
                val emailLimpio = email.trim()
                emailError = if (Patterns.EMAIL_ADDRESS.matcher(emailLimpio).matches()) null
                             else "Email no válido"
                passwordError = if (password.length >= LONGITUD_MINIMA_PASSWORD) null
                                else "Mínimo $LONGITUD_MINIMA_PASSWORD caracteres"
                if (emailError == null && passwordError == null) {
                    onLogin(emailLimpio, password)
                }
            },
            // Desactivado mientras se comprueba, para no enviar dos veces
            enabled = !cargando && email.isNotBlank() && password.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (cargando) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Text("Entrar")
            }
        }
        // Separador "—— o ——"
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(vertical = 16.dp)
        ) {
            HorizontalDivider(Modifier.weight(1f))
            Text("o", modifier = Modifier.padding(horizontal = 12.dp), style = MaterialTheme.typography.bodyMedium)
            HorizontalDivider(Modifier.weight(1f))
        }
        OutlinedButton(
            onClick = onLoginGoogle,
            enabled = !cargando,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Entrar con Google")
        }
    }
}

@Preview(showBackground = true)
@Composable
fun LoginScreenPreview() {
    FamilyEventsTheme { LoginScreen(onLogin = { _, _ -> }, onLoginGoogle = {}) }
}
