# دليل التوقيع والنشر الآمن لتطبيق «وِرد»

لأسباب أمنية، لا يُنشأ المفتاح الخاص داخل البيئة السحابية ولا يُحفظ داخل المستودع أو المحادثة. اتبع الخطوات التالية **على حاسوبك الشخصي** بعد تصدير المشروع أو سحبه من GitHub:

## ١. إنشاء Keystore خاص بك محلياً (RSA-4096 / PKCS12)
شغّل السكربت المجهّز داخل مجلد المشروع على حاسوبك:
```bash
chmod +x scripts/setup-release-signing.sh
./scripts/setup-release-signing.sh
```
سيقوم السكربت بـ:
- إنشاء مفتاح توقيع قوي خارج مجلد المستودع في: `~/.android-keys/wird/wird-release.jks` بصلاحيات `600`.
- إنشاء نسخة احتياطية فورية في `~/.android-keys/wird/wird-release-backup.jks`.
- إنشاء ملف `keystore.properties` المحلي (مستبعد تلقائياً من Git عبر `.gitignore`).
- طباعة بصمات `SHA-1` و`SHA-256` لحفظها.

## ٢. ربط Gradle بملف `keystore.properties` محلياً
> داخل نسخة حاسوبك فقط (لا تُعدّل توقيع البناء التلقائي داخل منصة AI Studio).

أضف هذا المقطع أعلى ملف `app/build.gradle.kts` (بعد `plugins {}`):
```kotlin
import java.util.Properties

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        keystorePropertiesFile.inputStream().use { load(it) }
    }
}
```
ثم داخل `signingConfigs` استخدمه عند وجود الملف:
```kotlin
create("release") {
    if (keystorePropertiesFile.exists()) {
        storeFile = file(keystoreProperties.getProperty("storeFile"))
        storePassword = keystoreProperties.getProperty("storePassword")
        keyAlias = keystoreProperties.getProperty("keyAlias")
        keyPassword = keystoreProperties.getProperty("keyPassword")
    }
}
```

## ٣. استبعاد البيانات السرية من Git (تم إعداده)
ملف `.gitignore` يستبعد تلقائياً:
- `*.jks`, `*.p12`, `*.pfx`, `*-release.keystore`
- `keystore.properties`, `.env`, `.env.*`

تأكّد قبل أي `git push`:
```bash
git status
```

## ٤. تعليمات النسخ الاحتياطي الآمن للمفتاح
1. انسخ ملف `wird-release.jks` إلى **مكانين منفصلين غير متصلين أو مشفّرين** (مثلاً: ذاكرة USB مشفّرة + خزنة مدير كلمات المرور مثل Bitwarden/KeePassXC).
2. احفظ `storePassword` و`keyPassword` و`keyAlias` وبصمة `SHA-256` داخل مدير كلمات المرور.
3. **لا ترفع** ملف `.jks` أو `keystore.properties` إلى GitHub أبداً (حتى في مستودع خاص).
4. فقدان هذا المفتاح يعني عدم القدرة على إصدار تحديثات لنفس التطبيق لاحقاً.

## ٥. بناء واختبار APK الموقّع قبل أي نشر
```bash
./gradlew :app:assembleRelease
```
ثم تحقّق من التوقيع:
```bash
apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
```
وثبّته على هاتفك الحقيقي لاختبار:
- جميع الشاشات باللغتين العربية والإنجليزية.
- استقبال المشاركات المتتابعة من تطبيقات أخرى وظهورها الفوري.
- التذكيرات والاهتزاز والحفظ بعد إغلاق التطبيق وإعادة فتحه.

## ٦. النشر على المتاجر المفتوحة المصدر (بعد اكتمال اختبارك)
- **GitHub Releases / Obtainium:** أنشئ وسم `v1.0.0` وارفع `Wird-v1.0.0.apk` الموقّع بمفتاحك.
- **IzzyOnDroid:** يعتمد على GitHub Releases + مجلد `fastlane/metadata/android/` (جاهز باللغتين العربية والإنجليزية).
- **F-Droid:** يبني التطبيق من المصدر ويوقّعه بنفسه؛ لا يحتاج مفتاحك الخاص، فقط تأكّد من وجود `LICENSE` وخلو المستودع من أي أسرار.
