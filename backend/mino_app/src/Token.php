<?php
declare(strict_types=1);

/**
 * Entitlement token: base64url(JSON payload) . "." . base64url(Ed25519 signature of the first part).
 */
final class Token
{
    public static function b64u(string $s): string
    {
        return rtrim(strtr(base64_encode($s), '+/', '-_'), '=');
    }

    public static function b64uDecode(string $s): string|false
    {
        return base64_decode(strtr($s, '-_', '+/') . str_repeat('=', (4 - strlen($s) % 4) % 4), true);
    }

    public static function sign(array $payload, string $secretKeyB64): string
    {
        $sk = base64_decode($secretKeyB64, true);
        if ($sk === false || strlen($sk) !== SODIUM_CRYPTO_SIGN_SECRETKEYBYTES) {
            throw new RuntimeException('signing_secret_key is missing or invalid');
        }
        $body = self::b64u(json_encode($payload, JSON_UNESCAPED_SLASHES));
        return $body . '.' . self::b64u(sodium_crypto_sign_detached($body, $sk));
    }

    /** Returns the payload if the signature is valid (expiry is checked by the caller). */
    public static function verify(string $token, string $secretKeyB64): ?array
    {
        $parts = explode('.', $token);
        if (count($parts) !== 2) {
            return null;
        }
        $sk = base64_decode($secretKeyB64, true);
        $sig = self::b64uDecode($parts[1]);
        if ($sk === false || $sig === false || strlen($sig) !== SODIUM_CRYPTO_SIGN_BYTES) {
            return null;
        }
        $pk = sodium_crypto_sign_publickey_from_secretkey($sk);
        if (!sodium_crypto_sign_verify_detached($sig, $parts[0], $pk)) {
            return null;
        }
        $json = self::b64uDecode($parts[0]);
        $payload = $json === false ? null : json_decode($json, true);
        return is_array($payload) ? $payload : null;
    }
}
