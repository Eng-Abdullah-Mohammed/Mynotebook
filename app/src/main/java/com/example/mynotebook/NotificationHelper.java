package com.example.mynotebook;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.util.Log;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.Random;

public class NotificationHelper {

    // دالة جدولة إشعار لمهمة معينة
    public static void scheduleTaskNotification(Context context, Task task) {
        try {
            // تنظيف أي PendingIntent قديم مرتبط بنفس المهمة
            cleanupOldPendingIntents(context, task.getId());

            long triggerTime = calculateTriggerTime(task.getDate(), task.getTime()); // حساب وقت تشغيل التنبيه من التاريخ والوقت
            long currentTime = System.currentTimeMillis(); // الحصول على الوقت الحالي
            // حساب الفرق الزمني بين الآن ووقت التنبيه
            long delay = triggerTime - currentTime;
            // إذا كان الوقت في الماضي يتم إلغاء الجدولة
            if (delay <= 0) {
                return;
            }
            // اعتماد وقت التنبيه كما هو بدون تعديل
            long adjustedTime = triggerTime;

            // توليد رمز فريد لتمييز PendingIntent
            int uniqueRequestCode = generateUniqueRequestCode(task.getId());

            // إنشاء Intent لإرسال التنبيه إلى AlarmReceiver
            Intent intent = new Intent(context, AlarmReceiver.class);

            // تعيين action فريد لمنع إعادة استخدام PendingIntent
            intent.setAction("TASK_ALARM_" + System.currentTimeMillis() + "_" + task.getId());

            // تمرير عنوان المهمة
            intent.putExtra("title", task.getTitle());

            // تمرير وصف المهمة
            intent.putExtra("description", task.getDescription());

            // تمرير معرف المهمة
            intent.putExtra("taskId", task.getId());

            // تمرير رمز الطلب
            intent.putExtra("requestCode", uniqueRequestCode);

            // جلب صوت التنبيه المختار من الإعدادات
            Uri soundUri = SettingsActivity.getNotificationSoundUri(context);

            // تمرير رابط الصوت إلى الـ Intent
            intent.putExtra("soundUri", soundUri != null ? soundUri.toString() : "");

            // إنشاء PendingIntent لإرسال Broadcast عند وقت التنبيه
            PendingIntent pendingIntent = PendingIntent.getBroadcast( context, uniqueRequestCode, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            // الحصول على AlarmManager من النظام
            AlarmManager alarmManager =
                    (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);

            // في حال فشل الحصول على AlarmManager نخرج
            if (alarmManager == null) {
                return;
            }

            // التحقق من صلاحية التنبيهات الدقيقة في Android 12+
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (!alarmManager.canScheduleExactAlarms()) {
                    showAlarmPermissionDialog(context);
                    return;
                }
            }

            // جدولة التنبيه بدقة عالية مع السماح بالعمل أثناء السكون
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        adjustedTime,
                        pendingIntent
                );
            }
            // جدولة دقيقة للأندرويد الأقدم
            else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                alarmManager.setExact(
                        AlarmManager.RTC_WAKEUP,
                        adjustedTime,
                        pendingIntent
                );
            }
            // جدولة عادية للإصدارات القديمة جداً
            else {
                alarmManager.set(
                        AlarmManager.RTC_WAKEUP,
                        adjustedTime,
                        pendingIntent
                );
            }

            // حفظ سجل بعملية الجدولة في SharedPreferences
            logScheduledAlarm(context, task, adjustedTime, uniqueRequestCode);

        } catch (Exception e) {
            // تجاهل أي خطأ لمنع انهيار التطبيق
        }
    }

    // دالة لحذف أي PendingIntent قديم خاص بالمهمة
    private static void cleanupOldPendingIntents(Context context, int taskId) {
        try {
            // حلقة للبحث عن جميع الرموز المحتملة
            for (int i = 0; i < 20; i++) {
                // توليد رمز طلب قديم محتمل
                int oldRequestCode = taskId * 100 + i;

                // إنشاء Intent مطابق
                Intent oldIntent = new Intent(context, AlarmReceiver.class);

                // محاولة الحصول على PendingIntent بدون إنشائه
                PendingIntent oldPendingIntent = PendingIntent.getBroadcast(
                        context,
                        oldRequestCode,
                        oldIntent,
                        PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE
                );

                // إذا وُجد PendingIntent قديم
                if (oldPendingIntent != null) {

                    // الحصول على AlarmManager
                    AlarmManager alarmManager =
                            (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);

                    // إلغاء التنبيه من النظام
                    if (alarmManager != null) {
                        alarmManager.cancel(oldPendingIntent);
                    }

                    // إلغاء PendingIntent نفسه
                    oldPendingIntent.cancel();
                }
            }
        } catch (Exception e) {
            // تجاهل الأخطاء
        }
    }

    // توليد رمز فريد لاستخدامه مع PendingIntent
    private static int generateUniqueRequestCode(int taskId) {

        long timestamp = System.currentTimeMillis();// الحصول على الطابع الزمني الحالي
        int random = new Random().nextInt(1000);// توليد رقم عشوائي

        // دمج القيم لإنشاء رمز شبه فريد
        int uniqueCode =
                (taskId * 10000) + (int) (timestamp % 10000) + random;

        return Math.abs(uniqueCode);// إرجاع رمز موجب فقط
    }
    // حفظ سجل جدولة التنبيه في SharedPreferences
    private static void logScheduledAlarm(Context context, Task task, long triggerTime, int requestCode) {

        // فتح ملف التخزين الخاص بسجلات التنبيهات
        SharedPreferences prefs =
                context.getSharedPreferences("alarm_logs", Context.MODE_PRIVATE);

        SharedPreferences.Editor editor = prefs.edit(); // فتح محرر التعديلات
        String logKey = "alarm_" + task.getId();// مفتاح السجل

        // نص السجل
        String logValue =
                "المهمة: " + task.getTitle() +
                        " | الوقت: " + new Date(triggerTime) +
                        " | الرمز: " + requestCode +
                        " | تم الجدولة: " + new Date();

        editor.putString(logKey, logValue);// مفتاح السجل
        editor.apply(); // تطبيق التغييرات
    }
    // حساب وقت التنبيه من التاريخ والوقت النصي
    private static long calculateTriggerTime(String date, String time) {
        try {
            // تنسيق التاريخ والوقت
            SimpleDateFormat dateFormat =
                    new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());

            String dateTimeString = date + " " + time;// دمج التاريخ مع الوقت
            Date taskDate = dateFormat.parse(dateTimeString);// تحويل النص إلى كائن Date
            // إذا تم التحويل بنجاح
            if (taskDate != null) {

                // استخراج الوقت بالمللي ثانية
                long triggerTime = taskDate.getTime();

                // إضافة هامش أمان ثانية واحدة
                long currentTimeWithMargin =
                        System.currentTimeMillis() + 1000;

                // إذا كان الوقت في الماضي
                if (triggerTime <= currentTimeWithMargin) {
                    // تعيين وقت بعد 5 دقائق
                    triggerTime = System.currentTimeMillis() + 300000;
                }

                return triggerTime;
            }
        } catch (ParseException e) {
            // تجاهل الخطأ
        }

        // وقت افتراضي بعد 5 دقائق في حال الفشل
        return System.currentTimeMillis() + 300000;
    }

    // عرض نافذة تطلب صلاحية التنبيهات الدقيقة
    private static void showAlarmPermissionDialog(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {

            // إنشاء Dialog
            android.app.AlertDialog.Builder builder =
                    new android.app.AlertDialog.Builder(context);

            builder.setTitle("صلاحية التنبيهات مطلوبة")
                    .setMessage(
                            "لعمل المنبهات بشكل صحيح في Android 12+، يرجى منح صلاحية التنبيهات الدقيقة"
                    )
                    .setPositiveButton("فتح الإعدادات", (dialog, which) -> {
                        try {
                            // فتح إعدادات الصلاحية مباشرة
                            Intent intent =
                                    new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                            context.startActivity(intent);
                        } catch (Exception e) {
                            try {
                                // فتح صفحة التطبيق كخيار بديل
                                Intent intent =
                                        new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                                intent.setData(
                                        Uri.parse("package:" + context.getPackageName())
                                );
                                context.startActivity(intent);
                            } catch (Exception ignored) {
                            }
                        }
                    })
                    .setNegativeButton("إلغاء", null)
                    .show();
        }
    }

    // إلغاء جميع تنبيهات مهمة معينة
    public static void cancelTaskNotification(Context context, int taskId) {
        try {
            // البحث عن جميع PendingIntent المحتملة
            for (int i = 0; i < 20; i++) {

                // توليد رمز محتمل
                int possibleRequestCode = taskId * 100 + i;

                // إنشاء Intent مطابق
                Intent intent = new Intent(context, AlarmReceiver.class);

                // محاولة الحصول على PendingIntent
                PendingIntent pendingIntent = PendingIntent.getBroadcast(
                        context,
                        possibleRequestCode,
                        intent,
                        PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE
                );

                // إذا كان موجوداً
                if (pendingIntent != null) {

                    // الحصول على AlarmManager
                    AlarmManager alarmManager =
                            (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);

                    // إلغاء التنبيه
                    if (alarmManager != null) {
                        alarmManager.cancel(pendingIntent);
                    }

                    // إلغاء PendingIntent
                    pendingIntent.cancel();
                }
            }

            // حذف سجل التنبيه
            SharedPreferences prefs =
                    context.getSharedPreferences("alarm_logs", Context.MODE_PRIVATE);

            SharedPreferences.Editor editor = prefs.edit();
            editor.remove("alarm_" + taskId);
            editor.apply();

        } catch (Exception e) {
            // تجاهل الأخطاء
        }
    }

    // إعادة جدولة جميع التنبيهات
    public static void rescheduleAllAlarms(Context context) {
        try {
            // إنشاء DBHelper
            DBHelper dbHelper = new DBHelper(context);

            // جلب جميع المهام
            ArrayList<Task> tasks = dbHelper.getAllTasks();

            // المرور على كل مهمة
            for (Task task : tasks) {

                // التحقق من وجود تذكير ووقت صحيح
                if (task.isReminderEnabled()
                        && !task.getDate().isEmpty()
                        && !task.getTime().isEmpty()) {

                    // حساب وقت التنبيه
                    long triggerTime =
                            calculateTriggerTime(task.getDate(), task.getTime());

                    // إذا كان الوقت في المستقبل
                    if (triggerTime > System.currentTimeMillis()) {
                        scheduleTaskNotification(context, task);
                    }
                }
            }

        } catch (Exception e) {
            // تجاهل الأخطاء
        }
    }
}
