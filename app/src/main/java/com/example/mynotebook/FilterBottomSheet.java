package com.example.mynotebook;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
public class FilterBottomSheet extends BottomSheetDialogFragment {

    // متغير لحفظ المستمع الذي يستقبل نتيجة الفلترة
    private FilterListener filterListener;
    // الفلتر الحالي (الافتراضي: عرض الكل)
    private String currentFilter = "all";
    // واجهة (Interface) للتواصل مع الـ Activity أو Fragment المستدعي
    public interface FilterListener {

        // يتم استدعاؤها عند تطبيق الفلتر وإرسال نوع الفلترة
        void onFilterApplied(String filterType);
    }

    // تعيين المستمع القادم من الـ Activity أو Fragment
    public void setFilterListener(FilterListener listener) {
        this.filterListener = listener;
    }
    // تُستدعى لإنشاء واجهة الـ BottomSheet
    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {

        // ربط ملف الواجهة XML الخاص بالفلترة
        View view = inflater.inflate(
                R.layout.bottom_sheet_filter,
                container,
                false
        );

        // الحصول على RadioGroup الذي يحتوي خيارات الفلترة
        RadioGroup radioGroup = view.findViewById(R.id.radioGroupFilter);
        // زر تطبيق الفلتر
        Button btnApply = view.findViewById(R.id.btnApplyFilter);
        // زر إعادة التعيين (إظهار الكل)
        Button btnReset = view.findViewById(R.id.btnResetFilter);

        // تحديد الخيار المحدد مسبقاً بناءً على الفلتر الحالي
        switch (currentFilter) {
            // في حالة عرض المهام التي تحتوي على تذكير
            case "with_reminder":
                radioGroup.check(R.id.radioWithReminder);
                break;
            // في حالة عرض المهام بدون تذكير
            case "without_reminder":
                radioGroup.check(R.id.radioWithoutReminder);
                break;
            // الحالة الافتراضية: عرض جميع المهام
            default:
                radioGroup.check(R.id.radioAll);
        }
        // حدث الضغط على زر "تطبيق"
        btnApply.setOnClickListener(v -> {

            // جلب ID الخيار المحدد
            int selectedId = radioGroup.getCheckedRadioButtonId();
            String filterType = "all"; // نوع الفلترة الافتراضي

            // تحديد نوع الفلتر بناءً على الاختيار
            if (selectedId == R.id.radioWithReminder) {
                filterType = "with_reminder";
            } else if (selectedId == R.id.radioWithoutReminder) {
                filterType = "without_reminder";
            }

            // إرسال نوع الفلترة إلى المستمع
            if (filterListener != null) {
                filterListener.onFilterApplied(filterType);
            }
            dismiss();  // إغلاق الـ BottomSheet
        });

        // حدث الضغط على زر "إعادة تعيين"
        btnReset.setOnClickListener(v -> {

            // إعادة تحديد خيار "الكل"
            radioGroup.check(R.id.radioAll);

            // إرسال فلتر "الكل" للمستمع
            if (filterListener != null) {
                filterListener.onFilterApplied("all");
            }
            dismiss();  // إغلاق الـ BottomSheet
        });
        return view; // إرجاع الواجهة النهائية للـ BottomSheet
    }
    // تعيين الفلتر الحالي القادم من الخارج
    public void setCurrentFilter(String filter) {
        this.currentFilter = filter;
    }
}
