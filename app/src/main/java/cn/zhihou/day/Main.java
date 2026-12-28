package cn.zhihou.day;

import android.app.*;
import android.os.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.view.animation.*;
import android.widget.*;
import android.text.InputFilter;
import android.text.TextUtils;
import android.net.Uri;
import android.provider.Settings;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import static cn.zhihou.day.Book.*;

public class Main extends Activity {
    static final int WHITE=0xffffffff,INK=0xff152637,BLUE=0xff245ecb,SOFT=0xff63758c,
        LINE=0xffe4ebf4,PALE=0xffedf4ff,CLOUD=0xfff5f8fc,W=-1,H=-2;
    static final int C=Gravity.CENTER,V=Gravity.CENTER_VERTICAL;
    Book book;
    FrameLayout root,stage;
    LinearLayout bar,body,footer;
    ScrollView scroll;
    LocalDate today=LocalDate.now(),focus=today;
    int tab=0,backScroll=0,scope=0,count=8;
    Event detail;
    boolean food=false,second=false,ready=false;
    Runnable onGrant;
    final Handler timer=new Handler(Looper.getMainLooper());
    final Runnable rollover=new Runnable(){public void run(){
        if(!LocalDate.now().equals(today)){
            today=LocalDate.now();focus=today;detail=null;redraw(0);
        }
        timer.postDelayed(this,30000);
    }};
    int dp(float u){return Math.round(getResources().getDisplayMetrics().density*u);}
    int dim(int d){return d<0?d:dp(d);}
    LinearLayout box(boolean horizontal){
        LinearLayout v=new LinearLayout(this);v.setOrientation(horizontal?0:1);
        if(horizontal)v.setGravity(V);return v;
    }
    LinearLayout row(){return box(true);}
    LinearLayout col(){return box(false);}
    <T extends View>T put(LinearLayout host,T v,int w,int h,float flex){
        host.addView(v,new LinearLayout.LayoutParams(dim(w),dim(h),flex));return v;
    }
    <T extends View>T add(LinearLayout host,T v,int w,int h){return put(host,v,w,h,0);}
    <T extends View>T append(LinearLayout host,T v){return add(host,v,W,H);}
    <T extends View>T fill(LinearLayout host,T v){return put(host,v,0,H,1);}
    void gap(LinearLayout host,int n){add(host,new Space(this),n,n);}
    void flex(LinearLayout host){put(host,new Space(this),0,0,1);}
    void pad(View v,int x,int y){v.setPadding(dp(x),dp(y),dp(x),dp(y));}
    GradientDrawable bg(int c,int r,int border){
        GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(dp(r));if(border!=0)g.setStroke(Math.max(1,dp(.8f)),border);return g;
    }
    TextView t(String s,float size,int color,boolean bold){
        TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setIncludeFontPadding(false);v.setTextColor(color);
        if(bold)v.getPaint().setFakeBoldText(true);v.setGravity(V);v.setLineSpacing(dp(2),1);return v;
    }
    TextView muted(String s){return t(s,13,SOFT,false);}
    TextView center(String s,float size,int color,boolean bold){TextView v=t(s,size,color,bold);v.setGravity(C);return v;}
    void single(TextView v){v.setSingleLine(true);v.setEllipsize(TextUtils.TruncateAt.END);}
    ImageView icon(int id,int color,int size){
        ImageView i=new ImageView(this);i.setImageResource(id);i.setColorFilter(color);i.setScaleType(ImageView.ScaleType.FIT_CENTER);
        i.setMinimumWidth(dp(size));i.setMinimumHeight(dp(size));return i;
    }
    <T extends View>T tap(T v,Runnable action){
        v.setOnClickListener(x->action.run());v.setFocusable(true);
        v.setOnTouchListener((x,e)->{
            if(e.getActionMasked()==0)x.animate().scaleX(.956f).scaleY(.956f).setDuration(100).start();
            if(e.getActionMasked()==1||e.getActionMasked()==3)x.animate().scaleX(1).scaleY(1).setDuration(185).setInterpolator(new OvershootInterpolator(.65f)).start();
            return false;
        });return v;
    }
    ImageView tool(int id,String label,int color,Runnable action){
        ImageView i=icon(id,color,21);pad(i,11,11);i.setContentDescription(label);
        i.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x20245ecb),null,bg(WHITE,50,0)));return tap(i,action);
    }
    LinearLayout button(String s,int res,boolean primary,Runnable go){
        LinearLayout b=row();b.setGravity(C);int fg=primary?WHITE:BLUE;
        b.setBackground(bg(primary?BLUE:PALE,15,0));pad(b,8,0);
        if(res!=0){add(b,icon(res,fg,18),18,18);gap(b,7);}
        TextView l=center(s,14.5f,fg,true);single(l);add(b,l,H,H);return tap(b,go);
    }
    void line(LinearLayout host){View l=new View(this);l.setBackgroundColor(LINE);host.addView(l,new LinearLayout.LayoutParams(W,Math.max(1,dp(.55f))));}
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    void copy(String s){
        ClipboardManager cb=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
        cb.setPrimaryClip(ClipData.newPlainText("知候",s));if(Build.VERSION.SDK_INT<33)toast("已复制");
    }
    void share(String s){startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,s),"分享这句话"));}
    void enter(View v,int delay){
        v.setAlpha(0);v.setTranslationY(dp(9));v.animate().alpha(1).translationY(0).setStartDelay(delay).setDuration(260).setInterpolator(new DecelerateInterpolator()).start();
    }
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        book=new Book(this);
        root=new FrameLayout(this);root.setBackgroundColor(WHITE);
        LinearLayout shell=col();
        root.addView(shell,new FrameLayout.LayoutParams(Math.min(dp(560),getResources().getDisplayMetrics().widthPixels),W,Gravity.CENTER_HORIZONTAL));
        if(Build.VERSION.SDK_INT>=30){
            getWindow().setDecorFitsSystemWindows(false);
            root.setOnApplyWindowInsetsListener((v,i)->{
                Insets in=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
                v.setPadding(in.left,in.top,in.right,in.bottom);return i;
            });
        }
        bar=add(shell,row(),W,61);bar.setPadding(dp(21),0,dp(9),0);
        stage=put(shell,new FrameLayout(this),W,0,1);
        line(shell);footer=add(shell,row(),W,68);pad(footer,8,0);
        setContentView(root);
        if(Build.VERSION.SDK_INT>=30&&getWindow().getInsetsController()!=null)
            getWindow().getInsetsController().setSystemBarsAppearance(24,24);
        if(b!=null){tab=b.getInt("page");focus=LocalDate.parse(b.getString("focus"));food=b.getBoolean("food");restoreDetail(b.getString("key"));}
        else readIntent(getIntent());
        redraw(0);
    }
    void restoreDetail(String key){
        if(key==null)return;
        for(Event e:book.on(focus))if(e.key().equals(key))detail=e;
        if(detail==null&&book.first(focus).key().equals(key))detail=book.first(focus);
    }
    void readIntent(Intent intent){
        String d=intent.getStringExtra("date");if(d==null)return;
        try{LocalDate target=LocalDate.parse(d);if(target.isBefore(START)||target.isAfter(END))return;
            focus=target;tab=1;detail=null;restoreDetail(intent.getStringExtra("event"));
        }catch(Exception ignored){}
    }
    @Override public void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);readIntent(i);redraw(0);}
    @Override public void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);out.putInt("page",tab);out.putString("focus",focus.toString());out.putBoolean("food",food);
        if(detail!=null){out.putString("key",detail.key());out.putString("focus",detail.date.toString());}
    }
    @Override public void onResume(){
        super.onResume();timer.removeCallbacks(rollover);rollover.run();Alarms.deliverOrArm(this,book);
        if(ready&&tab==3)refresh();ready=true;
    }
    @Override public void onPause(){timer.removeCallbacks(rollover);super.onPause();}
    @Override public void onBackPressed(){if(detail!=null)closeDetail();else if(tab!=0)go(0);else super.onBackPressed();}
    void closeDetail(){detail=null;redraw(backScroll);}
    void go(int i){
        if(tab==i&&detail==null&&tab!=1){scroll.smoothScrollTo(0,0);return;}
        detail=null;tab=i;focus=today;count=8;scope=0;second=false;redraw(0);
    }
    void open(Event e){if(detail==null)backScroll=scroll.getScrollY();detail=e;second=false;redraw(0);}
    void refresh(){redraw(scroll.getScrollY());}
    void redraw(int pos){
        ScrollView old=scroll;
        if(old!=null){
            old.setEnabled(false);old.animate().alpha(0).translationY(-dp(7)).setDuration(120).withEndAction(()->stage.removeView(old)).start();
        }
        bar.removeAllViews();footer.removeAllViews();
        scroll=new ScrollView(this);scroll.setVerticalScrollBarEnabled(false);scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        body=col();body.setPadding(dp(19),dp(5),dp(19),dp(28));scroll.addView(body,new ScrollView.LayoutParams(W,H));
        stage.addView(scroll,new FrameLayout.LayoutParams(W,W));
        nav();
        if(detail!=null){
            add(bar,tool(R.drawable.ic_chevron_left,"返回",INK,this::closeDetail),42,42);
            fill(bar,t("日子详情",19,INK,true));
            if(detail.custom())add(bar,tool(R.drawable.ic_trash_2,"删除",SOFT,()->removeCustom(detail)),44,44);
            add(bar,star(detail),44,44);
            feature(detail,true);
        }else{
            String[] titles={"知候","月历","收藏","提醒"};
            if(tab==0){
                ImageView mark=new ImageView(this);mark.setImageResource(R.drawable.mark);add(bar,mark,29,29);gap(bar,8);
            }
            add(bar,t(titles[tab],22,INK,true),H,H);
            if(tab==0){gap(bar,12);TextView tag=muted("记时令，也记挂人");single(tag);fill(bar,tag);}
            else flex(bar);
            if(tab==1)add(bar,tap(center("今天",14,BLUE,true),()->{focus=today;redraw(0);}),52,44);
            if(tab==3)add(bar,tool(R.drawable.ic_settings_2,"系统通知设置",INK,this::settings),44,44);
            else add(bar,tool(R.drawable.ic_plus,"添加日子",INK,()->custom(tab==1?focus:today)),44,44);
            if(tab==0)home();else if(tab==1)calendarPage();else if(tab==2)saved();else reminders();
        }
        ScrollView current=scroll;
        current.post(()->current.scrollTo(0,pos));
        for(int j=0;j<body.getChildCount();j++)if(!(body.getChildAt(j) instanceof Space))enter(body.getChildAt(j),Math.min(j*16,100));
    }
    void nav(){
        String[] labels={"今日","月历","收藏","提醒"};
        int[] ids={R.drawable.ic_sun,R.drawable.ic_calendar_days,R.drawable.ic_bookmark,R.drawable.ic_bell};
        for(int j=0;j<4;j++){
            int i=j;boolean active=tab==i;int tone=active?BLUE:SOFT;
            LinearLayout slot=put(footer,col(),0,W,1);slot.setGravity(C);
            ImageView img=icon(ids[i],tone,22);add(slot,img,23,23);gap(slot,3);
            add(slot,center(labels[i],11.8f,tone,active),H,H);
            slot.setSelected(active);tap(slot,()->go(i));if(active){img.setScaleX(.86f);img.setScaleY(.86f);img.animate().scaleX(1).scaleY(1).setDuration(220).start();}
        }
    }
    boolean favorite(Event e){return book.p.getBoolean("fav:"+e.key(),false);}
    ImageView star(Event e){
        boolean on=favorite(e);
        return tool(on?R.drawable.ic_heart:R.drawable.ic_bookmark,on?"取消收藏":"收藏这个日子",on?BLUE:INK,()->{
            book.p.edit().putBoolean("fav:"+e.key(),!on).apply();toast(on?"已取消收藏":"已加入收藏");refresh();
        });
    }
    LinearLayout section(String s,String right,Runnable fn){
        LinearLayout r=add(body,row(),W,46);fill(r,t(s,18,INK,true));
        if(right!=null){LinearLayout end=add(r,row(),H,W);add(end,t(right,13,BLUE,false),H,H);gap(end,3);add(end,icon(R.drawable.ic_chevron_right,BLUE,15),15,15);tap(end,fn);}
        return r;
    }
    void home(){
        Event e=book.first(today);feature(e,false);
        gap(body,14);section("接下来的日子","看月历",()->go(1));
        int i=0;
        for(Map.Entry<LocalDate,List<Event>> r:book.days.tailMap(today).entrySet()){
            if(i>=count)break;
            if(r.getKey().equals(today)&&r.getValue().size()==1)continue;
            for(Event x:r.getValue())if(x!=e){eventRow(x);i++;}
        }
        if(i>=count&&count<80)add(body,tap(center("查看更多",14,BLUE,false),()->{count+=12;refresh();}),W,52);
        else if(i==0)append(body,muted("当前年历已收录至 2035 年底"));
    }

    void feature(Event e,boolean full){
        FrameLayout art=add(body,new FrameLayout(this),W,184);
        art.setBackground(bg(PALE,24,0));art.setClipToOutline(true);art.addView(new Lake(this,e.date),new FrameLayout.LayoutParams(W,W));
        LinearLayout left=col();left.setGravity(V);left.setPadding(dp(20),dp(3),dp(10),0);
        if(!full)tap(left,()->open(e));
        art.addView(left,new FrameLayout.LayoutParams(W,W));
        add(left,t(dateText(e.date),13,0xff395777,false),H,H);gap(left,9);
        TextView title=t(e.name,e.name.length()<=4?36:e.name.length()<=6?27:21,INK,true);
        title.setTypeface(Typeface.SERIF);title.setLetterSpacing(.045f);single(title);
        int area=Math.min(dp(560),getResources().getDisplayMetrics().widthPixels)-dp(92);
        title.setMaxWidth(area);
        add(left,title,H,H);gap(left,10);
        String lunar=book.lunar(e.date,true);
        add(left,t((lunar.isEmpty()?"":"农历"+lunar+"   /   ")+e.kind,12.8f,0xff425c78,false),H,H);
        if(!full){ImageView star=star(e);star.setBackground(bg(0xedffffff,25,0));pad(star,9,9);FrameLayout.LayoutParams fp=new FrameLayout.LayoutParams(dp(38),dp(38),Gravity.RIGHT|Gravity.TOP);fp.setMargins(0,dp(12),dp(12),0);art.addView(star,fp);}
        gap(body,15);
        TextView n=t(e.note,14,SOFT,false);n.setLineSpacing(dp(4),1);append(body,n);
        if(!full&&book.on(today).size()>1){
            LinearLayout r=append(body,row());gap(r,0);
            for(Event other:book.on(today))if(other!=e){
                TextView more=t("也是"+other.name+"  ›",13,BLUE,true);single(more);more.setMaxWidth(dp(150));add(r,tap(more,()->open(other)),H,35);gap(r,14);
            }
        }
        gap(body,16);
        LinearLayout group=append(body,col());
        group.setBackground(bg(WHITE,21,LINE));pad(group,15,15);
        FrameLayout track=add(group,new FrameLayout(this),W,44);track.setBackground(bg(CLOUD,14,0));pad(track,3,3);
        View slider=new View(this);slider.setBackground(bg(WHITE,11,LINE));track.addView(slider,new FrameLayout.LayoutParams(1,W));
        LinearLayout strip=row();track.addView(strip,new FrameLayout.LayoutParams(W,W));
        strip.addOnLayoutChangeListener((v,l,top,r,bt,ol,ot,or,ob)->{
            if(r-l!=or-ol){slider.getLayoutParams().width=(r-l)/2;slider.requestLayout();slider.setTranslationX(food?(r-l)/2f:0);}
        });
        LinearLayout[] tabs=new LinearLayout[2];
        TextView[] labels=new TextView[2];ImageView[] symbols=new ImageView[2];
        for(int j=0;j<2;j++){
            LinearLayout btn=put(strip,row(),0,W,1);tabs[j]=btn;btn.setGravity(C);
            symbols[j]=add(btn,icon(j==0?R.drawable.ic_coffee:R.drawable.ic_utensils,BLUE,17),17,17);gap(btn,6);
            labels[j]=add(btn,t(j==0?"请喝一杯":"一起吃饭",14,INK,true),H,H);
        }
        gap(group,15);
        LinearLayout idea=append(group,row());
        TextView dish=fill(idea,t("",16.5f,INK,true));dish.setMaxLines(2);
        TextView swap=add(idea,center("换一句",13,BLUE,false),60,33);
        TextView words=append(group,t("",16,0xff2b425a,false));words.setLineSpacing(dp(5),1);words.setMinLines(2);
        gap(group,15);
        LinearLayout actions=append(group,row());
        put(actions,button("复制邀约",R.drawable.ic_copy,true,()->copy(words.getText().toString())),0,46,1);
        gap(actions,9);add(actions,button("分享",R.drawable.ic_share_2,false,()->share(words.getText().toString())),94,46);
        Runnable update=()->{
            for(int j=0;j<2;j++){
                boolean active=food==(j==1);
                tabs[j].setSelected(active);
                labels[j].setTextColor(active?BLUE:SOFT);symbols[j].setColorFilter(active?BLUE:SOFT);
            }
            if(strip.getWidth()>0)slider.animate().translationX(food?strip.getWidth()/2f:0).setDuration(230).setInterpolator(new DecelerateInterpolator()).start();
            String item=food?e.meal:e.tea;dish.setText(item);
            String text=food?e.b:e.a;
            if(second)text=e.date.isAfter(today)?
                shortDate(e.date)+"有空吗？想约你去"+(food?"吃顿饭":"坐坐")+"，"+item+"怎么样？":
                (food?"有点想吃":"想请你尝尝")+item+"，你要是有空，一起去吧？";
            words.setText(text);enter(dish,0);enter(words,35);
        };
        update.run();
        for(int j=0;j<2;j++){boolean meal=j==1;
            tap(tabs[j],()->{if(food!=meal){food=meal;second=false;update.run();}});
        }
        tap(swap,()->{second=!second;update.run();});
        if(full){
            gap(body,14);
            if(!e.date.isBefore(today)){
                boolean set=book.wants(e)&&book.enabled()&&Alarms.allowed(this)&&book.notifyAt(e).isAfter(LocalDateTime.now());
                if(!e.kind.equals("日常"))add(body,button(set?"已设提醒 · "+whenLabel(book.notifyAt(e)):"设置提醒",R.drawable.ic_bell,false,()->editAlarm(e)),W,48);
                else add(body,button("为这天添加日程",R.drawable.ic_plus,false,()->custom(e.date)),W,48);
            }
            if(!e.source.isEmpty())add(body,tap(center("查看习俗出处  ↗",13,SOFT,false),()->browse(e.source)),W,48);
            if(!e.custom()&&!e.kind.equals("日常"))append(body,center("喝茶和约饭是邀约建议，各地习俗有别",12,SOFT,false));
        }else if(!book.enabled()||!Alarms.allowed(this)){
            gap(body,11);LinearLayout intro=add(body,row(),W,43);pad(intro,12,0);intro.setBackground(bg(PALE,14,0));
            add(intro,icon(R.drawable.ic_bell,BLUE,17),17,17);gap(intro,8);
            TextView tx=fill(intro,t("提前留意下一个好日子",13,BLUE,false));single(tx);
            add(intro,t("设提醒",13,BLUE,true),H,H);gap(intro,4);add(intro,icon(R.drawable.ic_chevron_right,BLUE,15),15,15);tap(intro,()->go(3));
        }
    }
    void browse(String url){
        Intent i=new Intent(Intent.ACTION_VIEW,Uri.parse(url));i.setPackage("com.android.chrome");
        try{startActivity(i);}catch(ActivityNotFoundException ex){copy(url);toast("未找到 Chrome，已复制资料链接");}
    }
    String whenLabel(LocalDateTime t){return shortDate(t.toLocalDate())+" "+time(t.getHour()*60+t.getMinute());}
    void eventRow(Event e){
        LinearLayout r=add(body,row(),W,78);
        LinearLayout date=add(r,col(),57,H);date.setGravity(C);
        add(date,center(String.format(Locale.ROOT,"%02d.%02d",e.date.getMonthValue(),e.date.getDayOfMonth()),15,BLUE,true),H,H);
        gap(date,3);add(date,center(e.date.equals(today)?"今天":weekday(e.date),12,SOFT,false),H,H);
        gap(r,8);View rule=add(r,new View(this),1,34);rule.setBackgroundColor(LINE);gap(r,14);
        LinearLayout info=fill(r,col());TextView l=append(info,t(e.name,16,INK,true));single(l);gap(info,4);
        TextView sub=append(info,muted(tab==3?whenLabel(book.notifyAt(e))+" 提醒":e.tea+"  /  "+e.meal));single(sub);
        tap(r,()->open(e));
        if(!e.date.isBefore(today)&&!e.kind.equals("日常")){
            boolean on=book.enabled()&&book.wants(e)&&book.notifyAt(e).isAfter(LocalDateTime.now());
            add(r,tool(on?R.drawable.ic_bell_ring:R.drawable.ic_bell,e.name+"提醒",on?BLUE:SOFT,()->editAlarm(e)),44,44);
        }else add(r,icon(R.drawable.ic_chevron_right,SOFT,18),18,18);
        line(body);
    }
    String dayTag(LocalDate date){
        List<Event> events=book.on(date);
        if(events.isEmpty())return book.lunar(date,false);
        Event e=events.get(0);
        if(e.custom()&&e.name.codePointCount(0,e.name.length())>3)return "自定";
        switch(e.name){
            case "世界巧克力日":return "巧克力";
            case "世界意面日":return "意面日";
            case "加拿大感恩节":case "美国感恩节":return "感恩节";
            case "北方小年":return "北小年";
            case "南方小年":return "南小年";
            case "国际咖啡日":return "咖啡日";
            case "国际茶日":return "茶日";
            case "圣安东尼节前夜":return "烤鱼夜";
            case "墨西哥圣烛节":case "法国圣烛节":return "圣烛节";
            case "壮族三月三":return "三月三";
            case "复活节翌日":return "野餐日";
            case "彭斯之夜":return "彭斯夜";
            case "珍珠奶茶日":return "奶茶日";
            case "白色情人节":return "白色情人节";
            case "黑色情人节":return "炸酱面";
            case "草莓蛋糕日":return "蛋糕日";
            case "酸橘汁腌鱼日":return "腌鱼日";
            default:return e.name.codePointCount(0,e.name.length())<=3?e.name:e.name.substring(0,e.name.offsetByCodePoints(0,3));
        }
    }
    void calendarPage(){
        YearMonth month=YearMonth.from(focus);
        LinearLayout r=add(body,row(),W,53);
        TextView heading=fill(r,t(month.getYear()+" 年 "+month.getMonthValue()+" 月",20,INK,true));tap(heading,this::pickDay);
        add(r,tool(R.drawable.ic_chevron_left,"上个月",INK,()->month(-1)),44,44);
        add(r,tool(R.drawable.ic_chevron_right,"下个月",INK,()->month(1)),44,44);
        LinearLayout header=add(body,row(),W,30);
        for(char cc:"一二三四五六日".toCharArray())put(header,center(""+cc,12,SOFT,false),0,W,1);
        LocalDate d=month.atDay(1);int off=d.getDayOfWeek().getValue()-1;
        for(int i=0;i<off+month.lengthOfMonth();i+=7){
            LinearLayout week=add(body,row(),W,50);
            for(int j=0;j<7;j++){
                LocalDate date=d.plusDays(i+j-off);
                if(!YearMonth.from(date).equals(month)){flex(week);continue;}
                boolean selected=date.equals(focus),has=!book.on(date).isEmpty();
                LinearLayout day=put(week,col(),0,W,1);day.setGravity(C);
                if(selected||date.equals(today))day.setBackground(bg(selected?BLUE:PALE,14,0));
                add(day,center(""+date.getDayOfMonth(),16,selected?WHITE:date.equals(today)?BLUE:INK,selected||date.equals(today)),H,H);
                String tag=dayTag(date);
                TextView small=center(tag,tag.length()>3?8:10,selected?WHITE:has?BLUE:SOFT,has);single(small);add(day,small,W,H);
                day.setContentDescription(date+" "+book.joined(date));day.setSelected(selected);
                tap(day,()->{focus=date;redraw(0);});
            }
        }
        gap(body,14);line(body);gap(body,5);
        section(shortDate(focus)+" · "+weekday(focus),"添加",()->custom(focus));
        if(book.on(focus).isEmpty())eventRow(book.first(focus));
        for(Event e:book.on(focus))eventRow(e);
        gap(body,10);section("本月的日子",null,null);
        for(int n=1;n<=month.lengthOfMonth();n++){
            LocalDate date=month.atDay(n);
            for(Event e:book.on(date))if(!date.equals(focus))eventRow(e);
        }
        gap(body,16);
        add(body,tap(center("公历、农历与节气参考香港天文台年历  ↗",12,SOFT,false),()->browse("https://www.hko.gov.hk/tc/gts/time/calendar/pdf/files/"+focus.getYear()+".pdf")),W,40);
    }
    void month(int offset){
        LocalDate d=focus.withDayOfMonth(1).plusMonths(offset);
        if(d.isBefore(START)||d.isAfter(END)){toast("年历范围为 2026 至 2035 年");return;}
        focus=d;
        for(int i=0;i<d.lengthOfMonth();i++)if(!book.on(d.plusDays(i)).isEmpty()){focus=d.plusDays(i);break;}
        redraw(0);
    }
    void datePicker(LocalDate d,java.util.function.Consumer<LocalDate> done){
        DatePickerDialog picker=new DatePickerDialog(this,(x,y,m,day)->done.accept(LocalDate.of(y,m+1,day)),d.getYear(),d.getMonthValue()-1,d.getDayOfMonth());
        picker.getDatePicker().setMinDate(START.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli());
        picker.getDatePicker().setMaxDate(END.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli());picker.show();
    }
    void pickDay(){datePicker(focus,d->{focus=d;redraw(0);});}
    void saved(){
        int n=0;section("留给以后",null,null);
        for(List<Event> es:book.days.values())for(Event e:es)if(favorite(e)){eventRow(e);n++;}
        for(String k:book.p.getAll().keySet())if(k.startsWith("fav:")&&k.endsWith("_寻常一日")&&k.length()>14&&book.p.getBoolean(k,false)){
            Event e=ordinary(LocalDate.parse(k.substring(4,14)));eventRow(e);n++;
        }
        if(n==0){
            gap(body,30);add(body,new Lake(this,today),W,144);gap(body,21);
            append(body,center("有些日子，值得留一笔",18,INK,true));gap(body,8);
            append(body,center("轻点日子右上角的书签，随时回来看看",13,SOFT,false));
            gap(body,22);add(body,button("去月历挑一天",R.drawable.ic_calendar_days,true,()->go(1)),W,48);
        }
    }

    void settings(){
        try{startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));}
        catch(Exception e){startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));}
    }
    void permit(Runnable then){
        if(Alarms.allowed(this)){then.run();return;}
        if(Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=PackageManager.PERMISSION_GRANTED){
            onGrant=then;requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},41);
        }else blocked();
    }
    void blocked(){
        new AlertDialog.Builder(this).setTitle("通知尚未开启").setMessage("请在系统设置里允许知候发送通知，再回来开启提醒。")
        .setPositiveButton("去设置",(d,i)->settings()).setNegativeButton("稍后",null).show();
    }
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results){
        super.onRequestPermissionsResult(code,permissions,results);
        if(code!=41)return;
        Runnable r=onGrant;onGrant=null;
        if(results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED&&r!=null)r.run();else{refresh();blocked();}
    }
    void apply(SharedPreferences.Editor editor){
        editor.apply();Alarms.arm(this,book);refresh();
    }
    void choose(LinearLayout group,String[] opts,int selected,java.util.function.IntConsumer on){
        LinearLayout track=add(group,row(),W,46);track.setBackground(bg(CLOUD,14,0));pad(track,3,3);
        for(int i=0;i<opts.length;i++){
            int k=i;boolean active=i==selected;TextView v=center(opts[i],13,active?BLUE:SOFT,active);
            if(active)v.setBackground(bg(WHITE,11,LINE));
            v.setSelected(active);put(track,tap(v,()->on.accept(k)),0,W,1);
        }
    }
    void reminders(){
        boolean allowed=Alarms.allowed(this),active=book.enabled()&&allowed;
        LinearLayout head=append(body,col());head.setBackground(bg(PALE,21,0));pad(head,17,16);
        LinearLayout first=append(head,row());fill(first,t("时令提醒",19,INK,true));
        Switch toggle=add(first,new Switch(this),H,42);toggle.setContentDescription("时令提醒");toggle.setChecked(active);
        toggle.setOnCheckedChangeListener((v,yes)->{
            if(yes)permit(()->apply(book.p.edit().putBoolean("enabled",true)));
            else apply(book.p.edit().putBoolean("enabled",false));
        });
        TreeMap<LocalDateTime,List<Event>> next=book.schedule(LocalDateTime.now());
        String tip=!active?(book.enabled()?"系统通知已关闭":"开启后，知候会在本机提醒你"):next.isEmpty()?"还未选定日子，去月历点一下铃铛":"下次  "+whenLabel(next.firstKey())+"  ·  "+next.firstEntry().getValue().get(0).name;
        append(head,t(tip,13,0xff335d98,false));
        gap(body,14);section("提醒哪些日子",null,null);
        choose(body,new String[]{"精选","全部","只看手选"},book.mode(),i->apply(book.p.edit().putInt("mode",i)));
        gap(body,8);append(body,muted(new String[]{"四季第一杯、传统节日和适合见面的日子","收录的所有日子，包括海外趣味节日","只提醒你手动选中的日子和自定日程"}[book.mode()]+"。单独设置优先。"));
        gap(body,10);section("提前多久",null,null);
        int[] ds={0,1,3};choose(body,new String[]{"当天","前一天","前三天"},book.lead()==3?2:book.lead(),i->apply(book.p.edit().putInt("lead",ds[i])));
        gap(body,10);
        LinearLayout timeRow=add(body,row(),W,54);add(timeRow,icon(R.drawable.ic_clock_3,SOFT,19),19,19);gap(timeRow,10);
        fill(timeRow,t("提醒时间",15,INK,true));add(timeRow,t(time(book.minutes()),16,BLUE,true),H,H);gap(timeRow,7);add(timeRow,icon(R.drawable.ic_chevron_right,SOFT,16),16,16);
        tap(timeRow,()->pickTime(book.minutes(),m->apply(book.p.edit().putInt("minutes",m))));
        line(body);
        LinearLayout preciseRow=add(body,row(),W,54);fill(preciseRow,t("准时提醒",15,INK,true));
        Switch exact=add(preciseRow,new Switch(this),H,44);exact.setContentDescription("准时提醒");
        exact.setChecked(book.p.getBoolean("exact",false)&&Alarms.precise(this));
        exact.setOnCheckedChangeListener((v,on)->{
            if(!on||Alarms.precise(this)){apply(book.p.edit().putBoolean("exact",on));return;}
            new AlertDialog.Builder(this).setTitle("允许设置闹钟和提醒？")
                .setMessage("准时提醒需要这项系统权限。不开启也可以收到普通提醒，时间可能稍晚。")
                .setPositiveButton("去设置",(dialog,i)->{
                    try{
                        book.p.edit().putBoolean("exact",true).apply();
                        startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+getPackageName())));
                    }catch(ActivityNotFoundException ex){toast("系统未提供该设置，继续使用普通提醒");refresh();}
                }).setNegativeButton("暂不开启",null).setOnDismissListener(d->refresh()).show();
        });
        line(body);
        LinearLayout privacy=add(body,row(),W,56);fill(privacy,t("含蓄通知",15,INK,true));
        Switch quiet=add(privacy,new Switch(this),H,44);quiet.setContentDescription("含蓄通知");quiet.setChecked(book.p.getBoolean("private",true));
        quiet.setOnCheckedChangeListener((v,on)->apply(book.p.edit().putBoolean("private",on)));
        append(body,muted(quiet.isChecked()?"通知只显示日期和一句提示，不展示邀约内容。":"通知会显示节名和推荐的茶饮、餐食。"));
        gap(body,15);
        add(body,button("发送测试通知",R.drawable.ic_bell_ring,false,()->permit(()->{
            Alarms.send(this,book,Collections.singletonList(book.first(today)),true);toast("已发送，请查看通知栏");
        })),W,46);
        gap(body,10);
        append(body,muted("按手机当地时间提醒。普通提醒可能受省电策略影响而延后。更改系统权限后请重新打开知候。"));
        gap(body,15);
        section(active?"即将提醒":"开启后的提醒预览","去月历",()->go(1));
        int n=0;
        for(List<Event> list:next.values()){for(Event e:list){eventRow(e);n++;}if(n>=count)break;}
        if(n==0)append(body,muted("从月历中挑一天，轻点铃铛设置。"));
        if(n>=count)add(body,tap(center("查看更多",14,BLUE,false),()->{count+=10;refresh();}),W,48);
        gap(body,20);append(body,center("知候   1.0   /   2026 至 2035 年历",12,SOFT,false));
    }
    void pickTime(int m,java.util.function.IntConsumer cb){
        new TimePickerDialog(this,(p,h,min)->cb.accept(h*60+min),m/60,m%60,true).show();
    }
    void editAlarm(Event e){
        if(e.date.isBefore(LocalDate.now())){toast("这一天已经过去了");return;}
        boolean planned=book.wants(e)&&book.notifyAt(e).isAfter(LocalDateTime.now());
        String[] opts={"按默认时间提醒 · 提前"+book.lead()+"天 "+time(book.minutes()),"当天自选时间","前一天自选时间","前三天自选时间","这次不提醒","恢复全局规则"};
        new AlertDialog.Builder(this).setTitle(e.name+(planned?"\n"+whenLabel(book.notifyAt(e))+(book.enabled()?"":" · 暂停中"):""))
        .setItems(opts,(dialog,i)->{
            if(i==4){apply(book.p.edit().putBoolean("pick:"+e.key(),false).remove("at:"+e.key()));return;}
            if(i==5){apply(book.p.edit().remove("pick:"+e.key()).remove("at:"+e.key()));return;}
            if(i==0){setAlarm(e,e.date.minusDays(book.lead()).atStartOfDay().plusMinutes(book.minutes()),false);return;}
            LocalDate when=e.date.minusDays(i==1?0:i==2?1:3);
            if(when.isBefore(LocalDate.now())){toast("这个日期已过，请选择更晚的时间");return;}
            pickTime(book.minutes(),m->setAlarm(e,when.atStartOfDay().plusMinutes(m),true));
        }).setNegativeButton("取消",null).show();
    }
    void setAlarm(Event e,LocalDateTime at,boolean specific){
        if(!at.isAfter(LocalDateTime.now())){toast("该时间已过，请改选当天稍晚的时间");return;}
        Runnable save=()->permit(()->{
            SharedPreferences.Editor ed=book.p.edit().putBoolean("enabled",true).putBoolean("pick:"+e.key(),true);
            if(specific)ed.putString("at:"+e.key(),at.toString());else ed.remove("at:"+e.key());
            if(!book.enabled())ed.putInt("mode",2);
            apply(ed);toast("将于 "+whenLabel(at)+" 提醒");
        });
        if(!book.enabled())new AlertDialog.Builder(this).setTitle("开启手选提醒？").setMessage("只提醒你选中的日子和自定日程。可以在「提醒」里切换到精选或全部。")
            .setPositiveButton("开启", (d,i)->save.run()).setNegativeButton("取消",null).show();
        else save.run();
    }
    EditText field(LinearLayout form,String hint,int max){
        EditText v=new EditText(this);v.setSingleLine();v.setTextSize(15);v.setHint(hint);v.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});
        add(form,v,W,52);return v;
    }
    String clean(EditText t){return t.getText().toString().replaceAll("[\\t\\r\\n]+"," ").trim();}
    void custom(LocalDate initial){
        final LocalDate[] chosen={initial};
        LinearLayout f=col();pad(f,21,6);
        TextView date=add(f,t(dateText(initial),16,BLUE,true),W,48);
        tap(date,()->datePicker(chosen[0],d->{chosen[0]=d;date.setText(dateText(d));}));
        EditText name=field(f,"日子名称，如第一次一起看展",16),tea=field(f,"想喝的，比如乌龙奶茶",22),meal=field(f,"想吃的，比如番茄火锅",22),note=field(f,"给自己留句话（选填）",65);
        append(f,muted("只保存在这台手机，保存后可设置提醒。"));
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("添一个日子").setView(f).setNegativeButton("取消",null).setPositiveButton("保存",null).show();
        dialog.getButton(-1).setOnClickListener(v->{
            String title=clean(name),a=clean(tea),b=clean(meal),memo=clean(note);
            if(title.isEmpty()||title.equals("寻常一日")){name.setError("请填一个特别的名字");return;}
            for(Event e:book.on(chosen[0]))if(e.name.equals(title)){name.setError("这天已有同名日程");return;}
            if(a.isEmpty())a="热奶茶";if(b.isEmpty())b="火锅";if(memo.isEmpty())memo="给这一天留一点相处的时间。";
            String[] parts={chosen[0].toString(),title,"自定","0",a,"这天想请你喝杯"+a+"，你有空吗？",b,"想和你一起吃"+b+"，这天怎么样？",memo,""};
            Event event=new Event(parts);
            book.p.edit().putString("custom:"+event.key(),String.join("\t",parts)).apply();book.add(event);Alarms.arm(this,book);
            dialog.dismiss();focus=chosen[0];tab=1;detail=null;open(event);
        });
    }
    void removeCustom(Event e){
        new AlertDialog.Builder(this).setTitle("删除「"+e.name+"」？").setMessage("这条自定日程及它的提醒会一并移除。").setNegativeButton("保留",null)
        .setPositiveButton("删除",(d,i)->{
            SharedPreferences.Editor ed=book.p.edit();
            for(String prefix:new String[]{"pick:","at:","custom:","fav:"})ed.remove(prefix+e.key());
            ed.apply();book=new Book(this);Alarms.arm(this,book);closeDetail();
        }).show();
    }
}
