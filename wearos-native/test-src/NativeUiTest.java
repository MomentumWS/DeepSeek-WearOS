package com.deepseek.wearnativetests;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import java.lang.reflect.Field;

/** Runs against the real variant, without sending chat or authentication requests. */
public final class NativeUiTest extends Instrumentation {
    public static final class SendProbe {
        public int count; public Object action;
        public void E(Object event){count++;action=event;}
    }
    public void onCreate(Bundle args){super.onCreate(args);start();}
    Object field(Object o,String name)throws Exception{Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
    void checkedMain(Runnable action){
        java.util.concurrent.atomic.AtomicReference<Throwable> error=new java.util.concurrent.atomic.AtomicReference<>();
        runOnMainSync(()->{try{action.run();}catch(Throwable e){error.set(e);}});
        if(error.get()!=null)throw new AssertionError(error.get());
    }
    public void onStart(){
        Bundle result=new Bundle();
        try{
            Intent launch=new Intent().setClassName("com.deepseek.chat.wearnative","com.deepseek.chat.MainActivity");
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getTargetContext().startActivity(launch);
            Class<?> bridgeClass=getTargetContext().getClassLoader().loadClass("com.deepseek.chat.watch.WearBridge");
            Object bridge=null;
            for(int i=0;i<50;i++){
                Field f=bridgeClass.getDeclaredField("current");f.setAccessible(true);bridge=f.get(null);
                if(bridge!=null&&field(bridge,"manager")!=null)break;
                Thread.sleep(100);
            }
            if(bridge==null||field(bridge,"manager")==null)throw new AssertionError("Original session not mounted");
            final Object adapter=bridge;
            Object active=field(adapter,"component");
            result.putString("session_component",active.getClass().getSimpleName());
            final String oldDraft=(String)bridgeClass.getMethod("draftText").invoke(adapter);
            java.lang.reflect.Method activeMethod=bridgeClass.getDeclaredMethod("active");activeMethod.setAccessible(true);
            Object currentSession=activeMethod.invoke(adapter);
            Object sessionFlow=currentSession.getClass().getMethod("d").invoke(currentSession);
            Object model=sessionFlow.getClass().getMethod("getValue").invoke(sessionFlow);
            Object messageList=model.getClass().getMethod("w").invoke(model);
            int actualCount=messageList instanceof java.util.List?((java.util.List)messageList).size():0;
            org.json.JSONArray bridged=new org.json.JSONArray((String)bridgeClass.getMethod("messages").invoke(adapter));
            int expectedTextCount=0;
            if(messageList instanceof java.util.List)for(Object message:(java.util.List)messageList){
                String body=(String)message.getClass().getMethod("l").invoke(message);
                if(!body.isEmpty())expectedTextCount++;
            }
            if(bridged.length()!=expectedTextCount)throw new AssertionError("Wear list differs from actual current session messages");
            result.putInt("original_message_count",actualCount);
            result.putInt("bridge_message_count",bridged.length());
            final boolean oldThink=(Boolean)bridgeClass.getMethod("thinking").invoke(adapter);
            final boolean oldSearch=(Boolean)bridgeClass.getMethod("searching").invoke(adapter);
            try{
                checkedMain(()->{
                    try{
                        bridgeClass.getMethod("show").invoke(adapter);
                        View surface=(View)field(adapter,"surface");
                        if(surface==null||surface.getVisibility()!=View.VISIBLE)throw new AssertionError("Native runtime did not mount");
                        Object pager=field(surface,"pager");
                        Object reader=field(surface,"reader");
                        if(!pager.getClass().getName().equals("androidx.viewpager2.widget.ViewPager2"))throw new AssertionError("Official pager missing");
                        if(!reader.getClass().getName().equals("androidx.wear.widget.WearableRecyclerView"))throw new AssertionError("Official Wear list missing");
                        EditText editor=(EditText)field(surface,"editor");
                        if(!(field(surface,"sendButton") instanceof android.widget.Button))throw new AssertionError("Send is not a native Button");
                        if(!(field(adapter,"entry") instanceof android.widget.Button))throw new AssertionError("Wear entry is not a native Button");
                        Object swipe=field(surface,"swipe");
                        if(!swipe.getClass().getSuperclass().getName().equals("androidx.wear.widget.SwipeDismissFrameLayout"))throw new AssertionError("Wear edge-back container missing");
                        SendProbe probe=new SendProbe();
                        bridgeClass.getMethod("dispatchManualSend",Object.class,String.class).invoke(adapter,probe,"local route test");
                        if(probe.count!=1||!probe.action.getClass().getSimpleName().equals("cg1"))throw new AssertionError("Text send did not dispatch manual original action");
                        if(!"local route test".equals(field(probe.action,"b"))||!Boolean.FALSE.equals(field(probe.action,"a")))throw new AssertionError("Manual action arguments differ from original button");
                        editor.setText("Wear UI draft 123");
                        editor.onEditorAction(EditorInfo.IME_ACTION_DONE);
                        if(!editor.getText().toString().equals("Wear UI draft 123"))throw new AssertionError("IME Done cleared draft");
                        if(!bridgeClass.getMethod("draftText").invoke(adapter).equals("Wear UI draft 123"))throw new AssertionError("Original draft state not connected");
                        for(int i=0;i<30;i++){
                            pager.getClass().getMethod("setCurrentItem",int.class,boolean.class).invoke(pager,i%3,false);
                            if((Integer)pager.getClass().getMethod("getCurrentItem").invoke(pager)!=i%3)throw new AssertionError("Page switch failed");
                        }
                        if(!editor.getText().toString().equals("Wear UI draft 123"))throw new AssertionError("Paging lost draft");
                        for(boolean thinking:new boolean[]{true,false}){
                            String name=thinking?"thinking":"searching";
                            boolean before=(Boolean)bridgeClass.getMethod(name).invoke(adapter);
                            bridgeClass.getMethod("toggle",boolean.class).invoke(adapter,thinking);
                            if((Boolean)bridgeClass.getMethod(name).invoke(adapter)==before)throw new AssertionError("Original mode toggle not connected");
                            bridgeClass.getMethod("toggle",boolean.class).invoke(adapter,thinking);
                        }
                        surface.getClass().getMethod("back").invoke(surface);
                        if((Integer)pager.getClass().getMethod("getCurrentItem").invoke(pager)!=0)throw new AssertionError("Back did not return to reading");
                    }catch(Exception e){throw new AssertionError(e);}
                });
                checkedMain(()->{try{
                    View surface=(View)field(adapter,"surface");Object pager=field(surface,"pager");
                    pager.getClass().getMethod("setCurrentItem",int.class,boolean.class).invoke(pager,2,false);
                    Object options=field(surface,"options");
                    Object manager=options.getClass().getMethod("getLayoutManager").invoke(options);
                    manager.getClass().getMethod("scrollToPosition",int.class).invoke(manager,2);
                }catch(Exception e){throw new AssertionError(e);}});
                Thread.sleep(500);
                checkedMain(()->{try{
                    View surface=(View)field(adapter,"surface");View pager=(View)field(surface,"pager");
                    View heading=(View)field(surface,"heading"), dots=(View)field(surface,"dots");
                    if(pager.getTop()<heading.getBottom()||pager.getBottom()>dots.getTop())throw new AssertionError("Content overlaps fixed heading or dots");
                    View original=(View)field(adapter,"originalView");
                    if(original.getVisibility()!=View.INVISIBLE)throw new AssertionError("Original page still drawing under Wear");
                    ViewGroup options=(ViewGroup)field(surface,"options");
                    if(options.getClass().getMethod("getItemAnimator").invoke(options)!=null)throw new AssertionError("List update animation still enabled");
                    float closest=Float.MAX_VALUE, farthest=-1, centerScale=0, edgeScale=0;
                    for(int i=0;i<options.getChildCount();i++){
                        View child=options.getChildAt(i);float scale=child.getScaleX();
                        if(scale<.719f||scale>1.001f||Math.abs(child.getTranslationY())>.01f)throw new AssertionError("Unexpected Wear scale/vertical distortion");
                        float distance=Math.abs(child.getTop()+child.getHeight()/2f-options.getHeight()/2f);
                        if(distance<closest){closest=distance;centerScale=scale;}
                        if(distance>farthest){farthest=distance;edgeScale=scale;}
                    }
                    if(options.getChildCount()<2||centerScale<=edgeScale)throw new AssertionError("Center is not larger than edges");
                    result.putString("scaling",centerScale+" center / "+edgeScale+" edge");
                    for(int i=0;i<12;i++){
                        bridgeClass.getMethod("original").invoke(adapter);
                        if(original.getVisibility()!=View.VISIBLE||surface.getVisibility()!=View.GONE)throw new AssertionError("Original restore failed");
                        bridgeClass.getMethod("show").invoke(adapter);
                        if(original.getVisibility()!=View.INVISIBLE||surface.getVisibility()!=View.VISIBLE)throw new AssertionError("Wear restore failed");
                    }
                    Object page=field(surface,"pager");page.getClass().getMethod("setCurrentItem",int.class,boolean.class).invoke(page,0,false);
                }catch(Exception e){throw new AssertionError(e);}});
                checkedMain(()->{try{
                    View surface=(View)field(adapter,"surface");
                    int normalHeight=((View)field(surface,"pager")).getHeight();
                    String preserved=(String)bridgeClass.getMethod("draftText").invoke(adapter);
                    surface.getClass().getMethod("readingScroll",int.class).invoke(surface,100);
                    surface.getClass().getMethod("finishReadingScroll").invoke(surface);
                    if(!(Boolean)field(surface,"chromeHidden"))throw new AssertionError("Downward reading did not hide controls");
                    android.widget.FrameLayout.LayoutParams body=(android.widget.FrameLayout.LayoutParams)((View)field(surface,"pager")).getLayoutParams();
                    if(body.topMargin>=40||body.bottomMargin>=40)throw new AssertionError("Reading viewport did not expand");
                    if(!preserved.equals(bridgeClass.getMethod("draftText").invoke(adapter)))throw new AssertionError("Reading collapse cleared draft");
                    surface.getClass().getMethod("readingScroll",int.class).invoke(surface,-100);
                    surface.getClass().getMethod("finishReadingScroll").invoke(surface);
                    if((Boolean)field(surface,"chromeHidden"))throw new AssertionError("Upward reading did not restore controls");
                    if(((View)field(surface,"composeEntry")).getVisibility()!=View.VISIBLE)throw new AssertionError("Composer entry did not restore");
                    result.putString("reading_focus","PASS: downward reading hides heading/dots/composer and expands viewport; upward restores; draft preserved");
                }catch(Exception e){throw new AssertionError(e);}});
                result.putString("layout","PASS: heading/body/dots disjoint; center grows and edges shrink; no vertical deformation or list update animator; 12 original/Wear switches preserve visibility");
                String oldSessionId=(String)bridgeClass.getMethod("session").invoke(adapter);
                org.json.JSONArray history=new org.json.JSONArray((String)bridgeClass.getMethod("history").invoke(adapter));
                if(history.length()>0){
                    String existingId=history.getJSONObject(0).getString("id");
                    try{
                        checkedMain(()->{try{bridgeClass.getMethod("openChat",String.class).invoke(adapter,existingId);}catch(Exception e){throw new AssertionError(e);}});
                        int count=0;
                        for(int i=0;i<50;i++){
                            count=new org.json.JSONArray((String)bridgeClass.getMethod("messages").invoke(adapter)).length();
                            if(count>0)break;
                            Thread.sleep(100);
                        }
                        if(count==0)throw new AssertionError("Existing account chat messages did not reach Wear bridge");
                        result.putInt("existing_chat_messages",count);
                        final int loadedCount=count;
                        Thread.sleep(600);
                        checkedMain(()->{try{
                            Object surface=field(adapter,"surface");Object rows=field(surface,"readingRows");
                            java.util.List items=(java.util.List)field(rows,"items");
                            if(items.size()<loadedCount)throw new AssertionError("Wear reader did not refresh existing chat");
                            result.putInt("native_reader_rows",items.size());
                        }catch(Exception e){throw new AssertionError(e);}});
                    }finally{
                        boolean exists=false;
                        for(int i=0;i<history.length();i++)if(oldSessionId.equals(history.getJSONObject(i).getString("id")))exists=true;
                        final boolean restoreExisting=exists;
                        checkedMain(()->{try{
                            if(restoreExisting)bridgeClass.getMethod("openChat",String.class).invoke(adapter,oldSessionId);
                            else bridgeClass.getMethod("newChat").invoke(adapter);
                        }catch(Exception e){throw new AssertionError(e);}});
                        Thread.sleep(400);
                    }
                }
                result.putString("result","PASS: Android 16 official Wear list, pager, swipe-dismiss and native Buttons; 30 page switches; Done preserves real draft; mode preferences restore; Back returns to reading; actual dispatch helper invokes original cg1 manual text action once using a local probe. No messages/SMS sent.");
            }finally{
                checkedMain(()->{
                    try{
                        bridgeClass.getMethod("draft",String.class).invoke(adapter,oldDraft);
                        if((Boolean)bridgeClass.getMethod("thinking").invoke(adapter)!=oldThink)bridgeClass.getMethod("toggle",boolean.class).invoke(adapter,true);
                        if((Boolean)bridgeClass.getMethod("searching").invoke(adapter)!=oldSearch)bridgeClass.getMethod("toggle",boolean.class).invoke(adapter,false);
                    }catch(Exception e){throw new AssertionError(e);}
                });
            }
            final int originalFont=(Integer)bridgeClass.getMethod("fontSize").invoke(adapter);
            final int originalDensity=((Activity)field(adapter,"activity")).getResources().getConfiguration().densityDpi;
            final String preservedDraft=(String)bridgeClass.getMethod("draftText").invoke(adapter);
            int chosen=originalFont==12?11:12;
            Object resized=adapter;
            try{
                checkedMain(()->{try{bridgeClass.getMethod("draft",String.class).invoke(adapter,"Font resize draft 123");bridgeClass.getMethod("setFontSize",int.class).invoke(adapter,chosen);}catch(Exception e){throw new AssertionError(e);}});
                for(int i=0;i<60;i++){
                    Field current=bridgeClass.getDeclaredField("current");current.setAccessible(true);resized=current.get(null);
                    if(resized!=adapter&&resized!=null&&field(resized,"manager")!=null&&"Font resize draft 123".equals(bridgeClass.getMethod("draftText").invoke(resized)))break;
                    Thread.sleep(100);
                }
                if(resized==adapter||!(Integer.valueOf(chosen).equals(bridgeClass.getMethod("fontSize").invoke(resized))))throw new AssertionError("Font choice did not recreate and persist");
                if(!"Font resize draft 123".equals(bridgeClass.getMethod("draftText").invoke(resized)))throw new AssertionError("Font resizing cleared draft");
                Activity owner=(Activity)field(resized,"activity");float actual=owner.getResources().getConfiguration().fontScale;
                if(owner.getResources().getConfiguration().densityDpi!=originalDensity)throw new AssertionError("Font choice changed app density");
                float expected=android.content.res.Resources.getSystem().getConfiguration().fontScale*chosen/13f;
                if(Math.abs(actual-expected)>.01f)throw new AssertionError("Original Compose font scale not applied: "+actual+" vs "+expected);
                result.putString("font_resize","PASS: font choice persists; original Activity fontScale matches selection; native UI recreates; nonempty draft survives");
            }finally{
                final Object afterResize=resized;
                checkedMain(()->{try{
                    bridgeClass.getMethod("draft",String.class).invoke(afterResize,preservedDraft);
                    bridgeClass.getMethod("setFontSize",int.class).invoke(afterResize,originalFont);
                }catch(Exception e){throw new AssertionError(e);}});
                Thread.sleep(600);
            }
            finish(Activity.RESULT_OK,result);
        }catch(Throwable e){result.putString("result","FAIL: "+e);finish(Activity.RESULT_CANCELED,result);}
    }
}
