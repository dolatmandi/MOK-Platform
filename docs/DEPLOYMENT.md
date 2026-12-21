# راهنمای استقرار و اتصال سرویس‌های MOK (تشکل‌های جامعه موسیقی کرمانشاه)

این سند مراحل راه‌اندازی بک‌اند احراز هویت و مدیریت (`/admin-auth-backend`)، همگام‌سازی ابری و پخش ویدئوی **آپارات (Aparat)** را توضیح می‌دهد.

---

## ۱. امنیت پیکربندی کلاینت و سرور

> **نکته امنیتی:** هرگز کلیدهای سمت سرور (`ADMIN_TOKEN_SECRET`, `BOOTSTRAP_ADMIN_INITIAL_PASSWORD`, `MEDIA_SIGNING_SECRET`) را در کلاینت اندروید یا `.env` پروژه اندروید قرار ندهید. متغیرهای منسوخ `ADMIN_AUTH_URL` و `CRISP_WEBSITE_ID` به‌طور کامل از کل اکوسیستم MOK حذف شده‌اند.

---

## ۲. استقرار بک‌اند `/admin-auth-backend` (محیط امن سرور)

بک‌اند Node.js در پوشه `/admin-auth-backend` مسئول ثبت‌نام/ورود موبایل+رمز عبور با امضای توکن امن، ورود مدیران (`Owner`/`Admin`/`Content Manager`/`Org Manager`)، مدیریت عضویت‌های بخش‌ها و تالارهای صوتی، ذخیره امن رسانه و آمار پنل مدیریت است.

متغیرهای محیطی زیر را **فقط در سرور میزبان بک‌اند** تنظیم کنید:

- `PORT`: پورت سرویس (پیش‌فرض `8080`)
- `ADMIN_STORE_PATH`: مسیر فایل ذخیره‌سازی سرور (پیش‌فرض `./data/admin-auth-store.json`)
- `PORTAL_MEDIA_DIR`: مسیر ذخیره‌سازی فایل‌های رسانه‌ای (پیش‌فرض `./data/media`)
- `ADMIN_TOKEN_SECRET`: رشته تصادفی امن (حداقل ۳۲ کاراکتر)
- `BOOTSTRAP_ADMIN_USERNAME`: نام کاربری مدیر اولیه (پیش‌فرض `admin`)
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

## ۳. پخش ویدئوی آپارات و پشتیبانی تیکتی

- **آپارات:** نشانی‌های `aparat.com/v/...` به‌صورت خودکار توسط `UrlUtils.toAparatEmbedUrl` به نسخه استاندارد Embed تبدیل شده و در `VideoPlayerScreen` با گزینه جایگزین «مشاهده در آپارات» نمایش داده می‌شوند.
- **پشتیبانی:** پشتیبانی درون‌برنامه‌ای از طریق سیستم تیکت پشتیبانی MOK و تماس مستقیم انجام می‌شود.

---

## ۴. پیکربندی بهینه Nginx برای استریم ویدئو (HTTP Range / 206)

بک‌اند Node.js اکنون فایل‌های ویدئویی را با `fs.createReadStream` (بدون بارگذاری کامل فایل در حافظه)، پشتیبانی از `GET`/`HEAD`، پاسخ `206 Partial Content` برای تمام انواع Range (از جمله suffix range مثل `bytes=-500`) و هدر `X-Accel-Buffering: no` سرو می‌کند. در صورت استقرار پشت Nginx، این تنظیمات را برای مسیر رسانه اضافه کنید:

```nginx
location /api/portal/media/ {
    proxy_pass http://127.0.0.1:8080;
    proxy_http_version 1.1;
    proxy_buffering off;
    proxy_request_buffering off;
    proxy_force_ranges on;
    proxy_set_header Range $http_range;
    proxy_set_header If-Range $http_if_range;
    proxy_set_header Host $host;
    proxy_read_timeout 120s;
    sendfile on;
    tcp_nopush on;
}
```

