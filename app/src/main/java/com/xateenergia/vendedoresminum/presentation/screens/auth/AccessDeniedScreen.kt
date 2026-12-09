package com.xateenergia.vendedoresminum.presentation.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.xateenergia.vendedoresminum.presentation.components.MinumButton
import com.xateenergia.vendedoresminum.presentation.components.MinumCallout
import com.xateenergia.vendedoresminum.presentation.theme.MinumCalloutTone
import com.xateenergia.vendedoresminum.presentation.theme.MinumColors
import com.xateenergia.vendedoresminum.presentation.theme.MinumSizes
import com.xateenergia.vendedoresminum.presentation.theme.MinumSpacing
import com.xateenergia.vendedoresminum.presentation.theme.MinumTextStyles
import com.xateenergia.vendedoresminum.presentation.theme.MinumTone

@Composable
fun AccessDeniedScreen(
    message: String,
    onBackToLogin: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MinumColors.Page)
            .padding(MinumSpacing.Xl),
        verticalArrangement = Arrangement.spacedBy(MinumSpacing.Lg, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(MinumSizes.EmptyIconBox)
                .clip(CircleShape)
                .background(MinumTone.Bad.colors.container),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = MinumTone.Bad.colors.content,
                modifier = Modifier.size(MinumSizes.IconNavigation)
            )
        }
        Text(
            text = "Acesso bloqueado",
            style = MinumTextStyles.PageTitle,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() }
        )
        MinumCallout(tone = MinumCalloutTone.Danger, text = message)
        MinumButton(
            text = "Voltar ao login",
            onClick = onBackToLogin,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
