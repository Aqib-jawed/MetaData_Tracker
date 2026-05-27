CREATE TABLE metadata_versions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    object_id UUID NOT NULL REFERENCES metadata_objects(id),
    version_number INTEGER NOT NULL,
    payload JSONB NOT NULL,
    checksum VARCHAR(64) NOT NULL,
    change_summary TEXT,
    created_by VARCHAR(100) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT now(),
    is_rollback BOOLEAN DEFAULT false,
    rollback_from INTEGER,
    CONSTRAINT uk_metadata_version_number UNIQUE (object_id, version_number)
);

CREATE INDEX idx_metadata_versions_object_version_desc
    ON metadata_versions (object_id, version_number DESC);
