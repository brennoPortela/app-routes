# Plano de Migração de Dados: Firebase -> Cloud SQL (PostgreSQL)

Este documento estabelece o procedimento operacional padrão (SOP) para exportar os dados do Firebase (Firestore e Realtime Database), transformá-los para o modelo relacional normalizado e carregá-los no **Google Cloud SQL para PostgreSQL 16**.

---

## 1. Visão Geral do Pipeline ETL

```mermaid
flowchart LR
    subgraph Extract["1. Extração"]
        FS[("Firestore Collections")]
        RTDB[("Realtime Database Nodes")]
        GCS[("Cloud Storage Bucket<br/>gs://vendedores-minum-migration/")]
    end

    subgraph Transform["2. Transformação (ETL)"]
        VM["Migration Runner VM / Cloud Shell<br/>(Python 3.11 + Polars / Psycopg2)"]
        CSV["Arquivos Normalizados .CSV<br/>- users.csv<br/>- customers.csv<br/>- routes.csv<br/>- stops.csv<br/>- attendances.csv<br/>- events.csv"]
    end

    subgraph Load["3. Carga & Validação"]
        CSQL[("Cloud SQL PostgreSQL<br/>+ PostGIS Tables")]
        Audit["Script de Auditoria<br/>- Contagem de Linhas<br/>- Integridade de FKs<br/>- Validação Geográfica ST_IsValid"]
    end

    FS -- "gcloud firestore export" --> GCS
    RTDB -- "REST / Backup JSON" --> GCS
    GCS --> VM
    VM --> CSV
    CSV -- "psycopg2 / COPY FROM STDIN" --> CSQL
    CSQL --> Audit
```

---

## 2. Etapa 1: Preparação e Pré-requisitos

### 2.1 Criação do Bucket de Exportação e Permissões IAM
Execute no Google Cloud SDK (Cloud Shell ou terminal autenticado com `roles/owner` ou `roles/resourcemanager.organizationAdmin`):

```bash
export PROJECT_ID="vendedores-minum"
export REGION="southamerica-east1"
export BUCKET_NAME="gs://${PROJECT_ID}-migration-exports-$(date +%Y%m%d)"

# 1. Configurar o projeto ativo
gcloud config set project ${PROJECT_ID}

# 2. Criar o bucket com armazenamento Regional de baixa latência
gcloud storage buckets create ${BUCKET_NAME} \
    --project=${PROJECT_ID} \
    --location=${REGION} \
    --uniform-bucket-level-access

# 3. Obter a Service Account padrão do Firestore/Datastore
export FIRESTORE_SA=$(gcloud beta services identity create \
    --service=datastore.googleapis.com \
    --project=${PROJECT_ID})

# 4. Conceder permissão de escrita no bucket para a Service Account do Firestore
gcloud storage buckets add-iam-policy-binding ${BUCKET_NAME} \
    --member="serviceAccount:${FIRESTORE_SA}" \
    --role="roles/storage.objectAdmin"
```

---

## 3. Etapa 2: Procedimento de Extração (Export)

### 3.1 Caso A: Exportação de Coleções do Firestore
Caso as entidades estejam armazenadas como coleções no Firestore:

```bash
export EXPORT_TIMESTAMP=$(date +%Y%m%d_%H%M%S)
export EXPORT_PATH="${BUCKET_NAME}/firestore_export_${EXPORT_TIMESTAMP}"

# Inicia a exportação assíncrona das coleções alvo
gcloud firestore export ${EXPORT_PATH} \
    --collection-ids='users','customers','plannedRoutes','plannedRouteStops','visitAttendances','visitEvents','dailyRouteQuotas' \
    --project=${PROJECT_ID}

# Acompanha a operação até a conclusão (status: SUCCESS)
gcloud firestore operations list --project=${PROJECT_ID}
```

### 3.2 Caso B: Exportação do Firebase Realtime Database (RTDB)
Como identificado no aplicativo atual (`https://vendedores-minum-default-rtdb.firebaseio.com`), caso a base esteja no Realtime Database:

```bash
# Gera o token de acesso da conta de serviço autorizada
ACCESS_TOKEN=$(gcloud auth print-access-token)
export RTDB_EXPORT_PATH="/tmp/rtdb_full_export_${EXPORT_TIMESTAMP}.json"

# Exportação direta do dump completo via REST Streaming
curl -s -H "Authorization: Bearer ${ACCESS_TOKEN}" \
    "https://${PROJECT_ID}-default-rtdb.firebaseio.com/.json?format=export" \
    -o ${RTDB_EXPORT_PATH}

# Envia o arquivo JSON para o bucket do Cloud Storage
gcloud storage cp ${RTDB_EXPORT_PATH} "${BUCKET_NAME}/rtdb_export_${EXPORT_TIMESTAMP}.json"
```

---

## 4. Etapa 3: Script de Transformação ETL (Python)

Crie o arquivo de transformação `etl_migration.py`. Este script processa o JSON exportado do Firebase, normaliza tipos de dados, sanitiza coordenadas e converte os dados para carga relacional no PostgreSQL:

```python
#!/usr/bin/env python3
"""
Script de Transformação e Carga ETL: Firebase -> Cloud SQL PostgreSQL
Requisitos: pip install psycopg2-binary shapely
"""

import json
import os
import sys
from datetime import datetime, timezone
import psycopg2
from psycopg2.extras import execute_batch

DB_CONFIG = {
    "host": os.getenv("DB_HOST", "127.0.0.1"),
    "port": int(os.getenv("DB_PORT", "5432")),
    "dbname": os.getenv("DB_NAME", "vendedores_db"),
    "user": os.getenv("DB_USER", "postgres"),
    "password": os.getenv("DB_PASSWORD", "SecretPass123"),
}

def to_iso_timestamp(epoch_millis):
    """Converte epoch em milissegundos para ISO 8601 com timezone UTC."""
    if not epoch_millis:
        return None
    try:
        val = int(epoch_millis)
        return datetime.fromtimestamp(val / 1000.0, tz=timezone.utc)
    except (ValueError, TypeError):
        return None

def normalize_uf(state):
    """Normaliza código de estado brasileiro para 2 letras maiúsculas."""
    if not state or not isinstance(state, str):
        return None
    cleaned = state.strip().upper()
    return cleaned[:2] if len(cleaned) >= 2 else None

def parse_coordinate(val):
    """Garante a conversão para ponto flutuante válido."""
    if val is None:
        return None
    try:
        f = float(str(val).replace(",", ".").strip())
        return f if -90.0 <= f <= 90.0 else None
    except ValueError:
        return None

def run_etl(json_file_path):
    print(f"[*] Carregando dump Firebase de {json_file_path}...")
    with open(json_file_path, "r", encoding="utf-8") as f:
        data = json.load(f)

    conn = psycopg2.connect(**DB_CONFIG)
    cur = conn.cursor()

    try:
        # =====================================================================
        # 1. Migração de Usuários (users)
        # =====================================================================
        users_raw = data.get("users", {})
        users_rows = []
        for uid, u in users_raw.items():
            if not isinstance(u, dict):
                continue
            email = u.get("email", f"{uid}@vendedoresminum.local")
            name = u.get("name") or u.get("displayName") or email
            role = u.get("role", "salesperson").lower()
            if role not in ('admin', 'salesperson', 'manager', 'read_only'):
                role = 'salesperson'

            users_rows.append((
                uid,
                email,
                name,
                u.get("displayName"),
                role,
                u.get("companyId"),
                normalize_uf(u.get("state")),
                u.get("phone"),
                bool(u.get("active", True)),
                bool(u.get("allowedAccess", True)),
                bool(u.get("deleted", False)),
                to_iso_timestamp(u.get("lastLogin")),
                to_iso_timestamp(u.get("createdAt")) or datetime.now(timezone.utc),
                to_iso_timestamp(u.get("updatedAt")) or datetime.now(timezone.utc)
            ))

        print(f"[*] Inserindo {len(users_rows)} usuários...")
        execute_batch(cur, """
            INSERT INTO users (
                id, email, name, display_name, role, company_id, state, phone,
                active, allowed_access, is_deleted, last_login_at, created_at, updated_at
            ) VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s)
            ON CONFLICT (id) DO UPDATE SET
                email = EXCLUDED.email,
                name = EXCLUDED.name,
                role = EXCLUDED.role,
                updated_at = EXCLUDED.updated_at;
        """, users_rows, page_size=500)

        # =====================================================================
        # 2. Migração de Clientes (customers)
        # =====================================================================
        customers_raw = data.get("customers", {})
        customers_rows = []
        for key, c in customers_raw.items():
            if not isinstance(c, dict):
                continue

            lat = parse_coordinate(c.get("latitude"))
            lng = parse_coordinate(c.get("longitude"))
            if lat is None or lng is None:
                # Pula registros sem coordenadas geográficas válidas
                continue

            nav_lat = parse_coordinate(c.get("navigationLatitude"))
            nav_lng = parse_coordinate(c.get("navigationLongitude"))

            name = c.get("opportunity") or c.get("name") or c.get("clientName") or f"Cliente {key}"
            ext_id = c.get("externalId") or c.get("minumCode") or str(key)
            odoo_lead_id = None
            if c.get("odooLeadId"):
                try:
                    odoo_lead_id = int(c["odooLeadId"])
                except ValueError:
                    pass

            customers_rows.append((
                ext_id,
                c.get("minumCode"),
                odoo_lead_id,
                c.get("odooExternalId"),
                name,
                c.get("clientName"),
                c.get("opportunity"),
                c.get("cnpjCpf"),
                c.get("email"),
                c.get("phone"),
                c.get("segment"),
                c.get("status"),
                c.get("notes"),
                c.get("distributor"),
                c.get("responsavel"),
                c.get("responsableSalesperson"),
                c.get("tags"),
                c.get("address"),
                c.get("city"),
                normalize_uf(c.get("state") or c.get("uf")),
                lat,
                lng,
                nav_lat,
                nav_lng,
                c.get("coordinatePrecisionLevel"),
                c.get("coordinateStatus", "unverified"),
                c.get("coordinateSource"),
                bool(c.get("active", True)),
                to_iso_timestamp(c.get("importedAt")) or datetime.now(timezone.utc),
                datetime.now(timezone.utc)
            ))

        print(f"[*] Inserindo {len(customers_rows)} clientes...")
        execute_batch(cur, """
            INSERT INTO customers (
                external_id, minum_code, odoo_lead_id, odoo_external_id, name,
                client_name, opportunity, cnpj_cpf, email, phone, segment,
                status, notes, distributor, responsavel, responsable_salesperson,
                tags, address, city, state, latitude, longitude,
                navigation_latitude, navigation_longitude, coordinate_precision_level,
                coordinate_status, coordinate_source, active, imported_at, updated_at
            ) VALUES (
                %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s,
                %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s
            ) ON CONFLICT (external_id) DO UPDATE SET
                name = EXCLUDED.name,
                latitude = EXCLUDED.latitude,
                longitude = EXCLUDED.longitude,
                updated_at = EXCLUDED.updated_at;
        """, customers_rows, page_size=1000)

        # =====================================================================
        # 3. Migração de Rotas Planejadas (planned_routes)
        # =====================================================================
        routes_raw = data.get("plannedRoutes", {})
        routes_rows = []
        for route_id, r in routes_raw.items():
            if not isinstance(r, dict):
                continue
            seller_uid = r.get("sellerUid")
            if not seller_uid:
                continue

            origin = r.get("origin", {})
            origin_lat = parse_coordinate(origin.get("latitude")) or 0.0
            origin_lng = parse_coordinate(origin.get("longitude")) or 0.0

            routes_rows.append((
                str(route_id),
                r.get("localRouteId"),
                r.get("name", "Rota Sem Nome"),
                r.get("mainCustomerName"),
                seller_uid,
                r.get("sellerName"),
                r.get("sellerEmail"),
                normalize_uf(r.get("state")),
                r.get("status", "planned"),
                bool(r.get("isCompleted", False)),
                r.get("notCompletedReason"),
                int(r.get("stopCount", 0)),
                float(r.get("radiusKm", 0.0)),
                float(r.get("distanceMeters", 0.0)) if r.get("distanceMeters") else None,
                float(r.get("durationSeconds", 0.0)) if r.get("durationSeconds") else None,
                origin_lat,
                origin_lng,
                to_iso_timestamp(r.get("createdAt")) or datetime.now(timezone.utc),
                to_iso_timestamp(r.get("updatedAt")) or datetime.now(timezone.utc)
            ))

        print(f"[*] Inserindo {len(routes_rows)} rotas planejadas...")
        execute_batch(cur, """
            INSERT INTO planned_routes (
                id, local_route_id, name, main_customer_name, seller_uid,
                seller_name, seller_email, state, status, is_completed,
                not_completed_reason, stop_count, radius_km, distance_meters,
                duration_seconds, origin_latitude, origin_longitude, created_at, updated_at
            ) VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s)
            ON CONFLICT (id) DO UPDATE SET
                status = EXCLUDED.status,
                is_completed = EXCLUDED.is_completed,
                updated_at = EXCLUDED.updated_at;
        """, routes_rows, page_size=500)

        conn.commit()
        print("[+] Migração concluída com sucesso no Cloud SQL!")

    except Exception as e:
        conn.rollback()
        print(f"[!] Erro durante o processo de migração: {e}", file=sys.stderr)
        raise
    finally:
        cur.close()
        conn.close()

if __name__ == "__main__":
    if len(sys.argv) < 2:
        print("Uso: python etl_migration.py <caminho_do_dump.json>")
        sys.exit(1)
    run_etl(sys.argv[1])
```

---

## 5. Etapa 4: Validação Pós-Carga e Auditoria de Dados

Execute o script de auditoria SQL no Cloud SQL para validar se os dados carregados estão íntegros e consistentes:

```sql
-- 1. Contagem comparativa de registros
SELECT 'users' AS tabela, count(*) AS total FROM users
UNION ALL
SELECT 'customers', count(*) FROM customers
UNION ALL
SELECT 'planned_routes', count(*) FROM planned_routes
UNION ALL
SELECT 'planned_route_stops', count(*) FROM planned_route_stops;

-- 2. Validação de integridade espacial PostGIS (nenhuma geometria nula ou corrompida)
SELECT count(*) AS invalid_customer_geometries
FROM customers
WHERE location IS NULL OR NOT ST_IsValid(location::geometry);

-- 3. Verificação de integridade referencial órfã
SELECT count(*) AS rotas_sem_vendedor_valido
FROM planned_routes pr
LEFT JOIN users u ON pr.seller_uid = u.id
WHERE u.id IS NULL;

-- 4. Teste funcional de consulta de raio
SELECT id, name, city, state, 
       ST_Distance(location, ST_SetSRID(ST_MakePoint(-46.6333, -23.5505), 4326)::geography) as dist_meters
FROM customers
WHERE ST_DWithin(location, ST_SetSRID(ST_MakePoint(-46.6333, -23.5505), 4326)::geography, 10000)
LIMIT 5;
```

---

## 6. Etapa 5: Procedimento de Cutover (Virada de Chave)

1. **Avisar Equipe de Campo**: Agendar a janela de virada (recomendado: domingo entre 20h e 22h, horário de menor atividade).
2. **Export Incremental**: Executar extração diferencial das rotas e check-ins criados nas últimas 24 horas.
3. **Carga Incremental**: Executar o script `etl_migration.py` para as novas entidades com `ON CONFLICT DO UPDATE`.
4. **Deploy do App / Alteração de DNS**: Publicar a versão do aplicativo apontando a URL base da API para o Cloud Run.
5. **Revogação de Escrita no Firebase**: Atualizar as regras do Realtime Database e Firestore para `read: true, write: false` para congelar os dados legados.

