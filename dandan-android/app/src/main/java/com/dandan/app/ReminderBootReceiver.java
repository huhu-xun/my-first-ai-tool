package com.dandan.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import org.json.JSONArray;
import org.json.JSONObject;

public class ReminderBootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if (!Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) return;
        try {
            JSONArray items = new JSONArray(SecureStore.get(context, "reminder_items", "[]"));
            AlarmManager alarms = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            if (alarms == null) return;
            for (int i = 0; i < items.length(); i++) {
                JSONObject item = items.optJSONObject(i);
                if (item == null) continue;
                long when = item.optLong("when", 0);
                if (when <= System.currentTimeMillis()) continue;
                int id = (int) (when % Integer.MAX_VALUE);
                Intent reminder = new Intent(context, ReminderReceiver.class);
                reminder.putExtra("title", item.optString("title", "蛋蛋提醒你"));
                reminder.putExtra("notification_id", id);
                PendingIntent pending = PendingIntent.getBroadcast(context, id, reminder,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, pending);
            }
        } catch (Exception ignored) { }
    }
}
