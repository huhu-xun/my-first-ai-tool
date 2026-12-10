package com.dandan.app;

import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

final class DocumentApi {
    static void analyze(String accessCode,String question,String history,String name,String mimeType,String base64,ChatApi.Callback callback){
        HttpURLConnection connection=null;
        try{
            connection=(HttpURLConnection)new URL(ChatApi.BASE_URL+"/v1/document").openConnection();
            connection.setRequestMethod("POST");connection.setConnectTimeout(20000);connection.setReadTimeout(120000);connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type","application/json; charset=utf-8");
            connection.setRequestProperty("Authorization","Bearer "+accessCode);
            JSONObject document=new JSONObject();document.put("displayName",name);document.put("mimeType",mimeType);document.put("data",base64);
            JSONObject body=new JSONObject();body.put("message",question);body.put("history",history==null?"":history);body.put("document",document);
            try(OutputStream out=connection.getOutputStream()){out.write(body.toString().getBytes(StandardCharsets.UTF_8));}
            int status=connection.getResponseCode();
            InputStream stream=status>=200&&status<300?connection.getInputStream():connection.getErrorStream();
            StringBuilder raw=new StringBuilder();
            if(stream!=null)try(BufferedReader reader=new BufferedReader(new InputStreamReader(stream,StandardCharsets.UTF_8))){String line;while((line=reader.readLine())!=null)raw.append(line);}
            JSONObject result=new JSONObject(raw.toString());
            if(status>=200&&status<300)callback.onSuccess(result.optString("reply",""));
            else callback.onError(result.optString("error","文档分析失败（HTTP "+status+"）。"));
        }catch(Exception e){callback.onError("文档上传或分析失败，请检查网络后重试。");}
        finally{if(connection!=null)connection.disconnect();}
    }
    private DocumentApi(){}
}
