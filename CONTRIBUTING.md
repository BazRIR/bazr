# راهنمای مشارکت در بازآر (CONTRIBUTING)

ممنون که می‌خواهید **بازآر** را بهتر کنید!

## ۱. افزودن یک برنامه اوپن‌سورس جدید

دو روش ساده وجود دارد:

### روش اول (سریع — بدون نیاز به کدنویسی)
از [فرم ثبت برنامه جدید](https://github.com/BazRIR/bazr/issues/new?template=submit-app.yml) استفاده کنید و لینک مخزن گیت‌هاب را ثبت نمایید.

### روش دوم (ارسال Pull Request)
1. یک فایل JSON با نام انگلیسی و کوتاه (مثلاً `catalog/apps/my-app.json`) ایجاد کنید:
   ```json
   {
     "id": "my-app",
     "name_fa": "نام فارسی برنامه",
     "name_en": "My App",
     "repo": "owner/repo",
     "package_name": "com.example.myapp",
     "category": "tools",
     "description_fa": "توضیح کوتاه فارسی درباره کاربرد برنامه روی اندروید باکس.",
     "featured": false,
     "tags": ["tv", "utility"]
   }
   ```
2. اسکریپت‌های اعتبارسنجی و تست را اجرا کنید:
   ```bash
   python3 scripts/validate_catalog.py
   python3 -m unittest discover -s scripts/tests -v
   ```
3. یک Pull Request ارسال کنید.

دسته‌بندی‌های مجاز:
- `media` (ویدیو و رسانه)
- `browser_network` (مرورگر و شبکه)
- `tools` (ابزارها و کاربردی)
- `games` (بازی و شبیه‌ساز)
- `education` (آموزش)

## ۲. قوانین مهم
- فقط برنامه‌های **اوپن‌سورس** که ریلیز رسمی `.apk` روی گیت‌هاب دارند پذیرفته می‌شوند.
- هیچ فایل APK باینری مستقیماً داخل این مخزن کامیت نمی‌شود.
