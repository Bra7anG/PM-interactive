package com.pminteractive.pmtours.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pminteractive.pmtours.R
import com.pminteractive.pmtours.repository.AppContainer
import com.pminteractive.pmtours.ui.theme.LinceCyan
import com.pminteractive.pmtours.ui.theme.ThemeState

/**
 * Boton para alternar entre modo oscuro y modo claro.
 * Si el tema oscuro esta activo muestra un sol (para cambiar a claro)
 * y viceversa. Persiste la preferencia en SharedPreferences.
 */
@Composable
fun ThemeToggleButton(modifier: Modifier = Modifier) {
    val oscuro = ThemeState.isDark

    IconButton(
        onClick = {
            ThemeState.toggle()
            runCatching {
                AppContainer.sharedPreferences.edit()
                    .putBoolean("tema_oscuro", ThemeState.isDark)
                    .apply()
            }
        },
        modifier = modifier
            .testTag("btn_tema")
            .border(1.dp, LinceCyan.copy(alpha = 0.6f), CircleShape)
    ) {
        Icon(
            painter = painterResource(
                id = if (oscuro) R.drawable.ic_sun else R.drawable.ic_moon
            ),
            contentDescription = stringResource(
                id = if (oscuro) R.string.tema_activar_claro else R.string.tema_activar_oscuro
            ),
            tint = LinceCyan
        )
    }
}
