
-- =====================================================
-- V1 - CREATE DELIVERY TABLES
-- TrackFlow Delivery Service
-- =====================================================

-- =====================================================
-- COURIERS
-- =====================================================

CREATE TABLE couriers (
    id UUID NOT NULL,
    created_by BIGINT NOT NULL,

    name VARCHAR(150) NOT NULL,
    document VARCHAR(11) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    email VARCHAR(254),

    active BOOLEAN NOT NULL DEFAULT TRUE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_couriers
        PRIMARY KEY (id),

    CONSTRAINT uk_courier_owner_document
        UNIQUE (created_by, document),

    -- Permite validar a propriedade do Courier
    -- também na FK da tabela deliveries.
    CONSTRAINT uk_courier_id_owner
        UNIQUE (id, created_by),

    CONSTRAINT ck_courier_document
        CHECK (document ~ '^[0-9]{11}$')
);

CREATE INDEX idx_couriers_created_by
    ON couriers (created_by);

CREATE INDEX idx_couriers_owner_active
    ON couriers (created_by, active);


-- =====================================================
-- DELIVERIES
-- =====================================================

CREATE TABLE deliveries (
    id UUID NOT NULL,
    created_by BIGINT NOT NULL,

    order_id UUID NOT NULL,
    courier_id UUID,

    tracking_code VARCHAR(16) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',

    delivered_at TIMESTAMPTZ,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_deliveries
        PRIMARY KEY (id),

    CONSTRAINT uk_delivery_tracking_code
        UNIQUE (tracking_code),

    CONSTRAINT fk_delivery_courier_owner
        FOREIGN KEY (courier_id, created_by)
        REFERENCES couriers (id, created_by),

    CONSTRAINT ck_delivery_tracking_code
        CHECK (tracking_code ~ '^TFD-[A-Z0-9]{12}$'),

    CONSTRAINT ck_delivery_status
        CHECK (
            status IN (
                'PENDING',
                'ASSIGNED',
                'PICKED_UP',
                'IN_TRANSIT',
                'OUT_FOR_DELIVERY',
                'DELIVERED',
                'RETURNED',
                'CANCELLED'
            )
        )
);

-- Uma entrega ativa por pedido e proprietário.
-- Uma nova entrega será permitida após CANCELLED ou RETURNED.

CREATE UNIQUE INDEX uk_delivery_active_order
    ON deliveries (created_by, order_id)
    WHERE status NOT IN ('CANCELLED', 'RETURNED');

CREATE INDEX idx_deliveries_created_by
    ON deliveries (created_by);

CREATE INDEX idx_deliveries_owner_status
    ON deliveries (created_by, status);

CREATE INDEX idx_deliveries_courier
    ON deliveries (courier_id);

CREATE INDEX idx_deliveries_created_at
    ON deliveries (created_by, created_at DESC);


-- =====================================================
-- DELIVERY EVENTS
-- =====================================================

CREATE TABLE delivery_events (
    id UUID NOT NULL,

    delivery_id UUID NOT NULL,
    actor_user_id BIGINT,

    event_type VARCHAR(30) NOT NULL,
    description VARCHAR(1000),

    previous_status VARCHAR(30),
    new_status VARCHAR(30),

    occurred_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_delivery_events
        PRIMARY KEY (id),

    CONSTRAINT fk_delivery_event_delivery
        FOREIGN KEY (delivery_id)
        REFERENCES deliveries (id),

    CONSTRAINT ck_delivery_event_type
        CHECK (
            event_type IN (
                'DELIVERY_CREATED',
                'COURIER_ASSIGNED',
                'STATUS_CHANGED',
                'FAILED_ATTEMPT',
                'NOTE_ADDED'
            )
        ),

    CONSTRAINT ck_delivery_event_previous_status
        CHECK (
            previous_status IS NULL
            OR previous_status IN (
                'PENDING',
                'ASSIGNED',
                'PICKED_UP',
                'IN_TRANSIT',
                'OUT_FOR_DELIVERY',
                'DELIVERED',
                'RETURNED',
                'CANCELLED'
            )
        ),

    CONSTRAINT ck_delivery_event_new_status
        CHECK (
            new_status IS NULL
            OR new_status IN (
                'PENDING',
                'ASSIGNED',
                'PICKED_UP',
                'IN_TRANSIT',
                'OUT_FOR_DELIVERY',
                'DELIVERED',
                'RETURNED',
                'CANCELLED'
            )
        )
);

CREATE INDEX idx_delivery_events_delivery
    ON delivery_events (delivery_id, occurred_at DESC);

CREATE INDEX idx_delivery_events_actor
    ON delivery_events (actor_user_id);
