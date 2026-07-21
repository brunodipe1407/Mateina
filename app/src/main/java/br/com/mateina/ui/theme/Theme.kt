package br.com.mateina.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val EsquemaClaro = lightColorScheme(
    primary = AmanhecerClaro,
    secondary = ErvaMateClaro,
    tertiary = MinuanoClaro,
    background = FundoClaro,
    surface = FundoClaro,
    onBackground = SobreFundoClaro,
    onSurface = SobreFundoClaro,
)

private val EsquemaEscuro = darkColorScheme(
    primary = AmanhecerEscuro,
    onPrimary = SobreAmanhecerEscuro,
    secondary = ErvaMateEscuro,
    onSecondary = SobreErvaMateEscuro,
    tertiary = MinuanoEscuro,
    onTertiary = SobreMinuanoEscuro,
    background = FundoEscuro,
    surface = FundoEscuro,
    onBackground = SobreFundoEscuro,
    onSurface = SobreFundoEscuro,
)

@Composable
fun MateinaTheme(
    temaEscuro: Boolean = isSystemInDarkTheme(),
    corDinamica: Boolean = true,
    content: @Composable () -> Unit,
) {
    val esquema = when {
        corDinamica && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val contexto = LocalContext.current
            if (temaEscuro) dynamicDarkColorScheme(contexto) else dynamicLightColorScheme(contexto)
        }
        temaEscuro -> EsquemaEscuro
        else -> EsquemaClaro
    }
    MaterialTheme(
        colorScheme = esquema,
        typography = Tipografia,
        content = content,
    )
}
