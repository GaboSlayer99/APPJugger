package com.jugger.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jugger.app.R
import com.jugger.app.ui.theme.BebasNeueFontFamily
import com.jugger.app.ui.theme.JuggerColors

/**
 * Barra tricolor oficial del Manual de Marca Jugger Colombia 2025–2026:
 * Amarillo Oro (#ECC81E) | Azul Rey (#053287) | Rojo Carmesí (#A10F2A)
 */
@Composable
fun TricolorSignatureBar(
    modifier: Modifier = Modifier,
    height: Dp = 5.dp
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(height)
                .background(JuggerColors.Oro)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(height)
                .background(JuggerColors.AzulRey)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(height)
                .background(JuggerColors.Carmesi)
        )
    }
}

/**
 * Cápsulas oficiales de pie de página LOVE · LIVE · JUGGER (Reglamentos 2025).
 */
@Composable
fun LoveLiveJuggerFooter(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        FooterPill(
            text = "LOVE",
            bg = JuggerColors.Oro,
            textColor = JuggerColors.TextoClaro,
            modifier = Modifier.weight(1f)
        )
        FooterPill(
            text = "LIVE",
            bg = JuggerColors.AzulRey,
            textColor = Color.White,
            modifier = Modifier.weight(1.2f)
        )
        FooterPill(
            text = "JUGGER",
            bg = JuggerColors.Carmesi,
            textColor = Color.White,
            modifier = Modifier.weight(1.2f)
        )
    }
}

@Composable
private fun FooterPill(
    text: String,
    bg: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
            .background(bg)
            .padding(vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = BebasNeueFontFamily,
            fontSize = 16.sp,
            letterSpacing = 2.5.sp,
            color = textColor,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Tarjeta Hero institucional inspirada en las portadas del Reglamento Oficial 2025.
 */
@Composable
fun JuggerHeroHeader(
    isArbitralLine: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit = {}
) {
    val gradientColors = if (isArbitralLine) {
        listOf(JuggerColors.CarmesiOscuro, JuggerColors.Carmesi, JuggerColors.AzulRey)
    } else {
        listOf(JuggerColors.AzulNoche, JuggerColors.AzulRey, JuggerColors.AzulAcero)
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(gradientColors))
                .padding(18.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArbitralLine) {
                                "COMITÉ ARBITRAL · 2025–2026"
                            } else {
                                "JUEGO Y COMUNIDAD · 2025–2026"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.88f),
                            letterSpacing = 1.6.sp
                        )
                        Text(
                            text = "JUGGER",
                            fontFamily = BebasNeueFontFamily,
                            fontSize = 44.sp,
                            lineHeight = 44.sp,
                            letterSpacing = 2.sp,
                            color = Color.White
                        )
                        Text(
                            text = "C O L O M B I A",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 3.5.sp,
                            color = JuggerColors.Oro
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        shadowElevation = 4.dp
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.logo_jugger_colombia),
                            contentDescription = "Logo Jugger Colombia",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(64.dp)
                                .padding(6.dp)
                        )
                    }
                }

                content()
            }
        }
    }
}

/**
 * Tarjeta estándar de APPJugger con borde sutil acorde al Manual de Marca (#DCE2EC / #253655).
 */
@Composable
fun BrandCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        content = content
    )
}
