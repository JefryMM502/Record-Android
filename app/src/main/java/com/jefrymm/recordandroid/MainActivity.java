package com.jefrymm.recordandroid;

import android.app.Activity;
import android.app.AlertDialog;
import android.Manifest;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;

public class MainActivity extends Activity {
    LinearLayout root;
    final Handler handler = new Handler(Looper.getMainLooper());
    int reconnectAttempts;
    final Runnable reconnect = new Runnable() {
        @Override public void run() {
            if (RecorderService.instance != null) { RecorderService.instance.showOverlay(); render(); return; }
            if (!serviceEnabled()) { render(); return; }
            reconnectAttempts++;
            render();
            if (reconnectAttempts < 5) handler.postDelayed(this, 1000);
        }
    };
    int dp(int n) { return (int)(n*getResources().getDisplayMetrics().density+.5f); }
    @Override public void onCreate(Bundle state) { super.onCreate(state); }
    @Override public void onResume() {
        super.onResume(); reconnectAttempts=0; render();
        if (RecorderService.instance!=null) {
            RecorderService.instance.showOverlay();
            KeepAliveService.start(this);
            if (Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED
                    && !getPreferences(0).getBoolean("notificationsAsked",false)) {
                getPreferences(0).edit().putBoolean("notificationsAsked",true).apply();
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},1);
            }
        } else if (serviceEnabled()) handler.post(reconnect);
    }
    @Override public void onPause() { handler.removeCallbacks(reconnect); super.onPause(); }
    boolean serviceEnabled() {
        AccessibilityManager manager=(AccessibilityManager)getSystemService(ACCESSIBILITY_SERVICE);
        for (AccessibilityServiceInfo info : manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)) {
            if (getPackageName().equals(info.getResolveInfo().serviceInfo.packageName)
                    && RecorderService.class.getName().equals(info.getResolveInfo().serviceInfo.name)) return true;
        }
        return false;
    }
    TextView text(String value, int size) { TextView t=new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(0xff20243a); return t; }
    Button button(String label, Runnable action) { Button b=new Button(this); b.setText(label); b.setAllCaps(false); b.setOnClickListener(v -> action.run()); return b; }
    void render() {
        ScrollView scroll=new ScrollView(this); root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(dp(20),dp(24),dp(20),dp(24)); root.setBackgroundColor(0xfff5f6fc); scroll.addView(root); setContentView(scroll);
        TextView title=text("Mis grabaciones",28); title.setTypeface(null,1); root.addView(title);
        TextView intro=text("Automatiza acciones repetitivas con la burbuja flotante.",16); intro.setPadding(0,dp(8),0,dp(16)); root.addView(intro);
        boolean enabled=RecorderService.instance!=null;
        boolean authorized=serviceEnabled();
        String statusText=enabled ? "● Servicio activo" : authorized ? "○ Esperando al servicio de accesibilidad…" : "○ Activa el servicio de accesibilidad para comenzar";
        if (authorized && !enabled && reconnectAttempts>=5) statusText="○ El servicio está detenido. Revisa los ajustes de accesibilidad.";
        TextView status=text(statusText,16); status.setTextColor(enabled ? 0xff19754b : 0xff994f00); root.addView(status);
        if (!enabled) root.addView(button(authorized ? "Abrir ajustes de accesibilidad" : "Activar accesibilidad", () -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))));
        TextView instructions=text(enabled ? "Abre otra app y usa la burbuja para grabar o reproducir. Para ocultarla, toca la burbuja y elige ‘Ocultar burbuja’; vuelve a abrir esta app para mostrarla." : "1. Activa ‘Mis grabaciones’ en Accesibilidad.\n2. Abre otra app y toca la burbuja → Grabar.\n3. Realiza las acciones y toca Guardar.\n4. Reproduce desde la burbuja o esta lista.",15); instructions.setPadding(0,dp(12),0,dp(12)); root.addView(instructions);
        TextView note=text("Android solo permite registrar pulsaciones y desplazamientos que cada app exponga a accesibilidad. Algunos gestos, juegos, teclados y aplicaciones pueden no funcionar. No se graba texto, contraseñas ni vídeo. Mantén la misma orientación y tamaño de pantalla al reproducir.",14); note.setPadding(0,0,0,dp(12)); root.addView(note);
        root.addView(button("Configuración de reproducción",this::settings));
        TextView heading=text("Grabaciones",21); heading.setTypeface(null,1); heading.setPadding(0,dp(20),0,dp(8)); root.addView(heading);
        JSONArray a=Store.load(this);
        if(a.length()==0) root.addView(text("Aún no hay grabaciones. Usa la burbuja para crear una.",15));
        for(int i=a.length()-1;i>=0;i--) {
            JSONObject item=a.optJSONObject(i); if(item==null) continue; String id=item.optString("id");
            LinearLayout card=new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL); card.setPadding(dp(12),dp(12),dp(12),dp(12)); card.setBackgroundColor(Color.WHITE);
            TextView name=text(item.optString("name","Grabación"),18); name.setTypeface(null,1); card.addView(name);
            JSONArray steps=item.optJSONArray("events"); card.addView(text((steps==null?0:steps.length()) + " acciones",14));
            LinearLayout actions=new LinearLayout(this); actions.addView(button("▶",() -> { if(RecorderService.instance==null) { Toast.makeText(this,"Activa accesibilidad primero",Toast.LENGTH_LONG).show(); return; } RecorderService.instance.play(Store.find(this,id)); moveTaskToBack(true); }));
            actions.addView(button("Renombrar",() -> rename(id))); actions.addView(button("Eliminar",() -> confirmDelete(id))); card.addView(actions);
            LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2); cp.bottomMargin=dp(8); root.addView(card,cp);
        }
    }
    void settings() {
        SharedPreferences prefs=getSharedPreferences("data",0); LinearLayout box=new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setPadding(dp(24),0,dp(24),0);
        box.addView(text("Segundos antes de empezar (0–30)",15)); EditText delay=new EditText(this); delay.setInputType(InputType.TYPE_CLASS_NUMBER); delay.setText(String.valueOf(prefs.getInt("delay",3))); box.addView(delay);
        box.addView(text("Número de repeticiones (1–100)",15)); EditText repeats=new EditText(this); repeats.setInputType(InputType.TYPE_CLASS_NUMBER); repeats.setText(String.valueOf(prefs.getInt("repeats",1))); box.addView(repeats);
        new AlertDialog.Builder(this).setTitle("Reproducción").setView(box).setNegativeButton("Cancelar",null).setPositiveButton("Guardar",(d,w) -> { try { int seconds=Integer.parseInt(delay.getText().toString()); int count=Integer.parseInt(repeats.getText().toString()); if(seconds<0||seconds>30||count<1||count>100) throw new NumberFormatException(); prefs.edit().putInt("delay",seconds).putInt("repeats",count).apply(); } catch(Exception e) { Toast.makeText(this,"Valores fuera del rango permitido",Toast.LENGTH_LONG).show(); } }).show();
    }
    void rename(String id) {
        JSONObject item=Store.find(this,id); if(item==null) return; EditText input=new EditText(this); input.setSingleLine(); input.setText(item.optString("name"));
        new AlertDialog.Builder(this).setTitle("Cambiar nombre").setView(input).setNegativeButton("Cancelar",null).setPositiveButton("Guardar",(d,w) -> { String name=input.getText().toString().trim(); if(name.isEmpty()) { Toast.makeText(this,"Escribe un nombre",Toast.LENGTH_SHORT).show(); return; } JSONArray a=Store.load(this); for(int i=0;i<a.length();i++) { JSONObject o=a.optJSONObject(i); if(o!=null && id.equals(o.optString("id"))) try { o.put("name",name); } catch(Exception ignored) {} } Store.save(this,a); render(); }).show();
    }
    void confirmDelete(String id) { new AlertDialog.Builder(this).setMessage("¿Eliminar esta grabación?").setNegativeButton("Cancelar",null).setPositiveButton("Eliminar",(d,w) -> { JSONArray old=Store.load(this), next=new JSONArray(); for(int i=0;i<old.length();i++) { JSONObject o=old.optJSONObject(i); if(o!=null && !id.equals(o.optString("id"))) next.put(o); } Store.save(this,next); render(); }).show(); }
}
