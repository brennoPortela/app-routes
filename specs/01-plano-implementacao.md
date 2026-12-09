# Plano de Implementação: Migração Firebase para GCP Nativo & Routes API

## 1. Visão Geral Executiva

Este documento define o plano técnico de engenharia para migrar a camada de backend e serviços de mapas do aplicativo **Vendedores Minum** da arquitetura Firebase legada para o ecossistema corporativo do **Google Cloud Platform (GCP)**, integrando a nova **Routes API (v2)**.

### 1.1 Motivação e Objetivos Estratégicos
- **Desempenho Geoespacial Nativo**: Substituir a filtragem manual em memória (bounding box + fórmula Haversine no cliente) por consultas espaciais indexadas no PostgreSQL com extensão PostGIS (`ST_DWithin`, `ST_Distance`).
- **Otimização de Rotas de Alta Precisão**: Migrar o cálculo de rotas (atualmente distribuído entre heurísticas locais e chamadas Mapbox) para a nova **Google Routes API**, aproveitando o algoritmo avançado de TSP (Traveling Salesperson Problem) com `optimizeWaypointOrder: true` e tráfego em tempo real no Brasil.
- **Governança Corporativa e Confiabilidade**: Desacoplar regras de negócio das regras do Realtime Database/Firestore, centralizando a lógica em um microsserviço no **Cloud Run** com controle estrito de concorrência, idempotência e observabilidade via **Cloud Operations Suite**.
- **Compatibilidade de Identidade**: Transição suave do Firebase Authentication para o **Google Cloud Identity Platform** sem quebra de sessão dos vendedores ou perda de credenciais.

---

## 2. Mapeamento de Serviços (De -> Para)

| Componente Atual (Firebase / Legado) | Componente Alvo (Google Cloud Platform) | Justificativa Técnica & Benefícios |
| :--- | :--- | :--- |
| **Firebase Realtime Database / Firestore** (`customers`, `plannedRoutes`, `plannedRouteStops`, `visitAttendances`, `visitEvents`) | **Cloud SQL para PostgreSQL 16 (com PostGIS)** | Integridade referencial ACID, tipos de dados estritos, consultas geoespaciais indexadas via GiST/SP-GiST, auditoria e facilidade de reporting BI. |
| **Firebase Authentication** (Email/Password, Tokens JWT) | **Google Cloud Identity Platform** | Mesma infraestrutura subjacente de autenticação, tokens compatíveis, suporte a MFA, auditoria Cloud Logging e SLAs corporativos. |
| **Firebase Cloud Functions** (`geocodeAddress`, gatilhos assíncronos) | **Cloud Run (Backend REST/gRPC Containerizado)** | Execução em contêineres sem restrição de runtime (ex: Ktor, Node.js ou Go), suporte a concorrência alta (até 1000 req/instância), cold-start reduzido e conexão de baixa latência ao Cloud SQL via Unix Domain Socket ou VPC Serverless Connector. |
| **Mapbox Directions API & Heurística Local** (Nearest Neighbor) | **Google Cloud Routes API v2** (`computeRoutes` & `computeRouteMatrix`) | Solução unificada de tráfego brasileiro, cálculo automático de roteamento ótimo multi-pontos, polyline codificada e controle fino de custos via `X-Goog-FieldMask`. |
| **Firebase Config / Hardcoded Keys** | **Secret Manager** | Armazenamento criptografado de credenciais de banco, chaves de API e tokens de integração (ex: Odoo CRM). |
| **Logs de Console / Crashlytics** | **Cloud Logging & Cloud Monitoring** | Rastreamento distribuído com Cloud Trace, métricas de SLA e alertas automáticos de falha em rotas ou check-ins. |

---

## 3. Diagrama de Arquitetura Alvo

O fluxo a seguir ilustra a topologia de produção no GCP, com o isolamento entre camadas de borda, computação e persistência:

```mermaid
flowchart TD
    subgraph ClientLayer["Camada de Cliente (Mobile)"]
        App["App Vendedores Minum<br/>(Android Jetpack Compose / iOS)"]
    end

    subgraph EdgeLayer["Borda & Segurança GCP"]
        LB["Cloud Load Balancing<br/>(HTTPS Terminação / SSL)"]
        Armor["Cloud Armor<br/>(WAF / Rate Limiting)"]
    end

    subgraph AuthLayer["Identidade & Acesso"]
        IdP["Google Cloud Identity Platform<br/>(JWT / OIDC / RBAC)"]
    end

    subgraph ComputeLayer["Camada de Aplicação (Serverless VPC)"]
        CloudRun["Cloud Run Backend<br/>(API Service: southamerica-east1)<br/>- /api/v1/customers<br/>- /api/v1/routes<br/>- /api/v1/attendances<br/>- /api/v1/geocode"]
    end

    subgraph DataLayer["Camada de Persistência & Segredos (VPC Privada)"]
        CloudSQL[("Cloud SQL PostgreSQL 16<br/>+ Extensão PostGIS<br/>(Tabelas Relacionais & Geo)")]
        Secrets["Secret Manager<br/>(DB Passwords, Routes API Key)"]
    end

    subgraph ExternalServices["Serviços Externos & Integrações"]
        RoutesAPI["Google Routes API v2<br/>(computeRoutes / Matrix)"]
        OdooERP["Odoo CRM / ERP<br/>(Sincronização de Visitas)"]
    end

    %% Fluxos de Comunicação
    App -- "1. Autenticação (Email/Senha)" --> IdP
    IdP -- "2. Retorna JWT Bearer Token" --> App
    App -- "3. Requisições REST/HTTPS + JWT" --> Armor
    Armor --> LB
    LB --> CloudRun
    
    CloudRun -- "4. Valida Assinatura do Token (JWKS)" --> IdP
    CloudRun -- "5. Lê Segredos no Startup" --> Secrets
    CloudRun -- "6. Consultas SQL + PostGIS (IP Privado)" --> CloudSQL
    CloudRun -- "7. Otimização de Rota & Tráfego" --> RoutesAPI
    CloudRun -. "8. Sync Assíncrono de Eventos de Visita" .-> OdooERP
```

---

## 4. Fluxo de Execução Ponta a Ponta

### 4.1 Autenticação e Autorização
1. O aplicativo móvel submete as credenciais do vendedor (`email` e `password`) ao Identity Platform.
2. O Identity Platform emite um `IdToken` (JWT) contendo o UID do usuário e claims customizados (ex: `role: salesperson`, `companyId`, `state: SP`).
3. Em todas as requisições para a API no Cloud Run, o app envia o header `Authorization: Bearer <token>`.
4. O middleware do Cloud Run valida o token contra o endpoint JWKS do Google (`https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com`), extrai o `uid` e verifica o status ativo do vendedor no banco local antes de liberar operações críticas.

### 4.2 Busca de Clientes Próximos (Substituição de Bounding Box + Haversine)
1. O vendedor solicita prospects no raio de $R$ km (1, 2, 5, 10 ou 20 km) a partir de uma coordenada de origem.
2. O app chama `GET /api/v1/customers/nearby?lat=-23.55&lng=-46.63&radiusKm=5&segment=Varejo`.
3. O Cloud Run executa uma query PostGIS utilizando o operador esferoidal `ST_DWithin` com índice espacial GiST:
   ```sql
   SELECT id, name, address, ST_Y(location::geometry) as latitude, ST_X(location::geometry) as longitude,
          ST_Distance(location, ST_SetSRID(ST_MakePoint(:lng, :lat), 4326)::geography) as distance_meters
   FROM customers
   WHERE active = TRUE
     AND ST_DWithin(location, ST_SetSRID(ST_MakePoint(:lng, :lat), 4326)::geography, :radiusMeters)
   ORDER BY distance_meters ASC;
   ```
4. A resposta retorna em menos de 50ms, eliminando tráfego de dados volumoso para o aparelho e desonerando o processamento do dispositivo móvel.

### 4.3 Criação e Otimização de Rotas (Routes API v2)
1. O vendedor seleciona até 25 paradas para o dia e clica em "Otimizar e Iniciar Rota".
2. O app envia `POST /api/v1/routes/optimize` com a coordenada de origem e os IDs dos clientes selecionados.
3. O Cloud Run:
   - Verifica e consome a cota diária do vendedor (`daily_route_quotas`, limite padrão de 5 rotas/dia).
   - Monta o payload para a **Google Routes API v2** (`/directions/v2:computeRoutes`) configurando `optimizeWaypointOrder: true`.
   - Inclui o header obrigatório `X-Goog-FieldMask` para solicitar apenas: `routes.duration`, `routes.distanceMeters`, `routes.polyline.encodedPolyline`, `routes.optimizedIntermediateWaypointIndex`, `routes.legs.steps`.
   - Persiste a rota em `planned_routes` e as paradas reordenadas em `planned_route_stops`.
4. O app recebe a polilinha codificada de alta resolução e a ordem ótima das paradas.

### 4.4 Atendimento e Registro de Visitas (Check-in / Check-out / Feedback)
1. Quando o vendedor chega ao cliente, o app captura a coordenada GPS e aciona `POST /api/v1/routes/{routeId}/stops/{stopId}/checkin`.
2. O backend valida a distância entre a posição do vendedor e o cliente (`ST_Distance <= 100m` como tolerância configurável) e registra a data/hora do servidor.
3. No encerramento da visita (`checkout` e envio de `feedback`), o backend atualiza a tabela `visit_attendances` e grava um registro imutável em `visit_events`.
4. Se o cliente possuir `odoo_lead_id`, um worker assíncrono envia o feedback para o Odoo via XML-RPC/JSON-RPC para gerar a atividade comercial correspondente.

---

## 5. Estratégia de Transição e Mitigação de Riscos

Para evitar interrupções operacionais das equipes de campo, adota-se o padrão **Strangler Fig (Estrangulamento)**:

1. **Fase 1 - Provisionamento e Carga Inicial**:
   - Criação da infraestrutura GCP (VPC, Cloud SQL, Secret Manager, Cloud Run).
   - Carga inicial dos clientes históricos do Firestore/RTDB para o Cloud SQL via script ETL.
2. **Fase 2 - Dual-Write & Testes Sombra (Shadow Run)**:
   - O aplicativo móvel recebe uma atualização apontando para o Cloud Run.
   - O Cloud Run grava no Cloud SQL e, de forma assíncrona, espelha as atualizações essenciais no Realtime Database legado enquanto o backoffice antigo ainda for utilizado.
3. **Fase 3 - Virada de Chave (Cutover Definitivo)**:
   - Desativação dos listeners de gravação no Firebase.
   - O app passa a operar 100% via API Cloud Run + Cloud SQL.
   - Desativação das regras do Realtime Database e Cloud Functions legadas.

