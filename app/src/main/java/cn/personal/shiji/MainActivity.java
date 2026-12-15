package cn.personal.shiji;

import android.Manifest;
import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.webkit.*;
import android.widget.Toast;
import org.json.JSONObject;
import java.io.*;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    private WebView web;
    private static final String HOME="file:///android_asset/index.html";
    private static final int OPEN=101, SAVE=102, NOTIFY=103;
    private String pendingKind="", pendingText=null;
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.rgb(247,246,240));
        getWindow().setNavigationBarColor(Color.rgb(255,254,249));
        getWindow().getDecorView().setSystemUiVisibility(android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        web=new WebView(this);
        web.setBackgroundColor(Color.rgb(247,246,240));
        setContentView(web);
        WebSettings settings=web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(false);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setAllowFileAccessFromFileURLs(false);
        settings.setAllowUniversalAccessFromFileURLs(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setSupportMultipleWindows(false);
        settings.setBlockNetworkLoads(true);
        web.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest r){return !HOME.equals(r.getUrl().toString());}
            @Override public boolean shouldOverrideUrlLoading(WebView view,String url){return !HOME.equals(url);}
        });
        web.setWebChromeClient(new WebChromeClient(){
            @Override public boolean onJsConfirm(WebView view,String url,String message,JsResult result) {
                new android.app.AlertDialog.Builder(MainActivity.this).setMessage(message).setPositiveButton("确认",(d,w)->result.confirm()).setNegativeButton("取消",(d,w)->result.cancel()).setOnCancelListener(d->result.cancel()).show();
                return true;
            }
        });
        web.addJavascriptInterface(new Bridge(),"Shiji");
        ReminderReceiver.createChannel(this);
        web.loadUrl(HOME);
        ReminderReceiver.schedule(this);
    }
    @Override public void onResume(){
        super.onResume();
        if(web!=null)web.evaluateJavascript("window.onAppResume && window.onAppResume()",null);
        ReminderReceiver.schedule(this);
    }
    @Override public void onBackPressed(){
        if(web!=null)web.evaluateJavascript("window.onNativeBack ? window.onNativeBack() : true", value->{if("true".equals(value))finish();});
        else super.onBackPressed();
    }
    private void message(String text){runOnUiThread(()->Toast.makeText(this,text,Toast.LENGTH_LONG).show());}
    private void permission(boolean test){
        if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},NOTIFY);
            if(test)message("授权通知后，请再点一次测试通知。");
        }else if(test){ReminderReceiver.test(this);}else{ReminderReceiver.schedule(this);}
    }
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results){
        super.onRequestPermissionsResult(code,permissions,results);
        if(code==NOTIFY){ReminderReceiver.schedule(this);if(results.length==0||results[0]!=PackageManager.PERMISSION_GRANTED)message("通知权限未开启，可以在系统设置中打开。");}
    }
    public class Bridge {
        @JavascriptInterface public String load(){return ReminderReceiver.prefs(MainActivity.this).getString("state","");}
        @JavascriptInterface public String save(String data){
            try{new JSONObject(data);boolean ok=ReminderReceiver.prefs(MainActivity.this).edit().putString("state",data).commit();if(ok)runOnUiThread(()->ReminderReceiver.schedule(MainActivity.this));return ok?"ok":"error";}catch(Exception ex){return "error";}
        }
        @JavascriptInterface public void resetNotificationWatermark(){ReminderReceiver.prefs(MainActivity.this).edit().remove("lastDueNotification").commit();}
        @JavascriptInterface public void requestNotifications(){runOnUiThread(()->permission(false));}
        @JavascriptInterface public void testNotification(){runOnUiThread(()->permission(true));}
        @JavascriptInterface public void copy(String s){runOnUiThread(()->{android.content.ClipboardManager cm=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);cm.setPrimaryClip(ClipData.newPlainText("拾记",s));});}
        @JavascriptInterface public void pickFile(String kind){runOnUiThread(()->{
            if(!kind.equals("text")&&!kind.equals("backup"))return;
            pendingKind=kind;Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("*/*");try{startActivityForResult(i,OPEN);}catch(Exception ex){message("无法打开文件选择器");}
        });}
        @JavascriptInterface public void exportFile(String name,String text,String mime){runOnUiThread(()->{
            pendingText=text;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType(mime);i.putExtra(Intent.EXTRA_TITLE,name);try{startActivityForResult(i,SAVE);}catch(Exception ex){pendingText=null;message("无法打开保存位置");}
        });}
    }
    @Override protected void onActivityResult(int code,int result,Intent data){
        super.onActivityResult(code,result,data);
        if(result!=RESULT_OK||data==null||data.getData()==null){if(code==SAVE)pendingText=null;return;}
        Uri uri=data.getData();
        if(code==OPEN){
            final String kind=pendingKind;
            new Thread(()->{
                try(InputStream in=getContentResolver().openInputStream(uri);ByteArrayOutputStream out=new ByteArrayOutputStream()){
                    if(in==null)throw new IOException("无法读取文件");
                    byte[] buf=new byte[8192];int n;
                    while((n=in.read(buf))!=-1){out.write(buf,0,n);if(out.size()>20*1024*1024)throw new IOException("文件超过20MB");}
                    String text=new String(out.toByteArray(),StandardCharsets.UTF_8);if(text.startsWith("\uFEFF"))text=text.substring(1);
                    String name="导入材料";
                    try(Cursor c=getContentResolver().query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){if(c!=null&&c.moveToFirst())name=c.getString(0);}
                    String call="window.onNativeFile("+JSONObject.quote(kind)+","+JSONObject.quote(text)+","+JSONObject.quote(name)+")";
                    runOnUiThread(()->web.evaluateJavascript(call,null));
                }catch(Exception ex){message("读取失败："+ex.getMessage());}
            }).start();
        }else if(code==SAVE){
            final String text=pendingText;pendingText=null;if(text==null){message("保存内容已失效，请重新导出。");return;}
            new Thread(()->{try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){if(out==null)throw new IOException("无法写入文件");out.write(text.getBytes(StandardCharsets.UTF_8));message("文件已保存");}catch(Exception ex){message("保存失败："+ex.getMessage());}}).start();
        }
    }
    @Override protected void onDestroy(){if(web!=null){web.removeJavascriptInterface("Shiji");web.destroy();web=null;}super.onDestroy();}
}
