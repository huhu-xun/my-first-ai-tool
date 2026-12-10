package com.huhuxun.localledger;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {
    private TextView permissionStatus, listenerStatus, countStatus, lastSourceStatus;
    private TextView lastTimeStatus, selfTestStatus, appDetectionStatus;
    private static final String PREFS = LedgerNotificationListener.PREFS;
    private static final String[] PACKAGES = {
            "com.tencent.mm", "com.eg.android.AlipayGphone",
            "com.chinamworld.main", "com.yitong.mbank.psbc"
    };
    private static final String[] NAMES = {"微信", "支付宝", "中国建设银行", "邮储银行"};

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildScreen();
    }

    @Override protected void onResume() {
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
        subtitle.setText("四个应用检测版 · 0.3.0");
        subtitle.setTextSize(14);
        subtitle.setTextColor(0xFF716A7D);
        subtitle.setGravity(Gravity.CENTER);
        root.addView(subtitle, matchWrap());

        permissionStatus = addStatus(root, "通知读取权限：检查中");
        listenerStatus = addStatus(root, "监听服务：检查中");
        countStatus = addStatus(root, "已接收目标应用通知：0");
        lastSourceStatus = addStatus(root, "最近通知来源：暂无");
        lastTimeStatus = addStatus(root, "最近通知时间：暂无");

        TextView section = addStatus(root, "手机应用安装检测");
        section.setTextSize(18);
        section.setTextColor(0xFF4A3768);
        appDetectionStatus = addStatus(root, "正在检测微信、支付宝、建行和邮储银行……");

        Button settingsButton = new Button(this);
        settingsButton.setText("打开系统通知读取授权");
        settingsButton.setOnClickListener(v -> {
            try { startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)); }
            catch (Exception e) { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
        });
        LinearLayout.LayoutParams bp = matchWrap();
        bp.topMargin = pad;
        root.addView(settingsButton, bp);

        Button refreshButton = new Button(this);
        refreshButton.setText("重新检测四个应用");
        refreshButton.setOnClickListener(v -> refreshStatus());
        root.addView(refreshButton, matchWrap());

        Button selfTestButton = new Button(this);
        selfTestButton.setText("运行本机自检");
        selfTestButton.setOnClickListener(v -> runLocalSelfTest());
        root.addView(selfTestButton, matchWrap());

        selfTestStatus = addStatus(root, "本机自检：尚未运行");

        TextView privacy = addStatus(root,
                "隐私说明：本版本只保存目标应用的通知来源、接收次数和时间，不读取通知正文、金额、商家或账号；数据仅保存在本机应用私有空间。");
        privacy.setTextSize(13);
        TextView warning = addStatus(root,
                "说明：安装检测只表示手机里是否装有应用，不代表该应用通知已开启。只有应用实际发出通知，且本助手获得系统通知读取授权时，接收计数才会增加。本版本仍是诊断测试，不会自动记账。");
        warning.setTextSize(13);
        warning.setTextColor(0xFF8A4B20);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        setContentView(scroll);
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

    private boolean isInstalled(String packageName) {
        try {
            getPackageManager().getApplicationInfo(packageName, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    private void refreshStatus() {
        boolean enabled = isNotificationAccessEnabled();
        permissionStatus.setText("通知读取权限：" + (enabled ? "已授权给本地记账助手" : "尚未授权"));
        boolean connected = getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean("connected", false);
        listenerStatus.setText("监听服务：" + (connected ? "已连接" : "尚未连接（授权后稍等并刷新）"));

        int total = 0;
        StringBuilder details = new StringBuilder();
        for (int i = 0; i < PACKAGES.length; i++) {
            int count = getSharedPreferences(PREFS, MODE_PRIVATE).getInt("count_" + PACKAGES[i], 0);
            total += count;
            details.append(NAMES[i]).append("：")
                    .append(isInstalled(PACKAGES[i]) ? "已安装" : "未检测到安装")
                    .append("；已收到通知 ").append(count).append(" 次\n");
        }
        countStatus.setText("已接收目标应用通知总数：" + total);
        appDetectionStatus.setText(details.toString().trim());

        String source = getSharedPreferences(PREFS, MODE_PRIVATE).getString("last_source", "");
        lastSourceStatus.setText("最近通知来源：" + readableSource(source));
        long at = getSharedPreferences(PREFS, MODE_PRIVATE).getLong("last_received_at", 0L);
        lastTimeStatus.setText("最近通知时间：" + (at == 0L ? "暂无" :
                new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date(at))));
        long test = getSharedPreferences(PREFS, MODE_PRIVATE).getLong("self_test_at", 0L);
        selfTestStatus.setText("本机自检：" + (test == 0L ? "尚未运行" :
                "通过（" + new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date(test)) + "）"));
    }

    private String readableSource(String p) {
        for (int i = 0; i < PACKAGES.length; i++) if (PACKAGES[i].equals(p)) return NAMES[i];
        return p == null || p.isEmpty() ? "暂无" : "其他应用（" + p + "）";
    }

    private void runLocalSelfTest() {
        long now = System.currentTimeMillis();
        boolean saved = getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putLong("self_test_at", now).putString("self_test_result", "passed").commit();
        refreshStatus();
        new AlertDialog.Builder(this).setTitle(saved ? "本机自检通过" : "本机自检未通过")
                .setMessage(saved ? "本机存储测试通过。它不代表已收到四个应用的真实通知。" : "无法写入本机测试标记。")
                .setPositiveButton("知道了", null).show();
    }

    private boolean isNotificationAccessEnabled() {
        String listeners = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        if (TextUtils.isEmpty(listeners)) return false;
        ComponentName component = new ComponentName(this, LedgerNotificationListener.class);
        return listeners.contains(component.flattenToString());
    }
}