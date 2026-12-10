package com.huhuxun.localledger;

import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

public class LedgerNotificationListener extends NotificationListenerService {
    public static final String PREFS = "local_ledger_test";
    private static final String WECHAT = "com.tencent.mm";
    private static final String ALIPAY = "com.eg.android.AlipayGphone";

    @Override
    public void onListenerConnected() {
        super.onListenerConnected();
        getSharedPreferences(PREFS, MODE_PRIVATE)
                .edit().putBoolean("connected", true).apply();
    }

    @Override
    public void onListenerDisconnected() {
        getSharedPreferences(PREFS, MODE_PRIVATE)
                .edit().putBoolean("connected", false).apply();
        super.onListenerDisconnected();
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn == null || sbn.getPackageName() == null) return;
        String packageName = sbn.getPackageName();
        if (!WECHAT.equals(packageName) && !ALIPAY.equals(packageName)) return;

        // Test build intentionally stores no notification text, amount, merchant,
        // account details, or other notification content.
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putInt("count_total",
                        getSharedPreferences(PREFS, MODE_PRIVATE).getInt("count_total", 0) + 1)
                .putString("last_source", packageName)
                .putLong("last_received_at", System.currentTimeMillis())
                .apply();
    }
}
