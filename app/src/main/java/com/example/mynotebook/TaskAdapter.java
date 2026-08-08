package com.example.mynotebook;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Filter;
import android.widget.Filterable;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.text.SimpleDateFormat;
import java.util.Date;


public class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.TaskViewHolder> implements Filterable {

    private ArrayList<Task> taskList;
    private ArrayList<Task> taskListFull; // نسخة كاملة للبحث
    private Context context;
    private String currentFilter = "all";

    public TaskAdapter(Context context, ArrayList<Task> taskList) {
        this.context = context;
        this.taskList = taskList;
        this.taskListFull = new ArrayList<>(taskList);
    }

    @NonNull
    @Override
    public TaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_task, parent, false);
        return new TaskViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TaskViewHolder holder, int position) {
        Task task = taskList.get(position);

        // عرض العنوان فقط في القائمة
        holder.tvTitle.setText(task.getTitle());

        // عرض أيقونة المنبه والتاريخ والوقت في القائمة
        if (task.isReminderEnabled()) {
            holder.ivReminder.setVisibility(View.VISIBLE);
            try {
                // ندمج التاريخ والوقت الحاليين في نص واحد
                String dateTime = task.getDate() + " " + task.getTime();

                // نحلل النص إلى كائن Date بناءً على تنسيق الإدخال (24 ساعة)
                SimpleDateFormat inputFormat = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
                Date date = inputFormat.parse(dateTime);

                // نعيد تنسيقه إلى 12 ساعة مع "ص" و "م"
                SimpleDateFormat outputFormat = new SimpleDateFormat("dd/MM/yyyy hh:mm a", new Locale("ar"));
                String formattedDate = outputFormat.format(date);

                // نستبدل AM و PM بحروف عربية
                formattedDate = formattedDate.replace("AM", "ص").replace("PM", "م");

                // نعرضه في TextView
                holder.tvDateTime.setText(formattedDate);

            } catch (Exception e) {
                // في حال حدوث خطأ بالتحليل، نعرض النص الأصلي
                holder.tvDateTime.setText(task.getDate() + " " + task.getTime());
            }

        } else {
            holder.ivReminder.setVisibility(View.GONE);
            holder.tvDateTime.setText("");
        }

        // عند الضغط يظهر Dialog جذاب مع خيارات
        holder.itemView.setOnClickListener(v -> {
            showTaskDetailsDialog(task, position);
        });
    }

    @Override
    public int getItemCount() {
        return taskList.size();
    }

    @Override
    public Filter getFilter() {
        return taskFilter;
    }

    private Filter taskFilter = new Filter() {
        @Override
        protected FilterResults performFiltering(CharSequence constraint) {
            List<Task> filteredList = new ArrayList<>();

            if (constraint == null || constraint.length() == 0) {
                // إذا كان البحث فارغاً، استخدم التصفية الحالية
                filteredList.addAll(applyFilterToFullList(taskListFull, currentFilter));
            } else {
                String filterPattern = constraint.toString().toLowerCase().trim();

                for (Task task : taskListFull) {
                    if (task.getTitle().toLowerCase().contains(filterPattern) ||
                            task.getDescription().toLowerCase().contains(filterPattern)) {

                        // تطبيق التصفية الحالية على نتائج البحث
                        if (passesCurrentFilter(task)) {
                            filteredList.add(task);
                        }
                    }
                }
            }

            FilterResults results = new FilterResults();
            results.values = filteredList;
            return results;
        }

        @Override
        protected void publishResults(CharSequence constraint, FilterResults results) {
            taskList.clear();
            taskList.addAll((List) results.values);
            notifyDataSetChanged();
        }
    };

    // تطبيق التصفية على القائمة الكاملة
    private List<Task> applyFilterToFullList(List<Task> fullList, String filterType) {
        List<Task> filteredList = new ArrayList<>();

        for (Task task : fullList) {
            if (passesFilter(task, filterType)) {
                filteredList.add(task);
            }
        }

        return filteredList;
    }

    // التحقق إذا كانت المهمة تمرر التصفية الحالية
    private boolean passesCurrentFilter(Task task) {
        return passesFilter(task, currentFilter);
    }

    private boolean passesFilter(Task task, String filterType) {
        switch (filterType) {
            case "with_reminder":
                return task.isReminderEnabled();
            case "without_reminder":
                return !task.isReminderEnabled();
            default:
                return true; // جميع المهام
        }
    }

    // تطبيق التصفية
    public void applyFilter(String filterType) {
        currentFilter = filterType;
        List<Task> filteredList = applyFilterToFullList(taskListFull, filterType);

        taskList.clear();
        taskList.addAll(filteredList);
        notifyDataSetChanged();
    }

    // تحديث البيانات بعد الإضافة أو التعديل
    public void updateData(ArrayList<Task> newTaskList) {
        taskListFull.clear();
        taskListFull.addAll(newTaskList);
        applyFilter(currentFilter);
    }

    private void showTaskDetailsDialog(Task task, int position) {
        try {
            AlertDialog.Builder builder = new AlertDialog.Builder(context);
            View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_task_details, null);

            TextView tvDialogTitle = dialogView.findViewById(R.id.tvDialogTitle);
            TextView tvDialogDescription = dialogView.findViewById(R.id.tvDialogDescription);
            TextView tvDialogDateTime = dialogView.findViewById(R.id.tvDialogDateTime);
            ImageView ivDialogReminder = dialogView.findViewById(R.id.ivDialogReminder);
            View layoutReminder = dialogView.findViewById(R.id.layoutReminder);
            ImageView btnClose = dialogView.findViewById(R.id.btnDialogClose);
            TextView btnEdit = dialogView.findViewById(R.id.btnEdit);
            TextView btnDelete = dialogView.findViewById(R.id.btnDelete);

            tvDialogTitle.setText(task.getTitle());
            tvDialogDescription.setText(task.getDescription());

            if (task.isReminderEnabled()) {
                layoutReminder.setVisibility(View.VISIBLE);
                ivDialogReminder.setVisibility(View.VISIBLE);
                try {
                    // ندمج التاريخ والوقت
                    String dateTime = task.getDate() + " " + task.getTime();

                    // تنسيق الإدخال (24 ساعة)
                    java.text.SimpleDateFormat inputFormat =
                            new java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault());

                    java.util.Date date = inputFormat.parse(dateTime);

                    // نعيد التنسيق إلى 12 ساعة مع "ص" و "م"
                    java.text.SimpleDateFormat outputFormat =
                            new java.text.SimpleDateFormat("dd/MM/yyyy hh:mm a", new java.util.Locale("ar"));

                    String formattedDate = outputFormat.format(date);

                    // نستبدل AM و PM إلى العربية
                    formattedDate = formattedDate.replace("AM", "ص").replace("PM", "م");

                    tvDialogDateTime.setText(formattedDate);

                } catch (Exception e) {
                    // في حال حدوث خطأ بالتحليل
                    tvDialogDateTime.setText(task.getDate() + " " + task.getTime());
                }            } else {
                layoutReminder.setVisibility(View.GONE);
            }

            builder.setView(dialogView);
            AlertDialog dialog = builder.create();

            // زر الإغلاق
            btnClose.setOnClickListener(v -> dialog.dismiss());

            // زر التعديل
            btnEdit.setOnClickListener(v -> {
                dialog.dismiss();
                editTask(task);
            });

            // زر الحذف
            btnDelete.setOnClickListener(v -> {
                dialog.dismiss();
                deleteTask(task, position);
            });

            dialog.show();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void editTask(Task task) {
        Intent intent = new Intent(context, AddTaskActivity.class);
        intent.putExtra("EDIT_TASK", task);
        ((MainActivity) context).startActivityForResult(intent, MainActivity.EDIT_TASK_REQUEST);
    }

    private void deleteTask(Task task, int position) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("تأكيد الحذف");
        builder.setMessage("هل أنت متأكد من حذف المهمة: " + task.getTitle() + "؟");

        builder.setPositiveButton("نعم", (dialog, which) -> {
            // حذف من قاعدة البيانات
            DBHelper dbHelper = new DBHelper(context);
            dbHelper.deleteTask(task.getId());

            // إلغاء الإشعار
            NotificationHelper.cancelTaskNotification(context, task.getId());

            // حذف من القائمة
            taskList.remove(position);
            taskListFull.remove(task);
            notifyItemRemoved(position);

            android.widget.Toast.makeText(context, "تم حذف المهمة", android.widget.Toast.LENGTH_SHORT).show();
        });

        builder.setNegativeButton("لا", (dialog, which) -> {
            dialog.dismiss();
        });

        builder.show();
    }

    static class TaskViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvDateTime;
        ImageView ivReminder;

        public TaskViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvTaskTitle);
            tvDateTime = itemView.findViewById(R.id.tvTaskDateTime);
            ivReminder = itemView.findViewById(R.id.ivReminder);
        }
    }
}