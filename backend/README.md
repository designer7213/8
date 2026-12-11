# سرور لایسنس MINO — نصب روی cPanel (بدون SSH)

## ۱. دیتابیس
در cPanel بخش **MySQL Databases** یک دیتابیس و یک کاربر بساز و همه‌ی دسترسی‌ها را به کاربر بده. بعد در **phpMyAdmin** دیتابیس را انتخاب کن و فایل `database/migrations/001_license_core.sql` را Import کن.

## ۲. فایل‌ها
با **File Manager** این‌طور آپلود کن (`USER` نام کاربری cPanel است):
```
/home/USER/mino_app/          ← محتویات backend/mino_app (بیرون از public_html)
/home/USER/public_html/api/   ← محتویات backend/public_html/api
```
فایل `mino_app/config.sample.php` را کپی کن و اسمش را `config.php` بگذار. اطلاعات دیتابیس را واردش کن و در `setup_token` یک رشته‌ی طولانی تصادفی بنویس.

## ۳. کلیدها
- آدرس `https://DOMAIN/api/setup.php?token=SETUP_TOKEN&action=pepper` را باز کن و مقدارش را در `key_pepper` بگذار. این مقدار را بعد از ساختن لایسنس‌ها **هرگز** عوض نکن.
- آدرس `https://DOMAIN/api/setup.php?token=SETUP_TOKEN&action=keys` را باز کن:
  - `signing_secret_key` را در `config.php` بگذار. این کلید محرمانه است و فقط روی سرور می‌ماند.
  - `MINO_PUBLIC_KEY` را در گیت‌هاب در Settings → Secrets and variables → Actions → **Variables** اضافه کن.
- در همان بخش Variables، `MINO_API_BASE` را برابر `https://DOMAIN/api/v1` بگذار.

## ۴. ساختن لایسنس (تا وقتی پنل ادمین آماده شود)
```
https://DOMAIN/api/setup.php?token=SETUP_TOKEN&action=license&plan=monthly&devices=1&customer=ali
```
پلن‌ها: `trial`، `monthly`، `quarterly`، `annual`، `lifetime`. کلید فقط **یک بار** نمایش داده می‌شود. در دیتابیس فقط هش آن ذخیره می‌شود.

وقتی کارت تمام شد، `setup_token` را دوباره `''` کن. با این کار setup.php غیرفعال می‌شود.

## ۵. تست
باز کردن `https://DOMAIN/api/v1/health` باید `{"ok":true,...}` برگرداند. بعد از آن، اپ را از Actions دوباره بیلد کن تا آدرس سرور و کلید عمومی داخلش قرار بگیرد.

## API
| مسیر | ورودی | خروجی موفق |
|---|---|---|
| `POST /api/v1/license/activate` | `license_key`, `installation_id`, `device_name` | `token`, `plan`, `license_expires_at`, `devices_used`, `device_limit` |
| `POST /api/v1/license/validate` | `token`, `installation_id` | همان |
| `GET /api/v1/health` | — | `status` |

کدهای خطا: `INVALID_KEY`، `INVALID_TOKEN`، `LICENSE_EXPIRED`، `LICENSE_REVOKED`، `LICENSE_SUSPENDED`، `DEVICE_LIMIT`، `DEVICE_REVOKED`، `RATE_LIMITED`، `INVALID_REQUEST`، `HTTPS_REQUIRED`.

## نکات امنیتی
- کلیدهای لایسنس با HMAC-SHA256 و pepper هش می‌شوند. IP هم فقط به‌صورت هش ذخیره می‌شود.
- توکن‌ها با Ed25519 امضا می‌شوند و ۲۴ ساعت اعتبار دارند. سرور در هر اعتبارسنجی وضعیت لایسنس، تاریخ انقضا و دستگاه را دوباره بررسی می‌کند.
- اگر از یک IP بیش از ۱۰ تلاش ناموفق در ۱۵ دقیقه ثبت شود، درخواست‌های آن IP موقتاً رد می‌شوند.
- هیچ محافظتی جلوی مهندسی معکوس APK را کامل نمی‌گیرد. تصمیم نهایی همیشه با سرور است.
