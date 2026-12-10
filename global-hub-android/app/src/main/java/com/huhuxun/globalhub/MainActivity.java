package com.huhuxun.globalhub;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private final int bg = Color.rgb(17, 13, 31);
    private final int panel = Color.rgb(35, 27, 57);
    private final int accent = Color.rgb(165, 112, 255);
    private final int muted = Color.rgb(181, 171, 202);
    private GridLayout grid;
    private EditText search;
    private final List<AppEntry> apps = new ArrayList<>();

    private static class AppEntry {
        String name, subtitle, icon, packageName, webUrl;
        int color;
        AppEntry(String name, String subtitle, String icon, String packageName, String webUrl, int color) {
            this.name = name; this.subtitle = subtitle; this.icon = icon;
            this.packageName = packageName; this.webUrl = webUrl; this.color = color;
        }
    }

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);
        getWindow().getDecorView().setSystemUiVisibility(0);

        apps.add(new AppEntry("Instagram", "照片与短视频", "◎", "com.instagram.android", "https://www.instagram.com/", 0xFFE66A9B));
        apps.add(new AppEntry("Threads", "文字与话题", "@", "com.instagram.barcelona", "https://www.threads.net/", 0xFFB9B9C8));
        apps.add(new AppEntry("YouTube", "视频与直播", "▶", "com.google.android.youtube", "https://www.youtube.com/", 0xFFFF5555));
        apps.add(new AppEntry("Google Play", "应用与游戏商店", "▷", "com.android.vending", "https://play.google.com/store", 0xFF61D6A5));
        apps.add(new AppEntry("Spotify", "音乐与播客", "♫", "com.spotify.music", "https://open.spotify.com/", 0xFF65D68B));
        apps.add(new AppEntry("X", "资讯与社交", "𝕏", "com.twitter.android", "https://x.com/", 0xFFE6E6EF));
        apps.add(new AppEntry("Pinterest", "灵感与图片", "P", "com.pinterest", "https://www.pinterest.com/", 0xFFE85D70));
        apps.add(new AppEntry("Reddit", "社区与讨论", "r", "com.reddit.frontpage", "https://www.reddit.com/", 0xFFFF875A));
        apps.add(new AppEntry("Chrome", "网页浏览器", "◉", "com.google.android.chrome", "https://www.google.com/chrome/", 0xFF78A9FF));

        buildScreen();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (grid != null) {
            renderApps(search == null ? "" : search.getText().toString());
        }
    }

    private void buildScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(18), dp(20), dp(12));
        root.setBackgroundColor(bg);

        TextView eyebrow = new TextView(this);
        eyebrow.setText("YOUR APPS, ONE PLACE");
        eyebrow.setTextColor(accent);
        eyebrow.setTextSize(11);
        eyebrow.setLetterSpacing(0.12f);
        eyebrow.setTypeface(null, Typeface.BOLD);
        root.addView(eyebrow);

        TextView title = new TextView(this);
        title.setText("海外应用启动器");
        title.setTextColor(Color.WHITE);
        title.setTextSize(27);
        title.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, -2);
        titleParams.topMargin = dp(7);
        root.addView(title, titleParams);

        TextView desc = new TextView(this);
        desc.setText("点击图标直达官方应用；未安装时打开官方网站");
        desc.setTextColor(muted);
        desc.setTextSize(13);
        LinearLayout.LayoutParams descParams = new LinearLayout.LayoutParams(-1, -2);
        descParams.topMargin = dp(6);
        root.addView(desc, descParams);

        search = new EditText(this);
        search.setSingleLine(true);
        search.setTextSize(15);
        search.setHint("搜索应用名称…");
        search.setHintTextColor(muted);
        search.setTextColor(Color.WHITE);
        search.setPadding(dp(16), 0, dp(16), 0);
        search.setBackground(round(panel, 16, 0));
        LinearLayout.LayoutParams searchParams = new LinearLayout.LayoutParams(-1, dp(52));
        searchParams.topMargin = dp(22);
        root.addView(search, searchParams);

        LinearLayout status = new LinearLayout(this);
        status.setGravity(Gravity.CENTER_VERTICAL);
        TextView statusText = new TextView(this);
        statusText.setText("应用列表");
        statusText.setTextColor(Color.WHITE);
        statusText.setTextSize(16);
        statusText.setTypeface(null, Typeface.BOLD);
        status.addView(statusText, new LinearLayout.LayoutParams(0, -2, 1));
        TextView count = new TextView(this);
        count.setText("9 个官方入口");
        count.setTextColor(muted);
        count.setTextSize(12);
        status.addView(count);
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(-1, -2);
        statusParams.topMargin = dp(22);
        statusParams.bottomMargin = dp(12);
        root.addView(status, statusParams);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        grid = new GridLayout(this);
        grid.setColumnCount(2);
        grid.setUseDefaultMargins(false);
        scroll.addView(grid, new ScrollView.LayoutParams(-1, -2));
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        TextView footer = new TextView(this);
        footer.setText("安全提示：登录和账号操作均在官方应用或官方网站中进行。");
        footer.setTextColor(muted);
        footer.setTextSize(11);
        footer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams footerParams = new LinearLayout.LayoutParams(-1, -2);
        footerParams.topMargin = dp(10);
        root.addView(footer, footerParams);

        setContentView(root);
        renderApps("");
        search.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) { renderApps(s.toString()); }
            public void afterTextChanged(android.text.Editable e) {}
        });
    }

    private void renderApps(String query) {
        grid.removeAllViews();
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        int shown = 0;
        for (AppEntry app : apps) {
            if (!app.name.toLowerCase(Locale.ROOT).contains(q)) continue;
            grid.addView(createCard(app), cardParams());
            shown++;
        }
        if (shown == 0) {
            TextView empty = new TextView(this);
            empty.setText("没有找到匹配的应用");
            empty.setTextColor(muted);
            empty.setGravity(Gravity.CENTER);
            GridLayout.LayoutParams p = new GridLayout.LayoutParams();
            p.width = -1; p.height = dp(90); p.columnSpec = GridLayout.spec(0, 2);
            grid.addView(empty, p);
        }
    }

    private View createCard(AppEntry app) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding(dp(10), dp(17), dp(10), dp(15));
        card.setBackground(round(panel, 18, 0));
        card.setClickable(true);
        card.setFocusable(true);

        TextView icon = new TextView(this);
        icon.setText(app.icon);
        icon.setTextColor(app.color);
        icon.setTextSize(30);
        icon.setTypeface(null, Typeface.BOLD);
        icon.setGravity(Gravity.CENTER);
        icon.setBackground(round(Color.rgb(51, 41, 76), 18, 0));
        card.addView(icon, new LinearLayout.LayoutParams(dp(58), dp(58)));

        TextView name = new TextView(this);
        name.setText(app.name);
        name.setTextColor(Color.WHITE);
        name.setTextSize(15);
        name.setTypeface(null, Typeface.BOLD);
        name.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams nameP = new LinearLayout.LayoutParams(-1, -2);
        nameP.topMargin = dp(12);
        card.addView(name, nameP);

        TextView subtitle = new TextView(this);
        subtitle.setText(app.subtitle);
        subtitle.setTextColor(muted);
        subtitle.setTextSize(11);
        subtitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subP = new LinearLayout.LayoutParams(-1, -2);
        subP.topMargin = dp(4);
        card.addView(subtitle, subP);

        boolean installed = getPackageManager().getLaunchIntentForPackage(app.packageName) != null;
        TextView state = new TextView(this);
        state.setText(installed ? "● 已安装" : "○ 未安装");
        state.setTextColor(installed ? Color.rgb(103, 220, 160) : muted);
        state.setTextSize(11);
        state.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams stateP = new LinearLayout.LayoutParams(-1, -2);
        stateP.topMargin = dp(11);
        card.addView(state, stateP);

        card.setOnClickListener(v -> openApp(app));
        return card;
    }

    private GridLayout.LayoutParams cardParams() {
        GridLayout.LayoutParams p = new GridLayout.LayoutParams();
        p.width = 0;
        p.height = dp(174);
        p.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
        p.setMargins(dp(4), dp(4), dp(4), dp(8));
        return p;
    }

    private void openApp(AppEntry app) {
        Intent launch = getPackageManager().getLaunchIntentForPackage(app.packageName);
        try {
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(launch);
                return;
            }
            Intent web = new Intent(Intent.ACTION_VIEW, Uri.parse(app.webUrl));
            startActivity(web);
            Toast.makeText(this, app.name + " 尚未安装，已尝试打开官方网站", Toast.LENGTH_SHORT).show();
        } catch (ActivityNotFoundException ex) {
            Toast.makeText(this, "手机上没有可打开此链接的浏览器", Toast.LENGTH_LONG).show();
        } catch (Exception ex) {
            Toast.makeText(this, "暂时无法打开，请检查网络或应用状态", Toast.LENGTH_LONG).show();
        }
    }

    private GradientDrawable round(int color, int radius, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        if (stroke > 0) d.setStroke(dp(1), stroke);
        return d;
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
