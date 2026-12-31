# وِرد (Wird) — تطبيق أندرويد بـ Kotlin و Jetpack Compose

تطبيق **وِرد** لإدارة الأذكار والأدعية والقرآن والتأملات والعبادات اليومية والليلية بنسخة أصلية مبنية بالكامل بلغة **Kotlin** وواجهة **Jetpack Compose (Material 3)** مع دعم كامل للغة العربية (RTL) والنظام.

## الميزات الرئيسية
- **الشاشة الرئيسية**: آية يومية متجددة، مكتبة الآيات الموضوعية المصنفة، إحصاءات الذكر والإنجازات، واختصارات قابلة للتخصيص والترتيب.
- **المسبحة والأدعية**: عدادات تسبيح بأهداف يومية واهتزاز لمسي وتراجع وتصفير، ومكتبة أدعية مع البحث والتمييز والتتبع اليومي (حضور/فوات) وجدولة التذكيرات.
- **التحديات والتأملات وخطة يومي**: متابعة تحديات الالتزام، أرشيف التأملات القرآنية، ومهام اليومي الموزعة على فترات اليوم وأيام الأسبوع.
- **العبادات السرية**: جلب مواقيت العشاء والفجر، عد تنازلي مباشر، جلسات قيام الليل (الشفع والوتر وتلاوة القرآن والأذكار)، ومؤقتات حية مع وضع الشاشة السوداء.
- **التقويم والمسودة ومشاركاتي**: تقويم شهري للمواعيد والأيام النشطة، مسودة أفكار قابلة للتثبيت، واستقبال المشاركات المباشرة من تطبيقات النظام (`ACTION_SEND`).
- **الأحاديث والإنجازات والإحصاءات وبطاقة المسلم**: عرض الأحاديث بالشبكة والقائمة والبطاقات مع إضافة أحاديث محلية، ٢٥ شارة إنجاز، رسوم بيانية للاستخدام، وبطاقة تعريف متكاملة مع اختيار الصورة.
- **مساعد وِرد الذكي**: محادثات متعددة الوكلاء عبر Google Gemini أو OpenRouter مع قراءة الموارد واقتراح التعديلات بموافقة صريحة.
- **النسخ الاحتياطي والصلاحيات**: تصدير واستيراد JSON و ZIP عبر مستعرض النظام (SAF)، وإشعارات مجدولة (`POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM`, `RECEIVE_BOOT_COMPLETED`).

## البناء والاختبار
```bash
./gradlew testDebugUnitTest assembleDebug
```

## مصادر الصور
- **Shah Mosque (Isfahan)** — Amir Pashaei (Wikimedia Commons, CC BY-SA 4.0)
- **Tasbih or prayer beads** — Fauwaz Alhassan (Wikimedia Commons, CC0)
- **Muslim man at prayer** — Matteo (Wikimedia Commons, CC BY 2.0)
- **Carpet Prayer Rug (Bellini Type)** — Public domain (Wikimedia Commons)
- **Quran Manuscript, Topkapi A. 5** — Sheikh Hamdullah (Public domain, Wikimedia Commons)
- **Mosaic - Mosquée de Paris** — MarcCooperUK (Wikimedia Commons, CC BY 2.0)
- **Livno Carsijska dzamija** — Mediteran (Wikimedia Commons, CC BY-SA 3.0)
- **Arabic Calligraphy 01** — Herpcertou (Wikimedia Commons, CC BY-SA 4.0)
- **Courtyard of the Süleymaniye Mosque** — Moonik (Wikimedia Commons, CC BY-SA 3.0)