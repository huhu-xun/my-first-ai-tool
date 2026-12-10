package com.dandan.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.database.Cursor;
import android.provider.OpenableColumns;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.os.Bundle;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.fragment.app.FragmentActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import android.text.util.Linkify;
import android.text.method.LinkMovementMethod;

import java.util.ArrayList;
import java.util.Locale;
import android.util.Base64;
import java.util.Calendar;
import java.text.DateFormat;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;

import org.json.JSONArray;
import org.json.JSONObject;

public class MainActivity extends FragmentActivity {
    // Calm lavender palette: cleaner contrast, less beige, more consistent purple identity.
    private final int bg = Color.rgb(248, 246, 253);
    private final int purple = Color.rgb(112, 82, 190);
    private final int ink = Color.rgb(48, 41, 65);
    private final int muted = Color.rgb(132, 124, 148);
    private LinearLayout root, body, nav;
    private final ArrayList<LinearLayout> navItems = new ArrayList<>();
    private final ArrayList<TextView> navIcons = new ArrayList<>();
    private final ArrayList<TextView> navLabels = new ArrayList<>();
    private int selected = 0;
    private boolean searchDetailOpen = false;
    private String pendingSearchQuery = "";
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private volatile boolean sending = false;
    private static final int REQ_RECORD_AUDIO = 701;
    private EditText pendingVoiceInput;
    private TextToSpeech speechOutput;
    private static final int REQ_PICK_IMAGE = 703;
    private static final int REQ_PICK_DOCUMENT = 704;
    private static final int REQ_EXPORT_BACKUP = 705;
    private static final int REQ_IMPORT_BACKUP = 706;
    private String pendingBackupPassword = "";
    private boolean appUnlocked = true;
    private boolean authShowing = false;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        buildShell();
        speechOutput = new TextToSpeech(this, status -> { if(status == TextToSpeech.SUCCESS) speechOutput.setLanguage(Locale.SIMPLIFIED_CHINESE); });
        showHome();
    }

    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + .5f); }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(null, android.graphics.Typeface.BOLD);
        return t;
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l;
    }

    private LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w < 0 ? w : dp(w), h < 0 ? h : dp(h)); }

    private void buildShell() {
        root = column(); root.setBackgroundColor(bg);
        body = column();
        root.addView(body, new LinearLayout.LayoutParams(-1, 0, 1));
        nav = new LinearLayout(this); nav.setGravity(Gravity.CENTER); nav.setBackgroundColor(Color.WHITE);
        String[] labels = {"首页", "聊天", "发现", "工作台", "我的"};
        String[] icons = {"⌂", "♡", "✧", "▦", "☻"};
        for (int i=0;i<labels.length;i++) {
            final int index=i;
            LinearLayout item=column(); item.setGravity(Gravity.CENTER);
            TextView icon=text(icons[i],22,purple,true); icon.setGravity(Gravity.CENTER);
            TextView label=text(labels[i],11,muted,false); label.setGravity(Gravity.CENTER);
            item.addView(icon); item.addView(label);
            item.setPadding(0,dp(7),0,dp(6));
            navItems.add(item);navIcons.add(icon);navLabels.add(label);
            nav.addView(item,new LinearLayout.LayoutParams(0,dp(58),1));
            item.setOnClickListener(v->{selected=index;if(index!=2)searchDetailOpen=false;updateNavSelection();render();});
        }
        updateNavSelection();
        root.addView(nav,lp(-1,58));
        setContentView(root);
    }

    private void updateNavSelection(){
        for(int i=0;i<navItems.size();i++){
            boolean active=i==selected;
            navIcons.get(i).setTextColor(active?purple:muted);
            navLabels.get(i).setTextColor(active?purple:muted);
            android.graphics.drawable.GradientDrawable bgShape=new android.graphics.drawable.GradientDrawable();
            bgShape.setColor(active?Color.rgb(244,239,252):Color.TRANSPARENT);
            bgShape.setCornerRadius(dp(14));
            navItems.get(i).setBackground(bgShape);
        }
    }

    private void render() {
        updateNavSelection();
        body.removeAllViews();
        switch(selected) {
            case 0: showHome(); break;
            case 1: showChat(); break;
            case 2: showDiscover(); break;
            case 3: showWorkspace(); break;
            default: showMine();
        }
    }

    private void heading(String eyebrow, String title, String subtitle) {
        LinearLayout top=column(); top.setPadding(dp(22),dp(24),dp(22),dp(12));
        TextView e=text(eyebrow,11,purple,true); top.addView(e);
        TextView h=text(title,27,ink,true); h.setPadding(0,dp(5),0,0); top.addView(h);
        TextView s=text(subtitle,13,muted,false); s.setPadding(0,dp(5),0,0); top.addView(s);
        body.addView(top);
    }

    private void card(String title, String desc, String action, Runnable click) {
        LinearLayout c=column(); c.setPadding(dp(17),dp(15),dp(17),dp(15));
        android.graphics.drawable.GradientDrawable shape=new android.graphics.drawable.GradientDrawable();
        shape.setColor(Color.WHITE); shape.setCornerRadius(dp(18)); c.setBackground(shape);
        TextView h=text(title,16,ink,true); c.addView(h);
        TextView d=text(desc,13,muted,false); d.setPadding(0,dp(6),0,0); c.addView(d);
        if(action!=null){TextView a=text(action,13,purple,true);a.setPadding(0,dp(10),0,0);c.addView(a);}
        LinearLayout.LayoutParams p=lp(-1,-2);p.setMargins(dp(18),dp(6),dp(18),dp(8));body.addView(c,p);
        if(click!=null)c.setOnClickListener(v->click.run());
    }

    private LinearLayout beginScrollablePage(){
        LinearLayout shell=body;
        ScrollView pageScroll=new ScrollView(this);pageScroll.setFillViewport(true);
        LinearLayout pageContent=column();pageScroll.addView(pageContent);
        shell.addView(pageScroll,new LinearLayout.LayoutParams(-1,0,1));
        body=pageContent;return shell;
    }
    private void endScrollablePage(LinearLayout shell){body=shell;}

    private void showHome() {
        LinearLayout pageShell=beginScrollablePage();
        heading("DANDAN · 你的专属 AI 伙伴","早呀，我是蛋蛋！","今天也一起把生活过得可爱一点吧。");
        Mascot mascot=new Mascot(this);
        LinearLayout.LayoutParams mp=lp(-1,235); mp.setMargins(dp(24),dp(2),dp(24),dp(4));body.addView(mascot,mp);
        TextView hello=text("我在这里，随时可以陪你聊天。",15,ink,true);hello.setGravity(Gravity.CENTER);
        body.addView(hello,lp(-1,38));
        card("和蛋蛋聊聊","分享心情、讨论问题，或者单纯说说话。","开始聊天  →",()->{selected=1;render();});
        card("联网搜索","查找资料、核实消息与整理研究。","进入发现  →",()->{selected=2;render();});
        card("我的工作台","知识库、文件、项目和日程入口。","打开工作台  →",()->{selected=3;render();});
        endScrollablePage(pageShell);
    }

    private void requireAiDataConsent(Runnable proceed){
        if(getSharedPreferences("dandan_state",MODE_PRIVATE).getBoolean("ai_data_consent",false)){
            proceed.run();return;
        }
        new AlertDialog.Builder(this).setTitle("首次使用 AI 服务")
            .setMessage("聊天内容和你选择发送的图片会通过蛋蛋的 Cloudflare Worker 转发给 Google Gemini 处理。免费层级下，Google 可能使用提交内容改进产品。应用不会自动切换付费模型；但请确认你的 Google AI Studio 项目仍处于免费层级。不要发送密码、证件号码或其他敏感信息。")
            .setNegativeButton("暂不使用",null)
            .setPositiveButton("我已了解并同意",(d,w)->{
                getSharedPreferences("dandan_state",MODE_PRIVATE).edit().putBoolean("ai_data_consent",true).apply();
                proceed.run();
            }).show();
    }

    private void showChat() {
        heading("CHAT WITH DANDAN","聊聊天吧","对话记录保存在本机，可创建、切换、重命名或删除。");
        LinearLayout sessionBar=new LinearLayout(this);sessionBar.setPadding(dp(16),0,dp(16),dp(6));
        Button newSession=new Button(this);newSession.setText("＋ 新对话");sessionBar.addView(newSession,new LinearLayout.LayoutParams(0,dp(42),1));
        Button history=new Button(this);history.setText("聊天记录");sessionBar.addView(history,new LinearLayout.LayoutParams(0,dp(42),1));
        newSession.setOnClickListener(v->{createChatSession();render();});
        history.setOnClickListener(v->showSessionHistory());
        body.addView(sessionBar);
        ScrollView scroll=new ScrollView(this);
        LinearLayout messages=column(); messages.setPadding(dp(18),dp(10),dp(18),dp(10));
        JSONArray saved = loadChat();
        if (saved.length() == 0) {
            bubble(messages,"蛋蛋","嗨！我在呢。今天想聊点什么？",false);
            saveChat(new JSONArray().put(messageObject("assistant","嗨！我在呢。今天想聊点什么？")));
        } else {
            for(int i=0;i<saved.length();i++){
                JSONObject item=saved.optJSONObject(i);
                if(item!=null) bubble(messages,item.optString("role").equals("user")?"我":"蛋蛋",item.optString("text"),item.optString("role").equals("user"));
            }
        }
        scroll.addView(messages);body.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout composer=new LinearLayout(this);composer.setPadding(dp(12),dp(8),dp(12),dp(12));composer.setGravity(Gravity.CENTER_VERTICAL);
        EditText input=new EditText(this);input.setSingleLine(true);input.setTextSize(14);input.setHint("写下你想说的话…");
        composer.addView(input,new LinearLayout.LayoutParams(0,dp(48),1));
        Button mic=new Button(this);mic.setText("语音");composer.addView(mic,lp(52,48));
        mic.setOnClickListener(v->requestVoiceInput(input));
        Button attach=new Button(this);attach.setText("＋");composer.addView(attach,lp(46,48));
        attach.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("添加内容")
            .setItems(new String[]{"发送图片","分析文件"},(d,which)->{if(which==0)openImagePicker();else openDocumentPicker();}).show());
        Button send=new Button(this);send.setText("发送");composer.addView(send,lp(64,48));
        send.setOnClickListener(v->{
            String value=input.getText().toString().trim();
            if(value.isEmpty() || sending) return;
            requireAiDataConsent(()->{
                sendChatMessage("",value,messages,scroll,input,send);
            });
        });
        body.addView(composer);
    }

    private JSONObject messageObject(String role,String value){
        JSONObject o=new JSONObject();
        try{o.put("role",role);o.put("text",value);}catch(Exception ignored){}
        return o;
    }

    private JSONArray loadSessions(){
        try{return new JSONArray(SecureStore.get(this,"chat_sessions","[]"));}
        catch(Exception e){return new JSONArray();}
    }
    private void saveSessions(JSONArray sessions){SecureStore.put(this,"chat_sessions",sessions.toString());}
    private String activeSessionId(){return getSharedPreferences("dandan_state",MODE_PRIVATE).getString("active_session","");}
    private void setActiveSessionId(String id){getSharedPreferences("dandan_state",MODE_PRIVATE).edit().putString("active_session",id).apply();}
    private JSONObject findSession(JSONArray sessions,String id){
        for(int i=0;i<sessions.length();i++){JSONObject item=sessions.optJSONObject(i);if(item!=null&&item.optString("id").equals(id))return item;}
        return null;
    }
    private void createChatSession(){
        JSONArray sessions=loadSessions();String id=String.valueOf(System.currentTimeMillis());
        JSONObject session=new JSONObject();
        try{session.put("id",id);session.put("title","新对话");session.put("updatedAt",System.currentTimeMillis());session.put("messages",new JSONArray());sessions.put(session);}catch(Exception ignored){}
        saveSessions(sessions);setActiveSessionId(id);
    }
    private JSONArray loadChat(){
        JSONArray sessions=loadSessions();String id=activeSessionId();JSONObject session=findSession(sessions,id);
        if(session==null){createChatSession();sessions=loadSessions();session=findSession(sessions,activeSessionId());}
        JSONArray messages=session==null?null:session.optJSONArray("messages");
        return messages==null?new JSONArray():messages;
    }
    private void saveChat(JSONArray messages){
        JSONArray sessions=loadSessions();String id=activeSessionId();JSONObject session=findSession(sessions,id);
        if(session==null){createChatSession();sessions=loadSessions();session=findSession(sessions,activeSessionId());}
        if(session==null)return;
        try{
            session.put("messages",messages);session.put("updatedAt",System.currentTimeMillis());
            if("新对话".equals(session.optString("title"))){
                for(int i=0;i<messages.length();i++){JSONObject m=messages.optJSONObject(i);if(m!=null&&"user".equals(m.optString("role"))){String title=m.optString("text");session.put("title",title.length()>18?title.substring(0,18)+"…":title);break;}}
            }
        }catch(Exception ignored){}
        saveSessions(sessions);
    }
    private void showSessionHistory(){
        JSONArray sessions=loadSessions();if(sessions.length()==0){Toast.makeText(this,"还没有聊天记录。",Toast.LENGTH_SHORT).show();return;}
        String[] titles=new String[sessions.length()];String[] ids=new String[sessions.length()];
        for(int i=0;i<sessions.length();i++){JSONObject item=sessions.optJSONObject(i);ids[i]=item==null?"":item.optString("id");titles[i]=item==null?"未命名":item.optString("title","新对话");}
        new AlertDialog.Builder(this).setTitle("聊天记录").setItems(titles,(d,which)->showSessionActions(ids[which])).show();
    }
    private void showSessionActions(String id){
        new AlertDialog.Builder(this).setTitle("对话管理").setItems(new String[]{"打开","重命名","删除"},(d,which)->{
            JSONArray sessions=loadSessions();JSONObject session=findSession(sessions,id);if(session==null)return;
            if(which==0){setActiveSessionId(id);render();}
            else if(which==1){
                EditText name=new EditText(this);name.setSingleLine(true);name.setText(session.optString("title"));
                new AlertDialog.Builder(this).setTitle("重命名对话").setView(name).setNegativeButton("取消",null).setPositiveButton("保存",(x,y)->{try{session.put("title",name.getText().toString().trim());}catch(Exception ignored){}saveSessions(sessions);render();}).show();
            }else{
                new AlertDialog.Builder(this).setMessage("删除这段对话及其本地记录？").setNegativeButton("取消",null).setPositiveButton("删除",(x,y)->{
                    JSONArray updated=new JSONArray();for(int i=0;i<sessions.length();i++){JSONObject item=sessions.optJSONObject(i);if(item!=null&&!item.optString("id").equals(id))updated.put(item);}
                    saveSessions(updated);if(id.equals(activeSessionId())){if(updated.length()>0)setActiveSessionId(updated.optJSONObject(0).optString("id"));else createChatSession();}render();
                }).show();
            }
        }).show();
    }

    private String chatHistory(JSONArray messages){
        StringBuilder b=new StringBuilder();
        for(int i=0;i<messages.length();i++){
            JSONObject o=messages.optJSONObject(i); if(o==null)continue;
            b.append(o.optString("role").equals("user")?"用户：":"蛋蛋：")
             .append(o.optString("text")).append("\n");
        }
        String value=b.toString();
        return value.length()>7500?value.substring(value.length()-7500):value;
    }

    private void sendChatMessage(String access,String value,LinearLayout messages,ScrollView scroll,EditText input,Button send){
        if(sending)return;
        sending=true;send.setEnabled(false);send.setText("…");
        JSONArray prior=loadChat();
        String history=chatHistory(prior);
        bubble(messages,"我",value,true);
        input.setText("");
        JSONArray withUser=loadChat();
        withUser.put(messageObject("user",value));
        saveChat(withUser);
        new Thread(()->ChatApi.send(access,value,history,new ChatApi.Callback(){
            @Override public void onSuccess(String reply){
                mainHandler.post(()->{
                    JSONArray updated=loadChat();
                    updated.put(messageObject("assistant",reply));
                    saveChat(updated);
                    bubble(messages,"蛋蛋",reply,false);
                    if(speechOutput!=null) speechOutput.speak(reply,TextToSpeech.QUEUE_ADD,null,"dandan_reply");
                    scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));
                    sending=false;send.setEnabled(true);send.setText("发送");
                });
            }
            @Override public void onError(String error){
                mainHandler.post(()->{
                    bubble(messages,"连接提示",error,false);
                    scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));
                    sending=false;send.setEnabled(true);send.setText("发送");
                });
            }
        })).start();
    }

    private void openImagePicker(){
        Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);intent.setType("image/*");
        startActivityForResult(intent,REQ_PICK_IMAGE);
    }

    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==REQ_PICK_IMAGE&&resultCode==RESULT_OK&&data!=null&&data.getData()!=null){
            try{
                String encoded=encodeImage(data.getData());
                if(encoded==null){Toast.makeText(this,"图片读取失败，请换一张试试。",Toast.LENGTH_SHORT).show();return;}
                requireAiDataConsent(()->{
                    sendImageToDandan("",encoded);
                });
            }catch(Exception e){Toast.makeText(this,"暂时无法读取这张图片。",Toast.LENGTH_LONG).show();}
        }
        if(requestCode==REQ_EXPORT_BACKUP&&resultCode==RESULT_OK&&data!=null&&data.getData()!=null){
            try(java.io.OutputStream out=getContentResolver().openOutputStream(data.getData())){
                if(out==null)throw new Exception("无法创建备份文件。");
                BackupManager.exportBackup(this,out,pendingBackupPassword);
                Toast.makeText(this,"加密备份已导出。",Toast.LENGTH_LONG).show();
            }catch(Exception e){Toast.makeText(this,"备份导出失败，请检查存储空间。",Toast.LENGTH_LONG).show();}
            finally{pendingBackupPassword="";}
        }
        if(requestCode==REQ_IMPORT_BACKUP&&resultCode==RESULT_OK&&data!=null&&data.getData()!=null){
            try(InputStream in=getContentResolver().openInputStream(data.getData())){
                if(in==null)throw new Exception("无法读取备份文件。");
                BackupManager.importBackup(this,in,pendingBackupPassword);
                Toast.makeText(this,"备份恢复成功。",Toast.LENGTH_LONG).show();render();
            }catch(Exception e){Toast.makeText(this,"恢复失败：密码不正确或备份文件无效。",Toast.LENGTH_LONG).show();}
            finally{pendingBackupPassword="";}
        }
        if(requestCode==REQ_PICK_DOCUMENT&&resultCode==RESULT_OK&&data!=null&&data.getData()!=null){
            try{
                Uri uri=data.getData();String mime=getContentResolver().getType(uri);String name=getDocumentName(uri);
                if(mime==null||!isSupportedDocumentMime(mime)){
                    String guessed=guessMime(name);if(isSupportedDocumentMime(guessed))mime=guessed;
                }
                if(!isSupportedDocumentMime(mime)){Toast.makeText(this,"目前支持 PDF、TXT、CSV、Markdown、HTML 和 JSON 文件；Office/OpenDocument 暂未开放。",Toast.LENGTH_LONG).show();return;}
                byte[] bytes=readDocumentBytes(uri);
                if(bytes==null){Toast.makeText(this,"文件超过 8 MB 或读取失败。",Toast.LENGTH_LONG).show();return;}
                String encoded=Base64.encodeToString(bytes,Base64.NO_WRAP);
                final String selectedMime=mime,selectedName=name;
                new AlertDialog.Builder(this).setTitle("上传文件给蛋蛋？")
                    .setMessage("文件将通过加密连接上传到 Google Gemini 文件服务用于分析，并由 Google 自动清理（48 小时）。免费层级提交的内容可能用于改进 Google 产品。请勿上传你不愿交给第三方处理的敏感文件。")
                    .setNegativeButton("取消",null).setPositiveButton("同意并继续",(d,w)->{
                        sendDocumentToDandan("",selectedName,selectedMime,encoded);
                    }).show();
            }catch(Exception e){Toast.makeText(this,"暂时无法读取这个文件。",Toast.LENGTH_LONG).show();}
        }
        if((requestCode==REQ_EXPORT_BACKUP||requestCode==REQ_IMPORT_BACKUP)&&resultCode!=RESULT_OK)pendingBackupPassword="";
    }

    private void openDocumentPicker(){
        Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{
            "application/pdf","text/plain","text/csv","text/markdown","text/html","application/json"});
        startActivityForResult(intent,REQ_PICK_DOCUMENT);
    }

    private String getDocumentName(Uri uri){
        String name="document";
        try(Cursor cursor=getContentResolver().query(uri,null,null,null,null)){
            if(cursor!=null&&cursor.moveToFirst()){
                int column=cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if(column>=0)name=cursor.getString(column);
            }
        }catch(Exception ignored){}
        return name;
    }

    private String guessMime(String name){
        String n=name.toLowerCase(Locale.ROOT);
        if(n.endsWith(".pdf"))return "application/pdf";
        if(n.endsWith(".csv"))return "text/csv";
        if(n.endsWith(".md"))return "text/markdown";
        if(n.endsWith(".html")||n.endsWith(".htm"))return "text/html";
        if(n.endsWith(".json"))return "application/json";
        if(n.endsWith(".txt"))return "text/plain";
        return null;
    }

    private boolean isSupportedDocumentMime(String mime){
        return "application/pdf".equals(mime)||"text/plain".equals(mime)||"text/csv".equals(mime)
            ||"text/markdown".equals(mime)||"text/html".equals(mime)||"application/json".equals(mime);
    }

    private byte[] readDocumentBytes(Uri uri)throws Exception{
        try(InputStream in=getContentResolver().openInputStream(uri);ByteArrayOutputStream out=new ByteArrayOutputStream()){
            if(in==null)return null;byte[] buffer=new byte[8192];int count,total=0;
            while((count=in.read(buffer))!=-1){total+=count;if(total>8*1024*1024)return null;out.write(buffer,0,count);}
            return out.toByteArray();
        }
    }

    private void sendDocumentToDandan(String access,String name,String mime,String encoded){
        if(sending)return;
        String question="请阅读并分析这个文件。先概括主要内容，再整理重要信息；如果是表格，请说明字段和关键数据。";
        JSONArray prior=loadChat();String history=chatHistory(prior);
        JSONArray withUser=loadChat();withUser.put(messageObject("user","[文件] "+name+"：请分析这个文件。"));saveChat(withUser);
        sending=true;
        new Thread(()->DocumentApi.analyze(access,question,history,name,mime,encoded,new ChatApi.Callback(){
            @Override public void onSuccess(String reply){
                mainHandler.post(()->{
                    JSONArray updated=loadChat();updated.put(messageObject("assistant",reply));saveChat(updated);
                    sending=false;Toast.makeText(MainActivity.this,"蛋蛋已经读完文件。",Toast.LENGTH_SHORT).show();
                    if(speechOutput!=null)speechOutput.speak(reply,TextToSpeech.QUEUE_ADD,null,"dandan_document_reply");
                });
            }
            @Override public void onError(String error){mainHandler.post(()->{sending=false;Toast.makeText(MainActivity.this,error,Toast.LENGTH_LONG).show();});}
        })).start();
    }

    private String encodeImage(Uri uri)throws Exception{
        BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;
        try(InputStream in=getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(in,null,bounds);}
        int sample=1;
        while(bounds.outWidth/sample>1600||bounds.outHeight/sample>1600)sample*=2;
        BitmapFactory.Options options=new BitmapFactory.Options();options.inSampleSize=sample;
        Bitmap bitmap;
        try(InputStream in=getContentResolver().openInputStream(uri)){bitmap=BitmapFactory.decodeStream(in,null,options);}
        if(bitmap==null)return null;
        int max=Math.max(bitmap.getWidth(),bitmap.getHeight());
        if(max>1600){
            float ratio=1600f/max;
            Bitmap scaled=Bitmap.createScaledBitmap(bitmap,Math.round(bitmap.getWidth()*ratio),Math.round(bitmap.getHeight()*ratio),true);
            if(scaled!=bitmap)bitmap.recycle();bitmap=scaled;
        }
        ByteArrayOutputStream out=new ByteArrayOutputStream();bitmap.compress(Bitmap.CompressFormat.JPEG,82,out);bitmap.recycle();
        return Base64.encodeToString(out.toByteArray(),Base64.NO_WRAP);
    }

    private void sendImageToDandan(String access,String imageBase64){
        if(sending)return;
        String message="请看看这张图片，帮我理解其中的内容。";
        JSONArray prior=loadChat();String history=chatHistory(prior);
        JSONArray withUser=loadChat();withUser.put(messageObject("user","[图片] "+message));saveChat(withUser);
        sending=true;
        new Thread(()->ChatApi.send(access,message,history,imageBase64,"image/jpeg",new ChatApi.Callback(){
            @Override public void onSuccess(String reply){
                mainHandler.post(()->{
                    JSONArray updated=loadChat();updated.put(messageObject("assistant",reply));saveChat(updated);
                    sending=false;Toast.makeText(MainActivity.this,"蛋蛋看完图片啦。",Toast.LENGTH_SHORT).show();
                    if(speechOutput!=null)speechOutput.speak(reply,TextToSpeech.QUEUE_ADD,null,"dandan_image_reply");
                });
            }
            @Override public void onError(String error){
                mainHandler.post(()->{sending=false;Toast.makeText(MainActivity.this,error,Toast.LENGTH_LONG).show();});
            }
        })).start();
    }

    private void requestVoiceInput(EditText target){
        if(getSharedPreferences("dandan_state",MODE_PRIVATE).getBoolean("voice_data_consent",false)){
            requestVoicePermission(target);return;
        }
        new AlertDialog.Builder(this).setTitle("语音输入说明")
            .setMessage("语音识别由设备当前的语音服务提供，可能需要联网并由该服务处理音频。蛋蛋不会在未获麦克风权限时录音。")
            .setNegativeButton("取消",null).setPositiveButton("我已了解",(d,w)->{
                getSharedPreferences("dandan_state",MODE_PRIVATE).edit().putBoolean("voice_data_consent",true).apply();
                requestVoicePermission(target);
            }).show();
    }

    private void requestVoicePermission(EditText target){
        pendingVoiceInput=target;
        if(android.os.Build.VERSION.SDK_INT>=23 && checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO},REQ_RECORD_AUDIO);
            return;
        }
        startVoiceInput(target);
    }

    private void startVoiceInput(EditText target){
        if(!SpeechRecognizer.isRecognitionAvailable(this)){
            new AlertDialog.Builder(this).setTitle("设备没有语音识别服务")
                .setMessage("语音转文字需要 Android 语音识别服务。你可以先点输入框，再使用手机键盘上的麦克风进行听写；如果键盘也没有麦克风，请在系统设置中安装或启用语音输入服务。")
                .setPositiveButton("使用键盘输入",(d,w)->{target.requestFocus();((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(target,android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);})
                .setNeutralButton("语音设置",(d,w)->{try{startActivity(new Intent(android.provider.Settings.ACTION_VOICE_INPUT_SETTINGS));}catch(Exception e){startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS));}})
                .setNegativeButton("知道了",null).show();
            return;
        }
        SpeechRecognizer recognizer=SpeechRecognizer.createSpeechRecognizer(this);
        Intent intent=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE,"zh-CN");
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,false);
        recognizer.setRecognitionListener(new RecognitionListener(){
            @Override public void onReadyForSpeech(Bundle params){}
            @Override public void onBeginningOfSpeech(){}
            @Override public void onRmsChanged(float rmsdB){}
            @Override public void onBufferReceived(byte[] buffer){}
            @Override public void onEndOfSpeech(){}
            @Override public void onError(int error){recognizer.destroy();runOnUiThread(()->Toast.makeText(MainActivity.this,"没有识别到语音，请再试一次。",Toast.LENGTH_SHORT).show());}
            @Override public void onResults(Bundle results){
                ArrayList<String> matches=results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                recognizer.destroy();
                if(matches!=null&&!matches.isEmpty())runOnUiThread(()->target.setText(matches.get(0)));
            }
            @Override public void onPartialResults(Bundle partialResults){}
            @Override public void onEvent(int eventType,Bundle params){}
        });
        recognizer.startListening(intent);
    }

    @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] grantResults){
        super.onRequestPermissionsResult(requestCode,permissions,grantResults);
        if(requestCode==REQ_RECORD_AUDIO){
            if(grantResults.length>0&&grantResults[0]==PackageManager.PERMISSION_GRANTED&&pendingVoiceInput!=null)startVoiceInput(pendingVoiceInput);
            else Toast.makeText(this,"需要麦克风权限才能使用语音输入。",Toast.LENGTH_SHORT).show();
        }
    }

    @Override protected void onDestroy(){
        if(speechOutput!=null){speechOutput.stop();speechOutput.shutdown();}
        super.onDestroy();
    }

    private void bubble(LinearLayout parent,String who,String value,boolean user) {
        LinearLayout b=column();b.setPadding(dp(13),dp(10),dp(13),dp(10));
        android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();
        d.setColor(user?Color.rgb(240,234,250):Color.WHITE);d.setCornerRadius(dp(16));b.setBackground(d);
        TextView name=text(who,11,purple,true);b.addView(name);
        TextView msg=text(value,14,ink,false);msg.setPadding(0,dp(4),0,0);b.addView(msg);
        LinearLayout.LayoutParams p=lp(-1,-2);p.setMargins(0,dp(5),0,dp(8));parent.addView(b,p);
    }

    private void showDiscover(){
        if(searchDetailOpen){showSearchDetail();return;}
        LinearLayout pageShell=beginScrollablePage();
        heading("DISCOVER","发现","从一个好奇的问题开始，慢慢探索。");
        card("联网搜索","查资料、核实消息、追踪最新动态。","进入搜索  →",()->{searchDetailOpen=true;render();});
        card("主题探索","从科技、音乐、学习或生活开始发现新话题。","选择一个方向  →",()->showTopicPicker());
        endScrollablePage(pageShell);
    }

    private void showSearchDetail(){
        LinearLayout pageShell=beginScrollablePage();
        heading("DISCOVER  /  SEARCH","联网搜索","输入问题，蛋蛋会检索网页并整理来源。");
        TextView back=text("‹  返回发现",14,purple,true);back.setPadding(dp(20),0,0,dp(10));
        back.setOnClickListener(v->{searchDetailOpen=false;render();});body.addView(back);
        LinearLayout searchBox=column();searchBox.setPadding(dp(16),dp(12),dp(16),dp(12));
        EditText query=new EditText(this);query.setSingleLine(true);query.setTextSize(15);query.setHint("例如：最近有哪些值得关注的消息？");
        if(!pendingSearchQuery.isEmpty()){query.setText(pendingSearchQuery);pendingSearchQuery="";}
        searchBox.addView(query,lp(-1,52));
        Button go=new Button(this);go.setText("开始搜索");searchBox.addView(go,lp(-1,46));
        TextView result=text("搜索结果和来源会显示在这里。免费额度用完后会停止，不会自动切换付费服务。",13,muted,false);
        result.setPadding(0,dp(12),0,dp(10));result.setAutoLinkMask(Linkify.WEB_URLS);result.setLinksClickable(true);result.setMovementMethod(LinkMovementMethod.getInstance());
        searchBox.addView(result);
        LinearLayout.LayoutParams sp=lp(-1,-2);sp.setMargins(dp(16),dp(4),dp(16),dp(10));body.addView(searchBox,sp);
        go.setOnClickListener(v->{
            String q=query.getText().toString().trim();if(q.isEmpty())return;
            requireSearchDataConsent(()->runSearch("",q,result,go));
        });
        endScrollablePage(pageShell);
    }

    private void showTopicPicker(){
        String[] topics={"科技与 AI 的新动态","音乐与文化","学习方法与成长","生活方式与灵感"};
        new AlertDialog.Builder(this).setTitle("想探索哪个方向？")
            .setItems(topics,(d,which)->{pendingSearchQuery=topics[which];searchDetailOpen=true;render();}).show();
    }

    private void requireSearchDataConsent(Runnable proceed){
        if(getSharedPreferences("dandan_state",MODE_PRIVATE).getBoolean("search_data_consent",false)){
            proceed.run();return;
        }
        new AlertDialog.Builder(this).setTitle("联网搜索数据说明")
            .setMessage("搜索问题会发送给 Tavily 检索网页，检索到的标题、摘要和来源会交给 Google Gemini 整理。Tavily 免费层级每月 1,000 credits，无需信用卡；额度用完会停止，不自动升级或切换付费服务。")
            .setNegativeButton("暂不搜索",null).setPositiveButton("我已了解",(d,w)->{
                getSharedPreferences("dandan_state",MODE_PRIVATE).edit().putBoolean("search_data_consent",true).apply();
                proceed.run();
            }).show();
    }

    private void runSearch(String access,String query,TextView result,Button go){
        go.setEnabled(false);go.setText("正在搜索…");result.setText("正在整理搜索结果，请稍候。");
        new Thread(()->SearchApi.search(access,query,new SearchApi.Callback(){
            @Override public void onSuccess(String reply,JSONArray citations){
                mainHandler.post(()->{
                    StringBuilder display=new StringBuilder(reply);
                    for(int i=0;i<citations.length();i++){
                        JSONObject c=citations.optJSONObject(i);if(c==null)continue;
                        display.append("\n\n来源：").append(c.optString("title"))
                            .append("\n日期：").append(c.optString("publishedDate","未提供"))
                            .append("\n").append(c.optString("url"));
                    }
                    result.setText(display.toString());go.setEnabled(true);go.setText("搜索");
                });
            }
            @Override public void onError(String error){
                mainHandler.post(()->{result.setText(error);go.setEnabled(true);go.setText("搜索");});
            }
        })).start();
    }
    private void showWorkspace(){
        LinearLayout pageShell=beginScrollablePage();
        heading("WORKSPACE","提醒与日程","把需要记住的事安排好。");
        LinearLayout panel=column();panel.setPadding(dp(16),dp(14),dp(16),dp(14));
        android.graphics.drawable.GradientDrawable shape=new android.graphics.drawable.GradientDrawable();shape.setColor(Color.WHITE);shape.setCornerRadius(dp(18));panel.setBackground(shape);
        TextView title=text("我的提醒",16,ink,true);panel.addView(title);
        TextView list=text(reminderSummary(),13,muted,false);list.setPadding(0,dp(8),0,dp(10));panel.addView(list);
        list.setOnClickListener(v->showReminderList());
        Button add=new Button(this);add.setText("＋ 添加提醒");panel.addView(add,lp(-1,46));
        add.setOnClickListener(v->addReminder(list));
        LinearLayout.LayoutParams p=lp(-1,-2);p.setMargins(dp(18),dp(8),dp(18),dp(8));body.addView(panel,p);
        endScrollablePage(pageShell);
    }

    private JSONArray loadReminders(){
        try{return new JSONArray(SecureStore.get(this,"reminder_items","[]"));}
        catch(Exception e){return new JSONArray();}
    }

    private String reminderSummary(){
        JSONArray items=loadReminders();StringBuilder out=new StringBuilder();
        for(int i=0;i<items.length();i++){
            JSONObject item=items.optJSONObject(i);if(item==null)continue;
            long when=item.optLong("when",0);if(when<System.currentTimeMillis())continue;
            out.append("• ").append(item.optString("title")).append("  ·  ")
               .append(DateFormat.getDateTimeInstance(DateFormat.SHORT,DateFormat.SHORT).format(new java.util.Date(when))).append("\n");
        }
        return out.length()==0?"还没有安排提醒。":out.toString().trim();
    }

    private void showReminderList(){
        JSONArray items=loadReminders();if(items.length()==0){Toast.makeText(this,"还没有提醒。",Toast.LENGTH_SHORT).show();return;}
        String[] labels=new String[items.length()];
        for(int i=0;i<items.length();i++){
            JSONObject item=items.optJSONObject(i);long when=item==null?0:item.optLong("when",0);
            labels[i]=(item==null?"提醒":item.optString("title"))+" · "+DateFormat.getDateTimeInstance(DateFormat.SHORT,DateFormat.SHORT).format(new java.util.Date(when));
        }
        new AlertDialog.Builder(this).setTitle("提醒管理").setItems(labels,(d,index)->{
            JSONObject selected=items.optJSONObject(index);if(selected==null)return;
            new AlertDialog.Builder(this).setTitle(selected.optString("title")).setItems(new String[]{"删除提醒"},(x,y)->{
                cancelReminder(selected);
                JSONArray updated=new JSONArray();for(int i=0;i<items.length();i++)if(i!=index){try{updated.put(items.opt(i));}catch(Exception ignored){}}
                saveReminderItems(updated);render();
            }).show();
        }).show();
    }

    private void saveReminderItems(JSONArray items){SecureStore.put(this,"reminder_items",items.toString());}

    private void cancelReminder(JSONObject item){
        long when=item.optLong("when",0);int id=(int)(when%Integer.MAX_VALUE);
        Intent intent=new Intent(this,ReminderReceiver.class);
        PendingIntent pending=PendingIntent.getBroadcast(this,id,intent,PendingIntent.FLAG_NO_CREATE|PendingIntent.FLAG_IMMUTABLE);
        if(pending!=null){AlarmManager alarms=(AlarmManager)getSystemService(ALARM_SERVICE);if(alarms!=null)alarms.cancel(pending);pending.cancel();}
    }

    private void addReminder(TextView list){
        EditText titleInput=new EditText(this);titleInput.setSingleLine(true);titleInput.setHint("提醒内容，例如：记得休息一下");
        new AlertDialog.Builder(this).setTitle("添加提醒").setView(titleInput)
            .setNegativeButton("取消",null).setPositiveButton("下一步",(d,w)->{
                String title=titleInput.getText().toString().trim();
                if(title.isEmpty()){Toast.makeText(this,"先写下提醒内容哦。",Toast.LENGTH_SHORT).show();return;}
                Calendar now=Calendar.getInstance();
                new DatePickerDialog(this,(view,year,month,day)->{
                    Calendar selected=Calendar.getInstance();selected.set(year,month,day);
                    new TimePickerDialog(this,(timeView,hour,minute)->{
                        selected.set(Calendar.HOUR_OF_DAY,hour);selected.set(Calendar.MINUTE,minute);selected.set(Calendar.SECOND,0);
                        if(selected.getTimeInMillis()<=System.currentTimeMillis()){
                            Toast.makeText(this,"提醒时间要设在未来哦。",Toast.LENGTH_LONG).show();return;
                        }
                        scheduleReminder(title,selected.getTimeInMillis());
                        JSONArray items=loadReminders();JSONObject item=new JSONObject();
                        try{item.put("id",(int)(System.currentTimeMillis()%Integer.MAX_VALUE));item.put("title",title);item.put("when",selected.getTimeInMillis());items.put(item);}catch(Exception ignored){}
                        saveReminderItems(items);
                        list.setText(reminderSummary());
                        Toast.makeText(this,"提醒已安排。",Toast.LENGTH_SHORT).show();
                    },now.get(Calendar.HOUR_OF_DAY),now.get(Calendar.MINUTE),true).show();
                },now.get(Calendar.YEAR),now.get(Calendar.MONTH),now.get(Calendar.DAY_OF_MONTH)).show();
            }).show();
    }

    private void scheduleReminder(String title,long when){
        int id=(int)(when%Integer.MAX_VALUE);
        Intent intent=new Intent(this,ReminderReceiver.class);intent.putExtra("title",title);intent.putExtra("notification_id",id);
        PendingIntent pending=PendingIntent.getBroadcast(this,id,intent,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        AlarmManager alarms=(AlarmManager)getSystemService(ALARM_SERVICE);
        if(alarms!=null)alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,pending);
        if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},702);
        }
    }
    private void showMine(){
        LinearLayout pageShell=beginScrollablePage();
        heading("MY DANDAN","我的蛋蛋","人格、记忆、隐私与应用设置。");
        LinearLayout personality=column();personality.setPadding(dp(18),dp(14),dp(18),dp(14));
        android.graphics.drawable.GradientDrawable personalityBg=new android.graphics.drawable.GradientDrawable();personalityBg.setColor(Color.WHITE);personalityBg.setCornerRadius(dp(20));personality.setBackground(personalityBg);
        TextView personalityTitle=text("性格",16,ink,true);personality.addView(personalityTitle);
        TextView traits=text("温暖  ·  聪明  ·  俏皮  ·  有主见  ·  尊重边界",13,purple,true);traits.setPadding(0,dp(7),0,dp(3));personality.addView(traits);
        TextView personalityNote=text("会认真倾听，也会独立思考；主动提供建议，但不会擅自替你做决定。",12,muted,false);personalityNote.setPadding(0,dp(4),0,0);personality.addView(personalityNote);
        LinearLayout.LayoutParams personalityParams=lp(-1,-2);personalityParams.setMargins(dp(18),dp(4),dp(18),dp(8));body.addView(personality,personalityParams);
        LinearLayout panel=column();panel.setPadding(dp(16),dp(14),dp(16),dp(14));
        android.graphics.drawable.GradientDrawable shape=new android.graphics.drawable.GradientDrawable();shape.setColor(Color.WHITE);shape.setCornerRadius(dp(18));panel.setBackground(shape);
        TextView title=text("我们的记忆",16,ink,true);panel.addView(title);
        TextView desc=text("重要的共同经历可以保存在本机；你可以随时编辑或删除。",12,muted,false);desc.setPadding(0,dp(5),0,dp(8));panel.addView(desc);
        JSONArray memories=loadMemories();
        TextView memorySummary=text(memories.length()==0?"还没有保存长期记忆":"已保存 "+memories.length()+" 条记忆 · 点此查看和管理",13,muted,false);
        memorySummary.setPadding(0,dp(8),0,dp(10));panel.addView(memorySummary);
        memorySummary.setOnClickListener(v->showMemoryList());
        Button add=new Button(this);add.setText("＋ 添加一条记忆");panel.addView(add,lp(-1,46));add.setOnClickListener(v->editMemory(-1));
        LinearLayout.LayoutParams p=lp(-1,-2);p.setMargins(dp(18),dp(8),dp(18),dp(8));body.addView(panel,p);
        card("应用锁","生物识别优先，独立 APP 密码备用。",getSharedPreferences("dandan_state",MODE_PRIVATE).getBoolean("app_lock",false)?"已开启 · 点击管理":"未开启 · 点击设置",()->showLockSettings());
        card("备份与恢复","使用独立密码加密导出或恢复本地资料。","支持聊天、记忆和提醒",()->showBackupMenu());
        card("隐私与安全","聊天、记忆和提醒保存在本机加密存储中。","服务器接口不再要求访问码；请勿公开分享服务地址",null);
        endScrollablePage(pageShell);
    }

    private JSONArray loadMemories(){
        try{return new JSONArray(SecureStore.get(this,"memory_items","[]"));}
        catch(Exception e){return new JSONArray();}
    }
    private void saveMemories(JSONArray items){
        SecureStore.put(this,"memory_items",items.toString());
    }
    private void showMemoryList(){
        JSONArray items=loadMemories();
        if(items.length()==0){Toast.makeText(this,"还没有保存的长期记忆。",Toast.LENGTH_SHORT).show();return;}
        String[] labels=new String[items.length()];
        for(int i=0;i<items.length();i++){JSONObject item=items.optJSONObject(i);labels[i]=item==null?"未命名":item.optString("title","未命名");}
        new AlertDialog.Builder(this).setTitle("长期记忆").setItems(labels,(d,which)->showMemoryActions(which)).show();
    }

    private void showMemoryActions(int index){
        new AlertDialog.Builder(this).setTitle("记忆管理").setItems(new String[]{"编辑","删除"},(d,which)->{
            if(which==0)editMemory(index);
            else new AlertDialog.Builder(this).setMessage("确定删除这条记忆吗？").setNegativeButton("取消",null).setPositiveButton("删除",(x,y)->{
                JSONArray items=loadMemories();JSONArray updated=new JSONArray();
                for(int i=0;i<items.length();i++)if(i!=index)updated.put(items.opt(i));
                saveMemories(updated);render();
            }).show();
        }).show();
    }
    private void editMemory(int index){
        JSONArray items=loadMemories();JSONObject existing=index>=0?items.optJSONObject(index):null;
        LinearLayout form=column();form.setPadding(dp(16),dp(8),dp(16),0);
        EditText title=new EditText(this);title.setSingleLine(true);title.setHint("标题");if(existing!=null)title.setText(existing.optString("title"));form.addView(title);
        EditText content=new EditText(this);content.setHint("记忆内容");content.setMinLines(3);if(existing!=null)content.setText(existing.optString("content"));form.addView(content);
        new AlertDialog.Builder(this).setTitle(index>=0?"编辑记忆":"添加记忆").setView(form)
            .setNegativeButton("取消",null).setPositiveButton("保存",(d,w)->{
                String t=title.getText().toString().trim(),c=content.getText().toString().trim();
                if(t.isEmpty()||c.isEmpty()){Toast.makeText(this,"标题和内容都要填写。",Toast.LENGTH_SHORT).show();return;}
                JSONObject item=new JSONObject();try{item.put("title",t);item.put("content",c);item.put("updatedAt",System.currentTimeMillis());}catch(Exception ignored){}
                try{if(index>=0)items.put(index,item);else items.put(item);}catch(Exception ignored){}
                saveMemories(items);render();
            }).show();
    }
    
    private void showBackupMenu(){
        new AlertDialog.Builder(this).setTitle("备份与恢复").setItems(new String[]{"导出加密备份","从备份恢复"},(d,which)->{
            if(which==0)askBackupPassword(true);
            else new AlertDialog.Builder(this).setTitle("恢复备份").setMessage("恢复会覆盖本机当前的聊天记录、记忆和提醒。建议先导出当前数据备份。")
                .setNegativeButton("取消",null).setPositiveButton("继续",(x,y)->askBackupPassword(false)).show();
        }).show();
    }

    private void askBackupPassword(boolean exporting){
        EditText password=new EditText(this);password.setSingleLine(true);password.setHint("备份密码（至少 8 位）");
        password.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        new AlertDialog.Builder(this).setTitle(exporting?"加密备份":"解密备份").setMessage("这个密码不会上传给任何服务，请自行妥善保存。备份包含聊天、记忆和提醒；访问码不会备份，恢复后需重新输入。")
            .setView(password).setNegativeButton("取消",null).setPositiveButton("继续",(d,w)->{
                String value=password.getText().toString();
                if(value.length()<8){Toast.makeText(this,"密码至少需要 8 位。",Toast.LENGTH_SHORT).show();return;}
                pendingBackupPassword=value;
                Intent intent=new Intent(exporting?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);intent.setType("application/octet-stream");
                if(exporting)intent.putExtra(Intent.EXTRA_TITLE,"dandan-backup.ddbackup");
                startActivityForResult(intent,exporting?REQ_EXPORT_BACKUP:REQ_IMPORT_BACKUP);
            }).show();
    }

    private boolean isAppLockEnabled(){
        return getSharedPreferences("dandan_state",MODE_PRIVATE).getBoolean("app_lock",false);
    }

    private void showLockSettings(){
        if(isAppLockEnabled()){
            EditText password=new EditText(this);password.setSingleLine(true);password.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);password.setHint("输入 APP 密码以关闭应用锁");
            new AlertDialog.Builder(this).setTitle("关闭应用锁").setView(password).setNegativeButton("取消",null)
                .setPositiveButton("关闭",(d,w)->{
                    if(PasswordVault.verify(this,password.getText().toString())){
                        getSharedPreferences("dandan_state",MODE_PRIVATE).edit().putBoolean("app_lock",false).apply();appUnlocked=true;render();
                    }else Toast.makeText(this,"密码不正确。",Toast.LENGTH_SHORT).show();
                }).show();
        }else showSetAppPassword();
    }

    private void showSetAppPassword(){
        LinearLayout form=column();form.setPadding(dp(18),dp(8),dp(18),0);
        EditText first=new EditText(this);first.setSingleLine(true);first.setHint("设置 APP 密码（至少 8 位）");first.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);form.addView(first);
        EditText second=new EditText(this);second.setSingleLine(true);second.setHint("再次输入密码");second.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);form.addView(second);
        new AlertDialog.Builder(this).setTitle("设置应用锁").setMessage("可用手机生物识别快速解锁，APP 密码作为备用。").setView(form)
            .setNegativeButton("取消",null).setPositiveButton("保存并开启",(d,w)->{
                String a=first.getText().toString(),b=second.getText().toString();
                if(a.length()<8||!a.equals(b)){Toast.makeText(this,"请确认两次密码一致，且至少 8 位。",Toast.LENGTH_LONG).show();return;}
                try{PasswordVault.set(this,a);getSharedPreferences("dandan_state",MODE_PRIVATE).edit().putBoolean("app_lock",true).apply();appUnlocked=true;render();}
                catch(Exception e){Toast.makeText(this,"密码保存失败，请重试。",Toast.LENGTH_LONG).show();}
            }).show();
    }

    private void authenticateAppLock(){
        if(authShowing||appUnlocked||!isAppLockEnabled())return;
        authShowing=true;
        if(!PasswordVault.hasPassword(this)){authShowing=false;showSetAppPassword();return;}
        BiometricManager manager=BiometricManager.from(this);
        if(manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)!=BiometricManager.BIOMETRIC_SUCCESS){
            authShowing=false;showPasswordUnlockDialog();return;
        }
        BiometricPrompt prompt=new BiometricPrompt(this,ContextCompat.getMainExecutor(this),new BiometricPrompt.AuthenticationCallback(){
            @Override public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result){
                authShowing=false;appUnlocked=true;
            }
            @Override public void onAuthenticationError(int code,CharSequence message){
                authShowing=false;showPasswordUnlockDialog();
            }
        });
        BiometricPrompt.PromptInfo info=new BiometricPrompt.PromptInfo.Builder()
            .setTitle("解锁蛋蛋").setSubtitle("验证身份后继续使用")
            .setNegativeButtonText("使用 APP 密码").build();
        prompt.authenticate(info);
    }

    private void showPasswordUnlockDialog(){
        EditText password=new EditText(this);password.setSingleLine(true);password.setHint("输入 APP 密码");
        password.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        new AlertDialog.Builder(this).setTitle("解锁蛋蛋").setMessage("请使用备用 APP 密码验证身份。")
            .setView(password).setCancelable(false).setPositiveButton("解锁",(d,w)->{
                if(PasswordVault.verify(this,password.getText().toString()))appUnlocked=true;
                else{
                    Toast.makeText(this,"密码不正确，应用仍处于锁定状态。",Toast.LENGTH_LONG).show();
                    showPasswordUnlockDialog();
                }
            }).show();
    }

    @Override protected void onResume(){
        super.onResume();
        if(isAppLockEnabled()&&!appUnlocked)authenticateAppLock();
    }

    @Override protected void onPause(){
        if(isAppLockEnabled())appUnlocked=false;
        super.onPause();
    }

    private static class Mascot extends View {
        private final Paint p=new Paint(3);
        Mascot(Activity a){super(a);setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);float w=getWidth(),h=getHeight();c.save();c.translate(w/2f,h/2f);
            p.setShadowLayer(18,0,9,0x1C8D78B8);p.setShader(new LinearGradient(-85,-100,80,110,0xFFFFFEFC,0xFFF0E9E4,Shader.TileMode.CLAMP));
            RectF egg=new RectF(-86,-112,86,112);c.drawOval(egg,p);p.clearShadowLayer();p.setShader(null);
            p.setColor(0xFFFFB8C7);c.drawCircle(-48,10,12,p);c.drawCircle(48,10,12,p);
            p.setColor(0xFFB9A6E8);c.drawOval(new RectF(-48,-28,-14,16),p);c.drawOval(new RectF(14,-28,48,16),p);
            p.setColor(Color.WHITE);c.drawCircle(-34,-17,6,p);c.drawCircle(28,-17,6,p);
            p.setColor(0xFFE98FA8);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(4);p.setStrokeCap(Paint.Cap.ROUND);
            Path smile=new Path();smile.moveTo(-10,38);smile.quadTo(0,49,10,38);c.drawPath(smile,p);p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFF4EDE8);c.drawRoundRect(new RectF(-112,62,-86,100),13,13,p);c.drawRoundRect(new RectF(86,62,112,100),13,13,p);
            c.restore();
        }
    }
}
