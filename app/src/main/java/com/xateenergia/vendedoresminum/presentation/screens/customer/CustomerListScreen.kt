package com.xateenergia.vendedoresminum.presentation.screens.customer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import com.xateenergia.vendedoresminum.presentation.components.AppScaffold
import com.xateenergia.vendedoresminum.presentation.components.CustomerListCard
import com.xateenergia.vendedoresminum.presentation.components.EmptyState
import com.xateenergia.vendedoresminum.presentation.components.MinumBusyBar
import com.xateenergia.vendedoresminum.presentation.components.MinumCallout
import com.xateenergia.vendedoresminum.presentation.components.MinumPageHeader
import com.xateenergia.vendedoresminum.presentation.components.MinumPill
import com.xateenergia.vendedoresminum.presentation.components.MinumTextFieldDefaults
import com.xateenergia.vendedoresminum.presentation.theme.MinumCalloutTone
import com.xateenergia.vendedoresminum.presentation.theme.MinumSpacing
import com.xateenergia.vendedoresminum.presentation.theme.MinumTextStyles
import com.xateenergia.vendedoresminum.presentation.theme.MinumTone
import com.xateenergia.vendedoresminum.presentation.vocabulary.MinumFormat

@Composable
fun CustomerListScreen(
    onBack: () -> Unit,
    onCustomerClick: (Long) -> Unit,
    viewModel: CustomerListViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    CustomerListContent(
        state = state,
        onBack = onBack,
        onCustomerClick = onCustomerClick,
        onQueryChange = viewModel::setQuery
    )
}

/** Corpo sem ViewModel: usado pela tela e pelas capturas de tela dos testes. */
@Composable
internal fun CustomerListContent(
    state: CustomerListUiState,
    onBack: () -> Unit,
    onCustomerClick: (Long) -> Unit,
    onQueryChange: (String) -> Unit
) {

    AppScaffold(title = "Clientes", onBack = onBack) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(top = MinumSpacing.Xl),
            verticalArrangement = Arrangement.spacedBy(MinumSpacing.Md)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = MinumSpacing.ScreenHorizontal),
                verticalArrangement = Arrangement.spacedBy(MinumSpacing.Md)
            ) {
                MinumPageHeader(
                    eyebrow = "Base compartilhada",
                    title = "Clientes do seu território",
                    lead = "Consulte dados e contatos antes de iniciar a visita.",
                    trailing = if (state.isSyncing) {
                        { MinumPill(text = "Atualizando", tone = MinumTone.Mint, small = true) }
                    } else {
                        null
                    }
                )
                OutlinedTextField(
                    value = state.query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    label = { Text("Buscar cliente, cidade ou endereço") },
                    colors = MinumTextFieldDefaults.colors()
                )
                if (state.isSyncing) {
                    MinumBusyBar(modifier = Modifier.fillMaxWidth())
                }
                Text(text = MinumFormat.count(state.customers.size, "cliente encontrado", "clientes encontrados"), style = MinumTextStyles.Help)
                state.syncMessage?.let { message ->
                    MinumCallout(tone = MinumCalloutTone.Danger, text = message)
                }
            }

            if (state.customers.isEmpty()) {
                EmptyState(
                    title = "Nenhum cliente encontrado",
                    message = if (state.query.isBlank()) {
                        "Os clientes aparecem aqui quando uma rota for carregada."
                    } else {
                        "Nada corresponde a \"${state.query}\". Confira a escrita ou limpe a busca."
                    },
                    actionLabel = if (state.query.isBlank()) null else "Limpar busca",
                    onAction = { onQueryChange("") },
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(
                        start = MinumSpacing.ScreenHorizontal,
                        end = MinumSpacing.ScreenHorizontal,
                        bottom = MinumSpacing.Xl
                    ),
                    verticalArrangement = Arrangement.spacedBy(MinumSpacing.Sm)
                ) {
                    items(state.customers, key = { it.id }) { customer ->
                        CustomerListCard(
                            customer = customer,
                            onClick = { onCustomerClick(customer.id) }
                        )
                    }
                }
            }
        }
    }
}
