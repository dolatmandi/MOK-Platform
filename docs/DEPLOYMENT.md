# راهنمای استقرار و اتصال سرویس‌های MOK (تشکل‌های جامعه موسیقی کرمانشاه)

این سند مراحل راه‌اندازی کامل پایگاه داده **Supabase**، سرویس اختیاری بک‌اند احراز هویت و مدیریت (`/admin-auth-backend`)، پشتیبانی آنلاین **Crisp** و پخش ویدئوی **آپارات (Aparat)** را توضیح می‌دهد.

---

## ۱. پیکربندی پایگاه داده، Storage و Auth در Supabase

در پنل پروژه Supabase خود (`https://mvgzrekwmdddjbfvmkil.supabase.co`):

1. وارد **SQL Editor** شوید و فایل‌های زیر را به ترتیب اجرا کنید:
   - `supabase/schema.sql` (ایجاد تمامی جداول پایه و بخش‌های جدید MOK شامل `news_posts`، `news_comments`، `internal_banners`، `barg_rizan_entries`، `barg_rizan_comments`، `notable_members`، `suggestions`، تریگرها، سیاست‌های RLS، باکت‌های Storage و فعال‌سازی **Realtime Publication**)
   - `supabase/seed.sql` (درج غیرمخرب داده‌های اولیه تشکل‌ها از جمله **کانون هنری دانشگاه آزاد** `org_azad_kanoon_honari`، اخبار اولیه، بنرها، برگریزان، طبقات، جایگاه‌ها، خانه‌ها و کلوب‌ها)
   - `supabase/rls_verification.sql` (آزمایش سیاست‌های امنیتی RLS در تراکنش امن `ROLLBACK` برای مهمان، کاربر عادی و مالک)

2. در بخش **Authentication → Providers → Email**:
   - در صورتی که بدون استقرار `/admin-auth-backend` مستقیماً از احراز هویت Supabase در کلاینت اندروید استفاده می‌کنید، گزینه **Confirm email** را مطابق سیاست پروژه تنظیم کنید (در حالت توسعه و ثبت‌نام سریع بدون تأیید ایمیل دستی، غیرفعال‌سازی نیاز به تأیید ایمیل یا استفاده از سرور `/admin-auth-backend` توصیه می‌شود).
   - برای دسترسی مدیران مستقیم از طریق Supabase Auth JWT، نقش مدیریتی را فقط از مسیر امن سمت سرور در `app_metadata.btmo_role` (مقدار `Owner`، `Admin` یا `Content Manager`) ثبت کنید؛ کلاینت اندروید هرگز مجاز به اعطای نقش مدیر در سمت کاربر نیست.

3. در بخش **Storage**:
   - باکت `btmo-media` (توسط `schema.sql` با سقف ۵ مگابایت برای تصاویر و PDF ایجاد می‌شود — آپلود ویدئو در این باکت مسدود است و ویدئوهای برگریزان از طریق لینک رسمی آپارات پخش می‌شوند).
   - باکت `btmo-chat-files` (توسط `schema.sql` با سقف ۵۰ مگابایت برای فایل‌های صوتی، تصویر، PDF، متن و ZIP در تالارهای گفتگو ایجاد می‌شود).

4. در بخش **Database → Replication (Realtime)**:
   - فایل `schema.sql` به‌صورت خودکار جداول `chat_messages`، `notifications`، `support_tickets`، `support_ticket_messages`، `news_posts`، `news_comments` و `suggestions` را به `supabase_realtime` اضافه می‌کند.

---

## ۲. تنظیم کلیدها در Secrets پنل AI Studio (سمت کلاینت اندروید)

فقط مقادیر عمومی زیر را در بخش **Secrets** پروژه اندروید (یا `.env` برای بیلد محلی؛ هرگز کلیدهای محرمانه سرور را اینجا قرار ندهید) تنظیم کنید:

- `SUPABASE_URL`: `https://mvgzrekwmdddjbfvmkil.supabase.co`
- `SUPABASE_PUBLISHABLE_KEY`: `sb_publishable_QaVRdrtrP1FZFeZOwBJ7Sg_FWpkGNaX`
- `ADMIN_AUTH_URL`: نشانی HTTPS سرویس استقراریافته `/admin-auth-backend` (اختیاری؛ در صورت عدم تنظیم، ثبت‌نام/ورود کاربران مستقیماً به Supabase Auth متصل می‌شود و پنل مدیریت از سرور امن احراز هویت استفاده می‌کند)
- `CRISP_WEBSITE_ID`: شناسه Website ID پنل Crisp شما برای فعال‌سازی پنجره گفتگوی آنلاین پشتیبانی

> **نکته امنیتی:** فایل `.env.example` فقط دارای کلیدهای مجاز کلاینت با مقدار پیش‌فرض `NOT_CONFIGURED` است و فایل `app/build.gradle.kts` از نشت هرگونه کلید سمت سرور (`SUPABASE_SECRET_KEY`, `SUPABASE_JWT_SECRET`) به `BuildConfig` جلوگیری می‌کند. کلید `SUPABASE_PUBLISHABLE_KEY` یک کلید عمومی سمت کلاینت است و حفاظت داده‌ها توسط سیاست‌های **RLS** در پایگاه داده انجام می‌شود.

---

## ۳. استقرار بک‌اند `/admin-auth-backend` (محیط امن سرور)

بک‌اند Node.js در پوشه `/admin-auth-backend` مسئول ثبت‌نام/ورود موبایل+رمز عبور با امضای JWT سفارشی، ورود امن مدیران (`Owner`/`Admin`/`Content Manager`)، صدور JWT امضاشده برای Supabase RLS، مدیریت عضویت‌های چندتشکلی و آمار پنل مدیریت است.

متغیرهای محیطی زیر را **فقط در سرور میزبان بک‌اند** (مانند Render، Railway، Fly.io یا سرور اختصاصی پشت HTTPS) تنظیم کنید:

- `PORT`: پورت سرویس (پیش‌فرض `8787`)
- `SUPABASE_URL`: `https://mvgzrekwmdddjbfvmkil.supabase.co`
- `SUPABASE_SECRET_KEY`: کلید محرمانه Secret / Service Role پروژه Supabase (هرگز در کلاینت اندروید یا مخزن عمومی قرار نگیرد)
- `SUPABASE_JWT_SECRET`: کلید JWT Secret پروژه Supabase (برای امضای JWT سمت کلاینت جهت اعمال RLS)
- `ADMIN_TOKEN_SECRET`: رشته تصادفی امن (حداقل ۳۲ کاراکتر)
- `BOOTSTRAP_ADMIN_INITIAL_PASSWORD`: رمز اولیه مدیر (`admin`) پیش از اجبار به تغییر به رمز ۱۲+ کاراکتری
- `CORS_ALLOW_ORIGIN`: دامنه‌های مجاز برای درخواست‌های مرورگر
- `RECOVERY_WEBHOOK_URL` *(اختیاری)*: وب‌هوک ارسال درخواست بازیابی رمز عبور (در صورت تنظیم نشدن، اندپوینت `/api/auth/password-recovery/request` به‌طور شفاف وضعیت `503` برمی‌گرداند)

دستور اجرای بک‌اند و تست‌ها:

```bash
cd admin-auth-backend
npm test
npm start
```

---

## ۴. پخش ویدئوی آپارات و پشتیبانی Crisp

- **آپارات:** نشانی‌های `aparat.com/v/...` به‌صورت خودکار توسط `UrlUtils.toAparatEmbedUrl` به نسخه استاندارد Embed تبدیل شده و در `VideoPlayerScreen` با گزینه جایگزین «مشاهده در آپارات» نمایش داده می‌شوند.
- **Crisp:** شناسه `CRISP_WEBSITE_ID` در Secrets کلاینت باعث بارگذاری چت زنده در پنجره پشتیبانی می‌شود و در صورت عدم پیکربندی، پیام شفاف تنظیم به همراه دکمه تماس مستقیم نمایش داده خواهد شد.
