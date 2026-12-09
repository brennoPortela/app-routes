# Checklist de Infraestrutura: Google Cloud Platform (GCP)

Este documento reúne a lista de verificação exata e os comandos de infraestrutura como código (IaC / CLI) necessários para provisionar todo o ambiente de produção do aplicativo **Vendedores Minum** no GCP.

---

## 1. Resumo dos Recursos a Provisionar

| Recurso | Identificador / Nome | Região | Especificação / Tier |
| :--- | :--- | :--- | :--- |
| **Projeto GCP** | `vendedores-minum` | Global | Billing ativo |
| **VPC Custom** | `vpc-vendedores` | `southamerica-east1` | Subnet `10.10.0.0/24` |
| **VPC Serverless Connector** | `cr-sql-connector` | `southamerica-east1` | Range `10.10.1.0/28` (min 2, max 10 instâncias) |
| **Cloud SQL (PostgreSQL 16)** | `csql-vendedores-prod` | `southamerica-east1-a` | `db-custom-2-7680` (2 vCPU, 7.5GB RAM), SSD 20GB Auto-resize, HA Regional |
| **Cloud Run (Backend API)** | `vendedores-backend-api` | `southamerica-east1` | 2 vCPU, 2GiB RAM, Autoscaling (min: 1, max: 10), Concorrência 80 |
| **Secret Manager** | `vendedores-secrets` | Global | DB Passwords, Routes API Key, Odoo Token |
| **Identity Platform** | Tenant Padrão | Global | Email/Password ativado |
| **IAM Service Account** | `sa-vendedores-backend` | Global | Princípio de privilégio mínimo |

---

## 2. Passo a Passo de Execução (Comandos gcloud)

### 2.1 Habilitação das APIs do Google Cloud
```bash
export PROJECT_ID="vendedores-minum"
export REGION="southamerica-east1"

gcloud config set project ${PROJECT_ID}

# Habilita todas as APIs necessárias para o ecossistema
gcloud services enable \
    run.googleapis.com \
    sqladmin.googleapis.com \
    compute.googleapis.com \
    routes.googleapis.com \
    identitytoolkit.googleapis.com \
    secretmanager.googleapis.com \
    vpcaccess.googleapis.com \
    servicenetworking.googleapis.com \
    cloudtrace.googleapis.com \
    logging.googleapis.com \
    monitoring.googleapis.com
```

---

### 2.2 Configuração de Rede Privada (VPC e Acesso Serverless)
Garante que o tráfego entre Cloud Run e Cloud SQL ocorra 100% dentro da rede privada do Google, sem exposição a IPs públicos:

```bash
# 1. Cria a rede VPC personalizada
gcloud compute networks create vpc-vendedores \
    --subnet-mode=custom \
    --project=${PROJECT_ID}

# 2. Cria a sub-rede da aplicação
gcloud compute networks subnets create subnet-vendedores-app \
    --network=vpc-vendedores \
    --region=${REGION} \
    --range=10.10.0.0/24 \
    --project=${PROJECT_ID}

# 3. Aloca intervalo de IP privado para o Cloud SQL (Peering com Google)
gcloud compute addresses create google-managed-services-vpc-vendedores \
    --global \
    --purpose=VPC_PEERING \
    --prefix-length=16 \
    --network=vpc-vendedores \
    --project=${PROJECT_ID}

# 4. Estabelece a conexão privada de serviços
gcloud services vpc-peerings connect \
    --service=servicenetworking.googleapis.com \
    --ranges=google-managed-services-vpc-vendedores \
    --network=vpc-vendedores \
    --project=${PROJECT_ID}

# 5. Cria o conector Serverless VPC Access para o Cloud Run
gcloud compute networks vpc-access connectors create cr-sql-connector \
    --region=${REGION} \
    --network=vpc-vendedores \
    --range=10.10.1.0/28 \
    --min-instances=2 \
    --max-instances=10 \
    --machine-type=e2-micro \
    --project=${PROJECT_ID}
```

---

### 2.3 Provisionamento da Instância Cloud SQL (PostgreSQL 16 + PostGIS)
```bash
# 1. Criação da instância de banco com alta disponibilidade (Regional)
gcloud sql instances create csql-vendedores-prod \
    --database-version=POSTGRES_16 \
    --tier=db-custom-2-7680 \
    --region=${REGION} \
    --availability-type=REGIONAL \
    --storage-type=SSD \
    --storage-size=20GB \
    --storage-auto-increase \
    --network=projects/${PROJECT_ID}/global/networks/vpc-vendedores \
    --no-assign-ip \
    --backup-start-time=03:00 \
    --enable-point-in-time-recovery \
    --retained-backups-count=7 \
    --database-flags=shared_preload_libraries=pg_stat_statements \
    --project=${PROJECT_ID}

# 2. Criação do banco de dados relacional
gcloud sql databases create vendedores_db \
    --instance=csql-vendedores-prod \
    --project=${PROJECT_ID}

# 3. Criação do usuário da aplicação com senha forte gerada aleatoriamente
DB_APP_PASSWORD=$(openssl rand -base64 24)
gcloud sql users create app_user \
    --instance=csql-vendedores-prod \
    --password="${DB_APP_PASSWORD}" \
    --project=${PROJECT_ID}
```

---

### 2.4 Criação dos Segredos no Secret Manager
```bash
# 1. Armazena a senha do banco de dados
echo -n "${DB_APP_PASSWORD}" | gcloud secrets create db-password \
    --data-file=- \
    --replication-policy="automatic" \
    --project=${PROJECT_ID}

# 2. Cria o segredo para a chave da Routes API
gcloud secrets create routes-api-key \
    --replication-policy="automatic" \
    --project=${PROJECT_ID}

# 3. Cria o segredo para integração com o ERP Odoo (se aplicável)
gcloud secrets create odoo-api-token \
    --replication-policy="automatic" \
    --project=${PROJECT_ID}
```

---

### 2.5 Criação da Service Account com Privilégio Mínimo
```bash
export SA_NAME="sa-vendedores-backend"
export SA_EMAIL="${SA_NAME}@${PROJECT_ID}.iam.gserviceaccount.com"

# 1. Criação da conta de serviço
gcloud iam service-accounts create ${SA_NAME} \
    --display-name="Service Account Backend Cloud Run" \
    --project=${PROJECT_ID}

# 2. Concede permissão de conexão ao Cloud SQL
gcloud projects add-iam-policy-binding ${PROJECT_ID} \
    --member="serviceAccount:${SA_EMAIL}" \
    --role="roles/cloudsql.client"

# 3. Concede acesso de leitura aos segredos no Secret Manager
gcloud secrets add-iam-policy-binding db-password \
    --member="serviceAccount:${SA_EMAIL}" \
    --role="roles/secretmanager.secretAccessor"

gcloud secrets add-iam-policy-binding routes-api-key \
    --member="serviceAccount:${SA_EMAIL}" \
    --role="roles/secretmanager.secretAccessor"

# 4. Permissões de observabilidade (Logs, Métricas e Traces)
gcloud projects add-iam-policy-binding ${PROJECT_ID} \
    --member="serviceAccount:${SA_EMAIL}" \
    --role="roles/logging.logWriter"

gcloud projects add-iam-policy-binding ${PROJECT_ID} \
    --member="serviceAccount:${SA_EMAIL}" \
    --role="roles/monitoring.metricWriter"

gcloud projects add-iam-policy-binding ${PROJECT_ID} \
    --member="serviceAccount:${SA_EMAIL}" \
    --role="roles/cloudtrace.agent"
```

---

### 2.6 Criação da Chave da Routes API com Restrição
1. Crie uma API Key no Console do GCP ou via CLI:
   ```bash
   gcloud alpha services api-keys create \
       --display-name="Routes API Key - Vendedores Minum" \
       --api-target=service=routes.googleapis.com \
       --project=${PROJECT_ID}
   ```
2. Salve o valor da chave no Secret Manager:
   ```bash
   API_KEY_VAL=$(gcloud alpha services api-keys get-key-string <KEY_RESOURCE_ID> --location=global)
   echo -n "${API_KEY_VAL}" | gcloud secrets versions add routes-api-key --data-file=-
   ```

---

### 2.7 Deploy do Serviço no Cloud Run
```bash
gcloud run deploy vendedores-backend-api \
    --image="gcr.io/${PROJECT_ID}/vendedores-backend:latest" \
    --region=${REGION} \
    --platform=managed \
    --service-account=${SA_EMAIL} \
    --vpc-connector=cr-sql-connector \
    --vpc-egress=private-ranges-only \
    --set-env-vars="DB_HOST=10.10.0.3,DB_PORT=5432,DB_NAME=vendedores_db,DB_USER=app_user" \
    --set-secrets="DB_PASSWORD=db-password:latest,ROUTES_API_KEY=routes-api-key:latest" \
    --cpu=2 \
    --memory=2Gi \
    --min-instances=1 \
    --max-instances=10 \
    --concurrency=80 \
    --timeout=60s \
    --allow-unauthenticated \
    --project=${PROJECT_ID}
```

---

## 3. Checklist de Validação "Go-Live Readiness"

Utilize esta lista de verificação para auditoria final antes da liberação do tráfego aos vendedores:

- [ ] **APIs Habilitadas**: Confirmar que `routes.googleapis.com`, `sqladmin.googleapis.com` e `run.googleapis.com` constam em `gcloud services list --enabled`.
- [ ] **Extensões PostGIS**: Validar que `SELECT postgis_version();` retorna a versão ativa no banco `vendedores_db`.
- [ ] **Conexão Privada**: Confirmar que a instância Cloud SQL não possui IP público atribuído (`assignIp: false`).
- [ ] **Segurança de Segredos**: Nenhuma senha ou chave de API está em texto puro no código ou variáveis normais de ambiente.
- [ ] **Autenticação Identity Platform**: Usuários existentes conseguem emitir tokens JWT válidos utilizando e-mail e senha cadastrados.
- [ ] **Rota Otimizada Funcional**: Disparo de teste para `/directions/v2:computeRoutes` com `X-Goog-FieldMask` retornando `200 OK` e polilinha codificada.
- [ ] **Alertas de Operação**: Alertas configurados no Cloud Monitoring para HTTP 5xx no Cloud Run (> 1% em 5 minutos) e CPU do Cloud SQL (> 80%).

