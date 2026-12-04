-- SELECT *
-- FROM registration
-- WHERE user_id = ?
--   AND event_id = ?
--   AND status = 'CANCELLED'
-- ORDER BY registered_at ASC
-- LIMIT 1;

create index registration_activation on registration (user_id,event_id,registered_at) where status = 'CANCELLED';