package com.example.mynotebook;

import android.app.ActivityManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
import android.os.VibrationEffect;
import android.os.Vibrator;
import androidx.core.app.NotificationCompat;

import java.util.List;

/**
 * AlarmReceiver
 * يستقبل التنبيه من AlarmManager حتى لو كان التطبيق مغلق
 * مسؤول عن:
 * - تشغيل الصوت والاهتزاز
 * - عرض إشعار صامت
 * - ضمان تنفيذ التنبيه باستخدام WakeLock
 */
public class AlarmReceiver extends BroadcastReceiver {

    // معرف قناة الإشعارات
    private static final String CHANNEL_ID = "TASK_REMINDER_CHANNEL";
    private static final String CHANNEL_NAME = "مذكرات المهام";

    /**
     * يتم استدعاؤها تلقائياً عند وصول وقت التنبيه
     */
    @Override
    public void onReceive(Context context, Intent intent) {
        PowerManager.WakeLock wakeLock = null; // لتثبيت المعالج أثناء التنبيه

        try {
            // قراءة البيانات المرسلة مع التنبيه
            String action = intent.getAction(); // اسم الإجراء (Action)
            int requestCode = intent.getIntExtra("requestCode", -1); // معرف فريد للتنبيه
            String title = intent.getStringExtra("title"); // عنوان المهمة
            String description = intent.getStringExtra("description"); // وصف المهمة
            int taskId = intent.getIntExtra("taskId", 0); // معرف المهمة في قاعدة البيانات

            // الحصول على WakeLock لمنع الجهاز من النوم أثناء تنفيذ التنبيه
            PowerManager powerManager = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
            if (powerManager != null) {
                wakeLock = powerManager.newWakeLock(
                        PowerManager.PARTIAL_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP, // الحفاظ على المعالج مستيقظ + إيقاظ الجهاز
                        "MyNotebook:AlarmLock_" + System.currentTimeMillis() // اسم معرف للـ WakeLock
                );
                wakeLock.acquire(30 * 1000); // إبقاء المعالج نشط لمدة 30 ثانية
            }

            // تشغيل الصوت والاهتزاز مباشرة (بدون الاعتماد على الإشعار)
            playSoundAndVibrationDirectly(context, intent);

            // عرض إشعار صامت لفتح التطبيق عند الضغط عليه
            showSilentNotification(context, title, description, taskId, requestCode);

            // تسجيل نجاح تنفيذ التنبيه في SharedPreferences
            logAlarmSuccess(context, taskId, title, requestCode);

        } catch (Exception ignored) {
            // تجاهل أي خطأ لمنع تعطل التطبيق
        } finally {
            // تحرير الـ WakeLock بعد انتهاء التنفيذ
            if (wakeLock != null && wakeLock.isHeld()) {
                wakeLock.release();
            }
        }
    }

    /**
     * التحقق هل التطبيق في الخلفية أم لا
     */
    private boolean isAppInBackground(Context context) {
        try {
            ActivityManager activityManager =
                    (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE); // الحصول على إدارة التطبيقات

            List<ActivityManager.RunningAppProcessInfo> appProcesses =
                    activityManager.getRunningAppProcesses(); // قائمة العمليات الجارية

            if (appProcesses == null) return true; // إذا لا يوجد عمليات، التطبيق في الخلفية

            String packageName = context.getPackageName(); // اسم الحزمة
            for (ActivityManager.RunningAppProcessInfo appProcess : appProcesses) {
                if (appProcess.importance ==
                        ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND && // إذا العملية في المقدمة
                        appProcess.processName.equals(packageName)) { // وهي للتطبيق الحالي
                    return false; // التطبيق في الواجهة
                }
            }
            return true; // التطبيق في الخلفية
        } catch (Exception e) {
            return true; // في حالة أي خطأ، اعتبر التطبيق في الخلفية
        }
    }

    /**
     * حفظ سجل بنجاح تنفيذ التنبيه
     */
    private void logAlarmSuccess(Context context, int taskId, String title, int requestCode) {
        SharedPreferences prefs =
                context.getSharedPreferences("alarm_logs", Context.MODE_PRIVATE); // فتح SharedPreferences لتخزين السجل

        SharedPreferences.Editor editor = prefs.edit(); // الحصول على محرر

        String successKey = "success_" + taskId + "_" + System.currentTimeMillis(); // مفتاح فريد لكل تنبيه
        String successValue =
                "المهمة: " + title + " | الرمز: " + requestCode + " | تم التنبيه: " + new java.util.Date(); // قيمة السجل

        editor.putString(successKey, successValue); // حفظ القيمة
        editor.apply(); // تنفيذ الحفظ
    }

    /**
     * تشغيل الصوت والاهتزاز مباشرة عند وصول التنبيه
     */
    private void playSoundAndVibrationDirectly(Context context, Intent intent) {
        try {
            SharedPreferences prefs =
                    context.getSharedPreferences("app_settings", Context.MODE_PRIVATE); // إعدادات التطبيق

            boolean soundEnabled = prefs.getBoolean("notification_sound", true); // هل الصوت مفعل؟
            boolean vibrationEnabled = prefs.getBoolean("vibration", true); // هل الاهتزاز مفعل؟

            // تشغيل الاهتزاز إذا كان مفعل
            if (vibrationEnabled) {
                Vibrator vibrator =
                        (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE); // الحصول على خدمة الاهتزاز

                if (vibrator != null && vibrator.hasVibrator()) { // التأكد من وجود جهاز اهتزاز
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vibrator.vibrate(
                                VibrationEffect.createOneShot(1500, VibrationEffect.DEFAULT_AMPLITUDE) // اهتزاز لمدة 1.5 ثانية
                        );
                    } else {
                        vibrator.vibrate(1500); // اهتزاز للأجهزة القديمة
                    }
                }
            }

            // تشغيل الصوت إذا كان مفعل
            if (soundEnabled) {
                String soundUriString = intent.getStringExtra("soundUri"); // مسار الصوت إذا موجود
                Uri soundUri;

                if (soundUriString != null && !soundUriString.isEmpty()) {
                    soundUri = Uri.parse(soundUriString); // استخدام الصوت المرسل
                } else {
                    soundUri = getNotificationSoundUri(context); // استخدام الصوت الافتراضي
                }

                if (soundUri != null) {
                    Ringtone ringtone =
                            RingtoneManager.getRingtone(context, soundUri); // الحصول على Ringtone

                    if (ringtone != null) {
                        ringtone.play(); // تشغيل الصوت

                        // إيقاف الصوت بعد 6 ثواني
                        new android.os.Handler().postDelayed(() -> {
                            if (ringtone.isPlaying()) {
                                ringtone.stop();
                            }
                        }, 6000);
                    }
                }
            }

        } catch (Exception ignored) {}
    }

    /**
     * إنشاء وعرض إشعار صامت تماماً
     */
    private void showSilentNotification(Context context, String title, String description, int taskId, int requestCode) {
        try {
            // إنشاء قناة إشعارات صامتة
            createSilentNotificationChannel(context);

            NotificationManager notificationManager =
                    (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE); // الحصول على NotificationManager

            if (notificationManager == null) return; // إذا لم يوجد مدير إشعارات، الخروج

            // فتح MainActivity عند الضغط على الإشعار
            Intent appIntent = new Intent(context, MainActivity.class);
            appIntent.setFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK |
                            Intent.FLAG_ACTIVITY_CLEAR_TASK
            ); // فتح نشاط جديد ومسح القديم
            appIntent.putExtra("from_notification", true); // إعلام MainActivity أنه من الإشعار
            appIntent.putExtra("task_id", taskId); // تمرير معرف المهمة

            int notificationId =
                    generateNotificationId(taskId, requestCode); // إنشاء معرف فريد للإشعار

            PendingIntent pendingIntent = PendingIntent.getActivity(context,
                    notificationId,
                    appIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT |
                            PendingIntent.FLAG_IMMUTABLE // أندرويد 12+
            ); // إنشاء PendingIntent للإشعار

            NotificationCompat.Builder builder =
                    new NotificationCompat.Builder(context, CHANNEL_ID)
                            .setSmallIcon(android.R.drawable.ic_dialog_info) // أيقونة الإشعار
                            .setContentTitle("🎯" + title +"🎯" ) // العنوان

                            .setPriority(NotificationCompat.PRIORITY_HIGH) // أولوية عالية
                            .setContentIntent(pendingIntent) // فتح التطبيق عند الضغط
                            .setAutoCancel(true) // حذف الإشعار بعد الضغط
                            .setOnlyAlertOnce(true) // لا يرن إذا حدث تحديث
                            .setCategory(Notification.CATEGORY_REMINDER) // تصنيف كمذكرة
                            .setVisibility(
                                    NotificationCompat.VISIBILITY_PUBLIC // مرئي على شاشة القفل
                            )
                            .setSilent(true) // صامت
                            .setVibrate(null) // تعطيل الاهتزاز
                            .setSound(null); // تعطيل الصوت

            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
                builder.setDefaults(0); // منع الأصوات والاهتزاز في أندرويد القديم
            }

            notificationManager.notify(notificationId, builder.build()); // عرض الإشعار

        } catch (Exception ignored) {}
    }

    //توليد ID فريد للإشعار

    private int generateNotificationId(int taskId, int requestCode) {
        return (taskId * 100000) + (requestCode % 100000); // دمج taskId وrequestCode للحصول على ID فريد
    }

    //إنشاء قناة إشعارات صامتة (مرة واحدة فقط)
    private void createSilentNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) { // أندرويد 8+
            try {
                NotificationManager notificationManager =
                        context.getSystemService(NotificationManager.class); // مدير الإشعارات

                if (notificationManager == null) return; // إذا لا يوجد، خروج

                NotificationChannel existingChannel =
                        notificationManager.getNotificationChannel(CHANNEL_ID); // التحقق من وجود القناة مسبقاً

                if (existingChannel == null) {
                    NotificationChannel channel =
                            new NotificationChannel(
                                    CHANNEL_ID,
                                    CHANNEL_NAME,
                                    NotificationManager.IMPORTANCE_HIGH // أولوية عالية
                            );

                    channel.setDescription(
                            "إشعارات تذكير بالمهام الدراسية"
                    );
                    channel.enableLights(true); // تشغيل ضوء LED
                    channel.enableVibration(false); // تعطيل الاهتزاز
                    channel.setVibrationPattern(null); // لا اهتزاز
                    channel.setSound(null, null); // صامت
                    channel.setLockscreenVisibility(
                            Notification.VISIBILITY_PUBLIC // ظهور الإشعار على القفل
                    );
                    channel.setBypassDnd(false); // لا يتجاوز وضع عدم الإزعاج

                    notificationManager.createNotificationChannel(channel); // إنشاء القناة
                }

            } catch (Exception ignored) {}
        }
    }

    /**
     * جلب صوت التنبيه المختار من الإعدادات
     */
    private Uri getNotificationSoundUri(Context context) {
        try {
            SharedPreferences prefs =
                    context.getSharedPreferences(
                            "app_settings",
                            Context.MODE_PRIVATE
                    ); // فتح SharedPreferences للإعدادات

            boolean soundEnabled =
                    prefs.getBoolean("notification_sound", true); // هل الصوت مفعل؟

            if (!soundEnabled) return null; // إذا الصوت معطل، لا صوت

            int selectedSound = prefs.getInt("selected_sound", 0); // رقم الصوت المختار

            String[] soundFiles = {
                    "message01","message02","message03","message04","message05",
                    "message06","message07","message08","message09","message10",
                    "message11","message12","message13","message14","message15"
            }; // قائمة الأصوات المتاحة

            String soundName =
                    selectedSound < soundFiles.length
                            ? soundFiles[selectedSound] // استخدام الصوت المحدد
                            : "message01"; // الصوت الافتراضي إذا الرقم أكبر

            int soundResourceId =
                    context.getResources().getIdentifier(
                            soundName,
                            "raw",
                            context.getPackageName()
                    ); // الحصول على معرف المورد

            if (soundResourceId != 0) {
                return Uri.parse(
                        "android.resource://" +
                                context.getPackageName() +
                                "/" + soundResourceId
                ); // تحويل إلى URI
            }

            return null; // لا صوت إذا لم يوجد المورد

        } catch (Exception e) {
            return null; // تجاهل الخطأ وإرجاع null
        }
    }
}
