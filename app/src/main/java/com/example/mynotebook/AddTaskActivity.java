package com.example.mynotebook;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.textfield.TextInputEditText;
import java.util.Calendar;
public class AddTaskActivity extends BaseActivity {

    // عناصر الإدخال (عنوان ووصف المهمة)
    private TextInputEditText editTextTitle, editTextDescription;

    // مفتاح تفعيل / إلغاء المنبه
    private SwitchMaterial switchReminder;

    // كرت يحتوي على خيارات التاريخ والوقت
    private CardView cardReminder;

    // أزرار اختيار التاريخ والوقت والحفظ والإلغاء
    private Button buttonPickDate, buttonPickTime, buttonSave, buttonCancel;

    // نص عرض التاريخ والوقت المختار
    private TextView textViewSelectedDateTime;

    // متغيرات حفظ التاريخ والوقت المختارين
    private int year, month, day, hour, minute;

    // لتحديد هل الشاشة في وضع تعديل أم إضافة
    private boolean isEditMode = false;

    // المهمة الحالية في حالة التعديل
    private Task currentTask;

    // للتحكم في الثيم (الوضع الداكن)
    private AppController appController;


    @Override
    protected void onCreate(Bundle savedInstanceState) {

        // تطبيق الثيم قبل تحميل الواجهة
        appController = (AppController) getApplication();
        appController.applyTheme();

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_task);

        // ربط عناصر الواجهة مع المتغيرات
        editTextTitle = findViewById(R.id.editTextTitle);
        editTextDescription = findViewById(R.id.editTextDescription);
        switchReminder = findViewById(R.id.switchReminder);
        cardReminder = findViewById(R.id.cardReminder);
        buttonPickDate = findViewById(R.id.buttonPickDate);
        buttonPickTime = findViewById(R.id.buttonPickTime);
        buttonSave = findViewById(R.id.buttonSave);
        buttonCancel = findViewById(R.id.buttonCancel);
        textViewSelectedDateTime = findViewById(R.id.textViewSelectedDateTime);

        // التحقق هل تم فتح الشاشة لتعديل مهمة
        checkEditMode();

        // إخفاء كرت المنبه اذا كان في وضع الاضافة او التعديل بدون تنبية واظهارة في وضع التعديل ويوجد تنبية
        boolean showReminder = switchReminder.isChecked();
        cardReminder.setVisibility(showReminder ? CardView.VISIBLE : CardView.GONE);
        // الاستماع لتغيير حالة المنبه (تشغيل / إيقاف)
        switchReminder.setOnCheckedChangeListener((buttonView, isChecked) -> {
            // إظهار أو إخفاء كرت التاريخ والوقت
            cardReminder.setVisibility(isChecked ? CardView.VISIBLE : CardView.GONE);

            // إذا تم تفعيل المنبه ولم يتم اختيار تاريخ، افتح منتقي التاريخ مباشرة
            if (isChecked && textViewSelectedDateTime.getText().toString().isEmpty()) {
                showDatePicker();
            }
        });

        // زر اختيار التاريخ
        buttonPickDate.setOnClickListener(v -> {
            showDatePicker();
        });

        // زر اختيار الوقت
        buttonPickTime.setOnClickListener(v -> {
            showTimePicker();
        });

        // زر حفظ المهمة
        buttonSave.setOnClickListener(v -> {

            //  جلب عنوان المهمة من واجهة الادخال
            String title = editTextTitle.getText().toString().trim();

            // التحقق من أن العنوان غير فارغ
            if (title.isEmpty()) {
                editTextTitle.setError("العنوان مطلوب");
                Toast.makeText(this, "يرجى إدخال عنوان المهمة", Toast.LENGTH_SHORT).show();
                return;
            }

            // إذا كان المنبه مفعلاً، تأكد من اختيار التاريخ والوقت
            if (switchReminder.isChecked()) {
                String dateTime = textViewSelectedDateTime.getText().toString();

                // في حال عدم تحديد التاريخ أو الوقت
                if (dateTime.isEmpty() || dateTime.equals("")) {
                    Toast.makeText(this, "يجب تحديد وقت وتاريخ للمنبه", Toast.LENGTH_SHORT).show();
                    buttonPickDate.requestFocus();
                    return;
                }
            }

            // حفظ المهمة أو تحديثها
            saveOrUpdateTask();
        });

        // زر إلغاء وإغلاق الشاشة
        buttonCancel.setOnClickListener(v -> finish());
    }

    /**
     * عرض نافذة اختيار التاريخ
     * - تمنع اختيار تاريخ سابق
     * - بعد الاختيار يتم فتح منتقي الوقت تلقائياً
     */
    private void showDatePicker() {

        Calendar c = Calendar.getInstance();

        int currentYear = c.get(Calendar.YEAR);
        int currentMonth = c.get(Calendar.MONTH);
        int currentDay = c.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,
                (view, selectedYear, selectedMonth, selectedDay) -> {

                    // حفظ التاريخ المختار
                     year = selectedYear;
                    month = selectedMonth;
                      day = selectedDay;

                    // فتح منتقي الوقت بعد اختيار التاريخ
                    showTimePicker();
                },
                currentYear, currentMonth, currentDay
        );

        // منع اختيار تاريخ في الماضي
        datePickerDialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        datePickerDialog.show();
    }

    /**
     * عرض نافذة اختيار الوقت
     */
    private void showTimePicker() {

        Calendar c = Calendar.getInstance();

        int currentHour = c.get(Calendar.HOUR_OF_DAY);
        int currentMinute = c.get(Calendar.MINUTE);

        TimePickerDialog timePickerDialog = new TimePickerDialog(
                this,
                (view, selectedHour, selectedMinute) -> {

                    // حفظ الوقت المختار
                    hour = selectedHour;
                    minute = selectedMinute;

                    // تحديث النص المعروض
                    updateDateTimeText();
                    // اذا اردنا تغيير نظام 24 الساعه هنا يكن
                },
                currentHour, currentMinute, false
        );

        timePickerDialog.show();
    }

    /**
     * التحقق من وضع التعديل
     * في حال وجود مهمة مرسلة يتم تعبئة بياناتها
     */
    private void checkEditMode() {

        Intent intent = getIntent();

        if (intent.hasExtra("EDIT_TASK")) {

            isEditMode = true;
            currentTask = (Task) intent.getSerializableExtra("EDIT_TASK");

            if (currentTask != null) {

                // تعبئة البيانات الحالية
                editTextTitle.setText(currentTask.getTitle());
                editTextDescription.setText(currentTask.getDescription());
                switchReminder.setChecked(currentTask.isReminderEnabled());

                if (currentTask.isReminderEnabled()) {
                    cardReminder.setVisibility(CardView.VISIBLE);

                    if (!currentTask.getDate().isEmpty() &&
                            !currentTask.getTime().isEmpty()) {

                        // تحليل التاريخ والوقت المحفوظين
                        String[] dateParts = currentTask.getDate().split("/");
                        String[] timeParts = currentTask.getTime().split(":");

                        if (dateParts.length == 3 && timeParts.length == 2) {

                            day = Integer.parseInt(dateParts[0]);
                            month = Integer.parseInt(dateParts[1]) - 1;
                            year = Integer.parseInt(dateParts[2]);
                            hour = Integer.parseInt(timeParts[0]);
                            minute = Integer.parseInt(timeParts[1]);

                            updateDateTimeText();
                        }
                    }
                }

                // تغيير نص زر الحفظ
                buttonSave.setText("تحديث");
            }
        }
    }

    /**
     * حفظ مهمة جديدة أو تحديث مهمة موجودة
     */
    private void saveOrUpdateTask() {

        String title = editTextTitle.getText().toString().trim();
        String description = editTextDescription.getText().toString().trim();

        boolean isReminder = switchReminder.isChecked();
        String date = "", time = "";
        String dateTimeText = textViewSelectedDateTime.getText().toString();

        // استخراج التاريخ والوقت من النص
        if (isReminder && !dateTimeText.isEmpty() && dateTimeText.contains(" ")) {

            String[] parts = dateTimeText.split(" ");

            date = parts[0];        // dd/MM/yyyy
            String displayTime = parts[1];
            String ampm = parts[2];

            String[] t = displayTime.split(":");
            int h = Integer.parseInt(t[0]);
            int m = Integer.parseInt(t[1]);

            // تحويل الوقت من 12 ساعة إلى 24 ساعة
            if (ampm.equals("م") && h < 12) h += 12;
            if (ampm.equals("ص") && h == 12) h = 0;

            time = String.format("%02d:%02d", h, m);
        }

        DBHelper dbHelper = new DBHelper(this);

        if (isEditMode && currentTask != null) {

            // تحديث بيانات المهمة
            currentTask.setTitle(title);
            currentTask.setDescription(description);
            currentTask.setReminderEnabled(isReminder);
            currentTask.setDate(date);
            currentTask.setTime(time);

            boolean success = dbHelper.updateTask(currentTask);

            if (success) {

                // إدارة الإشعارات بعد التعديل
                if (isReminder && !date.isEmpty() && !time.isEmpty()) {
                    NotificationHelper.scheduleTaskNotification(this, currentTask);
                } else {
                    NotificationHelper.cancelTaskNotification(this, currentTask.getId());
                }

                setResult(RESULT_OK);
                finish();
            }

        } else {

            // إنشاء مهمة جديدة
            Task newTask = new Task(title, description, isReminder, date, time);
            long id = dbHelper.addTask(newTask);

            if (id != -1) {

                newTask.setId((int) id);

                // جدولة الإشعار إذا كان المنبه مفعلاً
                if (isReminder && !date.isEmpty() && !time.isEmpty()) {
                    NotificationHelper.scheduleTaskNotification(this, newTask);
                }

                setResult(RESULT_OK);
                finish();
            }
        }
    }

    /**
     * تحديث نص التاريخ والوقت المعروض للمستخدم
     * بصيغة 12 ساعة مع (ص / م)
     */
    private void updateDateTimeText() {

        if (year != 0) {

            String amPm;
            int displayHour;

            if (hour == 0) {
                displayHour = 12;
                amPm = "ص";
            } else if (hour == 12) {
                displayHour = 12;
                amPm = "م";
            } else if (hour > 12) {
                displayHour = hour - 12;
                amPm = "م";
            } else {
                displayHour = hour;
                amPm = "ص";
            }

            textViewSelectedDateTime.setText(
                    String.format("%02d/%02d/%04d %02d:%02d %s",
                            day, month + 1, year, displayHour, minute, amPm)
            );
        }
    }
}
