package com.xateenergia.vendedoresminum.presentation.screens.auth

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import com.xateenergia.vendedoresminum.presentation.components.MinumButton
import com.xateenergia.vendedoresminum.presentation.components.MinumCallout
import com.xateenergia.vendedoresminum.presentation.components.MinumCard
import com.xateenergia.vendedoresminum.presentation.components.MinumLogo
import com.xateenergia.vendedoresminum.presentation.components.MinumLogoVariant
import com.xateenergia.vendedoresminum.presentation.components.MinumPageHeader
import com.xateenergia.vendedoresminum.presentation.components.MinumTextButton
import com.xateenergia.vendedoresminum.presentation.components.MinumTextFieldDefaults
import com.xateenergia.vendedoresminum.presentation.theme.MinumCalloutTone
import com.xateenergia.vendedoresminum.presentation.theme.MinumColors
import com.xateenergia.vendedoresminum.presentation.theme.MinumSizes
import com.xateenergia.vendedoresminum.presentation.theme.MinumSpacing
import com.xateenergia.vendedoresminum.presentation.theme.MinumTextStyles

/**
 * Login sem equivalente nos mockups: aplica o tema com a faixa escura da barra
 * lateral do backoffice (`--mn-sidebar`) e o card branco de formulario.
 */
@Composable
fun LoginScreen(
    state: AuthUiState,
    onSignIn: (String, String) -> Unit,
    onPasswordReset: (String) -> Unit,
    onMessageShown: () -> Unit
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.infoMessage) {
        val message = state.infoMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onMessageShown()
    }

    Scaffold(
        containerColor = MinumColors.Page,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(MinumSizes.LoginHeroHeight)
                    .background(MinumColors.Sidebar)
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = MinumSpacing.Xl, vertical = MinumSpacing.Xxl),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                MinumLogo(
                    variant = MinumLogoVariant.OnDark,
                    modifier = Modifier
                        .fillMaxWidth(LOGO_WIDTH_FRACTION)
                        .height(MinumSizes.LogoMedium)
                )
                Spacer(Modifier.height(MinumSpacing.Md))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(MinumSpacing.Sm + MinumSpacing.Xxs / 2)
                            .clip(CircleShape)
                            .background(MinumColors.Accent)
                    )
                    Text(
                        text = "Sua operação, em movimento.",
                        style = MinumTextStyles.PageLead,
                        color = MinumColors.OnDark,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(Modifier.height(MinumSpacing.Xxl + MinumSpacing.Lg))

                MinumCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(MinumSpacing.Xl),
                    verticalArrangement = Arrangement.spacedBy(MinumSpacing.Md)
                ) {
                    MinumPageHeader(
                        title = "Acesso do vendedor",
                        lead = "Planeje rotas e registre cada visita com segurança."
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("E-mail") },
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        enabled = !state.isSubmitting,
                        colors = MinumTextFieldDefaults.colors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Senha") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (showPassword) "Ocultar senha" else "Mostrar senha"
                                )
                            }
                        },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        enabled = !state.isSubmitting,
                        colors = MinumTextFieldDefaults.colors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    state.errorMessage?.let { message ->
                        MinumCallout(tone = MinumCalloutTone.Danger, text = message)
                    }
                    MinumButton(
                        text = if (state.isSubmitting) "Entrando..." else "Entrar",
                        onClick = { onSignIn(email, password) },
                        enabled = !state.isSubmitting,
                        loading = state.isSubmitting,
                        modifier = Modifier.fillMaxWidth()
                    )
                    MinumTextButton(
                        text = if (state.isPasswordResetSending) "Enviando recuperação..." else "Esqueci minha senha",
                        onClick = { onPasswordReset(email) },
                        enabled = !state.isSubmitting && !state.isPasswordResetSending,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

private const val LOGO_WIDTH_FRACTION = 0.56f
