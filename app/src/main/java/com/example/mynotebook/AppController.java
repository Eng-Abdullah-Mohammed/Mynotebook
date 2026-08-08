package com.example.mynotebook; // اسم حزمة التطبيق

import android.app.Application;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

public class AppController extends Application {
    // كلاس يرث من Application ليعمل طوال عمر التطبيق

    private static AppController instance;
    // متغير static للاحتفاظ بنسخة واحدة من AppController (Singleton)

    private SharedPreferences sharedPreferences;
    // لتخزين إعدادات التطبيق مثل الوضع الليلي

    @Override
    public void onCreate() {
        super.onCreate();
        // استدعاء onCreate الخاصة بالكلاس الأب Application

        instance = this;
        // حفظ نسخة من AppController لاستخدامها من أي مكان في التطبيق

        sharedPreferences = getSharedPreferences("app_settings", MODE_PRIVATE);
        // فتح ملف SharedPreferences باسم app_settings بوضع خاص للتطبيق

        applyTheme();
        // تطبيق الثيم (فاتح / داكن) مباشرة عند تشغيل التطبيق
    }

    public static AppController getInstance() {
        // دالة لإرجاع النسخة الواحدة من AppController
        return instance;
    }

    public void applyTheme() {
        // دالة مسؤولة عن تطبيق الوضع الليلي أو العادي

        boolean darkMode = sharedPreferences.getBoolean("dark_mode", false);
        // قراءة قيمة الوضع الليلي من SharedPreferences (افتراضي: false)

        if (darkMode) {
            // إذا كان الوضع الليلي مفعل
            AppCompatDelegate.setDefaultNightMode(
                    AppCompatDelegate.MODE_NIGHT_YES
            );
            // تفعيل الوضع الليلي على مستوى التطبيق
        } else {
            // إذا كان الوضع الليلي غير مفعل
            AppCompatDelegate.setDefaultNightMode(
                    AppCompatDelegate.MODE_NIGHT_NO
            );
            // تفعيل الوضع العادي (الفاتح)
        }
    }

    public void setDarkMode(boolean enabled) {
        // دالة لتغيير حالة الوضع الليلي (تشغيل / إيقاف)

        SharedPreferences.Editor editor = sharedPreferences.edit();
        // الحصول على محرر لتعديل SharedPreferences

        editor.putBoolean("dark_mode", enabled);
        // حفظ القيمة الجديدة للوضع الليلي

        editor.apply();
        // تطبيق التغيير وحفظه

        applyTheme();
        // إعادة تطبيق الثيم بعد تغيير الإعداد
    }

    public boolean isDarkModeEnabled() {
        // دالة للتحقق هل الوضع الليلي مفعل أم لا
        return sharedPreferences.getBoolean("dark_mode", false);
        // إرجاع قيمة الوضع الليلي من SharedPreferences
    }
}
