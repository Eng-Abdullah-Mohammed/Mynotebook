package com.example.mynotebook;

import android.app.ActivityManager;
import android.app.AlarmManager;
import android.app.AlertDialog;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.BitmapFactory;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;

public class MainActivity extends BaseActivity implements FilterBottomSheet.FilterListener {

    // ثابت يُستخدم لتمييز نتيجة شاشة إضافة مهمة
    public static final int ADD_TASK_REQUEST = 1;
    // ثابت يُستخدم لتمييز نتيجة شاشة تعديل مهمة
    public static final int EDIT_TASK_REQUEST = 2;
    // كود طلب صلاحية الإشعارات
    private static final int NOTIFICATION_PERMISSION_CODE = 1001;
    // كود طلب صلاحية التنبيه الدقيق
    private static final int EXACT_ALARM_REQUEST_CODE = 1003;
    // RecyclerView المسؤول عن عرض قائمة المهام
    private RecyclerView recyclerViewTasks;
    // زر عائم لإضافة مهمة جديدة
    private FloatingActionButton fabAdd;
    // حقل نصي للبحث عن المهام
    private EditText searchEditText;
    // زر فتح نافذة التصفية
    private ImageButton btnFilter;
    // زر الانتقال إلى شاشة الإعدادات
    private ImageButton btnSettings;
    // المحول الذي يربط البيانات مع RecyclerView
    private TaskAdapter taskAdapter;
    // قائمة تحتوي جميع المهام
    private ArrayList<Task> taskList;
    // كائن للتعامل مع قاعدة البيانات
    private DBHelper dbHelper;
    // متغير لتخزين نوع التصفية الحالي
    private String currentFilter = "all";
    // متحكم عام بالتطبيق (الثيم)
    private AppController appController;
    // كائن لتخزين الإعدادات البسيطة
    private SharedPreferences sharedPreferences;
    // متغير لمعرفة هل رجعنا للتو من شاشة إضافة مهمة
    private boolean justReturnedFromAddTask = false;
    // الدالة الرئيسية التي تبدأ تشغيل الواجهة وتهيئة كل مكونات الشاشة
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        // الحصول على كائن التطبيق العام
        appController = (AppController) getApplication();
        // تطبيق الثيم المختار قبل عرض الواجهة
        appController.applyTheme();
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // تهيئة SharedPreferences باسم محدد
        sharedPreferences = getSharedPreferences("app_preferences", MODE_PRIVATE);

        checkFirstTimePermission(); // التحقق هل هذا أول تشغيل للتطبيق
        initViews(); // ربط عناصر الواجهة بالكود
        setupSearch(); // تفعيل البحث المباشر
        setupRecyclerView();// إعداد RecyclerView
        setupFilter();// إعداد زر التصفية
        setupSettingsButton();// إعداد زر الإعدادات
        createNotificationChannel();// إنشاء قناة الإشعارات

        // تحديد ما يحدث عند الضغط على زر الإضافة
        fabAdd.setOnClickListener(v -> {
            // إنشاء Intent للانتقال لشاشة إضافة مهمة
            Intent intent = new Intent(MainActivity.this, AddTaskActivity.class);
            startActivityForResult(intent, ADD_TASK_REQUEST);// فتح الشاشة وانتظار النتيجة
        });
        enableSwipeToDelete();// تفعيل خاصية السحب للحذف
    }
    // دالة تتحقق هل التطبيق يُفتح لأول مرة وتقرر طلب الصلاحيات أو المتابعة مباشرة
    private void checkFirstTimePermission() {
        // قراءة قيمة أول تشغيل من التخزين
        boolean isFirstTime = sharedPreferences.getBoolean("first_time", true);

        // التحقق إن كان هذا أول تشغيل
        if (isFirstTime) {
            // تأخير بسيط ثم عرض رسالة الترحيب
            new Handler().postDelayed(this::showWelcomePermissionDialog, 1000);

            // فتح محرر التعديلات
            SharedPreferences.Editor editor = sharedPreferences.edit();

            // حفظ أن التطبيق لم يعد أول تشغيل
            editor.putBoolean("first_time", false);

            // تطبيق التغييرات
            editor.apply();
        } else {
            // استكمال تشغيل التطبيق مباشرة
            continueAppInitialization();
        }
    }

    // تعرض نافذة ترحيب تشرح سبب طلب الصلاحيات للمستخدم
    private void showWelcomePermissionDialog() {
        // إنشاء نافذة حوار
        AlertDialog.Builder builder = new AlertDialog.Builder(this);

        // تعيين عنوان الرسالة
        builder.setTitle(getString(R.string.welcome_title));

        // تعيين نص الرسالة
        builder.setMessage(getString(R.string.welcome_message));

        // زر الموافقة وطلب الصلاحيات
        builder.setPositiveButton(getString(R.string.ok), (dialog, which) -> grantAllPermissions());

        // زر التأجيل واستكمال التشغيل
        builder.setNegativeButton(getString(R.string.later),
                (dialog, which) -> { Toast.makeText(this,getString(R.string.permission_later_toast), Toast.LENGTH_SHORT).show();
            continueAppInitialization();
        });

        // منع إغلاق النافذة بدون اختيار
        builder.setCancelable(false);

        // عرض النافذة
        builder.show();
    }

    // تطلب جميع الصلاحيات الضرورية لعمل الإشعارات والمنبهات
    private void grantAllPermissions() {
        // طلب صلاحية الإشعارات
        requestNotificationPermission();

        // التحقق من نسخة أندرويد وطلب التنبيه الدقيق
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            requestExactAlarmPermission();
        }

        // التحقق من نسخة أندرويد وطلب استثناء البطارية
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            requestBatteryOptimization();
        }

        // استكمال تهيئة التطبيق
        continueAppInitialization();
    }

    // تطلب صلاحية التنبيهات الدقيقة في أندرويد 12 فأعلى
    private void requestExactAlarmPermission() {
        // التحقق من أن النظام يدعم التنبيه الدقيق
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // الحصول على AlarmManager
            AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);

            // التحقق من الصلاحية الحالية
            if (alarmManager != null && !alarmManager.canScheduleExactAlarms()) {
                // إنشاء Intent لطلب الصلاحية
                Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);

                // تحديد حزمة التطبيق
                intent.setData(Uri.parse("package:" + getPackageName()));

                // فتح شاشة الإعدادات
                startActivityForResult(intent, EXACT_ALARM_REQUEST_CODE);
            }
        }
    }

    // تطلب استثناء التطبيق من تحسين البطارية لضمان عمل المنبهات
    private void requestBatteryOptimization() {
        // التحقق من نسخة النظام
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            // الحصول على PowerManager
            PowerManager powerManager = (PowerManager) getSystemService(Context.POWER_SERVICE);

            // التحقق هل التطبيق مستثنى من تحسين البطارية
            if (powerManager != null && !powerManager.isIgnoringBatteryOptimizations(getPackageName())) {
                // إنشاء Intent لطلب الاستثناء
                Intent intent = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);

                // تحديد حزمة التطبيق
                intent.setData(Uri.parse("package:" + getPackageName()));

                // فتح شاشة الطلب
                startActivity(intent);
            }
        }
    }

    // تستكمل تهيئة التطبيق بعد الانتهاء من الصلاحيات
    private void continueAppInitialization() {
        // التحقق من صلاحية التحكم بالصوت
        checkAudioPermissions();
    }

    // تطلب صلاحية عرض الإشعارات في أندرويد 13 فأعلى
    private void requestNotificationPermission() {
        // التحقق من أندرويد 13 أو أحدث
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // التحقق هل الصلاحية غير ممنوحة
            if (ContextCompat.checkSelfPermission(this,
                    android.Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {

                // طلب الصلاحية من المستخدم
                ActivityCompat.requestPermissions(this,
                        new String[]{android.Manifest.permission.POST_NOTIFICATIONS},
                        NOTIFICATION_PERMISSION_CODE);
            }
        }
    }

    // تطلب صلاحية التحكم بإعدادات الصوت
    private void checkAudioPermissions() {
        // التحقق من نسخة النظام
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            // التحقق من صلاحية التحكم بالصوت
            if (ContextCompat.checkSelfPermission(this,
                    android.Manifest.permission.MODIFY_AUDIO_SETTINGS)
                    != PackageManager.PERMISSION_GRANTED) {

                // طلب الصلاحية
                ActivityCompat.requestPermissions(this,
                        new String[]{android.Manifest.permission.MODIFY_AUDIO_SETTINGS},
                        1002);
            }
        }
    }

    // تنشئ قناة الإشعارات الخاصة بالتطبيق (أندرويد 8 فأعلى)
    private void createNotificationChannel() {
        // التحقق من أندرويد 8 أو أحدث
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // إنشاء قناة إشعارات جديدة
            NotificationChannel channel = new NotificationChannel(
                    "TASK_REMINDER_CHANNEL",
                    "مذكرات المهام",
                    NotificationManager.IMPORTANCE_HIGH
            );

            // وصف القناة
            channel.setDescription("إشعارات تذكير بالمهام الدراسية");

            // الحصول على مدير الإشعارات
            NotificationManager notificationManager = getSystemService(NotificationManager.class);

            // إنشاء القناة فعلياً
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }
    }

    // تربط عناصر الواجهة بالكود وتهيئ قاعدة البيانات
    private void initViews() {
        // ربط زر الإعدادات
        btnSettings = findViewById(R.id.btnSettings);

        // ربط RecyclerView
        recyclerViewTasks = findViewById(R.id.recyclerViewTasks);

        // ربط زر الإضافة
        fabAdd = findViewById(R.id.fabAdd);

        // ربط حقل البحث
        searchEditText = findViewById(R.id.searchEditText);

        // ربط زر التصفية
        btnFilter = findViewById(R.id.btnFilter);

        // إنشاء كائن قاعدة البيانات
        dbHelper = new DBHelper(this);

        // جلب جميع المهام من قاعدة البيانات
        taskList = dbHelper.getAllTasks();
    }

    // تفعّل البحث الفوري داخل قائمة المهام
    private void setupSearch() {
        // إضافة مستمع لتغير النص
        searchEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                // تطبيق الفلترة حسب النص المدخل
                taskAdapter.getFilter().filter(s.toString());
            }

            @Override public void afterTextChanged(Editable s) {}
        });
    }

    // تهيئ RecyclerView وتربطه بالمحول والبيانات
    private void setupRecyclerView() {
        // إنشاء المحول وربطه بالبيانات
        taskAdapter = new TaskAdapter(this, taskList);

        // تعيين نوع التخطيط
        recyclerViewTasks.setLayoutManager(new LinearLayoutManager(this));

        // ربط المحول بالـ RecyclerView
        recyclerViewTasks.setAdapter(taskAdapter);
    }

    // تربط زر التصفية بفتح نافذة الفلاتر
    private void setupFilter() {
        // فتح نافذة التصفية عند الضغط
        btnFilter.setOnClickListener(v -> showFilterBottomSheet());
    }

    // تعرض نافذة التصفية السفلية لاختيار نوع عرض المهام
    private void showFilterBottomSheet() {
        // إنشاء BottomSheet
        FilterBottomSheet bottomSheet = new FilterBottomSheet();

        // ربط المستمع
        bottomSheet.setFilterListener(this);

        // تمرير نوع التصفية الحالي
        bottomSheet.setCurrentFilter(currentFilter);

        // عرض النافذة
        bottomSheet.show(getSupportFragmentManager(), bottomSheet.getTag());
    }

    @Override
    // تُستدعى عند اختيار نوع تصفية جديد من نافذة الفلاتر
    public void onFilterApplied(String filterType) {
        // حفظ نوع التصفية الجديد
        currentFilter = filterType;

        // تطبيق التصفية
        taskAdapter.applyFilter(filterType);

        // الحصول على نص البحث الحالي
        String currentQuery = searchEditText.getText().toString();

        // إعادة تطبيق البحث إن وُجد
        if (!currentQuery.isEmpty()) {
            taskAdapter.getFilter().filter(currentQuery);
        }
    }

    // تفعّل السحب يمينًا ويسارًا لحذف المهام مع خيار التراجع
    private void enableSwipeToDelete() {
        // إنشاء كائن للتحكم بالسحب
        ItemTouchHelper.SimpleCallback simpleCallback = new ItemTouchHelper.SimpleCallback(0,
                ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {

            @Override
            public boolean onMove(RecyclerView recyclerView,
                                  RecyclerView.ViewHolder viewHolder,
                                  RecyclerView.ViewHolder target) {
                // منع السحب للتبديل
                return false;
            }

            @Override
            public void onSwiped(RecyclerView.ViewHolder viewHolder, int direction) {
                // الحصول على موقع العنصر
                int position = viewHolder.getAdapterPosition();

                // حفظ المهمة المحذوفة مؤقتاً
                Task deletedTask = taskList.get(position);

                // حذف المهمة من القائمة
                taskList.remove(position);

                // إشعار المحول بالحذف
                taskAdapter.notifyItemRemoved(position);

                // إلغاء إشعار المهمة
                NotificationHelper.cancelTaskNotification(MainActivity.this, deletedTask.getId());

                // إنشاء Snackbar
                Snackbar snackbar = Snackbar.make(
                        recyclerViewTasks,
                        getString(R.string.task_deleted),
                        Snackbar.LENGTH_LONG
                );

                snackbar.setAction(getString(R.string.undo), v -> {

                    taskList.add(position, deletedTask);
                    taskAdapter.notifyItemInserted(position);
                    recyclerViewTasks.scrollToPosition(position);

                    if (deletedTask.isReminderEnabled()
                            && !deletedTask.getDate().isEmpty()
                            && !deletedTask.getTime().isEmpty()) {
                        NotificationHelper.scheduleTaskNotification(MainActivity.this, deletedTask);
                    }
                });

                // مراقبة إغلاق Snackbar
                snackbar.addCallback(new Snackbar.Callback() {
                    @Override
                    public void onDismissed(Snackbar transientBottomBar, int event) {
                        if (event != Snackbar.Callback.DISMISS_EVENT_ACTION) {
                            dbHelper.deleteTask(deletedTask.getId());
                            taskAdapter.updateData(dbHelper.getAllTasks());
                        }
                    }
                });

                // عرض Snackbar
                snackbar.show();
            }
        };

        // ربط السحب بالـ RecyclerView
        new ItemTouchHelper(simpleCallback).attachToRecyclerView(recyclerViewTasks);
    }

    @Override
    // تستقبل النتائج من شاشات الإضافة والتعديل وطلبات الصلاحيات
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        // استدعاء الدالة الأساسية
        super.onActivityResult(requestCode, resultCode, data);

        // تسجيل أننا عدنا من شاشة أخرى
        justReturnedFromAddTask = true;

        // التحقق من نجاح العملية
        if (resultCode == RESULT_OK) {
            ArrayList<Task> updatedTaskList = dbHelper.getAllTasks();
            taskAdapter.updateData(updatedTaskList);

            if (requestCode == ADD_TASK_REQUEST && data != null) {
                String title = data.getStringExtra("title");
                String description = data.getStringExtra("description");
                boolean isReminder = data.getBooleanExtra("reminder", false);
                String date = data.getStringExtra("date");
                String time = data.getStringExtra("time");

                Task newTask = findTaskInList(updatedTaskList, title, description);

                if (newTask != null && isReminder && !date.isEmpty() && !time.isEmpty()) {
                    NotificationHelper.scheduleTaskNotification(this, newTask);
                    Toast.makeText(this,
                            getString(R.string.task_added_with_reminder),
                            Toast.LENGTH_SHORT).show();

                } else if (newTask != null) {
                    Toast.makeText(this,
                            getString(R.string.task_added),
                            Toast.LENGTH_SHORT).show();
                }

            } else if (requestCode == EDIT_TASK_REQUEST) {
                Toast.makeText(this,
                        getString(R.string.task_updated),
                        Toast.LENGTH_SHORT).show();
            }

            if (requestCode == EXACT_ALARM_REQUEST_CODE) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
                    if (alarmManager != null && alarmManager.canScheduleExactAlarms()) {
                        Toast.makeText(this,
                                getString(R.string.exact_alarm_enabled),
                                Toast.LENGTH_SHORT).show();
                    }
                }


        }
        }
    }

    // تبحث عن مهمة محددة داخل قائمة المهام اعتمادًا على العنوان والوصف
    private Task findTaskInList(ArrayList<Task> taskList, String title, String description) {
        // المرور على جميع المهام
        for (Task task : taskList) {
            // التحقق من تطابق العنوان والوصف
            if (task.getTitle().equals(title) && task.getDescription().equals(description)) {
                return task;
            }
        }
        // في حال عدم العثور
        return null;
    }

    // تربط زر الإعدادات بفتح شاشة الإعدادات
    private void setupSettingsButton() {
        // فتح شاشة الإعدادات عند الضغط
        btnSettings.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, SettingsActivity.class);
            startActivity(intent);
        });
    }
}
