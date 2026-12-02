package com.deepseek.chat.watch;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.res.Resources;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Button;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.InsetDrawable;
import android.content.res.ColorStateList;
import android.widget.Toast;
import android.util.Log;
import dalvik.system.DexClassLoader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/** Version-specific adapter. Never accesses or copies account credentials. */
public final class WearBridge {
    static WearBridge current;
    final Activity activity;
    Object manager, component;
    View surface, originalView;
    int originalVisibility=View.VISIBLE, originalAccessibility=View.IMPORTANT_FOR_ACCESSIBILITY_AUTO;
    TextView entry;
    boolean queued;
    android.window.OnBackInvokedCallback backCallback;
    String pendingText, sendState="idle";
    long sendStarted;
    java.util.HashSet<String> beforeSendIds=new java.util.HashSet<String>();
    public WearBridge(Activity owner) {
        activity=owner;
        android.content.SharedPreferences preferences=owner.getSharedPreferences("wear_ui",Context.MODE_PRIVATE);
        if(preferences.getInt("font_pref_version",0)<2) {
            preferences.edit().putInt("font_sp",11).putInt("font_pref_version",2).apply();
        }
    }
    public static Context fontContext(Context base){
        // Isolate original ef3 resource writes from the application context. Each
        // recreation starts from the device baseline instead of the previous scale.
        android.content.res.Configuration config=new android.content.res.Configuration(base.getResources().getConfiguration());
        android.util.DisplayMetrics metrics=new android.util.DisplayMetrics();
        ((android.view.WindowManager)base.getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay().getRealMetrics(metrics);
        config.densityDpi=metrics.densityDpi;config.fontScale=Resources.getSystem().getConfiguration().fontScale;
        return base.createConfigurationContext(config);
    }
    public static float fontScale(float original){
        int size=current==null?11:current.fontSize();return original*size/13f;
    }
    public static void install(Activity owner) { current=new WearBridge(owner); }
    public int fontSize(){return activity.getSharedPreferences("wear_ui",Context.MODE_PRIVATE).getInt("font_sp",11);}
    public void setFontSize(int size){
        size=Math.max(10,Math.min(14,size));if(size==fontSize())return;
        boolean nativeVisible=surface!=null&&surface.getVisibility()==View.VISIBLE;
        activity.getSharedPreferences("wear_ui",Context.MODE_PRIVATE).edit().putInt("font_sp",size)
            .putInt("font_pref_version",2)
            .putString("resize_draft",draftText()).putBoolean("resize_native",nativeVisible)
            .putBoolean("resize_font_page",nativeVisible).apply();
        activity.recreate();
    }
    void showFontPage(){
        show();
        entry.postDelayed(()->{try{surface.getClass().getMethod("fontPage").invoke(surface);}catch(Exception e){error("fontPage",e);}},80);
    }
    public static void bind(Object manager,Object component) {
        WearBridge bridge=current;
        if (bridge==null || bridge.activity.isFinishing()) return;
        bridge.manager=manager; bridge.component=component;
        if (!bridge.queued && bridge.entry==null) {
            bridge.queued=true; bridge.activity.getWindow().getDecorView().post(()->bridge.addEntry());
        }
    }
    void addEntry() {
        if (activity.isFinishing()) return;
        FrameLayout root=activity.findViewById(android.R.id.content);
        originalView=root.getChildAt(0);
        originalVisibility=originalView.getVisibility();originalAccessibility=originalView.getImportantForAccessibility();
        Button button=new Button(activity);entry=button;
        button.setAllCaps(false);button.setText("Wear");button.setTextSize(12);
        button.setContentDescription("切换到 Wear 界面；长按调整两种界面字体");button.setTextColor(0xff456bff);button.setGravity(Gravity.CENTER);
        float density=activity.getResources().getDisplayMetrics().density;
        button.setMinWidth(0);button.setMinimumWidth(0);button.setMinHeight(0);button.setMinimumHeight(0);
        button.setPadding((int)(4*density),0,(int)(4*density),0);
        GradientDrawable shape=new GradientDrawable();shape.setColor(0xffedf1ff);shape.setCornerRadius(16*density);
        RippleDrawable ripple=new RippleDrawable(ColorStateList.valueOf(0x33456bff),shape,null);
        button.setBackground(new InsetDrawable(ripple,0,(int)(8*density),0,(int)(8*density)));
        FrameLayout.LayoutParams p=new FrameLayout.LayoutParams((int)(64*density),(int)(48*density),Gravity.TOP|Gravity.CENTER_HORIZONTAL);
        p.topMargin=(int)(20*density);root.addView(entry,p);
        entry.setOnClickListener(v->show());
        entry.setOnLongClickListener(v->{showFontPage();return true;});
        android.content.SharedPreferences preferences=activity.getSharedPreferences("wear_ui",Context.MODE_PRIVATE);
        if(preferences.contains("resize_draft")){
            String saved=preferences.getString("resize_draft","");boolean reopen=preferences.getBoolean("resize_native",false);
            boolean reopenFont=preferences.getBoolean("resize_font_page",false);
            preferences.edit().remove("resize_draft").remove("resize_native").remove("resize_font_page").apply();
            root.post(()->{draft(saved);if(reopenFont)showFontPage();else if(reopen)show();});
        }
    }
    public void show() {
        try {
            FrameLayout root=activity.findViewById(android.R.id.content);
            if (surface==null) {
                long version=activity.getPackageManager().getPackageInfo(activity.getPackageName(),0).lastUpdateTime;
                File apk=new File(activity.getCodeCacheDir(),"wear-native-runtime-"+version+".apk");
                if (!apk.exists()) {
                    try (InputStream in=activity.getAssets().open("wear-native-runtime.apk");FileOutputStream out=new FileOutputStream(apk)) {
                        // Android 14+ requires dynamically loaded code to be read-only before loading.
                        if (!apk.setReadOnly()) throw new java.io.IOException("Cannot protect runtime APK");
                        byte[] data=new byte[65536];int n;while((n=in.read(data))!=-1)out.write(data,0,n);
                    }
                }
                final ClassLoader loader=new IsolatedLoader(apk.getAbsolutePath(),activity.getCodeCacheDir().getAbsolutePath(),activity.getClassLoader());
                PackageInfo info=activity.getPackageManager().getPackageArchiveInfo(apk.getAbsolutePath(),0);
                if(info==null)throw new IllegalStateException("Runtime package missing");
                ApplicationInfo app=info.applicationInfo;app.sourceDir=apk.getAbsolutePath();app.publicSourceDir=apk.getAbsolutePath();
                final Resources resources=activity.getPackageManager().getResourcesForApplication(app);
                android.content.res.Configuration nativeConfig=new android.content.res.Configuration(resources.getConfiguration());
                nativeConfig.fontScale=Resources.getSystem().getConfiguration().fontScale;
                resources.updateConfiguration(nativeConfig,resources.getDisplayMetrics());
                final Resources.Theme theme=resources.newTheme();
                theme.applyStyle(resources.getIdentifier("WatchRuntimeTheme","style","com.deepseek.watchwear.runtime"),true);
                Context context=new ContextWrapper(activity) {
                    public Resources getResources(){return resources;}
                    public android.content.res.AssetManager getAssets(){return resources.getAssets();}
                    public Resources.Theme getTheme(){return theme;}
                    public ClassLoader getClassLoader(){return loader;}
                };
                Class<?> factory=loader.loadClass("com.deepseek.watchwear.WearSurface");
                surface=(View)factory.getMethod("create",Activity.class,Context.class,Object.class).invoke(null,activity,context,this);
                root.addView(surface,new FrameLayout.LayoutParams(-1,-1));
            }
            surface.setVisibility(View.VISIBLE);surface.bringToFront();entry.setVisibility(View.GONE);
            hideOriginal();
            if(android.os.Build.VERSION.SDK_INT>=33 && backCallback==null) {
                backCallback=()->{try{surface.getClass().getMethod("back").invoke(surface);}catch(Exception e){original();}};
                activity.getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_OVERLAY,backCallback);
            }
        } catch(Exception e) {Log.e("WearNative","Runtime unavailable",e);Toast.makeText(activity,"Wear 界面加载失败，请查看日志",Toast.LENGTH_LONG).show();}
    }
    public void original() {
        if(surface!=null)surface.setVisibility(View.GONE);entry.setVisibility(View.VISIBLE);entry.bringToFront();
        FrameLayout root=activity.findViewById(android.R.id.content);
        revealOriginal();
        if(originalView!=null)originalView.setImportantForAccessibility(originalAccessibility);
        if(android.os.Build.VERSION.SDK_INT>=33 && backCallback!=null) {
            activity.getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(backCallback);backCallback=null;
        }
    }
    public void hideOriginal(){
        if(originalView!=null){originalView.setVisibility(View.INVISIBLE);originalView.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);}
    }
    public void revealOriginal(){
        if(originalView!=null)originalView.setVisibility(originalVisibility);
    }
    Object active() throws Exception {
        if(manager!=null)component=field(value(field(manager,"c")),"c");
        if(component==null)throw new IllegalStateException("No chat session");return component;
    }
    public String session() {try{return String.valueOf(invoke(active(),"e"));}catch(Exception e){return "";}}
    public String messages() {
        JSONArray rows=new JSONArray();
        try {
            Object chat=active();
            // B is multi-select state (sp5/qp5), not the conversation messages.
            // d() exposes the current session for both a61 implementations.
            Object list=invoke(value(invoke(chat,"d")),"w");
            if(list instanceof List)for(Object message:(List<?>)list) {
                try {String text=String.valueOf(invoke(message,"l"));if(!text.isEmpty())rows.put(new JSONObject().put("role",invoke(message,"C")).put("text",text).put("id",invoke(message,"w")));}
                catch(NoSuchMethodException ignored){}
            }
        }catch(Exception e){Log.d("WearNative","Messages not ready: "+e.getClass().getSimpleName());}
        return rows.toString();
    }
    Object input() throws Exception {return invoke(active(),"L");}
    public String draftText() {try{return String.valueOf(invoke(invoke(input(),"l"),"b"));}catch(Exception e){return "";}}
    public void draft(String text) {try{invoke(invoke(input(),"l"),"c",text);}catch(Exception e){error("draft",e);}}
    public boolean send(String text) {
        try {
            if("waiting".equals(sendState))return false;
            Object chat=active();if(!chat.getClass().getSimpleName().equals("yg1")){Toast.makeText(activity,"请新建对话后发送",Toast.LENGTH_SHORT).show();return false;}
            if(text.trim().isEmpty())return false;
            draft(text);
            beforeSendIds.clear();JSONArray before=new JSONArray(messages());
            for(int i=0;i<before.length();i++)beforeSendIds.add(before.getJSONObject(i).optString("role")+":"+before.getJSONObject(i).optString("id"));
            pendingText=text;sendStarted=android.os.SystemClock.elapsedRealtime();sendState="waiting";
            // Same manual text action as the original send button. Do not call the
            // speech-transcription consumer or bypass the session's original guards.
            dispatchManualSend(chat,text);
            return true;
        }catch(Exception e){sendState="failed";error("send",e);return false;}
    }
    public Object prepareSendAction(String text)throws Exception {
        return activity.getClassLoader().loadClass("cg1").getConstructor(String.class,int.class).newInstance(text,7);
    }
    public void dispatchManualSend(Object session,String text)throws Exception {
        invoke(session,"E",prepareSendAction(text));
    }
    public String sendStatus() {
        if(!"waiting".equals(sendState))return sendState;
        try {
            JSONArray rows=new JSONArray(messages());
            for(int i=0;i<rows.length();i++){
                JSONObject row=rows.getJSONObject(i);String id=row.optString("role")+":"+row.optString("id");
                if("USER".equals(row.optString("role"))&&!beforeSendIds.contains(id)&&pendingText.trim().equals(row.optString("text").trim())){
                    sendState="queued";return sendState;
                }
            }
        }catch(Exception e){Log.e("WearNative","Check submission",e);}
        if(android.os.SystemClock.elapsedRealtime()-sendStarted>6000){
            sendState="failed";
            if(draftText().trim().isEmpty())draft(pendingText);
            Toast.makeText(activity,"消息尚未提交，草稿已保留，请查看原版提示",Toast.LENGTH_LONG).show();
            original();
        }
        return sendState;
    }
    Object modes() throws Exception {return field(manager,"h");}
    public boolean thinking(){try{return Boolean.TRUE.equals(value(field(modes(),"b")));}catch(Exception e){return false;}}
    public boolean searching(){try{return Boolean.TRUE.equals(value(field(modes(),"c")));}catch(Exception e){return false;}}
    public void toggle(boolean thinking) {
        try {
            Object prefs=modes();Object flow=field(prefs,thinking?"b":"c");Boolean enabled=!Boolean.TRUE.equals(value(flow));
            Object mmkv=field(field(prefs,"a"),"a");invoke(mmkv,"q",thinking?"key_r1_enabled":"key_search_enabled",enabled);
            invoke(flow,"m",null,enabled);
        }catch(Exception e){error("toggle",e);}
    }
    public void newChat(){try{invoke(manager,"s");}catch(Exception e){error("newChat",e);}}
    public String history() {
        JSONArray rows=new JSONArray();try {
            for(Object chat:(List<?>)invoke(manager,"l")) {
                rows.put(new JSONObject().put("id",field(chat,"a")).put("title",value(field(chat,"g"))));
            }
        }catch(Exception e){error("history",e);}return rows.toString();
    }
    public void openChat(String id) {try{for(Object chat:(List<?>)invoke(manager,"l"))if(id.equals(field(chat,"a"))){invoke(manager,"t",chat);break;}}catch(Exception e){error("openChat",e);}}
    void error(String operation,Exception e){Log.e("WearNative",operation,e);Toast.makeText(activity,"操作失败，草稿已保留",Toast.LENGTH_SHORT).show();}
    static Object field(Object target,String name)throws Exception {java.lang.reflect.Field f=target.getClass().getField(name);return f.get(target);}
    static Object value(Object flow)throws Exception{return invoke(flow,"getValue");}
    static Object invoke(Object target,String name,Object... args)throws Exception {
        for(Method m:target.getClass().getMethods()) {
            if(!m.getName().equals(name)||m.getParameterTypes().length!=args.length)continue;
            boolean compatible=true;Class<?>[] types=m.getParameterTypes();
            for(int i=0;i<args.length;i++)if(args[i]!=null && !types[i].isInstance(args[i]) && !(types[i]==boolean.class&&args[i] instanceof Boolean)&&!(types[i]==int.class&&args[i] instanceof Integer))compatible=false;
            if(compatible)return m.invoke(target,args);
        }throw new NoSuchMethodException(target.getClass().getName()+"."+name);
    }
    static final class IsolatedLoader extends DexClassLoader {
        IsolatedLoader(String apk,String dir,ClassLoader parent){super(apk,dir,null,parent);}
        protected synchronized Class<?> loadClass(String name,boolean resolve)throws ClassNotFoundException {
            if(name.startsWith("androidx.")||name.startsWith("kotlin.")||name.startsWith("kotlinx.")||name.startsWith("com.deepseek.watchwear.")) {
                Class<?> c=findLoadedClass(name);if(c==null){try{c=findClass(name);}catch(ClassNotFoundException ignored){}}
                if(c!=null){if(resolve)resolveClass(c);return c;}
            }return super.loadClass(name,resolve);
        }
    }
}
