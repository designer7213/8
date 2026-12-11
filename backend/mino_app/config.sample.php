<?php
// Copy to config.php (same folder) and fill in. Never commit config.php.
return [
    'db' => [
        'host' => 'localhost',
        'name' => 'CPANELUSER_mino',
        'user' => 'CPANELUSER_mino',
        'pass' => 'CHANGE_ME',
    ],
    // 64 hex chars from setup.php?action=pepper. Do NOT change after licenses exist.
    'key_pepper' => '',
    // base64 secret key from setup.php?action=keys. Stays on the server only.
    'signing_secret_key' => '',
    // Lifetime of a signed entitlement token before the app must revalidate online.
    'token_ttl_seconds' => 86400,
    'rate_limit' => ['max_failures' => 10, 'window_seconds' => 900],
    // Long random string while setting up; set back to '' when done.
    'setup_token' => '',
];
