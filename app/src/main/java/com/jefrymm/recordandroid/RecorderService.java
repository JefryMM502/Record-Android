package com.jefrymm.recordandroid;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;

public class RecorderService extends AccessibilityService {
    static RecorderService instance;
    private WindowManager windows;
    private LinearLayout panel;
    private Button bubble;
    private WindowManager.LayoutParams params;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private JSONArray events;
    private boolean recording, playing, expanded, panelAttached;
    private long lastTime;
    private int lastScrollY = -1, generation;

    @Override protected void onServiceConnected() {
        instance = this;
        windows = (WindowManager) getSystemService(WINDOW_SERVICE);
        createOverlay();
        if (getSharedPreferences("data", 0).getBoolean("bubble_hidden", false)) detachOverlay();
        KeepAliveService.start(this);
    }
    private Button button(String text) {
        Button b = new Button(this); b.setText(text); b.setAllCaps(false); b.setTextColor(Color.WHITE);
        GradientDrawable bg = new GradientDrawable(); bg.setColor(0xff3949ab); bg.setCornerRadius(50); b.setBackground(bg);
        return b;
    }
    private void createOverlay() {
        panel = new LinearLayout(this); panel.setOrientation(LinearLayout.VERTICAL);
        bubble = button("●"); panel.addView(bubble, new LinearLayout.LayoutParams(dp(58), dp(58)));
        params = new WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.LEFT; params.x = dp(12); params.y = dp(150);
        windows.addView(panel, params);
        panelAttached = true;
        bubble.setOnTouchListener(new View.OnTouchListener() {
            float x, y; int startX, startY; boolean moved;
            public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) { x=e.getRawX(); y=e.getRawY(); startX=params.x; startY=params.y; moved=false; return true; }
                if (e.getAction() == MotionEvent.ACTION_MOVE) { int dx=(int)(e.getRawX()-x), dy=(int)(e.getRawY()-y); if (Math.abs(dx)+Math.abs(dy)>dp(6)) moved=true; if (moved) { params.x=startX+dx; params.y=startY+dy; windows.updateViewLayout(panel,params); } return true; }
                if (e.getAction() == MotionEvent.ACTION_UP) { if (!moved) toggleMenu(); return true; }
                return true;
            }
        });
    }
    private int dp(int n) { return (int)(n * getResources().getDisplayMetrics().density + .5f); }
    private void toggleMenu() {
        if (expanded) { collapse(); return; }
        expanded=true;
        addMenu(recording ? "■ Guardar" : "● Grabar", () -> { if (recording) stopRecording(); else startRecording(); });
        addMenu(playing ? "■ Detener" : "▶ Reproducir última", () -> { if (playing) stopPlayback(); else playLast(); });
        addMenu("☰ Grabaciones", () -> { Intent i = new Intent(this, MainActivity.class); i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(i); });
        addMenu("✕ Ocultar burbuja", this::hideOverlay);
    }
    private void detachOverlay() {
        if (panelAttached) { windows.removeViewImmediate(panel); panelAttached=false; }
    }
    void hideOverlay() {
        if (recording) stopRecording();
        if (playing) stopPlayback();
        getSharedPreferences("data",0).edit().putBoolean("bubble_hidden",true).apply();
        detachOverlay();
        Toast.makeText(this,"Burbuja oculta. Abre Mis grabaciones para volver a mostrarla.",Toast.LENGTH_LONG).show();
    }
    void showOverlay() {
        getSharedPreferences("data",0).edit().putBoolean("bubble_hidden",false).apply();
        if (!panelAttached && panel!=null) { windows.addView(panel,params); panelAttached=true; }
    }
    private void addMenu(String title, Runnable action) {
        Button b=button(title); LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(190),dp(48)); p.topMargin=dp(4); panel.addView(b,p);
        b.setOnClickListener(v -> { collapse(); action.run(); });
    }
    private void collapse() { while(panel.getChildCount()>1) panel.removeViewAt(1); expanded=false; }
    void startRecording() {
        stopPlayback(); events=new JSONArray(); lastTime=SystemClock.uptimeMillis(); lastScrollY=-1; recording=true; bubble.setText("■");
        Toast.makeText(this,"Grabando. Pulsa la burbuja para guardar.",Toast.LENGTH_LONG).show();
    }
    void stopRecording() {
        if (!recording) return; recording=false; bubble.setText("●");
        if (events.length()==0) { Toast.makeText(this,"No se detectaron acciones.",Toast.LENGTH_LONG).show(); return; }
        try {
            JSONObject item=new JSONObject(); item.put("id",UUID.randomUUID().toString());
            item.put("name","Grabación " + new SimpleDateFormat("dd/MM HH:mm",Locale.getDefault()).format(new Date())); item.put("events",events);
            JSONArray a=Store.load(this); a.put(item); Store.save(this,a);
            Toast.makeText(this,"Grabación guardada. Puedes cambiarle el nombre en la app.",Toast.LENGTH_LONG).show();
        } catch (Exception e) { Toast.makeText(this,"No se pudo guardar la grabación",Toast.LENGTH_LONG).show(); }
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        if (!recording || playing || event.getPackageName()==null || getPackageName().contentEquals(event.getPackageName())) return;
        int type=event.getEventType(); if(type!=AccessibilityEvent.TYPE_VIEW_CLICKED && type!=AccessibilityEvent.TYPE_VIEW_SCROLLED) return;
        AccessibilityNodeInfo node=event.getSource(); if(node==null) return;
        Rect rect=new Rect(); node.getBoundsInScreen(rect); node.recycle();
        android.util.DisplayMetrics dm=getResources().getDisplayMetrics();
        if(rect.isEmpty() || dm.widthPixels<=0 || dm.heightPixels<=0) return;
        try {
            JSONObject step=new JSONObject(); long now=SystemClock.uptimeMillis(); step.put("wait",Math.min(now-lastTime,300000));
            step.put("x", Math.max(0,Math.min(1,rect.exactCenterX()/dm.widthPixels))); step.put("y",Math.max(0,Math.min(1,rect.exactCenterY()/dm.heightPixels)));
            if(type==AccessibilityEvent.TYPE_VIEW_CLICKED) step.put("type","tap");
            else {
                int scroll=event.getScrollY(); int delta=android.os.Build.VERSION.SDK_INT>=28 ? event.getScrollDeltaY() : 0;
                if(delta==0 && scroll>=0 && lastScrollY>=0) delta=scroll-lastScrollY;
                if(scroll>=0) lastScrollY=scroll;
                if(delta==0) return;
                step.put("type","scroll"); step.put("direction",delta>0 ? 1 : -1);
                step.put("distance",Math.max(.08,Math.min(.45,rect.height()/(double)dm.heightPixels*.55)));
            }
            events.put(step); lastTime=now;
        } catch(Exception ignored) { }
    }
    void playLast() { JSONArray a=Store.load(this); if(a.length()==0) { Toast.makeText(this,"Todavía no hay grabaciones",Toast.LENGTH_SHORT).show(); return; } play(a.optJSONObject(a.length()-1)); }
    void play(JSONObject item) {
        if(item==null || recording) { Toast.makeText(this,"Detén la grabación primero",Toast.LENGTH_SHORT).show(); return; }
        stopPlayback(); JSONArray steps=item.optJSONArray("events"); if(steps==null || steps.length()==0) return;
        playing=true; bubble.setText("▶"); int token=++generation;
        int repeats=Math.max(1,Math.min(100,getSharedPreferences("data",0).getInt("repeats",1)));
        int startDelay=Math.max(0,Math.min(30,getSharedPreferences("data",0).getInt("delay",3)));
        Toast.makeText(this,"Reproducción en " + startDelay + " segundos. Usa la burbuja para detenerla.",Toast.LENGTH_LONG).show();
        handler.postDelayed(() -> playStep(steps,0,repeats,token),startDelay*1000L);
    }
    private void playStep(JSONArray steps,int index,int remaining,int token) {
        if(!playing || token!=generation) return;
        if(index>=steps.length()) { if(remaining>1) { handler.postDelayed(() -> playStep(steps,0,remaining-1,token),1000); } else { stopPlayback(); Toast.makeText(this,"Reproducción terminada",Toast.LENGTH_SHORT).show(); } return; }
        JSONObject step=steps.optJSONObject(index); if(step==null) { stopPlayback(); return; }
        long wait=Math.max(0,Math.min(300000,step.optLong("wait",0)));
        handler.postDelayed(() -> {
            if(!playing || token!=generation) return;
            android.util.DisplayMetrics dm=getResources().getDisplayMetrics(); float x=(float)(step.optDouble("x",.5)*dm.widthPixels), y=(float)(step.optDouble("y",.5)*dm.heightPixels);
            Path path=new Path(); path.moveTo(x,y); long duration=60;
            if("scroll".equals(step.optString("type"))) { float distance=(float)(step.optDouble("distance",.3)*dm.heightPixels); float end=Math.max(1,Math.min(dm.heightPixels-1,y-step.optInt("direction",1)*distance)); path.lineTo(x,end); duration=350; }
            GestureDescription gesture=new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(path,0,duration)).build();
            boolean accepted=dispatchGesture(gesture,new GestureResultCallback() {
                @Override public void onCompleted(GestureDescription g) { playStep(steps,index+1,remaining,token); }
                @Override public void onCancelled(GestureDescription g) { if(token==generation) { stopPlayback(); Toast.makeText(RecorderService.this,"Reproducción interrumpida",Toast.LENGTH_SHORT).show(); } }
            },handler);
            if(!accepted && token==generation) { stopPlayback(); Toast.makeText(this,"No se pudo reproducir el gesto",Toast.LENGTH_SHORT).show(); }
        },wait);
    }
    void stopPlayback() { playing=false; generation++; if(bubble!=null && !recording) bubble.setText("●"); }
    @Override public void onInterrupt() { stopPlayback(); }
    @Override public void onDestroy() { stopPlayback(); recording=false; detachOverlay(); instance=null; stopService(new Intent(this, KeepAliveService.class)); super.onDestroy(); }
}
