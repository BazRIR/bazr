# BazR OTP Auth Worker (`SMS.ir`)

سرویس سبک **Cloudflare Worker** برای ارسال و تأیید کد OTP پنج‌رقمی از طریق **SMS.ir Verify API** جهت باز کردن بخش ثبت برنامه در کاتالوگ عمومی **بازآر**.

## ویژگی‌ها
- فقط شماره‌های موبایل ایران (`+989xxxxxxxxx`)
- کد **۵ رقمی** با اعتبار **۱۲۰ ثانیه** و انتظار **۶۰ ثانیه** برای ارسال مجدد
- ذخیره فقط **هش نمک‌دار (SHA-256)** کد داخل Cloudflare KV
- محدودسازی نرخ ارسال بر اساس IP و شماره تماس
- سقف ۵ تلاش اشتباه برای هر چالش
- صدور توکن امضاشده (`HS256`) برای ماندگاری همیشگی تأیید روی دستگاه

## راه‌اندازی و استقرار

1. ایجاد KV Namespace:
   ```bash
   npx wrangler kv namespace create OTP_KV
   ```
   سپس `id` دریافتی را در `wrangler.jsonc` جایگزین `REPLACE_WITH_KV_NAMESPACE_ID` کنید.

2. ثبت Secretها (هیچ‌وقت در گیت قرار ندهید):
   ```bash
   npx wrangler secret put SMS_IR_API_KEY
   npx wrangler secret put SMS_IR_TEMPLATE_ID
   npx wrangler secret put OTP_SESSION_SECRET
   ```
   *(نام پارامتر قالب پیامک به‌صورت پیش‌فرض `CODE` است؛ اگر در پنل SMS.ir نام دیگری گذاشته‌اید مقدار `SMS_IR_CODE_PARAM` را در `wrangler.jsonc` تغییر دهید.)*

3. استقرار:
   ```bash
   npx wrangler deploy
   ```

4. معرفی آدرس Worker هنگام بیلد اپلیکیشن اندروید تی‌وی:
   ```bash
   gradle assembleDebug -PotpApiBaseUrl=https://bazr-otp-auth.<your-subdomain>.workers.dev
   ```

## اجرای تست‌ها
```bash
npm test
```
