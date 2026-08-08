package com.example.mynotebook;

import java.io.Serializable;

public class Task implements Serializable { // أضف implements Serializable
    private int id;
    private String title;
    private String description;
    private boolean isReminderEnabled;
    private String date;
    private String time;

    // لاضافة مهمة جديدة الى قاعدة البيانات
    public Task(String title, String description, boolean isReminderEnabled, String date, String time) {
        this.title = title;
        this.description = description;
        this.isReminderEnabled = isReminderEnabled;
        this.date = date;
        this.time = time;
    }
        //لقراءه مهمة جديدة من قاعدة البيانات
    public Task(int id, String title, String description, boolean isReminderEnabled, String date, String time) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.isReminderEnabled = isReminderEnabled;
        this.date = date;
        this.time = time;
    }

    // Getters and Setters تبقى كما هي...
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public boolean isReminderEnabled() { return isReminderEnabled; }
    public String getDate() { return date; }
    public String getTime() { return time; }

    public void setTitle(String title) { this.title = title; }
    public void setDescription(String description) { this.description = description; }
    public void setReminderEnabled(boolean reminderEnabled) { isReminderEnabled = reminderEnabled; }
    public void setDate(String date) { this.date = date; }
    public void setTime(String time) { this.time = time; }
}