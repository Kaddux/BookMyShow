
CREATE INDEX IF NOT EXISTS registration_activation
    ON registration (user_id, event_id, registered_at)
    WHERE status = 'CANCELLED';

CREATE INDEX IF NOT EXISTS idx_registration_expiry
    ON registration(status, expired_at);

