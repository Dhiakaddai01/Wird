import os

# 1. طباعة مسار العمل الحالي قبل التغيير
print(f"المسار الحالي: {os.getcwd()}")

# 2. حدد المسار الجديد في ذاكرة/تخزين Termux (مثلاً مجلد التخزين الداخلي أو مجلد مؤقت)
# يمكنك اختيار مسار التخزين المشترك للهاتف بعد ربطه بـ termux-setup-storage
new_path = "/data/data/com.termux/files/home/storage/shared/Download"

# أو استخدام مسار داخل مجلد Termux مباشرة:
# new_path = "/data/data/com.termux/files/home"

try:
    # تغيير المسار
    os.chdir(new_path)
    print(f"✅ تم تغيير المسار بنجاح إلى: {os.getcwd()}")
    
    # تجربة إنشاء ملف في المسار الجديد للتأكد من الصلاحيات
    with open("test_file.txt", "w", encoding="utf-8") as f:
        f.write("مرحباً، تم إنشاء هذا الملف في المسار الجديد بنجاح!")
    print("📁 تم إنشاء ملف اختبار (test_file.txt) في المسار الجديد.")

except FileNotFoundError:
    print(f"❌ خطأ: المسار غير موجود -> {new_path}")
except PermissionError:
    print(f"❌ خطأ: لا توجد صلاحيات للوصول إلى هذا المسار.")
except Exception as e:
    print(f"❌ حدث خطأ غير متوقع: {e}")
