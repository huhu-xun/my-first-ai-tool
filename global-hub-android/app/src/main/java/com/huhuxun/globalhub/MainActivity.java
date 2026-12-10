package com.huhuxun.globalhub;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URI;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class MainActivity extends Activity {
    private final int bg = Color.rgb(17, 13, 31);
    private final int panel = Color.rgb(35, 27, 57);
    private final int accent = Color.rgb(165, 112, 255);
    private final int muted = Color.rgb(181, 171, 202);
    private GridLayout grid;
    private EditText search;
    private TextView countView;
    private final List<AppEntry> apps = new ArrayList<>();
    private final List<AppEntry> customApps = new ArrayList<>();
    private final Set<String> hiddenDefaults = new HashSet<>();

    private static class AppEntry {
        String name, subtitle, icon, packageName, webUrl;
        int color;
        boolean custom;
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

        addDefault("Instagram", "照片与短视频", "◎", "com.instagram.android", "https://www.instagram.com/", 0xFFE66A9B);
        addDefault("Threads", "文字与话题", "@", "com.instagram.barcelona", "https://www.threads.net/", 0xFFB9B9C8);
        addDefault("YouTube", "视频与直播", "▶", "com.google.android.youtube", "https://www.youtube.com/", 0xFFFF5555);
        addDefault("Google Play", "应用与游戏商店", "▷", "com.android.vending", "https://play.google.com/store", 0xFF61D6A5);
        addDefault("Spotify", "音乐与播客", "♫", "com.spotify.music", "https://open.spotify.com/", 0xFF65D68B);
        addDefault("X", "资讯与社交", "𝕏", "com.twitter.android", "https://x.com/", 0xFFE6E6EF);
        addDefault("Pinterest", "灵感与图片", "P", "com.pinterest", "https://www.pinterest.com/", 0xFFE85D70);
        addDefault("Reddit", "社区与讨论", "r", "com.reddit.frontpage", "https://www.reddit.com/", 0xFFFF875A);
        addDefault("Chrome", "网页浏览器", "◉", "com.google.android.chrome", "https://www.google.com/chrome/", 0xFF78A9FF);

        loadSavedEntries();
        buildScreen();
    }

    private void addDefault(String name, String subtitle, String icon, String pkg, String url, int color) {
        apps.add(new AppEntry(name, subtitle, icon, pkg, url, color));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (grid != null) renderApps(search == null ? "" : search.getText().toString());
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
        desc.setText("点击打开应用或网页；长按图标可删除入口");
        desc.setTextColor(muted);
        desc.setTextSize(13);
        LinearLayout.LayoutParams descParams = new LinearLayout.LayoutParams(-1, -2);
        descParams.topMargin = dp(6);
        root.addView(desc, descParams);

        search = new EditText(this);
        search.setSingleLine(true);
        search.setTextSize(15);
        search.setHint("搜索应用或网页…");
        search.setHintTextColor(muted);
        search.setTextColor(Color.WHITE);
        search.setPadding(dp(16), 0, dp(16), 0);
        search.setBackground(round(panel, 16, 0));
        LinearLayout.LayoutParams searchParams = new LinearLayout.LayoutParams(-1, dp(52));
        searchParams.topMargin = dp(18);
        root.addView(search, searchParams);

        LinearLayout status = new LinearLayout(this);
        status.setGravity(Gravity.CENTER_VERTICAL);
        TextView statusText = new TextView(this);
        statusText.setText("我的入口");
        statusText.setTextColor(Color.WHITE);
        statusText.setTextSize(16);
        statusText.setTypeface(null, Typeface.BOLD);
        status.addView(statusText, new LinearLayout.LayoutParams(0, -2, 1));
        countView = new TextView(this);
        countView.setTextColor(muted);
        countView.setTextSize(12);
        status.addView(countView);
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(-1, -2);
        statusParams.topMargin = dp(18);
        statusParams.bottomMargin = dp(12);
        root.addView(status, statusParams);

        ScrollView scroll = new ScrollView(this);
        grid = new GridLayout(this);
        grid.setColumnCount(2);
        grid.setUseDefaultMargins(false);
        scroll.addView(grid, new ScrollView.LayoutParams(-1, -2));
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        TextView addButton = new TextView(this);
        addButton.setText("+ 添加应用 / 网页");
        addButton.setTextColor(Color.WHITE);
        addButton.setTextSize(15);
        addButton.setTypeface(null, Typeface.BOLD);
        addButton.setGravity(Gravity.CENTER);
        addButton.setBackground(round(0xFF6540A5, 15, 0));
        LinearLayout.LayoutParams addParams = new LinearLayout.LayoutParams(-1, dp(50));
        addParams.topMargin = dp(10);
        root.addView(addButton, addParams);
        addButton.setOnClickListener(v -> showAddDialog());

        TextView footer = new TextView(this);
        footer.setText("提示：只填名称时会用浏览器搜索；填写网址则直接打开该网页。");
        footer.setTextColor(muted);
        footer.setTextSize(10);
        footer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams footerParams = new LinearLayout.LayoutParams(-1, -2);
        footerParams.topMargin = dp(8);
        root.addView(footer, footerParams);

        setContentView(root);
        renderApps("");
        search.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) { renderApps(s.toString()); }
            public void afterTextChanged(android.text.Editable e) {}
        });
    }

    private void loadSavedEntries() {
        android.content.SharedPreferences prefs = getSharedPreferences("launcher_entries", MODE_PRIVATE);
        try {
            JSONArray saved = new JSONArray(prefs.getString("custom", "[]"));
            for (int i = 0; i < saved.length(); i++) {
                JSONObject o = saved.getJSONObject(i);
                AppEntry e = new AppEntry(o.optString("name"), "自定义入口", "↗", null,
                        o.optString("url"), 0xFFB995FF);
                e.custom = true;
                customApps.add(e);
            }
            JSONArray hidden = new JSONArray(prefs.getString("hidden", "[]"));
            for (int i = 0; i < hidden.length(); i++) hiddenDefaults.add(hidden.getString(i));
        } catch (Exception ignored) {}
    }

    private void saveEntries() {
        android.content.SharedPreferences prefs = getSharedPreferences("launcher_entries", MODE_PRIVATE);
        JSONArray saved = new JSONArray();
        try {
            for (AppEntry e : customApps) {
                JSONObject o = new JSONObject();
                o.put("name", e.name);
                o.put("url", e.webUrl == null ? "" : e.webUrl);
                saved.put(o);
            }
            JSONArray hidden = new JSONArray();
            for (String name : hiddenDefaults) hidden.put(name);
            prefs.edit().putString("custom", saved.toString())
                    .putString("hidden", hidden.toString()).apply();
        } catch (Exception ignored) {}
    }

    private void showAddDialog() {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(8), dp(20), 0);
        EditText nameInput = new EditText(this);
        nameInput.setSingleLine(true);
        nameInput.setHint("名称（可不填，例如 YouTube）");
        form.addView(nameInput, new LinearLayout.LayoutParams(-1, dp(52)));
        EditText urlInput = new EditText(this);
        urlInput.setSingleLine(true);
        urlInput.setHint("粘贴网页链接（也可不填）");
        urlInput.setInputType( android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        form.addView(urlInput, new LinearLayout.LayoutParams(-1, dp(52)));

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("添加入口")
                .setMessage("名称或链接至少填写一项。只填名称时，点击入口会搜索该名称。")
                .setView(form)
                .setNegativeButton("取消", null)
                .setPositiveButton("添加", null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = nameInput.getText().toString().trim();
            String url = urlInput.getText().toString().trim();
            if (name.isEmpty() && url.isEmpty()) {
                Toast.makeText(this, "请填写名称或网页链接", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!url.isEmpty()) {
                if (!url.matches("(?i)^https?://.*")) url = "https://" + url;
                Uri parsed = Uri.parse(url);
                if (parsed.getHost() == null || !(url.toLowerCase(Locale.ROOT).startsWith("https://")
                        || url.toLowerCase(Locale.ROOT).startsWith("http://"))) {
                    Toast.makeText(this, "链接格式不正确，请检查后重试", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (name.isEmpty()) name = parsed.getHost().replaceFirst("^www\\.", "");
            }
            AppEntry e = new AppEntry(name, "自定义入口", "↗", null, url, 0xFFB995FF);
            e.custom = true;
            customApps.add(e);
            saveEntries();
            renderApps(search.getText().toString());
            Toast.makeText(this, "已添加：" + name, Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        }));
        dialog.show();
    }

    private void renderApps(String query) {
        if (grid == null) return;
        grid.removeAllViews();
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        int shown = 0;
        for (AppEntry app : apps) {
            if (hiddenDefaults.contains(app.name) || !app.name.toLowerCase(Locale.ROOT).contains(q)) continue;
            grid.addView(createCard(app), cardParams());
            shown++;
        }
        for (AppEntry app : customApps) {
            if (!app.name.toLowerCase(Locale.ROOT).contains(q) && !(app.webUrl != null && app.webUrl.toLowerCase(Locale.ROOT).contains(q))) continue;
            grid.addView(createCard(app), cardParams());
            shown++;
        }
        if (countView != null) countView.setText(shown + " 个入口");
        if (shown == 0) {
            TextView empty = new TextView(this);
            empty.setText("没有找到匹配的入口，点击下方按钮添加");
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
        subtitle.setText(app.custom ? (app.webUrl == null || app.webUrl.isEmpty() ? "名称入口 · 搜索打开" : "自定义网页") : app.subtitle);
        subtitle.setTextColor(muted);
        subtitle.setTextSize(11);
        subtitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subP = new LinearLayout.LayoutParams(-1, -2);
        subP.topMargin = dp(4);
        card.addView(subtitle, subP);

        if (!app.custom) {
            boolean installed = getPackageManager().getLaunchIntentForPackage(app.packageName) != null;
            TextView state = new TextView(this);
            state.setText(installed ? "● 已安装" : "○ 未安装");
            state.setTextColor(installed ? Color.rgb(103, 220, 160) : muted);
            state.setTextSize(11);
            state.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams stateP = new LinearLayout.LayoutParams(-1, -2);
            stateP.topMargin = dp(11);
            card.addView(state, stateP);
        }

        card.setOnClickListener(v -> openApp(app));
        card.setOnLongClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("删除入口")
                    .setMessage("确定从启动器中删除“" + app.name + "”吗？不会卸载手机里的 App。")
                    .setNegativeButton("取消", null)
                    .setPositiveButton("删除", (d, which) -> {
                        if (app.custom) customApps.remove(app);
                        else hiddenDefaults.add(app.name);
                        saveEntries();
                        renderApps(search == null ? "" : search.getText().toString());
                        Toast.makeText(this, "入口已删除", Toast.LENGTH_SHORT).show();
                    }).show();
            return true;
        });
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
        try {
            if (app.custom) {
                if (app.webUrl != null && !app.webUrl.isEmpty()) {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(app.webUrl)));
                } else {
                    String query = Uri.encode(app.name);
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + query)));
                }
                return;
            }
            Intent launch = getPackageManager().getLaunchIntentForPackage(app.packageName);
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(launch);
            } else {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(app.webUrl)));
                Toast.makeText(this, app.name + " 尚未安装，已尝试打开官方网站", Toast.LENGTH_SHORT).show();
            }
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
