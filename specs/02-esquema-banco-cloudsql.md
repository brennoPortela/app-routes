# Esquema do Banco de Dados: Cloud SQL (PostgreSQL 16 + PostGIS)

Este documento define o DDL (Data Definition Language) para provisionamento do banco de dados relacional no **Google Cloud SQL para PostgreSQL 16**, substituindo as coleções do Firestore e os nós do Realtime Database (`customers`, `users`, `plannedRoutes`, `plannedRouteStops`, `visitAttendances`, `visitEvents`, `dailyRouteQuotas`).

---

## 1. Extensões e Tipos Customizados

```sql
-- Habilitação das extensões essenciais
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS "postgis";

-- Tipos enumerados para integridade de domínio
DO $$ BEGIN
    CREATE TYPE user_role_enum AS ENUM ('admin', 'salesperson', 'manager', 'read_only');
EXCEPTION
    WHEN duplicate_object THEN null;
END $$;

DO $$ BEGIN
    CREATE TYPE route_status_enum AS ENUM ('planned', 'in_progress', 'completed', 'cancelled');
EXCEPTION
    WHEN duplicate_object THEN null;
END $$;

DO $$ BEGIN
    CREATE TYPE visit_status_enum AS ENUM ('pending', 'in_progress', 'awaiting_feedback', 'visited', 'not_visited', 'skipped');
EXCEPTION
    WHEN duplicate_object THEN null;
END $$;

DO $$ BEGIN
    CREATE TYPE visit_event_type_enum AS ENUM (
        'ROUTE_STARTED',
        'ROUTE_PAUSED',
        'ROUTE_RESUMED',
        'ROUTE_COMPLETED',
        'CHECK_IN',
        'CHECK_OUT',
        'FEEDBACK_SUBMITTED'
    );
EXCEPTION
    WHEN duplicate_object THEN null;
END $$;
```

---

## 2. Tabelas Principais

### 2.1 Tabela `users`
Substitui o nó `/users` do Firebase e centraliza os perfis autorizados pelo Identity Platform.

```sql
CREATE TABLE IF NOT EXISTS users (
    id VARCHAR(128) PRIMARY KEY, -- UID emitido pelo Identity Platform / Firebase Auth
    email VARCHAR(255) NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    display_name VARCHAR(255),
    role user_role_enum NOT NULL DEFAULT 'salesperson',
    company_id VARCHAR(64),
    state CHAR(2), -- UF padronizada (ex: 'SP', 'MG')
    phone VARCHAR(32),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    allowed_access BOOLEAN NOT NULL DEFAULT TRUE,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    last_login_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_users_email ON users(email);
CREATE INDEX IF NOT EXISTS idx_users_role_active ON users(role, active) WHERE is_deleted = FALSE;
CREATE INDEX IF NOT EXISTS idx_users_state ON users(state);
```

### 2.2 Tabela `customers`
Substitui `/customers` e as projeções `/customersBySeller`. Utiliza tipos geoespaciais nativos do **PostGIS** (`geography(Point, 4326)`).

```sql
CREATE TABLE IF NOT EXISTS customers (
    id BIGSERIAL PRIMARY KEY,
    external_id VARCHAR(128) UNIQUE, -- Código externo Minum ou ID de importação
    minum_code VARCHAR(128),
    odoo_lead_id BIGINT,             -- ID de oportunidade no CRM Odoo
    odoo_external_id VARCHAR(128),
    
    name VARCHAR(255) NOT NULL,
    client_name VARCHAR(255),
    opportunity VARCHAR(255),
    cnpj_cpf VARCHAR(20),
    email VARCHAR(255),
    phone VARCHAR(32),
    segment VARCHAR(100),
    status VARCHAR(50),
    notes TEXT,
    
    -- Gestão comercial
    distributor VARCHAR(150),
    responsavel VARCHAR(255),
    responsable_salesperson VARCHAR(255),
    assigned_seller_uid VARCHAR(128) REFERENCES users(id) ON DELETE SET NULL,
    tags TEXT,
    expected_revenue NUMERIC(15, 2),
    origem VARCHAR(100),
    pipeline_stage VARCHAR(100),
    
    -- Endereço
    address TEXT,
    city VARCHAR(100),
    state CHAR(2),
    country VARCHAR(2) DEFAULT 'BR',
    
    -- Coordenadas e Geometrias PostGIS (EPSG 4326 - WGS 84)
    latitude DOUBLE PRECISION NOT NULL,
    longitude DOUBLE PRECISION NOT NULL,
    location GEOGRAPHY(Point, 4326) GENERATED ALWAYS AS (
        ST_SetSRID(ST_MakePoint(longitude, latitude), 4326)::geography
    ) STORED,
    
    -- Ponto refinado de navegação (entrada de garagem/doca)
    navigation_latitude DOUBLE PRECISION,
    navigation_longitude DOUBLE PRECISION,
    navigation_location GEOGRAPHY(Point, 4326) GENERATED ALWAYS AS (
        CASE 
            WHEN navigation_latitude IS NOT NULL AND navigation_longitude IS NOT NULL 
            THEN ST_SetSRID(ST_MakePoint(navigation_longitude, navigation_latitude), 4326)::geography
            ELSE ST_SetSRID(ST_MakePoint(longitude, latitude), 4326)::geography
        END
    ) STORED,
    
    coordinate_precision_level VARCHAR(50),
    coordinate_status VARCHAR(50) DEFAULT 'unverified',
    coordinate_source VARCHAR(50),
    
    active BOOLEAN NOT NULL DEFAULT TRUE,
    imported_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Índices Espaciais PostGIS (GiST) para buscas instantâneas por proximidade
CREATE INDEX IF NOT EXISTS idx_customers_location_gist ON customers USING GIST(location);
CREATE INDEX IF NOT EXISTS idx_customers_nav_location_gist ON customers USING GIST(navigation_location);

-- Índices B-Tree para filtros comerciais
CREATE INDEX IF NOT EXISTS idx_customers_seller_active ON customers(assigned_seller_uid, active);
CREATE INDEX IF NOT EXISTS idx_customers_state_city ON customers(state, city);
CREATE INDEX IF NOT EXISTS idx_customers_segment ON customers(segment);
CREATE INDEX IF NOT EXISTS idx_customers_odoo_lead ON customers(odoo_lead_id) WHERE odoo_lead_id IS NOT NULL;
CREATE INDEX IF NOT EXISTS idx_customers_cnpj_cpf ON customers(cnpj_cpf);
```

### 2.3 Tabela `planned_routes`
Substitui `/plannedRoutes`. Armazena o cabeçalho das rotas de visita e suas métricas de telemetria.

```sql
CREATE TABLE IF NOT EXISTS planned_routes (
    id VARCHAR(128) PRIMARY KEY, -- ex: '{seller_uid}_{local_id}'
    local_route_id BIGINT,       -- ID local gerado pelo app Android Room
    name VARCHAR(255) NOT NULL,
    main_customer_name VARCHAR(255),
    seller_uid VARCHAR(128) NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    seller_name VARCHAR(255),
    seller_email VARCHAR(255),
    state CHAR(2),
    
    status route_status_enum NOT NULL DEFAULT 'planned',
    is_completed BOOLEAN NOT NULL DEFAULT FALSE,
    not_completed_reason TEXT,
    stop_count INT NOT NULL DEFAULT 0,
    radius_km NUMERIC(5, 2),
    
    -- Estimativas planejadas pela Routes API
    distance_meters NUMERIC(12, 2),
    duration_seconds NUMERIC(10, 2),
    encoded_polyline TEXT,
    
    -- Coordenadas de origem e início
    origin_latitude DOUBLE PRECISION NOT NULL,
    origin_longitude DOUBLE PRECISION NOT NULL,
    origin_location GEOGRAPHY(Point, 4326) GENERATED ALWAYS AS (
        ST_SetSRID(ST_MakePoint(origin_longitude, origin_latitude), 4326)::geography
    ) STORED,
    
    start_latitude DOUBLE PRECISION,
    start_longitude DOUBLE PRECISION,
    start_location GEOGRAPHY(Point, 4326),
    
    -- Telemetria real em campo
    telemetry_status VARCHAR(50),
    telemetry_started_at TIMESTAMPTZ,
    telemetry_started_at_client BIGINT,
    actual_distance_meters NUMERIC(12, 2) DEFAULT 0.0,
    actual_duration_seconds INT DEFAULT 0,
    moving_duration_seconds INT DEFAULT 0,
    stopped_duration_seconds INT DEFAULT 0,
    location_sample_count INT DEFAULT 0,
    last_location GEOGRAPHY(Point, 4326),
    last_location_accuracy_meters REAL,
    last_location_at TIMESTAMPTZ,
    
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_planned_routes_seller_created ON planned_routes(seller_uid, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_planned_routes_status ON planned_routes(status);
```

### 2.4 Tabela `planned_route_stops`
Substitui `/plannedRouteStops/{routeId}`. Mantém a sequência ordenada de visitas gerada pelo algoritmo da Routes API.

```sql
CREATE TABLE IF NOT EXISTS planned_route_stops (
    id VARCHAR(128) PRIMARY KEY, -- ex: '{route_id}_{stop_id}'
    route_id VARCHAR(128) NOT NULL REFERENCES planned_routes(id) ON DELETE CASCADE,
    customer_id BIGINT REFERENCES customers(id) ON DELETE SET NULL,
    customer_external_id VARCHAR(128),
    minum_code VARCHAR(128),
    odoo_lead_id BIGINT,
    odoo_external_id VARCHAR(128),
    customer_name VARCHAR(255) NOT NULL,
    opportunity VARCHAR(255),
    client_name VARCHAR(255),
    
    order_index INT NOT NULL, -- Posição de visita (1..N) otimizada pela Routes API
    distance_meters NUMERIC(10, 2),
    status visit_status_enum NOT NULL DEFAULT 'pending',
    result VARCHAR(50),
    was_visited BOOLEAN DEFAULT FALSE,
    feedback TEXT,
    not_visited_reason TEXT,
    commercial_outcome VARCHAR(100),
    next_action TEXT,
    next_action_due_date DATE,
    
    -- Local da parada
    latitude DOUBLE PRECISION,
    longitude DOUBLE PRECISION,
    location GEOGRAPHY(Point, 4326) GENERATED ALWAYS AS (
        CASE 
            WHEN latitude IS NOT NULL AND longitude IS NOT NULL 
            THEN ST_SetSRID(ST_MakePoint(longitude, latitude), 4326)::geography 
            ELSE NULL 
        END
    ) STORED,
    
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    
    CONSTRAINT uq_route_stop_order UNIQUE (route_id, order_index)
);

CREATE INDEX IF NOT EXISTS idx_stops_route_order ON planned_route_stops(route_id, order_index);
CREATE INDEX IF NOT EXISTS idx_stops_customer ON planned_route_stops(customer_id);
```

### 2.5 Tabela `route_assignments`
Substitui a caixa de entrada de rotas distribuídas pelo backoffice (`/sharedRoutesBySeller`).

```sql
CREATE TABLE IF NOT EXISTS route_assignments (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    route_id VARCHAR(128) NOT NULL REFERENCES planned_routes(id) ON DELETE CASCADE,
    seller_uid VARCHAR(128) NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    assigned_by_uid VARCHAR(128) REFERENCES users(id),
    name VARCHAR(255) NOT NULL,
    due_date DATE,
    status VARCHAR(50) NOT NULL DEFAULT 'assigned', -- 'assigned', 'in_progress', 'completed'
    assigned_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    accepted_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_assignments_seller ON route_assignments(seller_uid, due_date);
```

### 2.6 Tabela `visit_attendances`
Substitui `/visitAttendances`. Registra os check-ins, check-outs e tempos de permanência em cada cliente.

```sql
CREATE TABLE IF NOT EXISTS visit_attendances (
    id VARCHAR(128) PRIMARY KEY,
    route_id VARCHAR(128) NOT NULL REFERENCES planned_routes(id) ON DELETE CASCADE,
    stop_id VARCHAR(128) NOT NULL REFERENCES planned_route_stops(id) ON DELETE CASCADE,
    customer_id BIGINT REFERENCES customers(id) ON DELETE SET NULL,
    customer_name VARCHAR(255) NOT NULL,
    seller_uid VARCHAR(128) NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    status visit_status_enum NOT NULL DEFAULT 'in_progress',
    
    -- Check-in
    check_in_at TIMESTAMPTZ NOT NULL,
    check_in_latitude DOUBLE PRECISION NOT NULL,
    check_in_longitude DOUBLE PRECISION NOT NULL,
    check_in_location GEOGRAPHY(Point, 4326) GENERATED ALWAYS AS (
        ST_SetSRID(ST_MakePoint(check_in_longitude, check_in_latitude), 4326)::geography
    ) STORED,
    check_in_accuracy_meters REAL,
    check_in_distance_to_customer_meters NUMERIC(10, 2),
    
    -- Check-out
    check_out_at TIMESTAMPTZ,
    check_out_latitude DOUBLE PRECISION,
    check_out_longitude DOUBLE PRECISION,
    check_out_location GEOGRAPHY(Point, 4326) GENERATED ALWAYS AS (
        CASE 
            WHEN check_out_latitude IS NOT NULL AND check_out_longitude IS NOT NULL 
            THEN ST_SetSRID(ST_MakePoint(check_out_longitude, check_out_latitude), 4326)::geography 
            ELSE NULL 
        END
    ) STORED,
    check_out_accuracy_meters REAL,
    check_out_distance_to_customer_meters NUMERIC(10, 2),
    visit_duration_seconds BIGINT,
    
    -- Feedback Comercial
    feedback TEXT,
    not_visited_reason TEXT,
    commercial_outcome VARCHAR(100),
    next_action TEXT,
    next_action_due_date DATE,
    
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_attendances_route_stop ON visit_attendances(route_id, stop_id);
CREATE INDEX IF NOT EXISTS idx_attendances_seller_date ON visit_attendances(seller_uid, check_in_at DESC);
```

### 2.7 Tabela `visit_events`
Tabela append-only imutável para auditoria e integração assíncrona com o ERP Odoo.

```sql
CREATE TABLE IF NOT EXISTS visit_events (
    id VARCHAR(128) PRIMARY KEY, -- Event ID
    route_id VARCHAR(128) NOT NULL REFERENCES planned_routes(id) ON DELETE CASCADE,
    stop_id VARCHAR(128),
    event_type visit_event_type_enum NOT NULL,
    seller_uid VARCHAR(128) NOT NULL REFERENCES users(id),
    seller_name VARCHAR(255),
    seller_email VARCHAR(255),
    seller_state CHAR(2),
    
    event_location GEOGRAPHY(Point, 4326),
    location_accuracy_meters REAL,
    
    -- Integração com Odoo
    odoo_lead_id BIGINT,
    requires_odoo_sync BOOLEAN DEFAULT FALSE,
    odoo_synced_at TIMESTAMPTZ,
    odoo_sync_error TEXT,
    
    payload JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_events_route_stop ON visit_events(route_id, stop_id);
CREATE INDEX IF NOT EXISTS idx_events_odoo_pending ON visit_events(requires_odoo_sync) 
    WHERE requires_odoo_sync = TRUE AND odoo_synced_at IS NULL;
CREATE INDEX IF NOT EXISTS idx_events_created ON visit_events(created_at DESC);
```

### 2.8 Tabela `daily_route_quotas`
Controle atômico de cotas de criação de rotas para prevenção de abuso e controle de custos da Routes API.

```sql
CREATE TABLE IF NOT EXISTS daily_route_quotas (
    seller_uid VARCHAR(128) NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    day_date DATE NOT NULL,
    route_count INT NOT NULL DEFAULT 1,
    limit_count INT NOT NULL DEFAULT 5,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (seller_uid, day_date)
);
```

---

## 3. Triggers para Atualização Automática de `updated_at`

```sql
CREATE OR REPLACE FUNCTION set_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_users_updated_at BEFORE UPDATE ON users
FOR EACH ROW EXECUTE FUNCTION set_updated_at_column();

CREATE TRIGGER trg_customers_updated_at BEFORE UPDATE ON customers
FOR EACH ROW EXECUTE FUNCTION set_updated_at_column();

CREATE TRIGGER trg_planned_routes_updated_at BEFORE UPDATE ON planned_routes
FOR EACH ROW EXECUTE FUNCTION set_updated_at_column();

CREATE TRIGGER trg_planned_route_stops_updated_at BEFORE UPDATE ON planned_route_stops
FOR EACH ROW EXECUTE FUNCTION set_updated_at_column();

CREATE TRIGGER trg_visit_attendances_updated_at BEFORE UPDATE ON visit_attendances
FOR EACH ROW EXECUTE FUNCTION set_updated_at_column();
```

---

## 4. Consultas Geoespaciais de Alta Performance (Exemplos PostGIS)

### 4.1 Busca de Clientes por Raio (Substitui Haversine e Bounding Box)
```sql
-- Busca clientes em um raio de 5 km (5000 metros) da posição do vendedor
SELECT 
    c.id,
    c.name,
    c.address,
    c.city,
    c.state,
    c.phone,
    c.segment,
    c.status,
    c.latitude,
    c.longitude,
    ST_Distance(c.location, ST_SetSRID(ST_MakePoint(-46.6333, -23.5505), 4326)::geography) AS distance_meters
FROM customers c
WHERE c.active = TRUE
  AND c.assigned_seller_uid = 'SELLER_UID_EXEMPLO'
  AND ST_DWithin(
        c.location, 
        ST_SetSRID(ST_MakePoint(-46.6333, -23.5505), 4326)::geography, 
        5000
      )
ORDER BY distance_meters ASC
LIMIT 50;
```

