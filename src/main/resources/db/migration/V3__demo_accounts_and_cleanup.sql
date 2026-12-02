-- Demo accounts are shared by many people, so their roles are locked.
ALTER TABLE users ADD COLUMN demo BOOLEAN NOT NULL DEFAULT FALSE;
UPDATE users SET demo = TRUE WHERE username IN ('admin', 'manager', 'staff', 'priya');

-- Stock changes now use a row lock, so the version column is no longer needed.
ALTER TABLE products DROP COLUMN version;
