<div dir="rtl">

# راهنمای کامل مراحل ساخت و استقرار بازآر (BUILD)

این راهنما تمام مراحل ساخت کاتالوگ، بیلد اپلیکیشن Android TV، تست روی اندروید باکس واقعی و انتشار روی GitHub Pages را توضیح می‌دهد.

---

## ۱. پیش‌نیازها

| ابزار | نسخه پیشنهادی | کاربرد |
|------|--------------|--------|
| `Git` | آخرین نسخه | مدیریت نسخه و اتصال به گیت‌هاب |
| `Python` | `3.11+` | اعتبارسنجی، ساخت کاتالوگ و تست واحد |
| `JDK` | `17` (Temurin) | کامپایل پروژه Android / Kotlin |
| `Gradle` | `8.7+` | بیلد و اجرای تست‌های اندروید |
| `Android SDK` | `platforms;android-34` و `build-tools;34.0.0` | تولید فایل APK |
| `adb` / `scrcpy` *(اختیاری)* | آخرین نسخه | نصب و مشاهده زنده صفحه اندروید باکس |

---

## ۲. کلون کردن مخزن

```bash
git clone https://github.com/BazRIR/bazr.git
cd bazr
```

---

## ۳. اعتبارسنجی، ساخت کاتالوگ و تست‌ها (Python)

### اعتبارسنجی فایل‌های `catalog/apps/*.json`
```bash
python3 scripts/validate_catalog.py
```

### ساخت کاتالوگ در حالت آفلاین (بدون نیاز به اینترنت)
```bash
python3 scripts/build_catalog.py --offline
cp catalog/dist/catalog.json app/src/main/assets/catalog.json
```

### ساخت کاتالوگ زنده از GitHub API (شامل استارها، سازنده اصلی، مشارکت‌کنندگان و آخرین APK)
```bash
export GITHUB_TOKEN="your_github_token"   # اختیاری اما برای جلوگیری از Rate Limit توصیه می‌شود
python3 scripts/build_catalog.py --output catalog/dist/catalog.json
```

### اجرای تست‌های واحد کاتالوگ
```bash
python3 -m unittest discover -s scripts/tests -v
```

---

## ۴. بیلد و تست اپلیکیشن Android TV

### تنظیم مسیر Android SDK (مثال روی macOS)
```bash
export ANDROID_HOME="$HOME/Library/Android/sdk"
```

### اجرای تست‌های واحد Kotlin (ABI، استارها، مقایسه نسخه، URL گیت‌هاب و پروکسی)
```bash
gradle testDebugUnitTest
```

### ساخت فایل نصب Debug APK
```bash
gradle assembleDebug
```
خروجی در مسیر زیر ساخته می‌شود:
```text
app/build/outputs/apk/debug/app-debug.apk
```

### ساخت نسخه Release (بهینه‌شده با R8/ProGuard)
```bash
gradle assembleRelease
```
*(برای انتشار عمومی، فایل خروجی را با کلید امضای اختصاصی خودتان امضا کنید و در GitHub Releases قرار دهید.)*

---

## ۵. نصب و تست روی اندروید باکس واقعی

1. روی اندروید باکس، **USB/Network Debugging** را در بخش Developer Options فعال کنید.
2. از روی مک یا کامپیوتر متصل شوید و APK را نصب کنید:
   ```bash
   adb connect <BOX_IP>:5555
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```
3. *(اختیاری)* برای مشاهده و کنترل زنده صفحه باکس روی کامپیوتر:
   ```bash
   scrcpy
   ```

---

## ۶. راه‌اندازی خودکار روی گیت‌هاب (GitHub Pages & Actions)

1. در مخزن `https://github.com/BazRIR/bazr` به مسیر **Settings → Pages** بروید.
2. گزینه **Source** را روی **GitHub Actions** قرار دهید.
3. با هر Push روی شاخه `main` (یا هر ۶ ساعت یک‌بار به‌صورت خودکار):
   - ورک‌فلو `.github/workflows/catalog-build.yml` کاتالوگ را اعتبارسنجی، تست و به‌روزرسانی کرده و در آدرس زیر منتشر می‌کند:
     ```text
     https://bazrir.github.io/bazr/catalog.json
     ```
   - ورک‌فلو `.github/workflows/validate-submission.yml` فرم‌های Issue ثبت برنامه جدید و PRها را به‌صورت خودکار بررسی می‌کند.
   - ورک‌فلو `.github/workflows/android-ci.yml` تست‌های Kotlin را اجرا و فایل Debug APK را به‌عنوان Artifact می‌سازد.
   - ورک‌فلو `.github/workflows/release.yml` با هر Push مربوط به اپلیکیشن روی `main`، تگ‌های `v*` یا اجرای دستی (`workflow_dispatch`) به‌صورت خودکار تست‌ها را اجرا کرده، نسخه و تگ غیرقابل‌تغییر را با `scripts/resolve_release_version.py` تعیین می‌کند (`v<versionName>` یا `v<versionName>-build.<run_number>`) و فایل APK را همراه با `SHA-256` در بخش **GitHub Releases** منتشر می‌کند.

### فعال‌سازی امضای رسمی Release (پیشنهادی)
برای اینکه ریلیزهای خودکار با R8 فشرده‌سازی و با گواهی امضای ثابت (`ir.bazr.tv`) منتشر شوند تا آپدیت درون‌برنامه‌ای بدون حذف نسخه قبلی کار کند، ۴ Secret زیر را در **Settings → Secrets and variables → Actions** تعریف کنید:
- `ANDROID_KEYSTORE_BASE64`: خروجی `base64` از فایل `.jks` اختصاصی
- `ANDROID_KEYSTORE_PASSWORD`: رمز فایل keystore
- `ANDROID_KEY_ALIAS`: نام alias کلید
- `ANDROID_KEY_PASSWORD`: رمز کلید

تا زمانی که این Secretها تنظیم نشده باشند، ورک‌فلو به‌صورت شفاف یک نسخه پیش‌نمایش قابل‌نصب با امضای Debug (`bazr-tv-debug-universal.apk` با شناسه `ir.bazr.tv.debug`) منتشر می‌کند و هشدار آن را در توضیحات ریلیز درج می‌نماید.

*(برای انتشار یک نسخه جدید مانند `v0.2.0`، مقادیر پیش‌فرض `versionName` و `versionCode` را در `app/build.gradle.kts` افزایش دهید.)*

---

## ۷. طراحی UI در Stitch

تمام صفحات کلیدی اندروید تی‌وی (۱۶:۹ فارسی RTL) در پروژه Stitch زیر قرار دارند:
- [BazR (بازآر) - Android TV Open-Source App Store](https://stitch.google.com/projects/16765995708104267659)

</div>
