package com.huhuxun.localledger;

import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

public class LedgerNotificationListener extends NotificationListenerService {
    public static final String PREFS = "local_ledger_test";
    private static final String[] TARGETS = {
            "com.tencent.mm", "com.eg.android.AlipayGphone",
            "com.chinamworld.main", "com.yitong.mbank.psbc"
    };

    @Override public void onListenerConnected() {
        super.onListenerConnected();
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("connected", true).apply();
    }

    @Override public void onListenerDisconnected() {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("connected", false).apply();
        super.onListenerDisconnected();
    }

    @Override public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn == null || sbn.getPackageName() == null) return;
        String pkg = sbn.getPackageName();
        boolean matched = false;
        for (String target : TARGETS) if (target.equals(pkg)) { matched = true; break; }
        if (!matched) return;

        // Only notification source and timestamp are stored. Notification content is never read.
        android.content.SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        int previous = prefs.getInt("count_" + pkg, 0);
        int total = prefs.getInt("count_total", 0);
        prefs.edit().putInt("count_" + pkg, previous + 1)
                .putInt("count_total", total + 1)
                .putString("last_source", pkg)
                .putLong("last_received_at", System.currentTimeMillis())
                .apply();
    }
}