package com.huhuxun.localledger;

import android.app.Activity;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private TextView permissionStatus;
    private TextView listenerStatus;
    private TextView countStatus;
    private TextView privacyNote;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildScreen();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
    }

    private void buildScreen() {
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad * 2, pad, pad);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackgroundColor(0xFFF7F5FA);

        TextView title = new TextView(this);
        title.setText("本地记账助手");
        title.setTextSize(26);
        title.setTextColor(0xFF302544);
        title.setGravity(Gravity.CENTER);
        root.addView(title, matchWrap());

        TextView subtitle = new TextView(this);
        subtitle.setText("通知接收能力测试版 · 0.1.0");
        subtitle.setTextSize(14);
        subtitle.setTextColor(0xFF716A7D);
        subtitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subParams = matchWrap();
        subParams.topMargin = pad / 2;
        root.addView(subtitle, subParams);

        permissionStatus = addStatus(root, "通知读取权限：检查中");
        listenerStatus = addStatus(root, "监听服务：等待授权");
        countStatus = addStatus(root, "已接收的测试通知：0");

        Button settingsButton = new Button(this);
        settingsButton.setText("打开系统通知读取授权");
        settingsButton.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
            } catch (Exception e) {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            }
        });
        LinearLayout.LayoutParams buttonParams = matchWrap();
        buttonParams.topMargin = pad;
        root.addView(settingsButton, buttonParams);

        Button refreshButton = new Button(this);
        refreshButton.setText("刷新状态");
        refreshButton.setOnClickListener(v -> refreshStatus());
        root.addView(refreshButton, matchWrap());

        privacyNote = new TextView(this);
        privacyNote.setText("隐私说明：此测试版只记录微信、支付宝通知的来源应用、接收次数和时间，不读取或保存通知正文、金额、商家、银行卡信息；数据仅保存在本机应用私有空间。");
        privacyNote.setTextSize(13);
        privacyNote.setTextColor(0xFF514B5D);
        LinearLayout.LayoutParams noteParams = matchWrap();
        noteParams.topMargin = pad * 2;
        root.addView(privacyNote, noteParams);

        TextView warning = new TextView(this);
        warning.setText("注意：本版本尚未实现正式记账，也未接入建设银行和邮储银行。请勿把它当作完整账本使用。");
        warning.setTextSize(13);
        warning.setTextColor(0xFF8A4B20);
        LinearLayout.LayoutParams warningParams = matchWrap();
        warningParams.topMargin = pad;
        root.addView(warning, warningParams);

        setContentView(root);
    }

    private TextView addStatus(LinearLayout root, String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(16);
        view.setTextColor(0xFF302544);
        view.setPadding(0, 24, 0, 24);
        root.addView(view, matchWrap());
        return view;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private void refreshStatus() {
        boolean enabled = isNotificationAccessEnabled();
        permissionStatus.setText("通知读取权限：" + (enabled ? "已授权" : "尚未授权"));
        boolean connected = getSharedPreferences(LedgerNotificationListener.PREFS, MODE_PRIVATE)
                .getBoolean("connected", false);
        listenerStatus.setText("监听服务：" + (connected ? "已连接" : "尚未连接"));
        int count = getSharedPreferences(LedgerNotificationListener.PREFS, MODE_PRIVATE)
                .getInt("count_total", 0);
        countStatus.setText("已接收的测试通知：" + count);
    }

    private boolean isNotificationAccessEnabled() {
        String listeners = Settings.Secure.getString(
                getContentResolver(), "enabled_notification_listeners");
        if (TextUtils.isEmpty(listeners)) return false;
        ComponentName component = new ComponentName(this, LedgerNotificationListener.class);
        return listeners.contains(component.flattenToString());
    }
}
