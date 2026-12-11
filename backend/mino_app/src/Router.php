<?php
declare(strict_types=1);

final class Router
{
    private const MESSAGES = [
        'INVALID_KEY' => 'License key is not valid',
        'INVALID_TOKEN' => 'Entitlement token is not valid',
        'LICENSE_EXPIRED' => 'License has expired',
        'LICENSE_REVOKED' => 'License has been revoked',
        'LICENSE_SUSPENDED' => 'License is suspended',
        'DEVICE_LIMIT' => 'Device limit reached',
        'DEVICE_REVOKED' => 'This device is not allowed for the license',
    ];

    public static function dispatch(array $config): never
    {
        if (($_SERVER['HTTPS'] ?? '') !== 'on' && ($_SERVER['HTTP_X_FORWARDED_PROTO'] ?? '') !== 'https') {
            Response::error('HTTPS_REQUIRED', 'HTTPS is required', 403);
        }

        $path = parse_url($_SERVER['REQUEST_URI'] ?? '/', PHP_URL_PATH) ?: '/';
        $path = preg_replace('#^.*/api/v1#', '', $path);
        $method = $_SERVER['REQUEST_METHOD'] ?? 'GET';

        if ($method === 'GET' && $path === '/health') {
            Response::ok(['status' => 'up', 'time' => time()]);
        }
        if ($method !== 'POST' || !in_array($path, ['/license/activate', '/license/validate'], true)) {
            Response::error('NOT_FOUND', 'Not found', 404);
        }

        $in = json_decode((string) file_get_contents('php://input'), true);
        if (!is_array($in)) {
            Response::error('INVALID_REQUEST', 'JSON body required', 422);
        }
        $iid = (string) ($in['installation_id'] ?? '');
        if (!preg_match('/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/', $iid)) {
            Response::error('INVALID_REQUEST', 'installation_id is required', 422);
        }

        $db = Db::get($config['db']);
        $ip = RateLimit::clientHash($config['key_pepper']);
        $rl = $config['rate_limit'];
        if (RateLimit::tooMany($db, $ip, (int) $rl['max_failures'], (int) $rl['window_seconds'])) {
            Response::error('RATE_LIMITED', 'Too many failed attempts. Try again later.', 429);
        }

        $svc = new LicenseService($db, $config);
        $res = $path === '/license/activate'
            ? $svc->activate((string) ($in['license_key'] ?? ''), $iid, substr((string) ($in['device_name'] ?? ''), 0, 100))
            : $svc->validate((string) ($in['token'] ?? ''), $iid);

        RateLimit::record($db, $ip, $iid, $res['ok']);

        if ($res['ok']) {
            Response::ok($res['data']);
        }
        Response::error($res['code'], self::MESSAGES[$res['code']] ?? 'Request failed', 403);
    }
}
