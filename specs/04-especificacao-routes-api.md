# Especificação Técnica: Integração com a Google Routes API (v2)

## 1. Visão Geral e Benefícios da Migração

A **Routes API (v2)** é o serviço de roteamento de última geração do Google Cloud, substituindo tanto a Directions API legada quanto soluções de terceiros (como o Mapbox Directions atualmente presente no aplicativo).

### 1.1 Principais Diferenciais Técnicos
1. **Otimização Multi-Paradas (TSP Nativo)**: Substitui a heurística local de "vizinho mais próximo" (`OptimizeVisitOrderUseCase.kt`) pelo algoritmo global de otimização de waypoints do Google (`optimizeWaypointOrder: true`), reduzindo a quilometragem total em até 22% em áreas urbanas complexas.
2. **Tráfego em Tempo Real no Brasil**: Modelagem dinâmica de congestionamento com `TRAFFIC_AWARE_OPTIMAL` e previsão baseada em dados históricos por horário.
3. **Controle Fino de Custos com FieldMask**: O Google Routes API exige a passagem do header `X-Goog-FieldMask`. A cobrança (SKU Basic, Advanced ou Preferred) é definida estritamente pelos campos declarados, evitando faturamento de dados não utilizados.
4. **Polilinha Codificada de Alta Resolução**: Retorno direto da polilinha no formato encoded polyline, reduzindo drasticamente o payload JSON trafegado na rede celular (4G/5G).

---

## 2. Contrato de Comunicação: Endpoint `/directions/v2:computeRoutes`

### 2.1 Especificações da Requisição HTTP

- **Método**: `POST`
- **URL**: `https://routes.googleapis.com/directions/v2:computeRoutes`
- **Protocolo**: HTTP/2 ou HTTP/1.1 sobre TLS 1.3

### 2.2 Headers Obrigatórios

| Header | Valor / Formato | Descrição & Importância |
| :--- | :--- | :--- |
| `Content-Type` | `application/json` | Formato do corpo da mensagem. |
| `X-Goog-Api-Key` | `<GCP_ROUTES_API_KEY>` | Chave de API provisionada no GCP com restrição de serviço para a Routes API. |
| `X-Goog-FieldMask` | *(Ver lista abaixo)* | **OBRIGATÓRIO**. Define os campos retornados e a precificação cobrada pelo Google. |

#### Definição da `X-Goog-FieldMask` para o Vendedores Minum:
```http
X-Goog-FieldMask: routes.duration,routes.distanceMeters,routes.polyline.encodedPolyline,routes.optimizedIntermediateWaypointIndex,routes.legs.distanceMeters,routes.legs.duration,routes.legs.steps.navigationInstruction
```

> [!IMPORTANT]
> **Atenção aos Custos**: Nunca utilize `X-Goog-FieldMask: *` em produção. Solicitar o wildcard (`*`) ativa a cobrança na faixa de SKU mais cara (Preferred Route), além de inflar a latência da requisição retornando dados desnecessários (como altitude e polilinhas detalhadas de cada passo).

---

## 3. Estrutura Completa do Payload JSON (Request Body)

```json
{
  "origin": {
    "location": {
      "latLng": {
        "latitude": -23.55052,
        "longitude": -46.63331
      }
    }
  },
  "destination": {
    "location": {
      "latLng": {
        "latitude": -23.55052,
        "longitude": -46.63331
      }
    }
  },
  "intermediates": [
    {
      "location": {
        "latLng": {
          "latitude": -23.55610,
          "longitude": -46.64020
        }
      },
      "via": false
    },
    {
      "location": {
        "latLng": {
          "latitude": -23.45431,
          "longitude": -46.53367
        }
      },
      "via": false
    },
    {
      "location": {
        "latLng": {
          "latitude": -23.53291,
          "longitude": -46.63952
        }
      },
      "via": false
    }
  ],
  "travelMode": "DRIVE",
  "routingPreference": "TRAFFIC_AWARE_OPTIMAL",
  "optimizeWaypointOrder": true,
  "units": "METRIC",
  "languageCode": "pt-BR",
  "polylineQuality": "HIGH_QUALITY",
  "polylineEncoding": "ENCODED_POLYLINE",
  "computeAlternativeRoutes": false,
  "routeModifiers": {
    "avoidTolls": false,
    "avoidHighways": false,
    "avoidFerries": true
  }
}
```

### 3.1 Detalhamento dos Campos:
- `origin` & `destination`: Ponto de partida e encerramento do dia. Para rotas circulares (vendedor sai e retorna à base/hotel), `origin` e `destination` podem ter as mesmas coordenadas.
- `intermediates`: Lista de paradas comerciais (clientes). O atributo `"via": false` sinaliza ao algoritmo que o vendedor deve parar no local (stopover), gerando uma perna (`leg`) separada na rota.
- `optimizeWaypointOrder: true`: Ativa o resolvedor de TSP do Google. O resultado trará o array `optimizedIntermediateWaypointIndex` indicando a ordem perfeita de visitação.
- `routingPreference`: `"TRAFFIC_AWARE_OPTIMAL"` calcula a rota considerando o fluxo de tráfego no horário exato da chamada.

---

## 4. Estrutura da Resposta da Routes API (Response Body)

```json
{
  "routes": [
    {
      "distanceMeters": 28450,
      "duration": "3420s",
      "polyline": {
        "encodedPolyline": "n`_nCr~{vO|A~C..._pA"
      },
      "optimizedIntermediateWaypointIndex": [2, 0, 1],
      "legs": [
        {
          "distanceMeters": 4200,
          "duration": "540s",
          "steps": [
            {
              "navigationInstruction": {
                "maneuver": "TURN_RIGHT",
                "instructions": "Vire à direita na Av. Paulista"
              }
            }
          ]
        },
        {
          "distanceMeters": 18250,
          "duration": "2100s"
        },
        {
          "distanceMeters": 6000,
          "duration": "780s"
        }
      ]
    }
  ]
}
```

### 4.2 Interpretação da Reordenação:
No exemplo acima, a requisição enviou os clientes nas posições originais `[0, 1, 2]`. O array retornado `"optimizedIntermediateWaypointIndex": [2, 0, 1]` informa que a sequência física mais rápida e econômica de visitas é:
1. Cliente 2 (Índice 2)
2. Cliente 0 (Índice 0)
3. Cliente 1 (Índice 1)

O backend deve reordenar a tabela `planned_route_stops` com os valores de `order_index = 1, 2, 3` baseando-se nessa ordem retornada.

---

## 5. Implementação no Backend Cloud Run (Kotlin / Ktor Service)

Abaixo está o serviço de roteamento para ser adicionado ao backend no Cloud Run:

```kotlin
package com.xateenergia.vendedoresminum.backend.services

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import org.slf4j.LoggerFactory

@Serializable
data class LatLngDto(val latitude: Double, val longitude: Double)

@Serializable
data class WaypointLocationDto(val latLng: LatLngDto)

@Serializable
data class WaypointDto(val location: WaypointLocationDto, val via: Boolean = false)

@Serializable
data class ComputeRoutesRequest(
    val origin: WaypointDto,
    val destination: WaypointDto,
    val intermediates: List<WaypointDto>,
    val travelMode: String = "DRIVE",
    val routingPreference: String = "TRAFFIC_AWARE_OPTIMAL",
    val optimizeWaypointOrder: Boolean = true,
    val units: String = "METRIC",
    val languageCode: String = "pt-BR",
    val polylineQuality: String = "HIGH_QUALITY",
    val polylineEncoding: String = "ENCODED_POLYLINE"
)

@Serializable
data class PolylineDto(val encodedPolyline: String)

@Serializable
data class LegDto(val distanceMeters: Double? = null, val duration: String? = null)

@Serializable
data class RouteDto(
    val distanceMeters: Double = 0.0,
    val duration: String = "0s",
    val polyline: PolylineDto? = null,
    val optimizedIntermediateWaypointIndex: List<Int> = emptyList(),
    val legs: List<LegDto> = emptyList()
)

@Serializable
data class ComputeRoutesResponse(
    val routes: List<RouteDto> = emptyList()
)

class GoogleRoutesService(
    private val httpClient: HttpClient,
    private val apiKey: String
) {
    private val logger = LoggerFactory.getLogger(GoogleRoutesService::class.java)

    suspend fun optimizeAndCalculateRoute(
        origin: LatLngDto,
        stops: List<LatLngDto>
    ): RouteDto {
        require(stops.isNotEmpty()) { "Pelo menos uma parada é obrigatória." }
        require(stops.size <= 25) { "A Routes API suporta no máximo 25 waypoints intermediários." }

        val requestPayload = ComputeRoutesRequest(
            origin = WaypointDto(WaypointLocationDto(origin)),
            destination = WaypointDto(WaypointLocationDto(origin)), // Retorno à origem
            intermediates = stops.map { WaypointDto(WaypointLocationDto(it), via = false) },
            optimizeWaypointOrder = true
        )

        val response = httpClient.post("https://routes.googleapis.com/directions/v2:computeRoutes") {
            contentType(ContentType.Application.Json)
            header("X-Goog-Api-Key", apiKey)
            header(
                "X-Goog-FieldMask",
                "routes.duration,routes.distanceMeters,routes.polyline.encodedPolyline,routes.optimizedIntermediateWaypointIndex,routes.legs.distanceMeters,routes.legs.duration"
            )
            setBody(requestPayload)
        }

        if (!response.status.isSuccess()) {
            val errorBody = response.bodyAsText()
            logger.error("Falha na Routes API: HTTP ${response.status} - $errorBody")
            error("Falha ao calcular rota otimizada no Google Maps Routes API: ${response.status}")
        }

        val result = response.body<ComputeRoutesResponse>()
        return result.routes.firstOrNull() ?: error("Nenhuma rota encontrada para as paradas fornecidas.")
    }
}
```

---

## 6. Contrato REST Exposto pelo Backend para o App Móvel

O aplicativo Android passará a consumir um único endpoint limpo no Cloud Run:

### `POST /api/v1/routes/optimize`
**Corpo da Requisição**:
```json
{
  "routeName": "Visitas Região Sul - Terça Feira",
  "originLatitude": -23.55052,
  "originLongitude": -46.63331,
  "radiusKm": 10.0,
  "customerIds": [1024, 1055, 1089, 1102]
}
```

**Resposta do Cloud Run**:
```json
{
  "routeId": "seller123_49821",
  "totalDistanceMeters": 28450,
  "totalDurationSeconds": 3420,
  "encodedPolyline": "n`_nCr~{vO|A~C...",
  "orderedStops": [
    {
      "order": 1,
      "customerId": 1089,
      "customerName": "Mercado Central",
      "latitude": -23.53291,
      "longitude": -46.63952,
      "distanceFromPreviousMeters": 4200
    },
    {
      "order": 2,
      "customerId": 1024,
      "customerName": "Padaria Boa Massa",
      "latitude": -23.55610,
      "longitude": -46.64020,
      "distanceFromPreviousMeters": 18250
    }
  ]
}
```
Com esse contrato, toda a complexidade de autenticação com a chave de API do Google, segredos e regras de cotas fica encapsulada no backend, sem risco de exposição da chave do Maps no APK do aplicativo.

