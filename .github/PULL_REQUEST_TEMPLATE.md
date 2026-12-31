## خلاصه تغییرات

- [ ] افزودن یا ویرایش برنامه در `catalog/apps/*.json`
- [ ] تغییر در اپلیکیشن Android TV (`app/`)
- [ ] تغییر در اسکریپت‌ها یا GitHub Actions

## چک‌لیست بررسی و امنیت

- [ ] `python3 scripts/validate_catalog.py` بدون خطا اجرا شد.
- [ ] `python3 -m unittest discover -s scripts/tests` پاس شد.
- [ ] لینک مخزن واقعی، اوپن‌سورس، فعال (غیرجعلی / غیر Typosquat) و دارای لایسنس معتبر است.
- [ ] `package_name` در فایل کاتالوگ وارد شده و با `applicationId` واقعی APK مطابقت دارد.
- [ ] در صورت وجود چند فایل یا ریپوی جدید، هش `SHA-256` و نتیجه بررسی امنیتی (مثل VirusTotal) چک شده است.
- [ ] فایل‌های APK از GitHub Releases اصلی پروژه دانلود می‌شوند (نه سرور شخص ثالث).
