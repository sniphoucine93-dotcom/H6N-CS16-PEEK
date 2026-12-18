package com.h6n.licenseadmin;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;

public class MainActivity extends Activity {
 private static final String BASE="https://geacvpcvmdldrljtaatm.supabase.co";
 private static final String API_KEY="sb_publishable_ztSB8Btf1S3NQQwE_Lfldw_9er4GY5V";
 private final ExecutorService worker=Executors.newSingleThreadExecutor();
 private String accessToken="";
 private LinearLayout root,list;
 private EditText email,password;
 private TextView message,summary;
 private String selectedApp="";
 private JSONArray apps=new JSONArray();

 @Override public void onCreate(Bundle b){super.onCreate(b);showLogin();}
 private int dp(float n){return (int)(n*getResources().getDisplayMetrics().density);}
 private TextView txt(String s,int size,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(Color.WHITE);if(bold)t.setTypeface(null,Typeface.BOLD);t.setPadding(dp(4),dp(8),dp(4),dp(8));return t;}
 private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(dp(16),dp(16),dp(16),dp(16));l.setBackgroundColor(Color.rgb(10,18,32));return l;}
 private EditText field(String hint,boolean secret){EditText e=new EditText(this);e.setSingleLine(true);e.setHint(hint);e.setTextColor(-1);e.setHintTextColor(Color.LTGRAY);if(secret)e.setInputType(129);return e;}
 private Button btn(String s,int color,Runnable r){Button b=new Button(this);b.setText(s);b.setTextColor(-1);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(color));b.setOnClickListener(v->r.run());return b;}
 private void showLogin(){
  root=col();root.setGravity(Gravity.CENTER_VERTICAL);root.addView(txt("H6N LICENSE",30,true));root.addView(txt("إدارة مركزية لتراخيص جميع تطبيقات H6N",16,false));
  email=field("البريد الإلكتروني",false);email.setInputType(33);root.addView(email);password=field("كلمة المرور",true);root.addView(password);
  message=txt("",14,false);root.addView(message);root.addView(btn("تسجيل الدخول",Color.rgb(35,110,180),this::login));setContentView(root);
 }
 private void login(){String m=email.getText().toString().trim(),p=password.getText().toString();if(m.isEmpty()||p.isEmpty()){message.setText("أدخل البريد وكلمة المرور");return;}message.setText("جارٍ تسجيل الدخول...");
  worker.execute(()->{try{JSONObject r=request("POST","/auth/v1/token?grant_type=password",new JSONObject().put("email",m).put("password",p).toString(),null);accessToken=r.getString("access_token");runOnUiThread(this::dashboard);}catch(Exception e){runOnUiThread(()->message.setText("تعذر الدخول: "+e.getMessage()));}});
 }
 private void dashboard(){
  root=col();root.addView(txt("H6N LICENSE",27,true));root.addView(txt("لوحة إدارة التطبيقات",15,false));
  summary=txt("تحميل التطبيقات...",14,false);root.addView(summary);
  root.addView(btn("＋ إضافة تطبيق",Color.rgb(35,110,130),this::addApp));
  root.addView(btn("تحديث التطبيقات",Color.rgb(35,90,155),this::loadApps));
  root.addView(btn("تسجيل الخروج",Color.rgb(85,95,110),()->{accessToken="";showLogin();}));
  message=txt("",13,false);root.addView(message);
  ScrollView sc=new ScrollView(this);list=new LinearLayout(this);list.setOrientation(1);sc.addView(list);root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));setContentView(root);loadApps();
 }
 private void loadApps(){message.setText("جارٍ تحميل التطبيقات...");worker.execute(()->{try{JSONObject r=request("POST","/functions/v1/h6n-license-admin",new JSONObject().put("action","list_apps").toString(),accessToken);JSONArray a=r.optJSONArray("apps");if(a==null)a=new JSONArray();JSONArray aa=a;runOnUiThread(()->renderApps(aa));}catch(Exception e){runOnUiThread(()->message.setText("خطأ: "+e.getMessage()));}});}
 private void renderApps(JSONArray a){apps=a;list.removeAllViews();int enabled=0;for(int i=0;i<a.length();i++){JSONObject app=a.optJSONObject(i);if(app==null)continue;if(app.optBoolean("enabled"))enabled++;
  LinearLayout card=col();card.setPadding(dp(12),dp(8),dp(12),dp(8));card.setBackgroundColor(Color.rgb(22,34,52));
  String id=app.optString("app_id");card.addView(txt(app.optString("name"),18,true));card.addView(txt("المعرّف: "+id+"\nالحالة: "+app.optString("lifecycle")+" | "+(app.optBoolean("enabled")?"مفعّل":"متوقف"),13,false));
  LinearLayout row=new LinearLayout(this);row.setOrientation(0);row.addView(btn("الأجهزة",Color.rgb(35,100,160),()->loadDevices(id)),new LinearLayout.LayoutParams(0,-2,1));
  row.addView(btn(app.optBoolean("enabled")?"إيقاف التطبيق":"تشغيل التطبيق",app.optBoolean("enabled")?Color.rgb(150,75,45):Color.rgb(35,125,80),()->setApp(id,!app.optBoolean("enabled"))),new LinearLayout.LayoutParams(0,-2,1));card.addView(row);list.addView(card);View gap=new View(this);list.addView(gap,new LinearLayout.LayoutParams(1,dp(8)));
 }summary.setText("عدد التطبيقات: "+a.length()+" | المفعّلة: "+enabled);message.setText("اختر تطبيقًا لعرض أجهزته");}
 private void loadDevices(String app){selectedApp=app;message.setText("جارٍ تحميل الأجهزة...");worker.execute(()->{try{JSONObject r=request("POST","/functions/v1/h6n-license-admin",new JSONObject().put("action","list_devices").put("app_id",app).toString(),accessToken);JSONArray d=r.optJSONArray("devices");if(d==null)d=new JSONArray();JSONArray dd=d;runOnUiThread(()->renderDevices(app,dd));}catch(Exception e){runOnUiThread(()->message.setText("خطأ: "+e.getMessage()));}});}
 private void renderDevices(String app,JSONArray devices){list.removeAllViews();list.addView(txt("أجهزة التطبيق: "+app,19,true));int active=0,pending=0,blocked=0;for(int i=0;i<devices.length();i++){JSONObject d=devices.optJSONObject(i);if(d==null)continue;String st=d.optString("status");if(st.equals("active"))active++;if(st.equals("pending"))pending++;if(st.equals("blocked"))blocked++;
  LinearLayout card=col();card.setPadding(dp(10),dp(6),dp(10),dp(6));card.setBackgroundColor(Color.rgb(22,34,52));card.addView(txt(d.optString("device_label","Android device"),16,true));card.addView(txt("الحالة: "+st+"\nآخر اتصال: "+d.optString("last_seen","—")+"\nالمعرّف: "+d.optString("device_id"),11,false));
  LinearLayout actions=new LinearLayout(this);actions.setOrientation(0);JSONObject dev=d;
  actions.addView(btn("تفعيل",Color.rgb(30,125,80),()->setDevice(dev,"active")),new LinearLayout.LayoutParams(0,-2,1));
  actions.addView(btn("حظر",Color.rgb(155,55,65),()->setDevice(dev,"blocked")),new LinearLayout.LayoutParams(0,-2,1));
  actions.addView(btn("انتظار",Color.rgb(90,100,120),()->setDevice(dev,"pending")),new LinearLayout.LayoutParams(0,-2,1));card.addView(actions);list.addView(card);View gap=new View(this);list.addView(gap,new LinearLayout.LayoutParams(1,dp(7)));
 }list.addView(btn("العودة إلى التطبيقات",Color.rgb(35,90,155),this::loadApps));message.setText("التثبيتات: "+devices.length()+" | مفعّل: "+active+" | انتظار: "+pending+" | محظور: "+blocked);}
 private void setDevice(JSONObject d,String status){message.setText("جارٍ حفظ التغيير...");worker.execute(()->{try{request("POST","/functions/v1/h6n-license-admin",new JSONObject().put("action","set_status").put("id",d.optString("id")).put("status",status).toString(),accessToken);runOnUiThread(()->loadDevices(selectedApp));}catch(Exception e){runOnUiThread(()->message.setText("فشل: "+e.getMessage()));}});}
 private void setApp(String id,boolean enabled){worker.execute(()->{try{request("POST","/functions/v1/h6n-license-admin",new JSONObject().put("action","set_app").put("app_id",id).put("enabled",enabled).toString(),accessToken);runOnUiThread(this::loadApps);}catch(Exception e){runOnUiThread(()->message.setText("فشل: "+e.getMessage()));}});}
 private void addApp(){LinearLayout box=new LinearLayout(this);box.setPadding(dp(12),0,dp(12),0);box.setOrientation(1);EditText id=field("معرّف إنجليزي مثل my-app",false),name=field("اسم التطبيق",false),pkg=field("Package name (اختياري)",false);box.addView(id);box.addView(name);box.addView(pkg);new AlertDialog.Builder(this).setTitle("إضافة تطبيق جديد").setView(box).setNegativeButton("إلغاء",null).setPositiveButton("إضافة",(dialog,w)->{worker.execute(()->{try{JSONObject b=new JSONObject().put("action","add_app").put("app_id",id.getText().toString().trim()).put("name",name.getText().toString().trim()).put("package_name",pkg.getText().toString().trim());request("POST","/functions/v1/h6n-license-admin",b.toString(),accessToken);runOnUiThread(this::loadApps);}catch(Exception e){runOnUiThread(()->message.setText("تعذر الإضافة: "+e.getMessage()));}});}).show();}
 private JSONObject request(String method,String path,String body,String token)throws Exception{HttpURLConnection c=(HttpURLConnection)new URL(BASE+path).openConnection();c.setRequestMethod(method);c.setConnectTimeout(20000);c.setReadTimeout(20000);c.setRequestProperty("apikey",API_KEY);c.setRequestProperty("Content-Type","application/json");if(token!=null)c.setRequestProperty("Authorization","Bearer "+token);if(body!=null){c.setDoOutput(true);try(OutputStream o=c.getOutputStream()){o.write(body.getBytes(StandardCharsets.UTF_8));}}int code=c.getResponseCode();InputStream in=code>=400?c.getErrorStream():c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream();if(in!=null){byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);}String s=out.toString("UTF-8");c.disconnect();if(code<200||code>=300)throw new Exception("HTTP "+code+" "+s);return new JSONObject(s);}
 @Override protected void onDestroy(){super.onDestroy();worker.shutdown();}
}