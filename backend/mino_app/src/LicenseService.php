<?php
declare(strict_types=1);

final class LicenseService
{
    private const ALPHABET = '0123456789ABCDEFGHJKMNPQRSTVWXYZ'; // Crockford Base32

    public function __construct(private PDO $db, private array $cfg)
    {
    }

    // ---------- keys ----------

    public static function normalizeKey(string $k): string
    {
        return strtoupper(str_replace(' ', '', trim($k)));
    }

    public static function wellFormed(string $k): bool
    {
        return (bool) preg_match('/^MINO(-[' . self::ALPHABET . ']{4}){4}$/', $k);
    }

    /** 16 random Base32 characters = 80 bits of entropy. */
    public static function generateKey(): string
    {
        $groups = [];
        for ($g = 0; $g < 4; $g++) {
            $s = '';
            for ($i = 0; $i < 4; $i++) {
                $s .= self::ALPHABET[random_int(0, 31)];
            }
            $groups[] = $s;
        }
        return 'MINO-' . implode('-', $groups);
    }

    /** Keys are never stored in plaintext. */
    public function keyHash(string $normalizedKey): string
    {
        return hash_hmac('sha256', $normalizedKey, $this->cfg['key_pepper']);
    }

    // ---------- API operations ----------

    public function activate(string $rawKey, string $iid, string $deviceName): array
    {
        $key = self::normalizeKey($rawKey);
        if (!self::wellFormed($key)) {
            return self::fail('INVALID_KEY');
        }

        $this->db->beginTransaction();
        try {
            $st = $this->db->prepare(
                'SELECT l.*, p.code AS plan_code, p.duration_days
                 FROM licenses l JOIN subscription_plans p ON p.id = l.plan_id
                 WHERE l.key_hash = ? FOR UPDATE'
            );
            $st->execute([$this->keyHash($key)]);
            $lic = $st->fetch();
            if (!$lic) {
                $this->db->rollBack();
                return self::fail('INVALID_KEY');
            }
            if ($err = self::statusError($lic)) {
                $this->db->rollBack();
                return self::fail($err);
            }

            // Subscription period starts at first activation.
            if ($lic['activated_at'] === null) {
                $exp = $lic['duration_days'] === null
                    ? null
                    : gmdate('Y-m-d H:i:s', time() + 86400 * (int) $lic['duration_days']);
                $this->db->prepare(
                    'UPDATE licenses SET activated_at = UTC_TIMESTAMP(), expires_at = COALESCE(expires_at, ?) WHERE id = ?'
                )->execute([$exp, $lic['id']]);
                $lic['expires_at'] = $lic['expires_at'] ?? $exp;
            }

            $st = $this->db->prepare('SELECT id, status FROM devices WHERE license_id = ? AND installation_id = ?');
            $st->execute([$lic['id'], $iid]);
            $dev = $st->fetch();

            if ($dev && $dev['status'] === 'revoked') {
                $this->db->rollBack();
                return self::fail('DEVICE_REVOKED');
            }
            if (!$dev) {
                if ($this->activeDevices((int) $lic['id']) >= (int) $lic['device_limit']) {
                    $this->db->rollBack();
                    return self::fail('DEVICE_LIMIT');
                }
                $this->db->prepare(
                    "INSERT INTO devices (license_id, installation_id, device_name, status, first_seen_at, last_seen_at)
                     VALUES (?, ?, ?, 'active', UTC_TIMESTAMP(), UTC_TIMESTAMP())"
                )->execute([$lic['id'], $iid, $deviceName]);
                $this->db->prepare(
                    "INSERT INTO device_activations (device_id, license_id, event, created_at)
                     VALUES (?, ?, 'activated', UTC_TIMESTAMP())"
                )->execute([(int) $this->db->lastInsertId(), $lic['id']]);
            } else {
                $this->db->prepare('UPDATE devices SET last_seen_at = UTC_TIMESTAMP(), device_name = ? WHERE id = ?')
                    ->execute([$deviceName, $dev['id']]);
            }
            $this->db->commit();
        } catch (Throwable $e) {
            if ($this->db->inTransaction()) {
                $this->db->rollBack();
            }
            throw $e;
        }

        return self::ok($this->entitlement($lic, $iid));
    }

    /** Re-checks the license on the server and issues a fresh token. Expired tokens are accepted here. */
    public function validate(string $token, string $iid): array
    {
        $payload = Token::verify($token, $this->cfg['signing_secret_key']);
        if ($payload === null || ($payload['iid'] ?? '') !== $iid || !isset($payload['lid'])) {
            return self::fail('INVALID_TOKEN');
        }

        $st = $this->db->prepare(
            'SELECT l.*, p.code AS plan_code FROM licenses l
             JOIN subscription_plans p ON p.id = l.plan_id WHERE l.id = ?'
        );
        $st->execute([(int) $payload['lid']]);
        $lic = $st->fetch();
        if (!$lic) {
            return self::fail('LICENSE_REVOKED');
        }
        if ($err = self::statusError($lic)) {
            return self::fail($err);
        }

        $st = $this->db->prepare('SELECT id, status FROM devices WHERE license_id = ? AND installation_id = ?');
        $st->execute([$lic['id'], $iid]);
        $dev = $st->fetch();
        if (!$dev || $dev['status'] !== 'active') {
            return self::fail('DEVICE_REVOKED');
        }
        $this->db->prepare('UPDATE devices SET last_seen_at = UTC_TIMESTAMP() WHERE id = ?')->execute([$dev['id']]);

        return self::ok($this->entitlement($lic, $iid));
    }

    // ---------- helpers ----------

    public static function statusError(array $lic, ?int $now = null): ?string
    {
        $now ??= time();
        return match (true) {
            $lic['status'] === 'revoked' => 'LICENSE_REVOKED',
            $lic['status'] === 'suspended' => 'LICENSE_SUSPENDED',
            $lic['expires_at'] !== null && strtotime($lic['expires_at'] . ' UTC') <= $now => 'LICENSE_EXPIRED',
            default => null,
        };
    }

    private function activeDevices(int $licenseId): int
    {
        $st = $this->db->prepare("SELECT COUNT(*) FROM devices WHERE license_id = ? AND status = 'active'");
        $st->execute([$licenseId]);
        return (int) $st->fetchColumn();
    }

    private function entitlement(array $lic, string $iid): array
    {
        $now = time();
        $licenseExp = $lic['expires_at'] !== null ? strtotime($lic['expires_at'] . ' UTC') : null;
        $exp = $now + (int) $this->cfg['token_ttl_seconds'];
        if ($licenseExp !== null) {
            $exp = min($exp, $licenseExp);
        }
        $payload = [
            'v' => 1,
            'lid' => (int) $lic['id'],
            'plan' => $lic['plan_code'],
            'iid' => $iid,
            'iat' => $now,
            'exp' => $exp,
            'lexp' => $licenseExp,
        ];
        return [
            'token' => Token::sign($payload, $this->cfg['signing_secret_key']),
            'plan' => $lic['plan_code'],
            'license_expires_at' => $licenseExp,
            'devices_used' => $this->activeDevices((int) $lic['id']),
            'device_limit' => (int) $lic['device_limit'],
        ];
    }

    private static function ok(array $data): array
    {
        return ['ok' => true, 'data' => $data];
    }

    private static function fail(string $code): array
    {
        return ['ok' => false, 'code' => $code];
    }
}
