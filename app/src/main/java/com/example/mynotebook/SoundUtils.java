package com.example.mynotebook;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.RingtoneManager;
import android.net.Uri;

public class SoundUtils {

    public static Uri getNotificationSoundUri(Context context) {
        SharedPreferences prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE);

        // التحقق إذا كان الصوت مفعلاً
        boolean soundEnabled = prefs.getBoolean("notification_sound", true);
        if (!soundEnabled) {
            return null; // إذا الصوت معطل، ارجع null
        }

        // استخدام الصوت المخصص إذا موجود في SharedPreferences
        String uriString = prefs.getString("notification_sound_uri", "");
        if (!uriString.isEmpty()) {
            Uri uri = Uri.parse(uriString); // تحويل النص إلى URI
            return uri; // إرجاع الصوت المخصص
        }

        // استخدام الصوت المختار من الإعدادات
        int selectedSound = prefs.getInt("selected_sound", 0);

        if (selectedSound == 0) {
            // الصوت الافتراضي للتطبيق
            int defaultSoundId = context.getResources().getIdentifier("message01", "raw", context.getPackageName());
            if (defaultSoundId != 0) {
                Uri uri = Uri.parse("android.resource://" + context.getPackageName() + "/" + defaultSoundId);
                return uri; // إرجاع الصوت الافتراضي للتطبيق
            }
        } else {
            // الأصوات المخصصة الأخرى
            String[] soundFiles = {
                    "default", "message01", "message02", "message03", "message04", "message05",
                    "message06", "message07", "message08", "message09", "message10", "message11",
                    "message12", "message13", "message14", "message15"
            };

            if (selectedSound < soundFiles.length) {
                String soundName = soundFiles[selectedSound]; // الحصول على اسم الصوت
                int soundResourceId = context.getResources().getIdentifier(soundName, "raw", context.getPackageName());

                if (soundResourceId != 0) {
                    Uri uri = Uri.parse("android.resource://" + context.getPackageName() + "/" + soundResourceId);
                    return uri; // إرجاع URI الصوت المختار
                }
            }
        }

        // إذا لم يتم العثور على أي صوت، استخدم الصوت الافتراضي للنظام
        return RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
    }
}
