# Infraestrutura na GCP: backend do app de rotas

O que a GCP precisa ter para o [backend](../backend/README.md) funcionar, na ordem de execução.
O app Android não fica na nuvem e o Odoo continua no Odoo.sh.

```mermaid
flowchart LR
    App["App Android"] -- "HTTPS + token do app" --> Run["Cloud Run<br/>backend"]
    Run -- "JSON-RPC" --> Odoo["Odoo 18<br/>(Odoo.sh)"]
    Sec["Secret Manager"] --> Run
    GH["GitHub Actions"] -- "imagem" --> GAR["Artifact Registry"] --> Run
    App -- "mapa, navegação, rota" --> Maps["Google Maps Platform"]
```

> **O repositório é público.** Não escreva aqui ID de projeto, número de projeto, e-mail ou chave.
> Os valores reais ficam nos ambientes do GitHub e no Secret Manager.

## 1. Recursos

### Fase 1: colocar no ar o que já existe

| Recurso | Configuração | Motivo |
| :--- | :--- | :--- |
| Projeto com faturamento | um para teste e outro para produção | isolar segredos e custo |
| Artifact Registry | repositório Docker `app-rotas` | guardar a imagem (o antigo `gcr.io` foi descontinuado) |
| Cloud Run | `app-rotas-backend`, 1 vCPU, 512 MiB | rodar o backend, com HTTPS |
| Secret Manager | `odoo-api-key`, `app-token` | as duas credenciais do backend |
| Conta de serviço `app-rotas-backend` | leitura só desses dois segredos | identidade do backend |
| Conta de serviço `app-rotas-deploy` | publicar a imagem e atualizar o serviço | identidade do GitHub Actions |
| Workload Identity Federation | só este repositório, só a `main` | deploy sem chave JSON |

Três opções do Cloud Run são exigência do código atual:

| Opção | Por quê | Quando deixa de valer |
| :--- | :--- | :--- |
| `--no-cpu-throttling` (mínimo de 512 MiB) | o envio ao Odoo continua depois da resposta ao app | envio pelo Cloud Tasks |
| `--max-instances=1` | a lista de envios fica na memória | lista no Cloud SQL |
| acesso público no Cloud Run | o app se identifica com o token dele, não com uma conta Google | não muda |

### Fase 2: depende de código que ainda não existe

| Recurso | Para quê |
| :--- | :--- |
| Cloud SQL (PostgreSQL) | guardar os envios; hoje eles somem quando a instância reinicia |
| Cloud Tasks | novas tentativas de envio confiáveis |
| Identity Platform | login por vendedor, no lugar do token único |
| Cloud Storage | fotos das visitas, que hoje ficam no aparelho |

Não crie esses recursos antes do código. O Cloud SQL, por exemplo, cobra mesmo parado.

## 2. Passo a passo

Rode no Cloud Shell, uma vez por projeto, com uma conta administradora do projeto.

### Etapa 1: variáveis e APIs

```bash
export PROJECT_ID="<id-do-projeto>"
export REGION="southamerica-east1"
export REPO_GITHUB="brennoPortela/app-routes"
export SERVICO="app-rotas-backend"

gcloud config set project "$PROJECT_ID"
export PROJECT_NUMBER=$(gcloud projects describe "$PROJECT_ID" --format='value(projectNumber)')
export SA_BACKEND="app-rotas-backend@$PROJECT_ID.iam.gserviceaccount.com"
export SA_DEPLOY="app-rotas-deploy@$PROJECT_ID.iam.gserviceaccount.com"

gcloud services enable \
    run.googleapis.com artifactregistry.googleapis.com secretmanager.googleapis.com \
    iam.googleapis.com iamcredentials.googleapis.com sts.googleapis.com \
    logging.googleapis.com monitoring.googleapis.com
```

### Etapa 2: Artifact Registry

```bash
gcloud artifacts repositories create app-rotas \
    --repository-format=docker --location="$REGION"
```

### Etapa 3: contas de serviço

```bash
gcloud iam service-accounts create app-rotas-backend --display-name="Backend do app de rotas"
gcloud iam service-accounts create app-rotas-deploy --display-name="Deploy pelo GitHub Actions"
```

### Etapa 4: segredos

O `read -rs` evita que o valor apareça na tela e no histórico do terminal.

```bash
read -rsp "Chave de API do Odoo: " V && printf %s "$V" | gcloud secrets create odoo-api-key --data-file=- ; unset V
openssl rand -hex 24 | tr -d '\n' | gcloud secrets create app-token --data-file=-

for s in odoo-api-key app-token; do
  gcloud secrets add-iam-policy-binding "$s" \
      --member="serviceAccount:$SA_BACKEND" --role="roles/secretmanager.secretAccessor"
done
```

O valor de `app-token` é o "código de acesso" que o vendedor digita no app
(`gcloud secrets versions access latest --secret=app-token`).

### Etapa 5: criar o serviço

A primeira criação usa uma imagem de exemplo do Google; o GitHub Actions coloca a do backend depois.

```bash
gcloud run deploy "$SERVICO" \
    --image=us-docker.pkg.dev/cloudrun/container/hello \
    --region="$REGION" --service-account="$SA_BACKEND" \
    --cpu=1 --memory=512Mi --min-instances=0 --max-instances=1 --no-cpu-throttling \
    --set-env-vars="ODOO_URL=https://portal.minum.com.br,ODOO_DB=<base>,ODOO_USER=<usuario>,ODOO_POSTAR_NOTAS=false" \
    --set-secrets="ODOO_API_KEY=odoo-api-key:latest,APP_TOKEN_TESTE=app-token:latest" \
    --no-allow-unauthenticated
```

- Não defina `PORT`: o Cloud Run já define.
- `--min-instances=0` zera o custo sem uso, mas a primeira chamada demora mais e a lista de envios
  some quando a instância desliga. Com `1`, a instância é cobrada o tempo todo.
- Trocou um segredo? O valor novo só entra numa revisão nova do serviço.

### Etapa 6: liberar o acesso do app

```bash
gcloud run services update "$SERVICO" --region="$REGION" --no-invoker-iam-check
```

Esta é a forma que o Google recomenda, e funciona mesmo quando a organização restringe o
compartilhamento por domínio (que bloqueia o `allUsers`). Ela só falha se a organização aplicar
`constraints/run.managed.requireInvokerIam`; nesse caso é preciso uma exceção para o projeto.
Todas as rotas, menos `/saude`, continuam exigindo o token do app.

### Etapa 7: deploy pelo GitHub Actions

```bash
# Quem pode publicar a imagem e atualizar o serviço
gcloud artifacts repositories add-iam-policy-binding app-rotas --location="$REGION" \
    --member="serviceAccount:$SA_DEPLOY" --role="roles/artifactregistry.writer"
gcloud run services add-iam-policy-binding "$SERVICO" --region="$REGION" \
    --member="serviceAccount:$SA_DEPLOY" --role="roles/run.developer"
gcloud iam service-accounts add-iam-policy-binding "$SA_BACKEND" \
    --member="serviceAccount:$SA_DEPLOY" --role="roles/iam.serviceAccountUser"

# Confiança no GitHub: só este repositório e só a branch main
gcloud iam workload-identity-pools create github --location=global --display-name="GitHub Actions"
gcloud iam workload-identity-pools providers create-oidc app-rotas \
    --location=global --workload-identity-pool=github \
    --issuer-uri="https://token.actions.githubusercontent.com/" \
    --attribute-mapping="google.subject=assertion.sub,attribute.repository=assertion.repository,attribute.ref=assertion.ref" \
    --attribute-condition="assertion.repository=='$REPO_GITHUB' && assertion.ref=='refs/heads/main'"
gcloud iam service-accounts add-iam-policy-binding "$SA_DEPLOY" \
    --role="roles/iam.workloadIdentityUser" \
    --member="principalSet://iam.googleapis.com/projects/$PROJECT_NUMBER/locations/global/workloadIdentityPools/github/attribute.repository/$REPO_GITHUB"

# Valor do secret GCP_WIF_PROVIDER
echo "projects/$PROJECT_NUMBER/locations/global/workloadIdentityPools/github/providers/app-rotas"
```

No GitHub, em **Settings → Environments**, crie `teste` e `producao`. Em cada um:

1. Cadastre os secrets `GCP_PROJECT_ID`, `GCP_WIF_PROVIDER` e `GCP_DEPLOY_SA`.
2. Permita só a branch `main`.
3. Em `producao`, exija a aprovação de um revisor.

Depois rode **Actions → Backend (imagem e deploy no Cloud Run) → Run workflow**. Para publicar em
`teste` a cada mudança do backend na `main`, crie a variável do repositório
`DEPLOY_BACKEND_AUTOMATICO` com o valor `true`.

### Etapa 8: monitoramento e custo

- **Logs:** já aparecem no Cloud Logging, sem configuração.
- **Disponibilidade:** em Monitoring → Uptime checks, teste `https://<url-do-servico>/saude` com alerta
  por e-mail. Com `--min-instances=0`, o próprio teste acorda a instância; prefira um intervalo longo.
- **Orçamento:** em Billing → Budgets & alerts, crie um orçamento para o projeto com avisos em 50%, 90% e 100%.

## 3. Opcionais

**IP de saída fixo**, só se o Odoo restringir o acesso por IP: rede VPC com sub-rede em `$REGION`,
Cloud NAT com um endereço estático reservado, e o serviço com
`--network=<rede> --subnet=<sub-rede> --vpc-egress=all-traffic`. Cada instância usa quatro IPs da sub-rede.

**Domínio próprio:** o endereço `*.run.app` já tem HTTPS e atende o app. O mapeamento direto de domínio
do Cloud Run não existe em `southamerica-east1`; é preciso um Application Load Balancer externo global,
que tem custo fixo.

## 4. Google Maps Platform

- Ative **Navigation SDK**, **Maps SDK for Android** e **Routes API** no projeto.
- **Chave do app:** restrita ao pacote `com.xateenergia.vendedoresminum`, ao SHA-1 do certificado de
  release e aos SDKs de mapa e navegação.
- **Pendência no código:** o app chama a Routes API direto (`GoogleRoutesRepository`), sem os cabeçalhos
  que identificam o app Android. Uma chave com restrição de app Android deve ser recusada nessa chamada.
  Solução proposta: mover o cálculo para o backend, com uma chave só da Routes API no Secret Manager.

## 5. Conferência final

- [ ] `/saude` responde `ok` pelo endereço do Cloud Run.
- [ ] `/visitas/comentarios` responde 401 sem token e 200 com o token.
- [ ] `GET /odoo/clientes/{id}` encontra um lead conhecido (prova o acesso ao Odoo).
- [ ] Uma visita enviada pelo app aparece como "Conferido, sem nota no Odoo".
- [ ] O serviço está com CPU sempre alocada e no máximo 1 instância.
- [ ] Nenhuma conta de serviço tem chave JSON.
- [ ] Alerta de disponibilidade e orçamento criados.

**Antes de mudar `ODOO_POSTAR_NOTAS` para `true`:**

- [ ] Testado numa base de staging do Odoo.
- [ ] Busca de nota repetida também no primeiro envio. Hoje `VisitCommentService` só procura a nota
      no Odoo a partir da segunda tentativa. Se a instância reiniciar, ela esquece as tentativas, e o
      reenvio do app pode duplicar a nota.
