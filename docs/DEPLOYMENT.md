# راهنمای استقرار و اتصال سرویس‌های MOK (تشکل‌های جامعه موسیقی کرمانشاه)

این سند مراحل راه‌اندازی سرویس بک‌اند احراز هویت و مدیریت (`/admin-auth-backend`)، پشتیبانی آنلاین **Crisp** و پخش ویدئوی **آپارات (Aparat)** را توضیح می‌دهد.

---

## ۱. تنظیم کلیدها در Secrets پنل AI Studio (سمت کلاینت اندروید)

فقط مقادیر عمومی زیر را در بخش **Secrets** پروژه اندروید (یا `.env` برای بیلد محلی؛ هرگز کلیدهای محرمانه سرور را اینجا قرار ندهید) تنظیم کنید:

- `ADMIN_AUTH_URL`: نشانی HTTPS سرویس استقراریافته `/admin-auth-backend`
- `CRISP_WEBSITE_ID`: شناسه Website ID پنل Crisp شما برای فعال‌سازی پنجره گفتگوی آنلاین پشتیبانی

> **نکته امنیتی:** فایل `.env.example` دارای مقدار پیش‌فرض `NOT_CONFIGURED` است و فایل `app/build.gradle` از نشت کلیدهای سمت سرور (`ADMIN_TOKEN_SECRET`, `BOOTSTRAP_ADMIN_INITIAL_PASSWORD`, `BOOTSTRAP_ADMIN_USERNAME`) به `BuildConfig` جلوگیری می‌کند.

---

## ۲. استقرار بک‌اند `/admin-auth-backend` (محیط امن سرور)

بک‌اند Node.js در پوشه `/admin-auth-backend` مسئول ثبت‌نام/ورود موبایل+رمز عبور با امضای توکن امن، ورود مدیران (`Owner`/`Admin`/`Content Manager`)، مدیریت عضویت‌های چندتشکلی، تالارهای صوتی زنده، رسانه و آمار پنل مدیریت است.

متغیرهای محیطی زیر را **فقط در سرور میزبان بک‌اند** (مانند Render، Railway، Fly.io یا سرور اختصاصی پشت HTTPS) تنظیم کنید:

- `PORT`: پورت سرویس (پیش‌فرض `8080`)
- `ADMIN_STORE_PATH`: مسیر فایل ذخیره‌سازی سرور (پیش‌فرض `./data/admin-auth-store.json`)
- `PORTAL_MEDIA_DIR`: مسیر ذخیره‌سازی فایل‌های رسانه‌ای (پیش‌فرض `./data/media`)
- `ADMIN_TOKEN_SECRET`: رشته تصادفی امن (حداقل ۳۲ کاراکتر)
- `BOOTSTRAP_ADMIN_USERNAME`: نام کاربری اولیه مدیر (`admin`)
- `BOOTSTRAP_ADMIN_INITIAL_PASSWORD`: رمز اولیه مدیر (`admin`) پیش از اجبار به تغییر به رمز ۱۲+ کاراکتری
- `RECOVERY_WEBHOOK_URL` *(اختیاری)*: وب‌هوک ارسال درخواست بازیابی رمز عبور

دستور اجرای بک‌اند و تست‌ها:

```bash
cd admin-auth-backend
npm test
npm start
```

---

## ۳. پخش ویدئوی آپارات و پشتیبانی Crisp

- **آپارات:** نشانی‌های `aparat.com/v/...` به‌صورت خودکار توسط `UrlUtils.toAparatEmbedUrl` به نسخه استاندارد Embed تبدیل شده و در `VideoPlayerScreen` با گزینه جایگزین «مشاهده در آپارات» نمایش داده می‌شوند.
- **Crisp:** شناسه `CRISP_WEBSITE_ID` در Secrets کلاینت باعث بارگذاری چت زنده در پنجره پشتیبانی می‌شود و در صورت عدم پیکربندی، پیام شفاف تنظیم به همراه دکمه تماس مستقیم نمایش داده خواهد شد.
