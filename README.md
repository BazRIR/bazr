<div dir="rtl">

# بازآر (BazR)

**فروشگاه اوپن‌سورس برنامه‌های اندروید باکس و Android TV — متصل به GitHub Releases**

بازآر یک استور سبک، سریع، فارسی (RTL) و بدون نیاز به سرور اختصاصی برای دستگاه‌های **Android TV / Android Box** (اندروید ۷ به بالا) است که مستقیماً آخرین نسخه برنامه‌های اوپن‌سورس را از **GitHub Releases** دریافت می‌کند.

## ویژگی‌ها

- **کاتالوگ خودکار و بدون سرور**: لیست برنامه‌ها در `catalog/apps/*.json` نگهداری می‌شود و `GitHub Actions` هر ۶ ساعت یک‌بار آخرین نسخه، لینک APK و `SHA-256` را جمع‌آوری کرده و `catalog.json` را روی `GitHub Pages` منتشر می‌کند.
- **افزودن آسان برنامه از گیت‌هاب**:
  - از طریق فرم Issue گیت‌هاب (با QR Code داخل تلویزیون برای اسکن با گوشی)
  - یا به‌صورت محلی در بخش **ریپوهای شخصی** برای تست فوری هر مخزن گیت‌هاب
- **طراحی مخصوص ریموت کنترل (D-Pad)**: ساخته‌شده با `Kotlin` و `Jetpack Compose for TV` با تم تیره سینمایی و فوکوس‌رینگ واضح زمردی.
- **انتخاب هوشمند معماری (ABI)**: انتخاب خودکار بهترین APK بر اساس پردازنده باکس (`arm64-v8a` / `armeabi-v7a` / `universal`).
- **امنیت شفاف**: بررسی `SHA-256` قبل از نصب (در صورت ارائه توسط ریلیز گیت‌هاب).
- **به‌روزرسانی برنامه‌ها و آپدیت خود بازآر**: تب اختصاصی برای تشخیص نسخه جدید برنامه‌های نصب‌شده و خودِ فروشگاه از `BazRIR/bazr`.
- **پشتیبانی از پروکسی/میرور دلخواه**: تنظیم آدرس پیشوند پروکسی برای دانلود پایدار در اینترنت‌های محدود.

## ساختار مخزن

```text
BazR/
├── .github/                  # فرم Issue، قالب PR و GitHub Actions
├── catalog/
│   ├── schema/               # JSON Schema کاتالوگ
│   ├── apps/                 # فایل‌های JSON برنامه‌های تاییدشده
│   └── dist/catalog.json     # خروجی ساخته‌شده برای GitHub Pages
├── scripts/                  # اسکریپت‌های اعتبارسنجی، ساخت کاتالوگ و تست‌ها
├── app/                      # پروژه نیتیو Android TV (Kotlin + Compose for TV)
└── specs/                    # مستندات Spec-Kit (spec.md, plan.md, tasks.md)
```

## توسعه و تست

### کاتالوگ (Python 3.11+)
```bash
python3 scripts/validate_catalog.py
python3 scripts/build_catalog.py --offline
python3 -m unittest discover -s scripts/tests -v
```

### اپلیکیشن Android TV
- نیازمند **JDK 17** و **Android SDK 34**
```bash
gradle testDebugUnitTest
gradle assembleDebug
```

## مشارکت

برای اضافه کردن برنامه اوپن‌سورس جدید یا بهبود کد، فایل [CONTRIBUTING.md](CONTRIBUTING.md) را ببینید یا یک [Issue جدید](https://github.com/BazRIR/bazr/issues/new?template=submit-app.yml) ثبت کنید.

## مجوز

تحت مجوز [MIT](LICENSE) منتشر شده است.

</div>
