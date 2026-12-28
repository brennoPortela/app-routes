# Backend do app (Kotlin/Ktor)

Servidor próprio entre o app e o Odoo: **App Android → backend → Odoo**.
O app nunca fala com o Odoo nem guarda a chave de API (um APK pode ser
descompilado). Só o backend conhece a chave, por variável de ambiente.

Nesta fase o backend faz uma coisa: recebe o comentário da visita e o posta
como **nota interna** no histórico (chatter) do cliente no Odoo 18. O ID do
cliente no app é o ID do **lead** (`crm.lead`): a nota vai para o lead,
inclusive se ele estiver arquivado (perdido).

## Configuração

Copie `.env.example` para `backend/.env` (fica fora do Git) ou defina as
variáveis de ambiente (no Cloud Run, pelo Secret Manager):

| Variável | O que é |
|---|---|
| `ODOO_URL` | `https://portal.minum.com.br` |
| `ODOO_DB` | nome da base do Odoo.sh |
| `ODOO_USER` | usuário dono da chave de API |
| `ODOO_API_KEY` | chave de API desse usuário. Nunca no código nem no Git |
| `ODOO_POSTAR_NOTAS` | `false` (padrão): só confere login e cliente, não posta. `true`: posta de verdade |
| `APP_TOKEN_TESTE` | login único de teste do app (Bearer), mínimo de 24 caracteres |
| `PORT` | porta HTTP (padrão 8080) |

**Não poste notas de teste na base de produção.** Sem uma base de staging,
deixe `ODOO_POSTAR_NOTAS=false`: o backend faz o login, confere se o cliente
existe (o lead) e marca a visita como `SIMULADO`, sem escrever nada no Odoo.

## Rodar

```bash
./gradlew :backend:run          # sobe em http://0.0.0.0:8080
./gradlew :backend:test         # testes (Odoo simulado, nada sai da máquina)
```

## Deploy no Cloud Run

O workflow [`deploy-backend.yml`](../.github/workflows/deploy-backend.yml) monta a imagem, confere se ela
sobe e publica no Cloud Run. A criação do projeto, dos segredos e do serviço está em
[`specs/05`](../specs/05-checklist-infraestrutura-gcp.md).

Para montar a imagem no computador (precisa do Docker):

```bash
./gradlew :backend:installDist
docker build -f backend/Dockerfile -t backend backend/build/install/backend
docker run --rm -p 8080:8080 --env-file backend/.env backend
```

## Ligar o app ao backend

No app, em **Configurações → Envio das visitas**, preencha seu nome, o endereço
do servidor e o código de acesso (o valor de `APP_TOKEN_TESTE`). Nada disso vai
dentro do APK.

- O APK de debug aceita `http://` para testar na mesma rede Wi-Fi, por exemplo
  `http://192.168.0.10:8080` (o IP do computador; libere a porta no firewall).
  Nesse caso o código de acesso trafega sem criptografia: use só numa rede de
  confiança. O APK de release aceita só `https://`.
- A parada precisa do ID do lead (`odoo_lead_id` na rota, ou o campo "ID do lead
  no Odoo" do Modo de teste). Sem ele, a visita fica "Aguardando vínculo com o Odoo".

| O que aparece no app | O que aconteceu |
|---|---|
| Pendente de envio / Falha no envio, vai tentar de novo | sem internet, servidor ou Odoo fora; o app tenta sozinho |
| Enviado | nota postada no lead |
| Conferido, sem nota no Odoo | `ODOO_POSTAR_NOTAS=false`. Não é postada depois, mesmo que a opção mude |
| Aguardando vínculo com o Odoo | parada sem ID do lead; volta para a fila quando o ID chegar com a rota |
| Envio recusado | erro definitivo. Corrija a causa, use `reprocessar` no backend e toque em "Tentar enviar agora" no app |

## Teste manual da conexão com o Odoo

Usa as mesmas variáveis. Por padrão **só lê**:

```bash
./gradlew :backend:conferirOdoo                          # login e uid
./gradlew :backend:conferirOdoo --args="--cliente 123"   # e o lead 123
```

Para postar uma nota de teste (só numa base de staging; o comando recusa a de produção):

```bash
./gradlew :backend:conferirOdoo --args="--cliente 123 --postar-nota-de-teste"
```

## API

Todas as rotas, menos `/saude`, pedem `Authorization: Bearer <APP_TOKEN_TESTE>`.

| Rota | O que faz |
|---|---|
| `GET /saude` | `ok` |
| `POST /visitas/{visitId}/comentario` | recebe o comentário (idempotente por `visitId`) |
| `GET /visitas/{visitId}/comentario` | status do envio |
| `POST /visitas/{visitId}/comentario/reprocessar` | tenta de novo uma visita com `ERRO` |
| `GET /visitas/comentarios?status=ERRO` | lista as visitas (filtro opcional) |
| `GET /odoo/clientes/{id}` | confere se o ID do cliente (lead) existe no Odoo |

Corpo do `POST`:

```jsonc
{
  "visitId": "3f6b1c2e-0000-4000-8000-000000000001",
  "clienteId": 123,         // ID do lead (crm.lead)
  "vendedor": "Ana Souza",
  "dataHora": "2026-12-23T14:05:00-03:00",
  "comentario": "Cliente pediu proposta"
}
```

Resposta: `{"visitId", "status", "tentativas", "odooMessageId", "erro", "temporario", "atualizadoEm"}`.
HTTP 202 enquanto `PENDENTE`, 200 nos demais, 409 se o mesmo `visitId` chegar com outro conteúdo.

| Status | Significado |
|---|---|
| `PENDENTE` | enviando ou esperando a próxima tentativa |
| `ENVIADO` | nota postada; `odooMessageId` é o ID da mensagem no Odoo |
| `SIMULADO` | `ODOO_POSTAR_NOTAS=false`: cliente conferido, nada postado |
| `ERRO` | falhou. `temporario=true`: o próximo reenvio do app tenta de novo. `false`: corrija a causa e use `reprocessar` |
| `PENDENTE_VINCULO` | o cliente não tem ID do Odoo; registrado em log, nada enviado |

## Como o envio funciona

- O `POST` responde em até 3 s. A nota é postada em segundo plano.
- Rede, timeout, HTTP 429 e 5xx: novas tentativas com espera de 2, 4, 8, 16 e 32 s (máximo de 60 s).
- Chave recusada, sem permissão, lead inexistente ou erro de dados: `ERRO`, sem nova tentativa sozinha.
- Login: `authenticate` uma vez, uid guardado. Se o Odoo negar acesso, faz login de novo uma vez.
- Sem duplicar: a nota leva o código da visita. Antes de postar, inclusive na primeira vez, o backend procura no Odoo uma nota com esse código e, se achar, usa a que já existe.
- Logs nunca levam a chave, o token nem o texto do comentário (só o tamanho).

## Limitações desta fase

- Os envios ficam na memória: se o backend reiniciar, a lista some. O app reenvia o que não viu confirmado, e a busca pelo código da visita evita a nota duplicada. Em produção: tabela no Cloud SQL.
- Login único de teste. O login de verdade (Identity Platform, `specs/01`) troca só a autenticação em `BackendModule.kt`.
- O nome do vendedor vem do app.
