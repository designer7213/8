<?php
declare(strict_types=1);

// mino_app lives next to public_html (outside the web root).
require dirname(__DIR__, 2) . '/mino_app/bootstrap.php';
Router::dispatch($config);
