
CREATE INDEX IF NOT EXISTS registration_activation
    ON registration (user_id, event_id, registered_at)
    WHERE status = 'CANCELLED';

CREATE INDEX IF NOT EXISTS idx_registration_expiry
    ON registration(status, expired_at);

ALTER TABLE registration DROP CONSTRAINT IF EXISTS registration_status_check;
ALTER TABLE registration ADD CONSTRAINT registration_status_check
    CHECK (status IN ('CONFIRMED', 'CANCELLED', 'PENDING', 'EXPIRED'));

ALTER TABLE registration ADD COLUMN IF NOT EXISTS hold_id varchar(64);
ALTER TABLE payments ADD COLUMN IF NOT EXISTS hold_id varchar(64);

UPDATE registration
SET hold_id = gen_random_uuid()::text
WHERE hold_id IS NULL
  AND status IN ('PENDING', 'CONFIRMED');

UPDATE payments p
SET hold_id = r.hold_id
FROM registration r
WHERE p.registration_id = r.registration_id
  AND p.hold_id IS NULL
  AND p.id = (
      SELECT p2.id
      FROM payments p2
      WHERE p2.registration_id = p.registration_id
      ORDER BY p2.created_at DESC NULLS LAST
      LIMIT 1
  );

CREATE UNIQUE INDEX IF NOT EXISTS uq_payment_registration_hold
    ON payments (registration_id, hold_id);

CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_registration_pending_expiry
    ON registration (expired_at, status)
    WHERE status = 'PENDING';
