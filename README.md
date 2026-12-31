<div dir="rtl">

<p align="center">
  <img src="design/bazr-tv-banner.png" alt="BazR (بازآر) Banner" width="100%" />
</p>

# بازآر (BazR)

**فروشگاه اوپن‌سورس برنامه‌های اندروید باکس و Android TV — متصل به GitHub Releases**

[![Stitch Design](https://img.shields.io/badge/Design-Stitch%20Project-10B981?style=for-the-badge)](https://stitch.google.com/projects/16765995708104267659)
[![Latest Release](https://img.shields.io/github/v/release/BazRIR/bazr?style=for-the-badge&color=10B981&label=Download)](https://github.com/BazRIR/bazr/releases/latest)
[![License: MIT](https://img.shields.io/badge/License-MIT-2DD4BF?style=for-the-badge)](LICENSE)
[![Platform](https://img.shields.io/badge/Platform-Android%20TV%207%2B-161B22?style=for-the-badge)](#امکانات-و-گزینهها)

بازآر یک استور سبک، سریع، فارسی (RTL) و بدون نیاز به سرور اختصاصی برای دستگاه‌های **Android TV / Android Box** (اندروید ۷.۰ به بالا) است که مستقیماً آخرین نسخه برنامه‌های اوپن‌سورس را از **GitHub Releases** دریافت می‌کند.

> **طراحی رابط کاربری (UI/UX):** مشاهده پیش‌نمایش کامل صفحات ۱۶:۹ اندروید تی‌وی در [پروژه Stitch بازآر](https://stitch.google.com/projects/16765995708104267659)
> *(نکته: برای مشاهده لینک توسط عموم، دسترسی پروژه در Stitch را روی Public/Anyone with the link قرار دهید.)*

## دانلود نسخه اندروید تی‌وی (APK)

- **[دریافت آخرین نسخه از GitHub Releases](https://github.com/BazRIR/bazr/releases/latest)** *(نسخه رسمی امضاشده با R8، ساخته‌شده به‌صورت خودکار توسط GitHub Actions همراه با چک‌سام `SHA-256`)*
- **لینک مستقیم آخرین فایل APK (`ir.bazr.tv` — حدود ۲ مگابایت):** [bazr-tv-universal.apk](https://github.com/BazRIR/bazr/releases/latest/download/bazr-tv-universal.apk) · [SHA-256](https://github.com/BazRIR/bazr/releases/latest/download/bazr-tv-universal.apk.sha256)
- برای نصب سریع از طریق `adb` روی اندروید باکس:
  ```bash
  adb connect <BOX_IP>:5555
  adb install -r bazr-tv-universal.apk
  ```
- بازآر به‌صورت خودکار نسخه‌های جدیدتر را مستقیماً از **GitHub Releases (`BazRIR/bazr`)** بررسی کرده، `SHA-256` و امضای دیجیتال را راستی‌آزمایی می‌کند و بدون حذف نسخه قبلی به‌روزرسانی می‌شود.

---

## امکانات و گزینه‌ها

- **اولویت نمایش بر اساس تعداد استار گیت‌هاب (`★`)**: مرتب‌سازی خودکار نزولی برنامه‌ها بر اساس `stargazers_count` هم در **صفحه اصلی** (پیشنهاد بازآر، ریپوهای شخصی و دسته‌بندی‌ها) و هم در **نتایج جستجو**، همراه با نمایش تعداد استار روی کارت هر برنامه.
- **نمایش سازنده اصلی و مشارکت‌کنندگان**: نمایش واضح **سازنده اصلی** (با آواتار، لینک گیت‌هاب و برچسب سبز «سازنده اصلی») در کنار لیست سایر مشارکت‌کنندگان انسانی (ربات‌ها فیلتر می‌شوند) در صفحه جزئیات، و نمایش نام سازنده روی کارت‌ها.
- **کاتالوگ خودکار و بدون سرور**: لیست برنامه‌ها در `catalog/apps/*.json` نگهداری می‌شود و **GitHub Actions** هر ۶ ساعت یک‌بار آخرین نسخه، استارها، سازندگان، لینک APK و `SHA-256` را جمع‌آوری کرده و `catalog.json` را روی **GitHub Pages** منتشر می‌کند.
- **حالت آفلاین هوشمند**: ذخیره آخرین نسخه کاتالوگ + فایل `assets/catalog.json` داخلی برای نمایش لیست حتی در زمان قطع بودن اینترنت.
- **افزودن آسان برنامه از گیت‌هاب (دو حالته)**:
  1. **کاتالوگ عمومی**: فرم GitHub Issue با بررسی خودکار ریپو و APK + نمایش **QR Code** داخل تلویزیون برای اسکن و ثبت با گوشی.
  2. **ریپوهای شخصی (لوکال)**: اضافه کردن هر لینک یا `owner/repo` گیت‌هاب داخل اپ برای تست و دریافت فوری آخرین نسخه بدون انتظار برای تأیید.
- **انتخاب هوشمند معماری (ABI)**: تشخیص خودکار پردازنده باکس (`arm64-v8a` / `armeabi-v7a` / `x86_64` / `x86` / `universal`) + امکان انتخاب دستی فایل APK در صورت وجود چند نسخه.
- **امنیت شفاف با `SHA-256`**: محاسبه و بررسی مقدار `SHA-256` قبل از نصب و مسدودسازی نصب در صورت عدم تطابق.
- **به‌روزرسانی برنامه‌ها و آپدیت خود بازآر**: تب اختصاصی **«به‌روزرسانی‌ها»** برای تشخیص نسخه جدید برنامه‌های نصب‌شده و همچنین آپدیت خودِ **بازآر** از `BazRIR/bazr`.
- **بخش اطلاعیه یک‌بار نمایش**: ارسال پیام یا اطلاعیه از طریق ویرایش فایل `catalog/announcement.json`؛ هر اطلاعیه با `id` جدید فقط یک‌بار هنگام اجرای برنامه برای کاربران نمایش داده می‌شود و با `QR Code` اختیاری برای لینک‌های `https://` همراه است.
- **پشتیبانی از پروکسی / میرور HTTPS دلخواه**: امکان تنظیم پیشوند پروکسی در **تنظیمات** برای دانلود پایدارتر در اینترنت‌های محدود (به‌صورت کاملاً اختیاری).
- **پشتیبانی از سرور MCP برای هوش مصنوعی (`bazr-mcp`)**: اتصال مستقیم دستیارهای هوش مصنوعی برای جستجوی برنامه‌ها، بررسی سازندگان، ثبت مخزن جدید گیت‌هاب و نصب/آپدیت روی اندروید باکس از طریق `adb`. راهنمای کامل: [mcp/README.md](mcp/README.md).
- **طراحی مخصوص ریموت کنترل (D-Pad)**: تم تیره سینمایی (`#0E1116` / `#161B22`) با رنگ تأکید سبز زمردی (`#10B981`)، فوکوس‌رینگ واضح و انیمیشن نرم برای فاصله ۳ متری.

---

## ابزارها و فناوری‌های استفاده‌شده

### اپلیکیشن Android TV
- **زبان و UI**: `Kotlin 2.0.21` + `Jetpack Compose for TV` (`androidx.tv:tv-material:1.0.0`) + `Material 3`
- **معماری و داده‌ها**: `AndroidX Navigation Compose`، `ViewModel`، `StateFlow`، `DataStore Preferences`، `Kotlinx Serialization`، `Coroutines`
- **شبکه و تصاویر**: `OkHttp 4.12`، `Coil Compose`، `ZXing Core` (ساخت QR Code داخل دستگاه)
- **بیلد و حداقل نسخه**: `Gradle`، `AGP 8.7.3`، `JDK 17`، `minSdk 24` (اندروید ۷.۰+)، `compileSdk 34`

### کاتالوگ و اتوماسیون (Zero-Server)
- **Python 3.12** (فقط کتابخانه استاندارد بدون وابستگی اضافه برای اعتبارسنجی، ساخت کاتالوگ و تست واحد)
- **GitHub Actions** + **GitHub Pages** + **GitHub Issue Forms**

### ابزارهای طراحی، مستندسازی و توسعه
- **[Stitch Design](https://stitch.google.com/projects/16765995708104267659)** — طراحی کامل ۶ صفحه ۱۶:۹ اندروید تی‌وی (خانه، جستجو، جزئیات برنامه، افزودن برنامه با QR Code، به‌روزرسانی‌ها، تنظیمات) + دیزاین سیستم RTL فارسی
- **Spec-Kit (`specify-cli`)** — مدیریت مشخصات، طرح معماری و وظایف در `specs/`
- **codebase-memory-mcp** — گراف دانش کد و تحلیل سریع ساختار مخزن
- **Context7** و **Mobbin** — مستندات به‌روز کتابخانه‌ها و الهام‌گیری از الگوهای UI/UX
- **Git** و **GitHub (`BazRIR/bazr`)**

---

## راهنمای مراحل ساخت و اجرا

تمام مراحل ساخت (پیش‌نیازها، تست و ساخت کاتالوگ، بیلد APK اندروید تی‌وی، نصب روی اندروید باکس و راه‌اندازی GitHub Pages) در فایل جداگانه زیر قرار دارد:

👉 **[مشاهده راهنمای کامل مراحل ساخت (`BUILD.md`)](BUILD.md)**

---

## ساختار مخزن

```text
BazR/
├── .github/                  # فرم Issue، قالب PR و ورک‌فلوهای GitHub Actions
├── catalog/
│   ├── schema/               # JSON Schema کاتالوگ
│   ├── apps/                 # فایل‌های JSON برنامه‌های تأییدشده
│   └── dist/catalog.json     # خروجی ساخته‌شده برای GitHub Pages
├── scripts/                  # اسکریپت‌های اعتبارسنجی، ساخت کاتالوگ و تست‌ها
├── app/                      # پروژه نیتیو Android TV (Kotlin + Compose for TV)
├── specs/                    # مستندات Spec-Kit (spec.md, plan.md, tasks.md)
├── BUILD.md                  # راهنمای کامل مراحل ساخت و استقرار
└── CONTRIBUTING.md           # راهنمای افزودن برنامه جدید و مشارکت
```

## مشارکت

برای اضافه کردن برنامه اوپن‌سورس جدید، فایل [CONTRIBUTING.md](CONTRIBUTING.md) را مطالعه کنید یا مستقیم یک [Issue جدید](https://github.com/BazRIR/bazr/issues/new?template=submit-app.yml) ثبت نمایید.

## مجوز

تحت مجوز [MIT](LICENSE) منتشر شده است.

</div>
