package com.example.mynotebook;

import android.annotation.SuppressLint;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.util.ArrayList;

public class DBHelper extends SQLiteOpenHelper {

    // اسم قاعدة البيانات
    private static final String DATABASE_NAME = "notebook.db";

    // إصدار قاعدة البيانات (يتغير عند تعديل البنية)
    private static final int DATABASE_VERSION = 1;

    // اسم جدول المهام
    public static final String TABLE_TASKS = "tasks";

    // أسماء أعمدة الجدول
    public static final String COLUMN_ID = "id";               // رقم المهمة
    public static final String COLUMN_TITLE = "title";         // عنوان المهمة
    public static final String COLUMN_DESCRIPTION = "description"; // وصف المهمة
    public static final String COLUMN_REMINDER = "reminder";   // هل التذكير مفعل
    public static final String COLUMN_DATE = "date";           // تاريخ المهمة
    public static final String COLUMN_TIME = "time";           // وقت المهمة

    // Constructor لإنشاء أو فتح قاعدة البيانات
    public DBHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    // تُستدعى أول مرة يتم إنشاء قاعدة البيانات
    @Override
    public void onCreate(SQLiteDatabase db) {

        // أمر SQL لإنشاء جدول المهام
        String CREATE_TABLE = "CREATE TABLE " + TABLE_TASKS + "("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT," // رقم تلقائي
                + COLUMN_TITLE + " TEXT,"                           // عنوان
                + COLUMN_DESCRIPTION + " TEXT,"                     // وصف
                + COLUMN_REMINDER + " INTEGER,"                     // 0 أو 1
                + COLUMN_DATE + " TEXT,"                            // تاريخ
                + COLUMN_TIME + " TEXT"                             // وقت
                + ")";

        // تنفيذ أمر إنشاء الجدول
        db.execSQL(CREATE_TABLE);
    }
    // تُستدعى عند تغيير إصدار قاعدة البيانات
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {

        // حذف الجدول القديم إذا كان موجود
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_TASKS);
        onCreate(db); // إعادة إنشاء الجدول من جديد
    }

    // إضافة مهمة جديدة إلى قاعدة البيانات
    public long addTask(Task task) {

        // فتح قاعدة البيانات بوضع الكتابة
        SQLiteDatabase db = this.getWritableDatabase();

        // كائن لتخزين القيم المراد إدخالها
        ContentValues values = new ContentValues();

        // وضع بيانات المهمة داخل ContentValues
        values.put(COLUMN_TITLE, task.getTitle());
        values.put(COLUMN_DESCRIPTION, task.getDescription());
        values.put(COLUMN_REMINDER, task.isReminderEnabled() ? 1 : 0);
        values.put(COLUMN_DATE, task.getDate());
        values.put(COLUMN_TIME, task.getTime());

        // إدخال البيانات داخل الجدول
        long id = db.insert(TABLE_TASKS, null, values);

        db.close(); // إغلاق قاعدة البيانات
        return id; // إرجاع رقم المهمة المدخلة

    }

    // جلب جميع المهام من قاعدة البيانات
    public ArrayList<Task> getAllTasks() {
        // قائمة لتخزين المهام
        ArrayList<Task> taskList = new ArrayList<>();
        // فتح قاعدة البيانات للقراءة
        SQLiteDatabase db = this.getReadableDatabase();

        // تنفيذ استعلام لجلب جميع المهام مرتبة تنازلياً
        Cursor cursor = db.rawQuery(
                "SELECT * FROM " + TABLE_TASKS + " ORDER BY id DESC", null);
        // التحقق هل يوجد بيانات
        if (cursor.moveToFirst()) {
            do {
                // إنشاء كائن Task من بيانات الصف الحالي
                @SuppressLint("Range")//هذا السطر يُخبر Lint:“اعفني من التحذير، أنا متأكد العمود موجود”
                Task task = new Task(
                        cursor.getInt(cursor.getColumnIndex(COLUMN_ID)),
                        cursor.getString(cursor.getColumnIndex(COLUMN_TITLE)),
                        cursor.getString(cursor.getColumnIndex(COLUMN_DESCRIPTION)), cursor.getInt(cursor.getColumnIndex(COLUMN_REMINDER)) == 1,
                        cursor.getString(cursor.getColumnIndex(COLUMN_DATE)),
                        cursor.getString(cursor.getColumnIndex(COLUMN_TIME))
                );

                // إضافة المهمة إلى القائمة
                taskList.add(task);

            } while (cursor.moveToNext()); // الانتقال للسطر التالي
        }

        // إغلاق المؤشر
        cursor.close();

        // إغلاق قاعدة البيانات
        db.close();

        // إرجاع قائمة المهام
        return taskList;
    }

    // حذف مهمة حسب رقمها
    public void deleteTask(int id) {

        // فتح قاعدة البيانات للكتابة
        SQLiteDatabase db = this.getWritableDatabase();

        // تحديد رقم المهمة المراد حذفها
        String[] arg = { String.valueOf(id) };

        // تنفيذ أمر الحذف
        db.delete(TABLE_TASKS, COLUMN_ID + "=?", arg);

        db.close(); // إغلاق قاعدة البيانات
    }

    // تحديث بيانات مهمة موجودة
    public boolean updateTask(Task task) {

        // فتح قاعدة البيانات للكتابة
        SQLiteDatabase db = this.getWritableDatabase();

        // تخزين القيم الجديدة
        ContentValues values = new ContentValues();
        values.put(COLUMN_TITLE, task.getTitle());
        values.put(COLUMN_DESCRIPTION, task.getDescription());
        values.put(COLUMN_REMINDER, task.isReminderEnabled() ? 1 : 0);
        values.put(COLUMN_DATE, task.getDate());
        values.put(COLUMN_TIME, task.getTime());

        // تحديد رقم المهمة المراد تحديثها
        String[] arg = { String.valueOf(task.getId()) };

        // تنفيذ التحديث
        int rowsAffected = db.update(TABLE_TASKS, values, COLUMN_ID + "=?", arg);

        db.close(); // إغلاق قاعدة البيانات

        // إرجاع true إذا تم التحديث بنجاح
        return rowsAffected > 0;
    }
}
