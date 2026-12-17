-- Prevent multiple active assignments for the same SOS.
CREATE UNIQUE INDEX uq_sos_one_active_assignment
ON sos_assignments (sos_id)
WHERE status IN ('PENDING', 'ACCEPTED');

-- Prevent multiple simultaneous pending offers to one guard.
CREATE UNIQUE INDEX uq_guard_one_pending_assignment
ON sos_assignments (guard_id)
WHERE status = 'PENDING';