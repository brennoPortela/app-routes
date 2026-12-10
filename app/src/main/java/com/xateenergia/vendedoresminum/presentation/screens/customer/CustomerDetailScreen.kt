package com.xateenergia.vendedoresminum.presentation.screens.customer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import com.xateenergia.vendedoresminum.domain.model.Customer
import com.xateenergia.vendedoresminum.presentation.components.AppScaffold
import com.xateenergia.vendedoresminum.presentation.components.EmptyState
import com.xateenergia.vendedoresminum.presentation.components.LoadingState
import com.xateenergia.vendedoresminum.presentation.components.MinumButton
import com.xateenergia.vendedoresminum.presentation.components.MinumCard
import com.xateenergia.vendedoresminum.presentation.components.MinumCardHeader
import com.xateenergia.vendedoresminum.presentation.components.MinumChip
import com.xateenergia.vendedoresminum.presentation.components.MinumDivider
import com.xateenergia.vendedoresminum.presentation.components.MinumEyebrow
import com.xateenergia.vendedoresminum.presentation.components.MinumPill
import com.xateenergia.vendedoresminum.presentation.components.MinumRowDivider
import com.xateenergia.vendedoresminum.presentation.theme.MinumColors
import com.xateenergia.vendedoresminum.presentation.theme.MinumSizes
import com.xateenergia.vendedoresminum.presentation.theme.MinumSpacing
import com.xateenergia.vendedoresminum.presentation.theme.MinumTextStyles
import com.xateenergia.vendedoresminum.presentation.theme.MinumTone
import com.xateenergia.vendedoresminum.presentation.utils.ExternalIntents
import java.util.Locale

/**
 * Detalhe do cliente. Visual de referencia: detalhe de parada no Historico do
 * backoffice (identificacao, endereco e blocos de dados em cards).
 */
@Composable
fun CustomerDetailScreen(
    customerId: Long,
    onBack: () -> Unit,
    viewModel: CustomerDetailViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(customerId) {
        viewModel.load(customerId)
    }

    CustomerDetailContent(
        state = state,
        onBack = onBack,
        onCall = { phone -> ExternalIntents.dial(context, phone) }
    )
}

/** Corpo sem ViewModel: usado pela tela e pelas capturas de tela dos testes. */
@Composable
internal fun CustomerDetailContent(
    state: CustomerDetailUiState,
    onBack: () -> Unit,
    onCall: (String?) -> Unit
) {
    AppScaffold(
        title = "Detalhes do cliente",
        onBack = onBack
    ) { padding ->
        when {
            state.isLoading -> LoadingState(
                message = "Carregando cliente...",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            )

            state.customer == null -> EmptyState(
                title = "Cliente indisponível",
                message = state.error ?: "Não foi possível carregar este cadastro.",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            )

            else -> {
                val customer = state.customer!!
                CustomerDetailsContent(
                    customer = customer,
                    onCall = { onCall(customer.phone) },
                    modifier = Modifier.padding(padding)
                )
            }
        }
    }
}

@Composable
private fun CustomerDetailsContent(
    customer: Customer,
    onCall: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = MinumSpacing.ScreenHorizontal, vertical = MinumSpacing.Xl),
        verticalArrangement = Arrangement.spacedBy(MinumSpacing.Md)
    ) {
        CustomerIdentityHeader(customer = customer, onCall = onCall)

        CustomerDetailSection(
            title = "Visão geral",
            subtitle = "Dados que identificam este cadastro."
        ) {
            CustomerDataRows(
                items = listOf(
                    CustomerDataItem("Oportunidade", customer.opportunity),
                    CustomerDataItem("Cliente original", customer.clientName),
                    CustomerDataItem("CNPJ/CPF", customer.cnpjCpf),
                    CustomerDataItem("ID externo", customer.externalId),
                    CustomerDataItem("Status do cadastro", if (customer.active) "Ativo" else "Inativo"),
                    CustomerDataItem("País", customer.country)
                )
            )
        }

        CustomerDetailSection(
            title = "Contato e localização",
            subtitle = "Use estas informações para chegar e falar com o cliente."
        ) {
            CustomerDataRows(
                items = listOf(
                    CustomerDataItem("Telefone", customer.phone),
                    CustomerDataItem("E-mail", customer.email),
                    CustomerDataItem("Logradouro", customer.address),
                    CustomerDataItem("Cidade", customer.city),
                    CustomerDataItem("Estado", customer.state),
                    CustomerDataItem("Latitude", customer.latitude.toDisplayCoordinate()),
                    CustomerDataItem("Longitude", customer.longitude.toDisplayCoordinate())
                )
            )
        }

        CustomerDetailSection(
            title = "Contexto comercial",
            subtitle = "Informações para preparar a abordagem."
        ) {
            CustomerDataRows(
                items = listOf(
                    CustomerDataItem("Segmento", customer.segment),
                    CustomerDataItem("Status comercial", customer.status),
                    CustomerDataItem("Estágio do funil", customer.pipelineStage),
                    CustomerDataItem("Receita esperada", customer.expectedRevenue),
                    CustomerDataItem("Responsável", customer.responsavel),
                    CustomerDataItem("Vendedor", customer.responsableSalesperson),
                    CustomerDataItem("Distribuidor", customer.distributor),
                    CustomerDataItem("Origem", customer.origem),
                    CustomerDataItem("Tags", customer.tags)
                )
            )
        }

        CustomerDetailSection(
            title = "Observações",
            subtitle = "Histórico e anotações recebidos da base."
        ) {
            CustomerDataRows(
                items = listOf(
                    CustomerDataItem("Notas", customer.notes),
                    CustomerDataItem("Última atualização", customer.ultimaAtualizacao)
                )
            )
        }
    }
}

@Composable
private fun CustomerIdentityHeader(
    customer: Customer,
    onCall: () -> Unit
) {
    val companyName = customer.clientName
        ?.takeIf { it.isNotBlank() && it != customer.name }
        ?: customer.cnpjCpf?.takeIf { it.isNotBlank() }

    MinumCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(MinumSpacing.Xxs)) {
            MinumEyebrow("Cliente")
            Text(
                text = customer.name.ifBlank { "Cliente sem nome" },
                style = MinumTextStyles.PageTitle,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            companyName?.let {
                Text(text = it, style = MinumTextStyles.Help, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MinumPill(
                text = if (customer.active) "Cadastro ativo" else "Cadastro inativo",
                tone = if (customer.active) MinumTone.Good else MinumTone.Neutral,
                small = true
            )
            customer.segment?.takeIf { it.isNotBlank() }?.let { segment ->
                MinumChip(text = segment, modifier = Modifier.weight(1f, fill = false))
            }
        }

        customer.fullAddress.takeIf { it.isNotBlank() }?.let { address ->
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(MinumSpacing.Xs)
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = "Endereço",
                    tint = MinumColors.SecondaryContent,
                    modifier = Modifier.size(MinumSizes.IconSmall + MinumSpacing.Xxs)
                )
                Text(
                    text = address,
                    style = MinumTextStyles.Callout,
                    color = MinumColors.Text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        MinumDivider()

        MinumButton(
            text = if (customer.phone.isNullOrBlank()) "Telefone indisponível" else "Ligar para cliente",
            onClick = onCall,
            enabled = !customer.phone.isNullOrBlank(),
            icon = Icons.Default.Call,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun CustomerDetailSection(
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit
) {
    MinumCard(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(MinumSpacing.Sm)
    ) {
        MinumCardHeader(title = title, help = subtitle)
        MinumDivider()
        content()
    }
}

private data class CustomerDataItem(
    val label: String,
    val value: String?
)

@Composable
private fun CustomerDataRows(items: List<CustomerDataItem>) {
    items.forEachIndexed { index, item ->
        CustomerDataRow(item)
        if (index < items.lastIndex) {
            MinumRowDivider()
        }
    }
}

@Composable
private fun CustomerDataRow(item: CustomerDataItem) {
    val value = item.value?.takeIf { it.isNotBlank() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = MinumSpacing.Xs)
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(MinumSpacing.Xxs)
    ) {
        Text(text = item.label, style = MinumTextStyles.MetricLabel)
        Text(
            text = value ?: "Não informado",
            style = MinumTextStyles.Callout,
            color = if (value != null) MinumColors.Text else MinumColors.TextSecondary
        )
    }
}

private fun Double.toDisplayCoordinate(): String = String.format(Locale.US, "%.6f", this)
