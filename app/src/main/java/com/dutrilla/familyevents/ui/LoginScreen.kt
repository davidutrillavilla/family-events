package com.dutrilla.familyevents.ui

import android.util.Patterns
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dutrilla.familyevents.R
import com.dutrilla.familyevents.ui.theme.FamilyEventsTheme

// Mínimo que exige Firebase Authentication para contraseñas
private const val LONGITUD_MINIMA_PASSWORD = 6

/**
 * Login: fondo de color con el logotipo arriba y una hoja blanca abajo con el formulario.
 * Con el teclado abierto, la hoja sube (imePadding) y se puede desplazar.
 */
@Composable
fun LoginScreen(
    onLogin: (email: String, password: String) -> Unit,
    onLoginGoogle: () -> Unit,
    modifier: Modifier = Modifier,
    cargando: Boolean = false,
    errorLogin: String? = null
) {
    val colores = MaterialTheme.colorScheme
    Box(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(colores.primary, colores.secondary)))
            .drawBehind {
                // Mismo "confeti" que la cabecera de la lista: la app se reconoce
                val c = colores.onPrimary
                drawCircle(c.copy(alpha = 0.10f), radius = size.width * 0.55f, center = Offset(size.width * 1.05f, size.height * 0.02f))
                drawCircle(c.copy(alpha = 0.07f), radius = size.width * 0.30f, center = Offset(-size.width * 0.05f, size.height * 0.33f))
                drawCircle(c.copy(alpha = 0.16f), radius = 7.dp.toPx(), center = Offset(size.width * 0.22f, size.height * 0.09f))
                drawCircle(c.copy(alpha = 0.14f), radius = 4.dp.toPx(), center = Offset(size.width * 0.80f, size.height * 0.30f))
                drawCircle(c.copy(alpha = 0.12f), radius = 11.dp.toPx(), center = Offset(size.width * 0.62f, size.height * 0.16f))
            }
    ) {
        Presentacion(Modifier.align(Alignment.TopCenter).padding(top = 56.dp))

        Surface(
            shape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp),
            color = colores.surface,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .imePadding()
        ) {
            Formulario(onLogin, onLoginGoogle, cargando, errorLogin)
        }
    }
}

/** Logotipo, nombre y lema sobre el fondo de color. */
@Composable
private fun Presentacion(modifier: Modifier = Modifier) {
    val colores = MaterialTheme.colorScheme
    Column(modifier.padding(horizontal = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        // Logotipo: hoja de calendario con un "puntito" mostaza, como una celebración marcada
        Box {
            Box(
                Modifier
                    .size(92.dp)
                    .shadow(12.dp, RoundedCornerShape(28.dp))
                    .clip(RoundedCornerShape(28.dp))
                    .background(colores.surfaceContainerLowest),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.ic_calendario),
                    contentDescription = null,
                    tint = colores.primary,
                    modifier = Modifier.size(50.dp)
                )
            }
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 2.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(colores.secondaryContainer)
            )
        }
        Spacer(Modifier.height(20.dp))
        Text("Family Events", style = MaterialTheme.typography.headlineMedium, color = colores.onPrimary)
        Spacer(Modifier.height(6.dp))
        Text(
            "Organizad juntos cada celebración: quién se encarga de qué y cómo quedan las cuentas.",
            style = MaterialTheme.typography.bodyMedium,
            color = colores.onPrimary.copy(alpha = 0.88f),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun Formulario(
    onLogin: (String, String) -> Unit,
    onLoginGoogle: () -> Unit,
    cargando: Boolean,
    errorLogin: String?
) {
    val colores = MaterialTheme.colorScheme
    val foco = LocalFocusManager.current
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") } // la contraseña no se guarda al girar, a propósito
    var verPassword by remember { mutableStateOf(false) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }

    fun intentarEntrar() {
        val emailLimpio = email.trim()
        emailError = if (Patterns.EMAIL_ADDRESS.matcher(emailLimpio).matches()) null else "Email no válido"
        passwordError = if (password.length >= LONGITUD_MINIMA_PASSWORD) null
                        else "Mínimo $LONGITUD_MINIMA_PASSWORD caracteres"
        if (emailError == null && passwordError == null) {
            foco.clearFocus() // cierra el teclado
            onLogin(emailLimpio, password)
        }
    }

    Column(
        Modifier
            .verticalScroll(rememberScrollState())
            .padding(start = 28.dp, end = 28.dp, top = 32.dp, bottom = 28.dp)
    ) {
        Text("Hola de nuevo", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Entra para ver los planes de la familia",
            style = MaterialTheme.typography.bodyMedium,
            color = colores.onSurfaceVariant
        )
        Spacer(Modifier.height(24.dp))

        OutlinedTextField(
            value = email,
            onValueChange = { email = it; emailError = null },
            label = { Text("Email") },
            leadingIcon = { Icon(painterResource(R.drawable.ic_email), contentDescription = null) },
            isError = emailError != null,
            supportingText = emailError?.let { { Text(it) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it; passwordError = null },
            label = { Text("Contraseña") },
            leadingIcon = { Icon(painterResource(R.drawable.ic_candado), contentDescription = null) },
            trailingIcon = {
                IconButton(onClick = { verPassword = !verPassword }) {
                    Icon(
                        painterResource(if (verPassword) R.drawable.ic_ojo_tachado else R.drawable.ic_ojo),
                        contentDescription = if (verPassword) "Ocultar contraseña" else "Mostrar contraseña"
                    )
                }
            },
            isError = passwordError != null,
            supportingText = passwordError?.let { { Text(it) } },
            singleLine = true,
            visualTransformation = if (verPassword) VisualTransformation.None else PasswordVisualTransformation(),
            // "Intro" en el teclado = pulsar Entrar
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { intentarEntrar() }),
            modifier = Modifier.fillMaxWidth()
        )

        // Error de Firebase (credenciales, red...)
        errorLogin?.let {
            Spacer(Modifier.height(12.dp))
            Surface(
                color = colores.errorContainer,
                contentColor = colores.onErrorContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
            }
        }

        Spacer(Modifier.height(24.dp))
        Button(
            onClick = { intentarEntrar() },
            // Desactivado mientras se comprueba, para no enviar dos veces
            enabled = !cargando && email.isNotBlank() && password.isNotBlank(),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().height(54.dp)
        ) {
            if (cargando) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.5.dp,
                    color = colores.onPrimary
                )
            } else {
                Text("Entrar", style = MaterialTheme.typography.titleMedium)
            }
        }

        // Separador "—— o ——"
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 20.dp)) {
            HorizontalDivider(Modifier.weight(1f), color = colores.outlineVariant)
            Text(
                "o continúa con",
                modifier = Modifier.padding(horizontal = 12.dp),
                style = MaterialTheme.typography.bodySmall,
                color = colores.onSurfaceVariant
            )
            HorizontalDivider(Modifier.weight(1f), color = colores.outlineVariant)
        }

        OutlinedButton(
            onClick = onLoginGoogle,
            enabled = !cargando,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().height(54.dp)
        ) {
            // Color.Unspecified: se respetan los colores originales del logotipo
            Icon(painterResource(R.drawable.ic_google), contentDescription = null, tint = Color.Unspecified)
            Spacer(Modifier.width(12.dp))
            Text("Google", style = MaterialTheme.typography.titleMedium, color = colores.onSurface)
        }
    }
}

@Preview(showBackground = true, heightDp = 850)
@Composable
fun LoginScreenPreview() {
    FamilyEventsTheme { LoginScreen(onLogin = { _, _ -> }, onLoginGoogle = {}) }
}

@Preview(showBackground = true, heightDp = 850)
@Composable
fun LoginScreenErrorPreview() {
    FamilyEventsTheme {
        LoginScreen(onLogin = { _, _ -> }, onLoginGoogle = {}, errorLogin = "Email o contraseña incorrectos")
    }
}
