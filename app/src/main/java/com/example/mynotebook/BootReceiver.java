package com.example.mynotebook;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {

        // إعادة جدولة جميع التنبيهات بعد 10 ثواني
        new android.os.Handler().postDelayed(() -> {
            NotificationHelper.rescheduleAllAlarms(context);
        }, 10000);
    }
}