# Vendedores Minum

Aplicativo Android nativo para planejar visitas comerciais a partir de um prospecto principal e encontrar clientes próximos importados de uma planilha Excel.

## Arquitetura escolhida

O projeto segue MVVM em camadas:

- `data`: Room, DAOs, entidades, repositórios, importador Excel.
- `domain`: modelos de negócio, Haversine, filtros, busca por proximidade e otimização de ordem de visita.
- `presentation`: telas Jetpack Compose, ViewModels, navegação e componentes reutilizáveis.
- `utils`: normalização de cabeçalhos, formatação e cálculo geográfico.

A lógica crítica funciona offline: rotas, clientes e atendimentos ficam no Room e a busca por proximidade usa bounding box + Haversine localmente. Não há login nem Firebase: o app abre direto no Início e guarda tudo no aparelho; as visitas encerradas saem pela fila de envio para o [backend](backend/README.md), quando ele está configurado. A sessão é uma abstração local (`SessionProvider`).

## Funcionalidades implementadas

- Importação de `.xlsx` e `.xls` com Apache POI.
- Identificação flexível de cabeçalhos, mesmo com colunas fora de ordem.
- Validação de latitude e longitude.
- Persistência local com Room.
- Tela de nova visita com origem por coordenadas, mapa, localização atual ou cliente existente (sem busca por endereço nesta etapa).
- Busca por raio configurável: 1, 2, 5, 10 e 20 km.
- Filtros por segmento, cidade, estado, status, telefone e ativo.
- Mapa com marcador do prospecto, marcadores dos clientes próximos e linha da sequência selecionada.
- Lista inferior de clientes próximos com seleção, chamada, navegação e detalhes.
- Heurística de rota por vizinho mais próximo.
- Histórico simples de rotas planejadas.
- Configurações locais com DataStore.

## Como rodar

1. Abra a pasta do projeto no Android Studio (JDK 21).
2. Copie `local.properties.example` para `local.properties` (fica fora do Git).
3. Opcional: preencha `GOOGLE_MAPS_API_KEY`. Cada valor também pode vir de uma variável de ambiente com o mesmo nome.
4. Rode `./gradlew :app:testDebugUnitTest :app:assembleDebug`.

**Sem chave do Google** o app abre e funciona; só a navegação e o cálculo de rota pelo Google ficam indisponíveis. A chave do Maps/Navigation SDK fica embutida no APK (o SDK exige): a proteção real é restringi-la no Google Cloud pelo nome do pacote e pelo SHA-1 do certificado.

**No GitHub Actions** (todo push em `main` e `campo/**` e todo PR):

- `Build Android`: testes do `:shared` e do `:app`; capturas de tela (360 e 411 dp) comparadas com as aprovadas em `app/src/test/snapshots/images`; Android Lint (erro novo derruba o build; avisos antigos ficam em `app/lint-baseline.xml`); APK de debug e build de release; esquema dos bancos (`app/schemas`, `shared/schemas`) conferido no Git; busca de segredos no histórico (gitleaks). Publica o APK de debug (`apk-campo-debug-sem-chave`, guardado por 30 dias), o resultado dos testes e o relatório do Lint.

**Teste de campo:** siga o [checklist do teste de campo](docs/checklist-campo.md). No APK de debug, a rota do Modo de teste aparece em **Meu dia → Rota de teste**, com o fluxo completo de check-in, atendimento, ausência e fila de envio.
- `Build KMP iOS`: testes do `:shared` no simulador do iOS e o framework do Kotlin.
- O APK do CI sai **sem chave do Google**, de propósito: o repositório é público e qualquer pessoa logada pode baixar os artefatos e extrair a chave do APK.

Arquivos gerados que ficam no Git são regravados pelo workflow `Gravar capturas…` quando a mensagem do commit (em `campo/**`) pede: `[gravar-capturas]`, `[gravar-esquema]` ou `[gravar-base-lint]`. O commit do robô não dispara o CI; depois dele, faça outro push.

**Travamentos no teste em campo** (não há Crashlytics): com o celular no cabo, `adb logcat -b crash`. No build de debug o último travamento também fica salvo no aparelho (`CrashLog`).

## Backend (envio ao Odoo)

O módulo [`backend/`](backend/README.md) é o servidor próprio do app (Kotlin/Ktor): **app → backend → Odoo**. Ele recebe o comentário da visita e o posta como nota no histórico do cliente no Odoo. A chave de API do Odoo fica só nele, por variável de ambiente, nunca no app nem no Git. Configuração, teste manual e API estão no [README do backend](backend/README.md).

## Modo de teste (só no APK de debug)

Em **Configurações → Modo de teste (só no debug)**:

- **Carregar rota de exemplo:** paradas fictícias, completas e parciais, de `app/src/debug/assets/rota_exemplo.json`. Uma delas, sem coordenada, é recusada de propósito.
- **Criar parada onde estou** ou **nas coordenadas coladas:** aceita `-3.7319, -38.5267` ou um link do Google Maps.
- **ID do lead no Odoo:** opcional ao criar uma parada; é o cliente que recebe a nota. No arquivo de rota, o campo é `odoo_lead_id`.
- **Fila de envio:** sem servidor em Configurações, o envio é simulado (cerca de 3 segundos) e nada sai do aparelho. A chave "Simular falha no envio" deixa os itens pendentes, para testar a nova tentativa.

No APK de release esse modo não aparece. Sem servidor configurado, nada é enviado e as visitas ficam na fila.

## Modelo de planilha

A planilha precisa conter latitude e longitude. As demais colunas são opcionais.

Cabeçalhos aceitos incluem variações como:

- `nome`, `cliente`, `razao_social`
- `endereco`, `logradouro`
- `cidade`, `municipio`
- `estado`, `uf`
- `latitude`, `lat`
- `longitude`, `lng`, `lon`
- `telefone`, `celular`, `whatsapp`
- `segmento`, `categoria`
- `status`, `situacao`
- `observacoes`, `obs`

Veja `samples/clientes_modelo.csv` como referência visual de colunas.

## Observações técnicas

- A busca usa bounding box antes do Haversine para reduzir o volume de cálculo em bases grandes.
- A importação roda em `Dispatchers.IO`, evitando travar a interface.
- A rota otimizada atual é uma heurística simples de vizinho mais próximo, pronta para ser substituída por Google Directions API, OSRM, GraphHopper ou outro serviço.
- Para reduzir custo e dependência externa, uma evolução viável é trocar o mapa para OSMDroid/OpenStreetMap mantendo a mesma camada de domínio.

