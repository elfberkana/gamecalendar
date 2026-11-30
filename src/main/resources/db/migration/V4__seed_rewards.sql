INSERT INTO daily_reward_configs
    (id, reward_key, reward_type, amount, schedule_type, reset_timezone, is_active)
VALUES
    (gen_random_uuid(), 'daily_login', 'currency', 100, 'DAILY', 'Europe/Moscow', true),
    (gen_random_uuid(), 'weekly_boss', 'item', 1, 'WEEKLY', 'Europe/Moscow', true)
ON CONFLICT (reward_key) DO NOTHING;