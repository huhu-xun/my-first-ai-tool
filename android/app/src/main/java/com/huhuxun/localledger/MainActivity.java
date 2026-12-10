package com.huhuxun.localledger;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {
    private TextView permissionStatus;
    private TextView listenerStatus;
    private TextView countStatus;
    private TextView lastSourceStatus;
    private TextView lastTimeStatus;
    private TextView selfTestStatus;
    private TextView channelStatus;
    private static final String PREFS = LedgerNotificationListener.PREFS;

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
        root.setPadding(pad, pad, pad, pad);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackgroundColor(0xFFF7F5FA);

        TextView title = new TextView(this);
        title.setText("本地记账助手");
        title.setTextSize(26);
        title.setTextColor(0xFF302544);
        title.setGravity(Gravity.CENTER);
        root.addView(title, matchWrap());

        TextView subtitle = new TextView(this);
        subtitle.setText("通知接收诊断版 · 0.2.0");
        subtitle.setTextSize(14);
        subtitle.setTextColor(0xFF716A7D);
        subtitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subParams = matchWrap();
        subParams.topMargin = pad / 2;
        root.addView(subtitle, subParams);

        permissionStatus = addStatus(root, "通知读取权限：检查中");
        listenerStatus = addStatus(root, "监听服务：检查中");
        countStatus = addStatus(root, "已接收的微信/支付宝通知：0");
        lastSourceStatus = addStatus(root, "最近通知来源：暂无");
        lastTimeStatus = addStatus(root, "最近通知时间：暂无");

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
        refreshButton.setText("刷新检测结果");
        refreshButton.setOnClickListener(v -> refreshStatus());
        root.addView(refreshButton, matchWrap());

        Button selfTestButton = new Button(this);
        selfTestButton.setText("运行本机自检");
        selfTestButton.setOnClickListener(v -> runLocalSelfTest());
        LinearLayout.LayoutParams testParams = matchWrap();
        testParams.topMargin = pad / 2;
        root.addView(selfTestButton, testParams);

        selfTestStatus = addStatus(root, "本机自检：尚未运行");
        channelStatus = addStatus(root, "渠道接入：微信、支付宝（仅通知来源测试）；建设银行、邮储银行尚未接入");

        TextView privacyNote = new TextView(this);
        privacyNote.setText("隐私说明：本版本只保存通知来源应用、接收次数和时间，不读取或保存通知正文、金额、商家或账号信息；数据仅保存在本机应用私有空间。");
        privacyNote.setTextSize(13);
        privacyNote.setTextColor(0xFF514B5D);
        LinearLayout.LayoutParams noteParams = matchWrap();
        noteParams.topMargin = pad;
        root.addView(privacyNote, noteParams);

        TextView warning = new TextView(this);
        warning.setText("重要：本机自检只检查应用自己的本地读写和界面，不会伪造微信/支付宝通知，也不能证明外部通知已收到。要验证真实监听，必须由对应应用实际发出一条系统通知。此版本不是正式记账软件。");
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
        view.setTextSize(15);
        view.setTextColor(0xFF302544);
        view.setPadding(0, 12, 0, 12);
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
        boolean connected = getSharedPreferences(PREFS, MODE_PRIVATE)
                .getBoolean("connected", false);
        listenerStatus.setText("监听服务：" + (connected ? "已连接" : "尚未连接（可稍后刷新）"));

        int count = getSharedPreferences(PREFS, MODE_PRIVATE).getInt("count_total", 0);
        countStatus.setText("已接收的微信/支付宝通知：" + count);

        String source = getSharedPreferences(PREFS, MODE_PRIVATE).getString("last_source", "");
        lastSourceStatus.setText("最近通知来源：" + readableSource(source));
        long receivedAt = getSharedPreferences(PREFS, MODE_PRIVATE).getLong("last_received_at", 0L);
        String time = receivedAt == 0L ? "暂无" :
                new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date(receivedAt));
        lastTimeStatus.setText("最近通知时间：" + time);

        long selfTestAt = getSharedPreferences(PREFS, MODE_PRIVATE).getLong("self_test_at", 0L);
        selfTestStatus.setText("本机自检：" + (selfTestAt == 0L ? "尚未运行" :
                "通过（" + new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date(selfTestAt)) + "）"));
    }

    private String readableSource(String packageName) {
        if ("com.tencent.mm".equals(packageName)) return "微信";
        if ("com.eg.android.AlipayGphone".equals(packageName)) return "支付宝";
        if (packageName == null || packageName.isEmpty()) return "暂无";
        return "其他应用（" + packageName + "）";
    }

    private void runLocalSelfTest() {
        long now = System.currentTimeMillis();
        boolean saved = getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putLong("self_test_at", now)
                .putString("self_test_result", "passed")
                .commit();
        refreshStatus();
        new AlertDialog.Builder(this)
                .setTitle(saved ? "本机自检通过" : "本机自检未通过")
                .setMessage(saved
                        ? "应用已成功写入并读回本机测试标记。注意：这只证明应用本地存储和界面可用，不代表已经收到微信或支付宝通知。"
                        : "无法写入本机测试标记，请稍后重试。")
                .setPositiveButton("知道了", null)
                .show();
    }

    private boolean isNotificationAccessEnabled() {
        String listeners = Settings.Secure.getString(
                getContentResolver(), "enabled_notification_listeners");
        if (TextUtils.isEmpty(listeners)) return false;
        ComponentName component = new ComponentName(this, LedgerNotificationListener.class);
        return listeners.contains(component.flattenToString());
    }
}
