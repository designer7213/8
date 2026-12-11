-- MINO POOL TRAINER — license core (Phase 5). Import via phpMyAdmin.
SET NAMES utf8mb4;

CREATE TABLE subscription_plans (
  id            INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  code          VARCHAR(32)  NOT NULL,
  name          VARCHAR(100) NOT NULL,
  duration_days INT UNSIGNED NULL COMMENT 'NULL = lifetime',
  device_limit  TINYINT UNSIGNED NOT NULL DEFAULT 1,
  is_active     TINYINT(1) NOT NULL DEFAULT 1,
  created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uq_plans_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE licenses (
  id           INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  key_hash     CHAR(64) NOT NULL COMMENT 'HMAC-SHA256 of the key; plaintext is never stored',
  key_hint     CHAR(4)  NOT NULL COMMENT 'last 4 chars, for support lookups',
  plan_id      INT UNSIGNED NOT NULL,
  status       ENUM('active','suspended','revoked') NOT NULL DEFAULT 'active',
  device_limit TINYINT UNSIGNED NOT NULL DEFAULT 1,
  customer_ref VARCHAR(100) NULL,
  order_ref    VARCHAR(100) NULL,
  notes        TEXT NULL,
  created_at   DATETIME NOT NULL COMMENT 'UTC',
  activated_at DATETIME NULL COMMENT 'UTC',
  expires_at   DATETIME NULL COMMENT 'UTC; NULL = lifetime or not yet activated',
  UNIQUE KEY uq_licenses_key_hash (key_hash),
  KEY idx_licenses_status (status),
  KEY idx_licenses_hint (key_hint),
  CONSTRAINT fk_licenses_plan FOREIGN KEY (plan_id) REFERENCES subscription_plans (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE devices (
  id              INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  license_id      INT UNSIGNED NOT NULL,
  installation_id CHAR(36) NOT NULL COMMENT 'app-generated UUID, no hardware fingerprint',
  device_name     VARCHAR(100) NULL,
  status          ENUM('active','revoked') NOT NULL DEFAULT 'active',
  first_seen_at   DATETIME NOT NULL,
  last_seen_at    DATETIME NOT NULL,
  UNIQUE KEY uq_devices_license_iid (license_id, installation_id),
  CONSTRAINT fk_devices_license FOREIGN KEY (license_id) REFERENCES licenses (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE device_activations (
  id         BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  device_id  INT UNSIGNED NOT NULL,
  license_id INT UNSIGNED NOT NULL,
  event      ENUM('activated','revoked','transferred') NOT NULL,
  created_at DATETIME NOT NULL,
  KEY idx_da_license (license_id),
  CONSTRAINT fk_da_device  FOREIGN KEY (device_id)  REFERENCES devices (id)  ON DELETE CASCADE,
  CONSTRAINT fk_da_license FOREIGN KEY (license_id) REFERENCES licenses (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE activation_attempts (
  id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  ip_hash         CHAR(64) NOT NULL,
  installation_id CHAR(36) NULL,
  success         TINYINT(1) NOT NULL,
  created_at      DATETIME NOT NULL,
  KEY idx_attempts_ip_time (ip_hash, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Plan durations and device limits are editable data, not code. Prices come with Phase 7.
INSERT INTO subscription_plans (code, name, duration_days, device_limit) VALUES
  ('trial',     'Trial',      7,   1),
  ('monthly',   'Monthly',   30,   1),
  ('quarterly', 'Quarterly', 90,   2),
  ('annual',    'Annual',   365,   2),
  ('lifetime',  'Lifetime', NULL,  3);
