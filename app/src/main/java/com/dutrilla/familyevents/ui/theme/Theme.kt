package com.dutrilla.familyevents.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val EsquemaClaro = lightColorScheme(
    primary = TerracotaClaro,
    onPrimary = SobreTerracotaClaro,
    primaryContainer = TerracotaContenedorClaro,
    onPrimaryContainer = SobreTerracotaContenedorClaro,
    secondary = MostazaClaro,
    onSecondary = SobreMostazaClaro,
    secondaryContainer = MostazaContenedorClaro,
    onSecondaryContainer = SobreMostazaContenedorClaro,
    tertiary = OlivaClaro,
    onTertiary = SobreOlivaClaro,
    tertiaryContainer = OlivaContenedorClaro,
    onTertiaryContainer = SobreOlivaContenedorClaro,
    background = CremaFondo,
    onBackground = TextoClaro,
    surface = CremaFondo,
    onSurface = TextoClaro,
    surfaceVariant = VarianteClaro,
    onSurfaceVariant = SobreVarianteClaro,
    outline = BordeClaro,
    outlineVariant = BordeSuaveClaro,
    surfaceContainerLowest = ContenedorMasBajoClaro,
    surfaceContainerLow = ContenedorBajoClaro,
    surfaceContainer = ContenedorClaro,
    surfaceContainerHigh = ContenedorAltoClaro,
    surfaceContainerHighest = ContenedorMasAltoClaro,
    error = ErrorClaro,
    errorContainer = ErrorContenedorClaro,
    onErrorContainer = SobreErrorContenedorClaro
)

private val EsquemaOscuro = darkColorScheme(
    primary = TerracotaOscuro,
    onPrimary = SobreTerracotaOscuro,
    primaryContainer = TerracotaContenedorOscuro,
    onPrimaryContainer = SobreTerracotaContenedorOscuro,
    secondary = MostazaOscuro,
    onSecondary = SobreMostazaOscuro,
    secondaryContainer = MostazaContenedorOscuro,
    onSecondaryContainer = SobreMostazaContenedorOscuro,
    tertiary = OlivaOscuro,
    onTertiary = SobreOlivaOscuro,
    tertiaryContainer = OlivaContenedorOscuro,
    onTertiaryContainer = SobreOlivaContenedorOscuro,
    background = FondoOscuro,
    onBackground = TextoOscuro,
    surface = FondoOscuro,
    onSurface = TextoOscuro,
    surfaceVariant = VarianteOscuro,
    onSurfaceVariant = SobreVarianteOscuro,
    outline = BordeOscuro,
    outlineVariant = BordeSuaveOscuro,
    surfaceContainerLowest = ContenedorMasBajoOscuro,
    surfaceContainerLow = ContenedorBajoOscuro,
    surfaceContainer = ContenedorOscuro,
    surfaceContainerHigh = ContenedorAltoOscuro,
    surfaceContainerHighest = ContenedorMasAltoOscuro,
    error = ErrorOscuro,
    onError = SobreErrorOscuro,
    errorContainer = ErrorContenedorOscuro,
    onErrorContainer = SobreErrorContenedorOscuro
)

/** Esquinas más redondeadas que las de Material por defecto: aspecto más suave y actual. */
private val Formas = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),     // campos de texto, chips
    medium = RoundedCornerShape(16.dp),    // tarjetas
    large = RoundedCornerShape(24.dp),     // botón flotante, hojas
    extraLarge = RoundedCornerShape(32.dp) // diálogos
)

/**
 * Tema de Family Events. Siempre con la paleta terracota: no se usan los colores
 * del fondo de pantalla del móvil (dynamic color), para que la app tenga identidad propia
 * y se vea igual en todos los teléfonos. Claro u oscuro según el ajuste del sistema.
 */
@Composable
fun FamilyEventsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) EsquemaOscuro else EsquemaClaro,
        typography = Typography,
        shapes = Formas,
        content = content
    )
}
