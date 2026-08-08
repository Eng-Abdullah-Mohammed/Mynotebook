package com.example.mynotebook;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import com.google.android.material.materialswitch.MaterialSwitch;
public class SettingsActivity extends BaseActivity {

    // تعريف مفاتيح عناصر واجهة المستخدم
    private MaterialSwitch switchDarkMode, switchNotifications, switchVibration, switchSound, switchRepeat;
    private Spinner spinnerReminderTime, spinnerSoundSelection;
    private TextView tvSelectedSound;
    private Button btnTestSound;
    private SharedPreferences sharedPreferences; // لتخزين واسترجاع الإعدادات
    private boolean isDarkModeChanging = false; // للتحكم بعدم تكرار تغيير الوضع الداكن

    // أصوات مدمجة مع التطبيق (أسماء المستخدم)
    private String[] soundNames = { "الصوت الافتراضي", "نغمة رسالة 01", "نغمة رسالة 02", "نغمة رسالة 03",
            "نغمة رسالة 04", "نغمة رسالة 05", "نغمة رسالة 06", "نغمة رسالة 07", "نغمة رسالة 08", "نغمة رسالة 09",
            "نغمة رسالة 10", "نغمة رسالة 11", "نغمة رسالة 12", "نغمة رسالة 13", "نغمة رسالة 14", "نغمة رسالة 15" };

    // أصوات مدمجة مع التطبيق (ملفات الموارد)
    private String[] soundResources = { "default", "message01", "message02", "message03", "message04", "message05",
            "message06", "message07", "message08", "message09", "message10", "message11", "message12", "message13",
            "message14", "message15" };
    private Spinner spinnerLanguage;

    private String[] languageNames = { "العربية", "English" };
    private String[] languageCodes = { "ar", "en" };


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        applyCurrentTheme(); // تطبيق الوضع الحالي (داكن/فاتح) قبل عرض الشاشة
        setContentView(R.layout.activity_settings); // ربط الكود بواجهة XML

        if (getSupportActionBar() != null) { // تخصيص شريط العنوان
            getSupportActionBar().setDisplayHomeAsUpEnabled(true); // إضافة زر الرجوع
            getSupportActionBar().setTitle("الإعدادات"); // تعيين عنوان الشاشة
        }

        initViews(); // تهيئة عناصر الواجهة
        loadSettings(); // تحميل الإعدادات المحفوظة
        checkSoundFiles(); // التحقق من وجود ملفات الصوت
        setupLanguageSpinner();

    }

    private void applyCurrentTheme() {
        sharedPreferences = getSharedPreferences("app_settings", MODE_PRIVATE); // فتح SharedPreferences
        boolean darkMode = sharedPreferences.getBoolean("dark_mode", false); // قراءة وضع الداكن

        if (darkMode) {
            getDelegate().setLocalNightMode(AppCompatDelegate.MODE_NIGHT_YES); // تفعيل الوضع الداكن
        } else {
            getDelegate().setLocalNightMode(AppCompatDelegate.MODE_NIGHT_NO); // الوضع الفاتح
        }
    }

    private void initViews() {
        // ربط عناصر الواجهة بالكود
        switchDarkMode = findViewById(R.id.switchDarkMode);
        switchNotifications = findViewById(R.id.switchNotifications);
        switchVibration = findViewById(R.id.switchVibration);
        switchSound = findViewById(R.id.switchSound);
        switchRepeat = findViewById(R.id.switchRepeat);
        spinnerReminderTime = findViewById(R.id.spinnerReminderTime);
        spinnerSoundSelection = findViewById(R.id.spinnerSoundSelection);
        tvSelectedSound = findViewById(R.id.tvSelectedSound);
        btnTestSound = findViewById(R.id.btnTestSound);

        spinnerLanguage = findViewById(R.id.spinnerLanguage);

        sharedPreferences = getSharedPreferences("app_settings", MODE_PRIVATE); // فتح SharedPreferences

        setupSwitchListeners(); // تعيين مستمعي التغيير للمفاتيح
        setupSoundSelection(); // إعداد اختيار الصوت
        setupReminderTimeSpinner(); // إعداد وقت التذكير
    }

    private void setupSwitchListeners() {
        // التغيير في وضع الداكن
        switchDarkMode.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isDarkModeChanging) return; // منع التكرار
            isDarkModeChanging = true;
            saveSetting("dark_mode", isChecked); // حفظ الإعداد
            applyDarkModeWithoutRecreate(isChecked); // تطبيق الوضع الداكن بدون إعادة إنشاء النشاط
            isDarkModeChanging = false;
        });

        // التغيير في تفعيل/إلغاء الإشعارات
        switchNotifications.setOnCheckedChangeListener((buttonView, isChecked) -> {
            saveSetting("notifications", isChecked);
            showToast("تم " + (isChecked ? "تفعيل" : "إلغاء") + " الإشعارات");
        });

        // التغيير في الاهتزاز
        switchVibration.setOnCheckedChangeListener((buttonView, isChecked) -> {
            saveSetting("vibration", isChecked);
            showToast("تم " + (isChecked ? "تفعيل" : "إلغاء") + " الاهتزاز");
        });

        // التغيير في تفعيل/إلغاء الصوت
        switchSound.setOnCheckedChangeListener((buttonView, isChecked) -> {
            saveSetting("notification_sound", isChecked);
            showToast("تم " + (isChecked ? "تفعيل" : "إلغاء") + " صوت التنبيه");

            spinnerSoundSelection.setEnabled(isChecked); // تفعيل/إلغاء اختيار الصوت
            btnTestSound.setEnabled(isChecked); // تفعيل/إلغاء زر تجربة الصوت
        });

        // التغيير في تكرار التنبيه
        switchRepeat.setOnCheckedChangeListener((buttonView, isChecked) -> {
            saveSetting("notification_repeat", isChecked);
            showToast("تم " + (isChecked ? "تفعيل" : "إلغاء") + " تكرار التنبيه");
        });
    }

    private void setupSoundSelection() {
        // إعداد محول الصوت (Spinner)
        ArrayAdapter<String> soundAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, soundNames);
        soundAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerSoundSelection.setAdapter(soundAdapter); // ربط المحول بالواجهة

        int savedSound = sharedPreferences.getInt("selected_sound", 0); // قراءة الصوت المحفوظ
        spinnerSoundSelection.setSelection(savedSound); // تعيين القيمة الحالية

        spinnerSoundSelection.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                saveSetting("selected_sound", position); // حفظ اختيار الصوت
                tvSelectedSound.setText("الصوت المختار: " + soundNames[position]); // تحديث النص
                showToast("تم اختيار: " + soundNames[position]); // عرض رسالة للمستخدم
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        btnTestSound.setOnClickListener(v -> {
            testSelectedSound(); // تجربة الصوت المختار
        });
    }

    private void setupReminderTimeSpinner() {
        // إعداد محول وقت التذكير
        String[] reminderTimes = { "في الوقت المحدد", "قبل 5 دقائق", "قبل 10 دقائق", "قبل 15 دقائق", "قبل 30 دقائق", "قبل ساعة واحدة" };
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, reminderTimes);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerReminderTime.setAdapter(adapter); // ربط المحول بالواجهة

        int savedTime = sharedPreferences.getInt("reminder_before_time", 0); // قراءة القيمة المحفوظة
        spinnerReminderTime.setSelection(savedTime); // تعيين القيمة الحالية

        spinnerReminderTime.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                saveSetting("reminder_before_time", position); // حفظ الوقت المختار
                showToast("تم تعيين التنبيه: " + reminderTimes[position]);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void testSelectedSound() {
        try {
            int selectedSound = sharedPreferences.getInt("selected_sound", 0); // قراءة الصوت المختار
            Uri soundUri = getSoundUri(selectedSound); // الحصول على URI الصوت

            Ringtone ringtone = RingtoneManager.getRingtone(this, soundUri); // إنشاء Ringtone
            if (ringtone != null) {
                ringtone.play(); // تشغيل الصوت
                showToast("جاري تشغيل: " + soundNames[selectedSound]); // إعلام المستخدم

                new android.os.Handler().postDelayed(() -> { // إيقاف الصوت بعد 2 ثانية
                    if (ringtone.isPlaying()) {
                        ringtone.stop();
                    }
                }, 2000);
            } else {
                showToast("تعذر تشغيل الصوت"); // في حالة عدم وجود Ringtone
            }
        } catch (Exception e) {
            e.printStackTrace(); // طباعة الخطأ إن وجد
            showToast("خطأ في تشغيل الصوت"); // إعلام المستخدم
        }
    }

    private Uri getSoundUri(int soundIndex) {
        if (soundIndex == 0) { // الصوت الافتراضي
            return RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        } else {
            String soundName = soundResources[soundIndex];
            int soundResourceId = getResources().getIdentifier(soundName, "raw", getPackageName()); // الحصول على المعرف

            if (soundResourceId != 0) {
                return Uri.parse("android.resource://" + getPackageName() + "/" + soundResourceId); // URI الصوت
            } else {
                showToast("الصوت غير موجود: " + soundName); // إعلام المستخدم إذا الصوت غير موجود
                return RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION); // الافتراضي
            }
        }
    }

    // دالة ثابتة لإرجاع URI الصوت الحالي من SharedPreferences
    public static Uri getNotificationSoundUri(Context context) {
        SharedPreferences prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE);

        boolean soundEnabled = prefs.getBoolean("notification_sound", true); // التحقق إذا كان الصوت مفعل
        if (!soundEnabled) {
            return null; // إذا معطل، ارجع null
        }

        int selectedSound = prefs.getInt("selected_sound", 0); // الحصول على الصوت المختار
        if (selectedSound == 0) { // الصوت الافتراضي
            return RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        } else {
            String[] soundFiles = { "default", "message01", "message02", "message03", "message04", "message05",
                    "message06", "message07", "message08", "message09", "message10", "message11",
                    "message12", "message13", "message14", "message15" };

            String soundName = soundFiles[selectedSound];
            int soundResourceId = context.getResources().getIdentifier(soundName, "raw", context.getPackageName());

            if (soundResourceId != 0) { // إذا الملف موجود
                return Uri.parse("android.resource://" + context.getPackageName() + "/" + soundResourceId);
            } else { // إذا الملف غير موجود
                return RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            }
        }
    }

    private void checkSoundFiles() {
        for (int i = 1; i < soundResources.length; i++) { // بدء الفحص من الصوت الثاني (الأول افتراضي)
            String soundName = soundResources[i];
            int soundResourceId = getResources().getIdentifier(soundName, "raw", getPackageName()); // الحصول على المعرف

        }
    }

    private void applyDarkModeWithoutRecreate(boolean isDarkMode) {
        saveSetting("dark_mode", isDarkMode); // حفظ الإعداد
        AppCompatDelegate.setDefaultNightMode(isDarkMode ?
                AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO); // تطبيق الوضع الداكن

        showToast("تم " + (isDarkMode ? "تفعيل" : "إلغاء") + " الوضع الداكن"); // إعلام المستخدم
        reloadActivitySmoothly(); // إعادة تحميل النشاط بشكل سلس
    }

    private void reloadActivitySmoothly() {
        finish(); // إنهاء النشاط الحالي
        startActivity(getIntent()); // إعادة تشغيل النشاط
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out); // تأثير الانتقال
    }

    private void loadSettings() {
        // قراءة الإعدادات من SharedPreferences
        boolean darkMode = sharedPreferences.getBoolean("dark_mode", false);
        boolean notifications = sharedPreferences.getBoolean("notifications", true);
        boolean vibration = sharedPreferences.getBoolean("vibration", true);
        boolean sound = sharedPreferences.getBoolean("notification_sound", true);
        boolean repeat = sharedPreferences.getBoolean("notification_repeat", false);
        int selectedSound = sharedPreferences.getInt("selected_sound", 0);

        // إزالة مستمعي التغيير مؤقتًا لمنع تنفيذهم أثناء التهيئة
        switchDarkMode.setOnCheckedChangeListener(null);
        switchNotifications.setOnCheckedChangeListener(null);
        switchVibration.setOnCheckedChangeListener(null);
        switchSound.setOnCheckedChangeListener(null);
        switchRepeat.setOnCheckedChangeListener(null);
        spinnerSoundSelection.setOnItemSelectedListener(null);

        // تعيين القيم للواجهة
        switchDarkMode.setChecked(darkMode);
        switchNotifications.setChecked(notifications);
        switchVibration.setChecked(vibration);
        switchSound.setChecked(sound);
        switchRepeat.setChecked(repeat);
        spinnerSoundSelection.setSelection(selectedSound);

        spinnerSoundSelection.setEnabled(sound); // تفعيل/إلغاء اختيار الصوت
        btnTestSound.setEnabled(sound); // تفعيل/إلغاء زر التجربة
        tvSelectedSound.setText("الصوت المختار: " + soundNames[selectedSound]); // تحديث النص

        setupSwitchListeners(); // إعادة تعيين مستمعي التغيير
        setupSoundSelection(); // إعادة تهيئة اختيار الصوت
    }

    private void saveSetting(String key, boolean value) {
        SharedPreferences.Editor editor = sharedPreferences.edit(); // فتح محرر
        editor.putBoolean(key, value); // حفظ القيمة
        editor.apply(); // تطبيق التغييرات
    }

    private void saveSetting(String key, int value) {
        SharedPreferences.Editor editor = sharedPreferences.edit(); // فتح محرر
        editor.putInt(key, value); // حفظ القيمة
        editor.apply(); // تطبيق التغييرات
    }

    private void showToast(String message) {
        android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_SHORT).show(); // عرض رسالة قصيرة
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish(); // إنهاء النشاط عند الضغط على زر الرجوع في شريط العنوان
        return true;
    }
    private void setupLanguageSpinner() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                languageNames
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerLanguage.setAdapter(adapter);

        String savedLang = sharedPreferences.getString("app_language", "ar");

        int selectedIndex = 0;
        for (int i = 0; i < languageCodes.length; i++) {
            if (languageCodes[i].equals(savedLang)) {
                selectedIndex = i;
                break;
            }
        }

        spinnerLanguage.setSelection(selectedIndex);

        spinnerLanguage.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String selectedLang = languageCodes[position];
                String currentLang = sharedPreferences.getString("app_language", "ar");

                if (!selectedLang.equals(currentLang)) {
                    saveLanguage(selectedLang);
                    applyLanguage(selectedLang);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void saveLanguage(String langCode) {
        sharedPreferences.edit()
                .putString("app_language", langCode)
                .apply();
    }

    private void applyLanguage(String langCode) {
        java.util.Locale locale = new java.util.Locale(langCode);
        java.util.Locale.setDefault(locale);

        android.content.res.Configuration config =
                new android.content.res.Configuration(getResources().getConfiguration());

        config.setLocale(locale);
        config.setLayoutDirection(locale);

        getResources().updateConfiguration(config, getResources().getDisplayMetrics());

        reloadActivitySmoothly();
    }


}
