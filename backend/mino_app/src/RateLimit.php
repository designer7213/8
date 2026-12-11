<?php
declare(strict_types=1);

final class RateLimit
{
    /** IPs are stored only as keyed hashes. */
    public static function clientHash(string $pepper): string
    {
        return hash_hmac('sha256', $_SERVER['REMOTE_ADDR'] ?? '0.0.0.0', $pepper);
    }

    public static function tooMany(PDO $db, string $ipHash, int $max, int $windowSec): bool
    {
        $st = $db->prepare(
            'SELECT COUNT(*) FROM activation_attempts
             WHERE ip_hash = ? AND success = 0 AND created_at > (UTC_TIMESTAMP() - INTERVAL ? SECOND)'
        );
        $st->execute([$ipHash, $windowSec]);
        return (int) $st->fetchColumn() >= $max;
    }

    public static function record(PDO $db, string $ipHash, ?string $iid, bool $success): void
    {
        $db->prepare(
            'INSERT INTO activation_attempts (ip_hash, installation_id, success, created_at)
             VALUES (?, ?, ?, UTC_TIMESTAMP())'
        )->execute([$ipHash, $iid, $success ? 1 : 0]);
    }
}
