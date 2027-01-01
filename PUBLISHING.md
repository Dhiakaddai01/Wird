# دليل نشر «وِرد» على المتاجر العامة ومفتوحة المصدر

المشروع الآن مهيّأ بالكامل بدون تبعيات مغلقة وبدون إذن الإنترنت، ومع ملفات `LICENSE` و`PRIVACY.md` وبيانات `fastlane/metadata/android/ar/`.

## ١. إنشاء مفتاح توقيع خاص للإصدار النهائي (محلياً فقط)
> لا ترفع ملف المفتاح (`.jks`) أو كلمات المرور إلى GitHub أبداً.

```bash
keytool -genkey -v -keystore ~/wird-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias wird
```

## ٢. تغيير `applicationId` (اختياري قبل أول إصدار فقط)
المعرّف الحالي هو `com.aistudio.wird.ibadah`. إن أردت معرّفاً دائماً خاصاً بك (مثل `io.github.dhiakaddai01.wird`)، غيّره في `app/build.gradle.kts` **قبل** أول نشر عام فقط.

## ٣. GitHub Releases / Obtainium
1. أنشئ نسخة `release` موقّعة بمفتاحك الخاص عبر Android Studio (`Build > Generate Signed App Bundle / APK`).
2. أنشئ إصداراً جديداً (Release) بوسم `v1.0.0` وارفع ملف `Wird-1.0.0.apk`.
3. يمكن لمستخدمي **Obtainium** إضافة رابط مستودع GitHub مباشرة لتلقي التحديثات تلقائياً.

## ٤. IzzyOnDroid
- يقرأ **IzzyOnDroid** ملفات APK من **GitHub Releases** وبيانات العرض من `fastlane/metadata/android/ar/`.
- أضف لقطات شاشة الهاتف داخل `fastlane/metadata/android/ar/images/phoneScreenshots/` وأيقونة `512×512` في `fastlane/metadata/android/ar/images/icon.png`، ثم افتح طلب إضافة في مستودع IzzyOnDroid.

## ٥. F-Droid
- يبني **F-Droid** التطبيق من الشيفرة المصدرية ويوقّعه بمفتاحه الخاص.
- تأكد من أن الفرع الرئيسي يحتوي على `LICENSE` ووسم إصدار `v1.0.0`، ولا يحتوي على مفاتيح توقيع سرية أو ملفات ثنائية مغلقة.
- افتح طلب دمج (Merge Request) لملف البيانات الوصفية الخاص بالتطبيق في `fdroiddata`.
