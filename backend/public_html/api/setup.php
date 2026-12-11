<?php
declare(strict_types=1);

// One-time setup helper. Disabled whenever setup_token is ''.
require dirname(__DIR__, 2) . '/mino_app/bootstrap.php';

header('Content-Type: text/plain; charset=utf-8');
header('Cache-Control: no-store');

$given = (string) ($_GET['token'] ?? '');
if ($config['setup_token'] === '' || !hash_equals($config['setup_token'], $given)) {
    http_response_code(404);
    exit('Not found');
}

switch ($_GET['action'] ?? '') {
    case 'pepper':
        echo "key_pepper:\n" . bin2hex(random_bytes(32)) . "\n";
        break;

    case 'keys':
        $kp = sodium_crypto_sign_keypair();
        echo "signing_secret_key (config.php, keep secret):\n" . base64_encode(sodium_crypto_sign_secretkey($kp)) . "\n\n";
        echo "MINO_PUBLIC_KEY (GitHub repository variable):\n" . base64_encode(sodium_crypto_sign_publickey($kp)) . "\n";
        break;

    case 'license':
        if ($config['key_pepper'] === '' || $config['signing_secret_key'] === '') {
            exit("Set key_pepper and signing_secret_key in config.php first.\n");
        }
        $db = Db::get($config['db']);
        $st = $db->prepare('SELECT id, device_limit FROM subscription_plans WHERE code = ? AND is_active = 1');
        $st->execute([(string) ($_GET['plan'] ?? 'monthly')]);
        $plan = $st->fetch();
        if (!$plan) {
            exit("Unknown plan.\n");
        }
        $svc = new LicenseService($db, $config);
        $key = LicenseService::generateKey();
        $devices = max(1, (int) ($_GET['devices'] ?? $plan['device_limit']));
        $db->prepare(
            "INSERT INTO licenses (key_hash, key_hint, plan_id, status, device_limit, customer_ref, created_at)
             VALUES (?, ?, ?, 'active', ?, ?, UTC_TIMESTAMP())"
        )->execute([$svc->keyHash($key), substr($key, -4), $plan['id'], $devices, substr((string) ($_GET['customer'] ?? ''), 0, 100) ?: null]);
        echo "License created. It is shown only once:\n$key\n";
        break;

    default:
        echo "Actions: pepper | keys | license&plan=monthly&devices=1&customer=...\n";
}
