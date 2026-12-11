<?php
declare(strict_types=1);

date_default_timezone_set('UTC');
ini_set('display_errors', '0');

require __DIR__ . '/src/Response.php';
require __DIR__ . '/src/Db.php';
require __DIR__ . '/src/Token.php';
require __DIR__ . '/src/RateLimit.php';
require __DIR__ . '/src/LicenseService.php';
require __DIR__ . '/src/Router.php';

if (!is_file(__DIR__ . '/config.php')) {
    Response::error('SERVER_NOT_CONFIGURED', 'Server is not configured', 503);
}
$config = require __DIR__ . '/config.php';

set_exception_handler(static function (Throwable $e): void {
    error_log('[mino] ' . $e::class . ': ' . $e->getMessage());
    Response::error('SERVER_ERROR', 'Internal error', 500);
});
