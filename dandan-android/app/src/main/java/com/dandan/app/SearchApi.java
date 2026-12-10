package com.dandan.app;

import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

final class SearchApi {
    interface Callback { void onSuccess(String reply, JSONArray citations); void onError(String message); }

    static void search(String accessCode,String query,Callback callback){
        HttpURLConnection connection=null;
        try{
            connection=(HttpURLConnection)new URL(ChatApi.BASE_URL+"/v1/search").openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(90000);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type","application/json; charset=utf-8");
            connection.setRequestProperty("Authorization","Bearer "+accessCode);
            JSONObject body=new JSONObject();body.put("message",query);
            try(OutputStream out=connection.getOutputStream()){out.write(body.toString().getBytes(StandardCharsets.UTF_8));}
            int status=connection.getResponseCode();
            InputStream stream=status>=200&&status<300?connection.getInputStream():connection.getErrorStream();
            StringBuilder raw=new StringBuilder();
            if(stream!=null)try(BufferedReader reader=new BufferedReader(new InputStreamReader(stream,StandardCharsets.UTF_8))){String line;while((line=reader.readLine())!=null)raw.append(line);}
            JSONObject result=new JSONObject(raw.toString());
            if(status>=200&&status<300)callback.onSuccess(result.optString("reply",""),result.optJSONArray("citations")==null?new JSONArray():result.optJSONArray("citations"));
            else callback.onError(result.optString("error","搜索失败（HTTP "+status+"）。"));
        }catch(Exception e){callback.onError("暂时无法连接搜索服务，请稍后重试。");}
        finally{if(connection!=null)connection.disconnect();}
    }
    private SearchApi(){}
}
