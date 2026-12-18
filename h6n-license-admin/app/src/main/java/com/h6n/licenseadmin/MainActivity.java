package com.h6n.licenseadmin;

import android.app.Activity;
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
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final String BASE = "https://geacvpcvmdldrljtaatm.supabase.co";
    // Publishable key only. Never place a service_role/secret key in an Android app.
    private static final String API_KEY = "sb_publishable_ztSB8Btf1S3NQQwE_Lfldw_9er4GY5V";
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private String accessToken = "";
    private LinearLayout root, list;
    private EditText email, password;
    private TextView message, totals;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        showLogin();
    }

    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density); }
    private TextView text(String value, int size, boolean bold) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(size);
        t.setTextColor(Color.WHITE); if (bold) t.setTypeface(null, Typeface.BOLD);
        t.setPadding(dp(4), dp(8), dp(4), dp(8)); return t;
    }
    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(18),dp(18),dp(18),dp(18)); l.setBackgroundColor(Color.rgb(11,18,32)); return l;
    }
    private EditText field(String hint, boolean secret) {
        EditText e = new EditText(this); e.setSingleLine(true); e.setHint(hint);
        e.setTextColor(Color.WHITE); e.setHintTextColor(Color.LTGRAY);
        e.setPadding(dp(12),dp(10),dp(12),dp(10));
        e.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(90,125,170)));
        if(secret) e.setInputType(129); return e;
    }
    private Button button(String label, int color, Runnable action) {
        Button b = new Button(this); b.setText(label); b.setTextColor(Color.WHITE);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(color));
        b.setOnClickListener(v -> action.run()); return b;
    }
    private void showLogin() {
        root = column(); root.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(text("H6N LICENSE",28,true));
        root.addView(text("إدارة تراخيص أجهزة CS16",16,false));
        email = field("البريد الإلكتروني",false); email.setInputType(33); root.addView(email);
        password = field("كلمة المرور",true); root.addView(password);
        message = text("",14,false); root.addView(message);
        root.addView(button("تسجيل الدخول",Color.rgb(40,100,170),this::login));
        setContentView(root);
    }
    private void login() {
        String mail=email.getText().toString().trim(), pass=password.getText().toString();
        if(mail.isEmpty() || pass.isEmpty()){ message.setText("أدخل البريد وكلمة المرور"); return; }
        message.setText("جارٍ تسجيل الدخول...");
        worker.execute(() -> {
            try {
                JSONObject body=new JSONObject().put("email",mail).put("password",pass);
                JSONObject result=request("POST","/auth/v1/token?grant_type=password",body.toString(),null);
                accessToken=result.getString("access_token");
                runOnUiThread(this::showDashboard);
            } catch(Exception ex){ runOnUiThread(() -> message.setText("تعذر الدخول: "+ex.getMessage())); }
        });
    }
    private void showDashboard() {
        root=column(); root.addView(text("H6N LICENSE",26,true));
        totals=text("الأجهزة المسجلة",16,false); root.addView(totals);
        root.addView(button("تحديث القائمة",Color.rgb(40,100,170),this::loadDevices));
        root.addView(button("تسجيل الخروج",Color.rgb(90,100,120),() -> {accessToken="";showLogin();}));
        message=text("",14,false); root.addView(message);
        ScrollView scroll=new ScrollView(this); list=new LinearLayout(this); list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list); root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        setContentView(root); loadDevices();
    }
    private void loadDevices() {
        message.setText("جارٍ تحميل الأجهزة...");
        worker.execute(() -> {
            try {
                JSONObject result=request("POST","/functions/v1/cs16-license-admin",new JSONObject().put("action","list").toString(),accessToken);
                JSONArray devices=result.optJSONArray("devices"); if(devices==null) devices=new JSONArray();
                JSONArray finalDevices=devices;
                runOnUiThread(() -> renderDevices(finalDevices));
            } catch(Exception ex){runOnUiThread(() -> message.setText("خطأ: "+ex.getMessage()));}
        });
    }
    private void renderDevices(JSONArray devices) {
        list.removeAllViews(); int active=0,pending=0;
        for(int i=0;i<devices.length();i++){
            JSONObject d=devices.optJSONObject(i); if(d==null)continue;
            String status=d.optString("status");
            if("active".equals(status))active++; if("pending".equals(status))pending++;
            LinearLayout card=column(); card.setPadding(dp(12),dp(8),dp(12),dp(8));
            card.setBackgroundColor(Color.rgb(21,31,49));
            String label=d.optString("device_label","Android device");
            card.addView(text(label,17,true));
            card.addView(text("الحالة: "+status+"\nآخر اتصال: "+d.optString("last_seen","—"),13,false));
            LinearLayout actions=new LinearLayout(this); actions.setOrientation(LinearLayout.HORIZONTAL);
            final JSONObject device=d;
            actions.addView(button("قبول",Color.rgb(35,125,85),()->setStatus(device,"active")),new LinearLayout.LayoutParams(0,-2,1));
            actions.addView(button("حظر",Color.rgb(160,55,65),()->setStatus(device,"blocked")),new LinearLayout.LayoutParams(0,-2,1));
            actions.addView(button("إعادة",Color.rgb(90,100,120),()->setStatus(device,"pending")),new LinearLayout.LayoutParams(0,-2,1));
            card.addView(actions); list.addView(card,new LinearLayout.LayoutParams(-1,-2));
            View gap=new View(this); list.addView(gap,new LinearLayout.LayoutParams(1,dp(8)));
        }
        totals.setText("إجمالي التثبيتات: "+devices.length()+"  |  مفعّل: "+active+"  |  بانتظار: "+pending);
        message.setText("تم تحديث القائمة");
    }
    private void setStatus(JSONObject d,String status) {
        message.setText("جارٍ حفظ التغيير...");
        worker.execute(() -> {
            try {
                JSONObject body=new JSONObject().put("action","set_status").put("id",d.optString("id"))
                    .put("device_id",d.optString("device_id")).put("status",status);
                request("POST","/functions/v1/cs16-license-admin",body.toString(),accessToken);
                runOnUiThread(this::loadDevices);
            } catch(Exception ex){runOnUiThread(() -> message.setText("فشل التحديث: "+ex.getMessage()));}
        });
    }
    private JSONObject request(String method,String path,String body,String token) throws Exception {
        HttpURLConnection c=(HttpURLConnection)new URL(BASE+path).openConnection();
        c.setRequestMethod(method); c.setConnectTimeout(20000); c.setReadTimeout(20000);
        c.setRequestProperty("apikey",API_KEY); c.setRequestProperty("Content-Type","application/json");
        if(token!=null)c.setRequestProperty("Authorization","Bearer "+token);
        if(body!=null){c.setDoOutput(true);try(OutputStream os=c.getOutputStream()){os.write(body.getBytes(StandardCharsets.UTF_8));}}
        int code=c.getResponseCode(); InputStream stream=code>=400?c.getErrorStream():c.getInputStream();
        ByteArrayOutputStream out=new ByteArrayOutputStream(); if(stream!=null){byte[] buf=new byte[4096];int n;while((n=stream.read(buf))!=-1)out.write(buf,0,n);}
        String response=out.toString("UTF-8"); c.disconnect();
        if(code<200||code>=300)throw new Exception("HTTP "+code+" "+response);
        return new JSONObject(response);
    }
    @Override protected void onDestroy(){super.onDestroy();worker.shutdown();}
}
