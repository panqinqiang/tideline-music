package org.tideline.player;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.webkit.*;
import android.view.View;
import android.graphics.Color;
import org.json.*;
import java.util.*;
import java.io.*;
import java.net.*;
import java.util.concurrent.*;

public class Main extends Activity {
    private WebView page;
    private final ExecutorService worker = Executors.newFixedThreadPool(3);
    private static final String HOME = "https://tideline.invalid/";
    private static final int PICK = 11;

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        page = new WebView(this);
        setContentView(page);
        if(android.os.Build.VERSION.SDK_INT>=30) getWindow().setDecorFitsSystemWindows(true);
        page.setOnApplyWindowInsetsListener((v,insets)->{
            v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());
            return insets.consumeSystemWindowInsets();
        });
        WebSettings settings=page.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        page.addJavascriptInterface(new Library(),"Library");
        page.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return true;}
            @Override public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest request){
                Uri uri=request.getUrl();
                if(!"tideline.invalid".equals(uri.getHost()))return null;
                String path=uri.getPath();
                try{
                    if("/".equals(path)) return new WebResourceResponse("text/html","utf-8",getAssets().open("index.html"));
                    if("/sample.wav".equals(path))return new WebResourceResponse("audio/wav",null,getAssets().open("sample.wav"));
                    if(path!=null && path.matches("/local/[a-f0-9-]{36}")){
                        String id=path.substring(7),saved=getPreferences(0).getString(id,null);
                        if(saved!=null){
                            Uri source=Uri.parse(saved);
                            return new WebResourceResponse(getContentResolver().getType(source),null,getContentResolver().openInputStream(source));
                        }
                    }
                }catch(Exception ignored){}
                return new WebResourceResponse("text/plain","utf-8",404,"Not found",Collections.emptyMap(),new ByteArrayInputStream(new byte[0]));
            }
        });
        page.loadUrl(HOME);
    }
    private void emit(String name,JSONObject detail){
        runOnUiThread(()->{if(!isDestroyed())page.evaluateJavascript("window.dispatchEvent(new CustomEvent("+JSONObject.quote(name)+",{detail:"+detail.toString()+"}))",null);});
    }
    public class Library {
        @JavascriptInterface public void pick(){runOnUiThread(()->{
            Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("audio/*").addCategory(Intent.CATEGORY_OPENABLE);
            i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);
            try{startActivityForResult(i,PICK);}catch(Exception e){notice("无法打开系统文件选择器");}
        });}
        @JavascriptInterface public void search(String term,int request,int pageNumber){
            if(term.trim().isEmpty()||term.length()>200||pageNumber<1||pageNumber>20)return;
            worker.execute(()->{
                JSONObject result=new JSONObject();HttpURLConnection conn=null;
                try{
                    result.put("request",request);
                    URL url=new URL("https://api.openverse.org/v1/audio/?page_size=18&q="+URLEncoder.encode(term,"UTF-8")+"&page="+pageNumber);
                    conn=(HttpURLConnection)url.openConnection();conn.setConnectTimeout(12000);conn.setReadTimeout(18000);
                    conn.setRequestProperty("User-Agent","TidelineMusic/1.0 (github.com/panqinqiang/tideline-music)");
                    try(InputStream in=conn.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
                        byte[] buf=new byte[8192];int n;
                        while((n=in.read(buf))!=-1){if(out.size()>4000000)throw new IOException();out.write(buf,0,n);}
                        JSONObject data=new JSONObject(out.toString("UTF-8"));result.put("items",data.getJSONArray("results"));result.put("more",pageNumber<data.optInt("page_count"));
                    }
                }catch(Exception e){try{result.put("error","曲库暂时连接不上，请重试或播放本地歌曲。");}catch(Exception ignored){}}
                finally{if(conn!=null)conn.disconnect();}emit("catalog",result);
            });
        }
    }
    private void notice(String message){try{emit("notice",new JSONObject().put("text",message));}catch(Exception ignored){}}
    @Override protected void onActivityResult(int req,int res,Intent intent){
        super.onActivityResult(req,res,intent);if(req!=PICK||res!=RESULT_OK||intent==null)return;
        ArrayList<Uri> files=new ArrayList<>();
        if(intent.getClipData()!=null)for(int i=0;i<intent.getClipData().getItemCount();i++)files.add(intent.getClipData().getItemAt(i).getUri());
        else if(intent.getData()!=null)files.add(intent.getData());
        worker.execute(()->{
            for(Uri u:files)try{
                getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION);
                String name="本地歌曲";
                try(Cursor c=getContentResolver().query(u,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){if(c!=null&&c.moveToFirst())name=c.getString(0);}
                String id=UUID.nameUUIDFromBytes(u.toString().getBytes("UTF-8")).toString();
                getPreferences(0).edit().putString(id,u.toString()).apply();
                emit("imported",new JSONObject().put("title",name).put("artist","本地音乐").put("url",HOME+"local/"+id));
            }catch(Exception e){notice("有文件无法读取，请从系统文件选择器重新添加。");}
        });
    }
    @Override protected void onDestroy(){worker.shutdownNow();page.removeJavascriptInterface("Library");page.destroy();super.onDestroy();}
}
