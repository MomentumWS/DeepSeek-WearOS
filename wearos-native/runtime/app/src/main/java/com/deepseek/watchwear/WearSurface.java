package com.deepseek.watchwear;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Button;
import android.content.res.ColorStateList;
import android.graphics.drawable.RippleDrawable;
import android.widget.Toast;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;
import androidx.wear.widget.WearableRecyclerView;
import androidx.wear.widget.WearableLinearLayoutManager;
import androidx.wear.widget.SwipeDismissFrameLayout;
import org.json.JSONArray;
import org.json.JSONObject;
import java.lang.reflect.Method;
import java.util.ArrayList;

/** Official Wear Views and AndroidX paging, sharing the host's original session. */
public final class WearSurface extends FrameLayout {
    final Activity host;
    final Object bridge;
    final ViewPager2 pager;
    final WearableRecyclerView reader, options;
    final Rows readingRows = new Rows(), optionRows = new Rows();
    final EditText editor;
    final Dots dots;
    final TextView heading;
    final ScrollRing ring;
    Button sendButton;
    final Button composeEntry;
    boolean chromeHidden;
    boolean fontOptions;
    int scrollDistance;
    final SwipeDismissFrameLayout swipe;
    final Handler handler = new Handler();
    String lastMessages = "", lastSession = "";
    boolean syncing;
    float touchX,touchY,lastDragX;
    boolean pagingGesture;
    boolean waitingSend;
    String submittedText;
    final Runnable refresh = new Runnable() {
        public void run() {
            if (!isAttachedToWindow() || getVisibility() != VISIBLE) return;
            update(); handler.postDelayed(this, 400);
        }
    };

    public static View create(Activity host, Context resourcesContext, Object bridge) {
        return new WearSurface(host, resourcesContext, bridge);
    }
    WearSurface(Activity activity, Context context, Object delegate) {
        super(context); host = activity; bridge = delegate;
        setBackgroundColor(Color.TRANSPARENT);
        setClickable(true);
        pager = new ViewPager2(context); pager.setOffscreenPageLimit(2);
        reader = list(context);
        // Conversations should begin at the top safe edge. Centering the first item
        // leaves a false blank area and pushes the reply behind the composer.
        reader.setEdgeItemsCenteringEnabled(false);
        reader.setPadding(dp(30),dp(6),dp(30),dp(6));
        reader.setAdapter(readingRows);
        options = list(context); options.setAdapter(optionRows);
        FrameLayout input = new FrameLayout(context);
        LinearLayout column = new LinearLayout(context); column.setOrientation(LinearLayout.VERTICAL);
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER);
        cp.setMargins(dp(36), dp(6), dp(36), dp(6)); input.addView(column, cp);
        editor = new EditText(context); editor.setTextSize(font(14)); editor.setGravity(Gravity.TOP);
        editor.setHint("输入消息"); editor.setTextColor(Color.BLACK); editor.setHintTextColor(0xff888888);
        editor.setPadding(dp(12), dp(10), dp(12), dp(10)); editor.setBackground(shape(0xfff3f5fa));
        editor.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        editor.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        editor.setSingleLine(false); editor.setMaxLines(4); editor.setMinLines(3);
        column.addView(editor, new LinearLayout.LayoutParams(-1, dp(82)));
        sendButton = button("发送", () -> {
            String text = editor.getText().toString();
            if (text.trim().isEmpty()) { toast("请先输入消息"); return; }
            hideKeyboard();
            if (Boolean.TRUE.equals(call("send", new Class<?>[]{String.class}, text))) {
                waitingSend=true;submittedText=text;editor.setEnabled(false);
                sendButton.setEnabled(false);sendButton.setText("提交中…");update();
            }
        });
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, dp(48)); sp.topMargin = dp(8);
        column.addView(sendButton, sp);
        editor.setOnEditorActionListener((v, action, event) -> {
            if (action == EditorInfo.IME_ACTION_DONE) { hideKeyboard(); return true; }
            return false;
        });
        editor.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int st, int count, int after) {}
            public void onTextChanged(CharSequence s, int st, int before, int count) {
                if (!syncing) call("draft", new Class<?>[]{String.class}, s.toString());
            }
            public void afterTextChanged(Editable e) {}
        });
        View[] pages = {reader, input, options};
        pager.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            public int getItemCount() { return 3; }
            public int getItemViewType(int position) { return position; }
            public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int type) {
                FrameLayout frame = new PageHost(context); frame.setLayoutParams(new RecyclerView.LayoutParams(-1, -1));
                frame.addView(pages[type], new FrameLayout.LayoutParams(-1,-1));
                return new RecyclerView.ViewHolder(frame) {};
            }
            public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {}
        });
        swipe = new EdgeSwipe(context);
        swipe.setBackgroundColor(Color.WHITE);
        swipe.setBackButtonDismissible(false);
        FrameLayout.LayoutParams body = new FrameLayout.LayoutParams(-1,-1);
        body.topMargin=dp(46);body.bottomMargin=dp(80);
        swipe.addView(pager,body);
        swipe.addCallback(new SwipeDismissFrameLayout.Callback(){
            @Override public void onSwipeStarted(SwipeDismissFrameLayout layout){hideKeyboard();call("revealOriginal",new Class<?>[0]);}
            @Override public void onSwipeCanceled(SwipeDismissFrameLayout layout){call("hideOriginal",new Class<?>[0]);}
            @Override public void onDismissed(SwipeDismissFrameLayout layout){hideKeyboard();call("original",new Class<?>[0]);}
        });
        addView(swipe, new FrameLayout.LayoutParams(-1,-1));
        heading = text("DeepSeek", 12); heading.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams hp = new FrameLayout.LayoutParams(dp(140), dp(28), Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        hp.topMargin = dp(16); swipe.addView(heading, hp);
        dots = new Dots(context);
        FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(dp(70), dp(16), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        ip.bottomMargin = dp(10); swipe.addView(dots, ip);
        composeEntry=button("发消息…",()->{setChromeHidden(false);pager.setCurrentItem(1,false);});
        composeEntry.setTextSize(font(12));composeEntry.setTextColor(0xff8a8d94);composeEntry.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        GradientDrawable composerShape=shape(Color.WHITE);composerShape.setStroke(dp(1),0xffe7e9ee);
        composeEntry.setBackground(new android.graphics.drawable.InsetDrawable(new RippleDrawable(ColorStateList.valueOf(0x22456bff),composerShape,null),0,dp(8),0,dp(8)));
        // setBackground() clears a Button's background padding on some Wear builds.
        composeEntry.setPadding(dp(12),0,dp(12),0);
        FrameLayout.LayoutParams composerPosition=new FrameLayout.LayoutParams(dp(146),dp(48),Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
        composerPosition.bottomMargin=dp(30);swipe.addView(composeEntry,composerPosition);
        ring = new ScrollRing(context);
        swipe.addView(ring, new FrameLayout.LayoutParams(-1,-1));
        RecyclerView.OnScrollListener scroll = new RecyclerView.OnScrollListener() {
            public void onScrolled(RecyclerView view,int x,int y) {
                ring.invalidate();
                if(view==reader&&view.getScrollState()==RecyclerView.SCROLL_STATE_DRAGGING)readingScroll(y);
            }
            public void onScrollStateChanged(RecyclerView view,int state) {
                if(view==reader&&state==RecyclerView.SCROLL_STATE_IDLE)finishReadingScroll();
            }
        };
        reader.addOnScrollListener(scroll);options.addOnScrollListener(scroll);
        pager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            public void onPageSelected(int index) {
                setChromeHidden(false);
                composeEntry.setVisibility(index==0?View.VISIBLE:View.GONE);
                FrameLayout.LayoutParams body=(FrameLayout.LayoutParams)pager.getLayoutParams();
                body.topMargin=dp(46);body.bottomMargin=dp(index==0?80:30);pager.setLayoutParams(body);
                heading.setText(index==2&&fontOptions?"字体大小":new String[]{"DeepSeek", "输入消息", "DeepSeek · 选项"}[index]);
                dots.index = index; dots.invalidate();
                ring.invalidate();
                if (index != 1) hideKeyboard();
                if (index == 0) reader.requestFocus(); else if (index == 2) options.requestFocus();
            }
        });
        showOptions(); update();
        setFocusable(true);
    }
    WearableRecyclerView list(Context context) {
        WearableRecyclerView list = new WearableRecyclerView(context);
        list.setLayoutManager(new WearableLinearLayoutManager(context, new WearableLinearLayoutManager.LayoutCallback() {
            @Override public void onLayoutFinished(View child, RecyclerView parent) {
                // Official Wear LayoutCallback pattern: largest at the viewport center,
                // progressively smaller toward either edge. No vertical displacement.
                float distance=Math.abs((child.getTop()+child.getHeight()/2f)/Math.max(1,parent.getHeight())-.5f);
                float scale=1f-Math.min(.28f,distance*.55f);
                child.setPivotX(child.getWidth()/2f);child.setPivotY(child.getHeight()/2f);
                child.setScaleX(scale);child.setScaleY(scale);child.setTranslationY(0);
                boolean user=child.getTag() instanceof Integer&&((Integer)child.getTag())==1;
                int left=user?parent.getWidth()-child.getWidth()-dp(28):(parent.getWidth()-child.getWidth())/2;
                child.offsetLeftAndRight(left-child.getLeft());
            }
        }));
        list.setEdgeItemsCenteringEnabled(true);
        list.setPadding(dp(30), 0, dp(30), 0); list.setClipToPadding(false);
        list.setItemAnimator(null);
        list.setVerticalScrollBarEnabled(true); list.setFocusable(true); list.setFocusableInTouchMode(true);
        list.setOnGenericMotionListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_SCROLL && event.isFromSource(InputDevice.SOURCE_ROTARY_ENCODER)) {
                int delta=-(int)(event.getAxisValue(MotionEvent.AXIS_SCROLL) * dp(48));
                list.scrollBy(0,delta);
                if(list==reader){readingScroll(delta);finishReadingScroll();}
                return true;
            }
            return false;
        });
        return list;
    }
    void showOptions() {
        fontOptions=false;
        if(pager.getCurrentItem()==2)heading.setText("DeepSeek · 选项");
        optionRows.items.clear();
        boolean thinking = Boolean.TRUE.equals(call("thinking", new Class<?>[0]));
        boolean search = Boolean.TRUE.equals(call("searching", new Class<?>[0]));
        optionRows.items.add(new Row("深度思考 · " + (thinking ? "开启" : "关闭"), () -> {call("toggle", new Class<?>[]{boolean.class}, true); showOptions();}));
        optionRows.items.add(new Row("联网搜索 · " + (search ? "开启" : "关闭"), () -> {call("toggle", new Class<?>[]{boolean.class}, false); showOptions();}));
        optionRows.items.add(new Row("两种界面字体 · "+call("fontSize",new Class<?>[0])+"sp",this::showFontOptions));
        optionRows.items.add(new Row("新建对话", () -> {call("newChat", new Class<?>[0]); update(); pager.setCurrentItem(0, false);}));
        optionRows.items.add(new Row("历史对话", this::showHistory));
        optionRows.items.add(new Row("原版登录 / 设置 / 附件", () -> {hideKeyboard(); call("original", new Class<?>[0]);}));
        optionRows.notifyDataSetChanged();
    }
    void showFontOptions() {
        int size=((Number)call("fontSize",new Class<?>[0])).intValue();
        fontOptions=true;
        if(pager.getCurrentItem()==2)heading.setText("字体大小");
        optionRows.items.clear();
        optionRows.items.add(new Row("‹ 返回选项",this::showOptions));
        optionRows.items.add(new Row("字体大小 · "+size+"sp",null));
        optionRows.items.add(new Row("减小字号 · "+Math.max(10,size-1)+"sp",()->setFont(size-1)));
        optionRows.items.add(new Row("增大字号 · "+Math.min(14,size+1)+"sp",()->setFont(size+1)));
        optionRows.items.add(new Row("恢复默认 · 11sp",()->setFont(11)));
        optionRows.notifyDataSetChanged();options.scrollToPosition(0);
    }
    void setFont(int size) {
        if(size<10||size>14){toast(size<10?"已经是最小字号":"已经是最大字号");return;}
        call("setFontSize",new Class<?>[]{int.class},size);
    }
    public void fontPage(){showFontOptions();pager.setCurrentItem(2,false);}
    void showHistory() {
        JSONArray history = array(call("history", new Class<?>[0]));
        optionRows.items.clear(); optionRows.items.add(new Row("‹ 返回选项", this::showOptions));
        for (int i=0; i<history.length(); i++) {
            JSONObject item = history.optJSONObject(i); if (item == null) continue;
            String id = item.optString("id"); String title = item.optString("title", "对话");
            optionRows.items.add(new Row(title, () -> {call("openChat", new Class<?>[]{String.class}, id); update(); pager.setCurrentItem(0,false);}));
        }
        if (history.length() == 0) optionRows.items.add(new Row("暂无历史对话", null));
        optionRows.notifyDataSetChanged(); options.scrollToPosition(0);
    }
    void update() {
        if(waitingSend){
            String status=String.valueOf(call("sendStatus",new Class<?>[0]));
            if("queued".equals(status)||"failed".equals(status)){
                waitingSend=false;editor.setEnabled(true);sendButton.setEnabled(true);sendButton.setText("发送");
                if("queued".equals(status)){
                    if(editor.getText().toString().equals(submittedText))editor.setText("");
                    pager.setCurrentItem(0,false);
                }
            }
        }
        String session = String.valueOf(call("session", new Class<?>[0]));
        boolean changedSession = !lastSession.equals(session); lastSession = session;
        String json = String.valueOf(call("messages", new Class<?>[0]));
        if (pager.getScrollState()==ViewPager2.SCROLL_STATE_IDLE && (changedSession || !lastMessages.equals(json))) {
            boolean atEnd = !reader.canScrollVertically(1);
            lastMessages = json; readingRows.items.clear();
            JSONArray messages = array(json);
            for (int i=0; i<messages.length(); i++) {
                JSONObject item = messages.optJSONObject(i); if (item == null) continue;
                String content = item.optString("text"); boolean user=item.optString("role").equals("USER");
                if(user)content=content.trim();
                if(content.isEmpty())continue;
                // Small independently scrollable blocks keep each paragraph inside the round viewport.
                int start=0;
                while (start < content.length()) {
                    int end = Math.min(start+100, content.length());
                    if (end < content.length() && Character.isHighSurrogate(content.charAt(end-1))) end--;
                    String part = content.substring(start,end);
                    readingRows.items.add(new Row(part, null,user?1:2)); start=end;
                }
            }
            if (readingRows.items.isEmpty()) {
                readingRows.items.add(new Row("你好，我能帮什么忙？", null,2));
            }
            readingRows.notifyDataSetChanged();
            if (changedSession) {setChromeHidden(false);reader.scrollToPosition(0);}
            else if (atEnd && reader.getScrollState()==RecyclerView.SCROLL_STATE_IDLE) reader.scrollToPosition(readingRows.items.size()-1);
        }
        if (!editor.hasFocus() || changedSession) {
            Object draft = call("draftText", new Class<?>[0]);
            String value = draft instanceof String ? (String)draft : "";
            if (!editor.getText().toString().equals(value)) {
                syncing=true; editor.setText(value); editor.setSelection(value.length()); syncing=false;
            }
        }
    }
    /** User scrolling only: layout/stream updates never hide the controls. */
    public void readingScroll(int dy){
        if(pager.getCurrentItem()!=0||dy==0)return;
        scrollDistance=Math.max(-dp(48),Math.min(dp(48),scrollDistance+dy));
    }
    public void finishReadingScroll(){
        if(scrollDistance>=dp(12))setChromeHidden(true);
        else if(scrollDistance<=-dp(18))setChromeHidden(false);
        scrollDistance=0;
    }
    public void setChromeHidden(boolean hidden){
        if(pager.getCurrentItem()!=0)hidden=false;
        if(chromeHidden==hidden)return;
        chromeHidden=hidden;scrollDistance=0;
        if(hidden)hideKeyboard();
        animateChrome(heading,hidden,-dp(14));
        animateChrome(dots,hidden,dp(14));
        animateChrome(composeEntry,hidden||pager.getCurrentItem()!=0,dp(28));
        ring.animate().cancel();ring.animate().alpha(hidden?0f:1f).setDuration(160).start();
        WearableLinearLayoutManager layout=(WearableLinearLayoutManager)reader.getLayoutManager();
        int position=layout.findFirstVisibleItemPosition();View anchor=layout.findViewByPosition(position);
        int screenTop=anchor==null?0:anchor.getTop()+pager.getTop();
        FrameLayout.LayoutParams body=(FrameLayout.LayoutParams)pager.getLayoutParams();
        body.topMargin=dp(hidden?14:46);body.bottomMargin=dp(hidden?14:pager.getCurrentItem()==0?80:30);
        pager.setLayoutParams(body);
        if(anchor!=null)reader.post(()->layout.scrollToPositionWithOffset(position,screenTop-pager.getTop()-reader.getPaddingTop()));
    }
    void animateChrome(View view,boolean hidden,float shift){
        view.animate().cancel();
        if(!hidden){view.setVisibility(VISIBLE);view.setAlpha(0f);view.setTranslationY(shift);}
        view.animate().alpha(hidden?0f:1f).translationY(hidden?shift:0).setDuration(160)
            .withEndAction(()->{if(hidden&&chromeHidden)view.setVisibility(INVISIBLE);}).start();
    }
    @Override public boolean dispatchTouchEvent(MotionEvent event){
        boolean restore=event.getActionMasked()==MotionEvent.ACTION_UP&&chromeHidden&&!pagingGesture
            &&Math.abs(event.getX()-touchX)<dp(8)&&Math.abs(event.getY()-touchY)<dp(8)
            &&event.getEventTime()-event.getDownTime()<500;
        boolean handled=super.dispatchTouchEvent(event);
        if(restore)setChromeHidden(false);
        return handled;
    }
    @Override public void requestDisallowInterceptTouchEvent(boolean disallow){
        // Keep the axis recognizer informed; vertical gestures still pass to children.
        super.requestDisallowInterceptTouchEvent(false);
    }
    @Override public boolean onInterceptTouchEvent(MotionEvent event){
        if(event.getActionMasked()==MotionEvent.ACTION_DOWN){
            touchX=lastDragX=event.getX();touchY=event.getY();pagingGesture=false;
        }else if(event.getActionMasked()==MotionEvent.ACTION_MOVE&&touchX>getWidth()*.1f){
            float x=Math.abs(event.getX()-touchX),y=Math.abs(event.getY()-touchY);
            if(x>android.view.ViewConfiguration.get(getContext()).getScaledTouchSlop()&&x>y*1.5f&&pager.getScrollState()==ViewPager2.SCROLL_STATE_IDLE){
                pagingGesture=true;return true;
            }
        }
        return super.onInterceptTouchEvent(event);
    }
    @Override public boolean onTouchEvent(MotionEvent event){
        if(!pagingGesture)return super.onTouchEvent(event);
        if(event.getActionMasked()==MotionEvent.ACTION_MOVE){
            if(pager.isFakeDragging()||pager.beginFakeDrag()){
                pager.fakeDragBy(event.getX()-lastDragX);lastDragX=event.getX();
            }
        }else if(event.getActionMasked()==MotionEvent.ACTION_UP||event.getActionMasked()==MotionEvent.ACTION_CANCEL){
            if(pager.isFakeDragging())pager.endFakeDrag();pagingGesture=false;
        }
        return true;
    }
    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); handler.post(refresh); }
    @Override protected void onDetachedFromWindow() { handler.removeCallbacks(refresh); super.onDetachedFromWindow(); }
    @Override protected void onVisibilityChanged(View v,int visibility) {
        super.onVisibilityChanged(v,visibility);
        if (handler != null) {handler.removeCallbacks(refresh); if (getVisibility()==VISIBLE) handler.post(refresh);}
        if(v==this&&visibility==VISIBLE&&swipe!=null){swipe.animate().cancel();swipe.setTranslationX(0);swipe.setAlpha(1);}
    }
    void hideKeyboard() {
        ((InputMethodManager)host.getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(editor.getWindowToken(),0);
        editor.clearFocus();
    }
    public void back() {
        hideKeyboard();
        if (pager.getCurrentItem()!=0) pager.setCurrentItem(0,false);
        else call("original",new Class<?>[0]);
    }
    Object call(String name, Class<?>[] types, Object... args) {
        try {Method method=bridge.getClass().getMethod(name,types); return method.invoke(bridge,args);}
        catch (Exception e) {android.util.Log.e("WearNative", "Bridge "+name, e); return null;}
    }
    JSONArray array(Object value) {try {return new JSONArray(String.valueOf(value));} catch(Exception e){return new JSONArray();}}
    void toast(String message) {Toast.makeText(host,message,Toast.LENGTH_SHORT).show();}
    int dp(float value) {return Math.round(value*getResources().getDisplayMetrics().density);}
    GradientDrawable shape(int color) {GradientDrawable s=new GradientDrawable();s.setColor(color);s.setCornerRadius(dp(24));return s;}
    float font(float size){Object value=call("fontSize",new Class<?>[0]);return size*(value instanceof Number?((Number)value).intValue():11)/13f;}
    TextView text(String label,float size) {TextView t=new TextView(getContext());t.setText(label);t.setTextSize(font(size));t.setTextColor(Color.BLACK);return t;}
    Button button(String label,Runnable action) {
        Button t=new Button(getContext());t.setText(label);t.setTextSize(font(14));t.setAllCaps(false);
        t.setMinHeight(dp(48));t.setMinimumHeight(dp(48));t.setMinWidth(0);t.setMinimumWidth(0);t.setPadding(dp(12),dp(8),dp(12),dp(8));
        t.setGravity(Gravity.CENTER); t.setTextColor(Color.WHITE);
        t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33ffffff),shape(0xff456bff),null));
        t.setOnClickListener(v->action.run()); return t;
    }
    /** Only the screen edge starts dismissal; body gestures belong to the pager/list. */
    static final class EdgeSwipe extends SwipeDismissFrameLayout {
        boolean edge;
        EdgeSwipe(Context context){super(context);}
        @Override public void requestDisallowInterceptTouchEvent(boolean disallow){
            super.requestDisallowInterceptTouchEvent(edge?false:disallow);
        }
        @Override public boolean onInterceptTouchEvent(MotionEvent event){
            if(event.getActionMasked()==MotionEvent.ACTION_DOWN)edge=event.getX()<=getWidth()*.1f;
            return edge&&super.onInterceptTouchEvent(event);
        }
    }
    /** Lock each gesture to vertical list scrolling or horizontal ViewPager2 paging. */
    static final class PageHost extends FrameLayout {
        float downX,downY;final int slop;
        PageHost(Context context){super(context);slop=android.view.ViewConfiguration.get(context).getScaledTouchSlop();}
        @Override public boolean dispatchTouchEvent(MotionEvent event){
            if(event.getActionMasked()==MotionEvent.ACTION_DOWN){
                downX=event.getX();downY=event.getY();getParent().requestDisallowInterceptTouchEvent(true);
            }else if(event.getActionMasked()==MotionEvent.ACTION_MOVE){
                float x=Math.abs(event.getX()-downX),y=Math.abs(event.getY()-downY);
                if(x>slop||y>slop)getParent().requestDisallowInterceptTouchEvent(y>=x);
            }else if(event.getActionMasked()==MotionEvent.ACTION_UP||event.getActionMasked()==MotionEvent.ACTION_CANCEL){
                getParent().requestDisallowInterceptTouchEvent(false);
            }
            return super.dispatchTouchEvent(event);
        }
    }
    static final class Row {
        final String label;final Runnable action;final int kind;
        Row(String s,Runnable r){this(s,r,0);}
        Row(String s,Runnable r,int style){label=s;action=r;kind=style;}
    }
    final class Rows extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        final ArrayList<Row> items=new ArrayList<>();
        public int getItemCount(){return items.size();}
        public int getItemViewType(int position){Row row=items.get(position);return row.kind==1?2:row.action==null?0:1;}
        public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent,int type){
            TextView t=type==1?button("",()->{}):text("",13);t.setTextSize(font(13));t.setPadding(dp(14),dp(12),dp(14),dp(12));
            if(type==2)t.setMaxWidth(dp(150));
            RecyclerView.LayoutParams lp=new RecyclerView.LayoutParams(type==2?-2:-1,-2);lp.setMargins(dp(9),dp(4),dp(9),dp(4));t.setLayoutParams(lp);
            return new RecyclerView.ViewHolder(t){};
        }
        public void onBindViewHolder(RecyclerView.ViewHolder holder,int position){
            Row row=items.get(position);TextView t=(TextView)holder.itemView;t.setText(row.label);
            t.setTag(row.kind);t.setMinHeight(dp(row.kind==0?48:32));t.setMinimumHeight(dp(row.kind==0?48:32));
            t.setGravity(row.kind==1?Gravity.END|Gravity.CENTER_VERTICAL:row.action==null?Gravity.START|Gravity.CENTER_VERTICAL:Gravity.CENTER);
            t.setPadding(dp(row.kind==2?5:12),dp(row.kind==2?7:10),dp(row.kind==2?5:12),dp(row.kind==2?7:10));
            t.setTextColor(Color.BLACK);
            t.setBackground(row.kind==2?null:row.kind==1?shape(0xffedf3ff):row.action==null?shape(0xfff3f5fa):new RippleDrawable(ColorStateList.valueOf(0x33456bff),shape(0xffe8edff),null));
            t.setOnClickListener(row.action==null ? null : v->row.action.run());
            t.setOnLongClickListener(row.action==null ? v->{
                android.content.ClipboardManager clipboard=(android.content.ClipboardManager)host.getSystemService(Context.CLIPBOARD_SERVICE);
                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("DeepSeek",row.label));toast("已复制");return true;
            }:null);
        }
    }
    final class Dots extends View {
        int index;final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        Dots(Context c){super(c);setContentDescription("阅读、输入、选项，左右滑动切换");}
        protected void onDraw(Canvas c){paint.setColor(0xff292929);c.drawRoundRect(dp(12),0,getWidth()-dp(12),getHeight(),getHeight()/2f,getHeight()/2f,paint);for(int i=0;i<3;i++){paint.setColor(i==index?Color.WHITE:0xff767676);c.drawCircle(getWidth()/2f+(i-1)*dp(12),getHeight()/2f,dp(i==index?3:2),paint);}}
    }
    final class ScrollRing extends View {
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        ScrollRing(Context c){super(c);setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);}
        protected void onDraw(Canvas canvas) {
            int page=pager.getCurrentItem();if(page==1)return;
            RecyclerView list=page==0?reader:options;
            int range=list.computeVerticalScrollRange(), extent=list.computeVerticalScrollExtent(), offset=list.computeVerticalScrollOffset();
            if(range<=extent)return;
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeWidth(dp(2));
            float pad=dp(4), span=36, thumb=Math.max(6,span*extent/range), position=(span-thumb)*Math.max(0,Math.min(1,offset/(float)(range-extent)));
            paint.setColor(0xffe2e6ef);canvas.drawArc(pad,pad,getWidth()-pad,getHeight()-pad,-18,span,false,paint);
            paint.setColor(0xff456bff);canvas.drawArc(pad,pad,getWidth()-pad,getHeight()-pad,-18+position,thumb,false,paint);
        }
    }
}
