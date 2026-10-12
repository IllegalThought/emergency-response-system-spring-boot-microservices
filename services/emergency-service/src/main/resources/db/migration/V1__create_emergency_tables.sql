CREATE TABLE guards (
    id UUID PRIMARY KEY,

    user_id UUID NOT NULL UNIQUE,

    employee_number VARCHAR(50) NOT NULL UNIQUE,

    status VARCHAR(30) NOT NULL DEFAULT 'OFFLINE',

    last_latitude NUMERIC(9, 6),

    last_longitude NUMERIC(9, 6),

    last_location_update TIMESTAMPTZ,

    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    version BIGINT NOT NULL DEFAULT 0,

    CONSTRAINT chk_guard_status
        CHECK (
            status IN (
                'AVAILABLE',
                'RESERVED',
                'BUSY',
                'OFF_DUTY',
                'OFFLINE'
            )
        ),

    CONSTRAINT chk_guard_latitude
        CHECK (
            last_latitude IS NULL
            OR last_latitude BETWEEN -90 AND 90
        ),

    CONSTRAINT chk_guard_longitude
        CHECK (
            last_longitude IS NULL
            OR last_longitude BETWEEN -180 AND 180
        )
);


CREATE TABLE sos_requests (
    id UUID PRIMARY KEY,

    student_user_id UUID NOT NULL,

    assigned_guard_id UUID,

    message VARCHAR(1000) NOT NULL,

    latitude NUMERIC(9, 6) NOT NULL,

    longitude NUMERIC(9, 6) NOT NULL,

    status VARCHAR(40) NOT NULL DEFAULT 'CREATED',

    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    resolved_at TIMESTAMPTZ,

    resolution_note VARCHAR(1000),

    version BIGINT NOT NULL DEFAULT 0,

    CONSTRAINT fk_sos_assigned_guard
        FOREIGN KEY (assigned_guard_id)
        REFERENCES guards(id),

    CONSTRAINT chk_sos_status
        CHECK (
            status IN (
                'CREATED',
                'SEARCHING_FOR_GUARD',
                'GUARD_ASSIGNED',
                'ACCEPTED',
                'RESPONDING',
                'RESOLVED',
                'CANCELLED',
                'NO_GUARD_AVAILABLE'
            )
        ),

    CONSTRAINT chk_sos_latitude
        CHECK (
            latitude BETWEEN -90 AND 90
        ),

    CONSTRAINT chk_sos_longitude
        CHECK (
            longitude BETWEEN -180 AND 180
        )
);


CREATE TABLE sos_assignments (
    id UUID PRIMARY KEY,

    sos_id UUID NOT NULL,

    guard_id UUID NOT NULL,

    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',

    distance_meters NUMERIC(12, 2),

    offered_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    responded_at TIMESTAMPTZ,

    CONSTRAINT fk_assignment_sos
        FOREIGN KEY (sos_id)
        REFERENCES sos_requests(id),

    CONSTRAINT fk_assignment_guard
        FOREIGN KEY (guard_id)
        REFERENCES guards(id),

    CONSTRAINT chk_assignment_status
        CHECK (
            status IN (
                'PENDING',
                'ACCEPTED',
                'REJECTED',
                'EXPIRED',
                'CANCELLED'
            )
        ),

    CONSTRAINT chk_assignment_distance
        CHECK (
            distance_meters IS NULL
            OR distance_meters >= 0
        )
);


CREATE INDEX idx_guards_status
    ON guards(status);


CREATE INDEX idx_guards_user_id
    ON guards(user_id);


CREATE INDEX idx_sos_student_user_id
    ON sos_requests(student_user_id);


CREATE INDEX idx_sos_status
    ON sos_requests(status);


CREATE INDEX idx_sos_assigned_guard_id
    ON sos_requests(assigned_guard_id);


CREATE INDEX idx_sos_created_at
    ON sos_requests(created_at);


CREATE INDEX idx_sos_assignments_sos_id
    ON sos_assignments(sos_id);


CREATE INDEX idx_sos_assignments_guard_id
    ON sos_assignments(guard_id);


CREATE INDEX idx_sos_assignments_status
    ON sos_assignments(status);