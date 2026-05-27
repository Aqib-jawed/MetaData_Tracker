CREATE EXTENSION IF NOT EXISTS pgcrypto;

CREATE TABLE metadata_objects (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    namespace VARCHAR(100) NOT NULL,
    type VARCHAR(100) NOT NULL,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    created_by VARCHAR(100) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT now(),
    updated_at TIMESTAMP NOT NULL DEFAULT now(),
    is_active BOOLEAN DEFAULT true,
    CONSTRAINT uk_metadata_identity UNIQUE (namespace, type, name)
);
