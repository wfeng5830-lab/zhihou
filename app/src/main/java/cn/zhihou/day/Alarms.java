package cn.zhihou.day;
import android.app.*;
import android.content.*;
import android.os.Build;
import java.time.*;
import java.util.*;
import static cn.zhihou.day.Book.*;

public class Alarms extends BroadcastReceiver {
    static final String CHANNEL="zhihou_dates", ACTION="cn.zhihou.day.REMIND";
    static final int FLAGS=PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT;
    static NotificationManager nm(Context c){return c.getSystemService(NotificationManager.class);}
    static void channel(Context c){
        NotificationChannel channel=new NotificationChannel(CHANNEL,"时令提醒",NotificationManager.IMPORTANCE_DEFAULT);
        channel.setDescription("按选定时间提醒即将到来的日子");
        channel.setLockscreenVisibility(Notification.VISIBILITY_PRIVATE);
        nm(c).createNotificationChannel(channel);
    }
    static boolean allowed(Context c){
        channel(c);
        return nm(c).areNotificationsEnabled()&&nm(c).getNotificationChannel(CHANNEL).getImportance()!=NotificationManager.IMPORTANCE_NONE;
    }
    static PendingIntent pending(Context c){
        return PendingIntent.getBroadcast(c,11,new Intent(c,Alarms.class).setAction(ACTION),FLAGS);
    }
    static boolean precise(Context c){
        return Build.VERSION.SDK_INT<31||c.getSystemService(AlarmManager.class).canScheduleExactAlarms();
    }
    static void arm(Context c,Book b){
        AlarmManager manager=c.getSystemService(AlarmManager.class);
        PendingIntent pi=pending(c);
        manager.cancel(pi);
        b.p.edit().remove("due").apply();
        if(!b.enabled()||!allowed(c))return;
        Map.Entry<LocalDateTime,List<Event>> e=b.schedule(LocalDateTime.now()).firstEntry();
        if(e==null)return;
        LocalDateTime when=e.getKey();
        long ms=when.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        b.p.edit().putString("due",when.toString()).apply();
        if(b.p.getBoolean("exact",false)&&precise(c)){
            try{manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,ms,pi);return;}
            catch(SecurityException ignored){ /* Permission revoked while rescheduling. */ }
        }
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,ms,pi);
    }
    static void send(Context c,Book b,List<Event> items,boolean testing){
        if(!allowed(c))return;
        LocalDate target=items.get(0).date;
        boolean discreet=b.p.getBoolean("private",true);
        String title=testing?"知候 · 测试通知":"知候 · "+shortDate(target);
        String text="有一则时令小笺，得空看看吧";
        if(testing)text="通知已送达，愿你赴约从容";
        else if(!discreet){
            StringJoiner j=new StringJoiner("、");
            for(Event e:items) j.add(e.name);
            text=j+"  ·  "+items.get(0).tea+"或"+items.get(0).meal;
        }
        Intent intent=new Intent(c,Main.class).putExtra("date",target.toString()).putExtra("event",items.get(0).key()).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        int id=testing?55:(int)target.toEpochDay();
        Notification n=new Notification.Builder(c,CHANNEL)
            .setSmallIcon(R.drawable.ic_leaf).setColor(0xff245ed2)
            .setContentTitle(title).setContentText(text)
            .setStyle(new Notification.BigTextStyle().bigText(text))
            .setVisibility(Notification.VISIBILITY_PRIVATE).setAutoCancel(true)
            .setContentIntent(PendingIntent.getActivity(c,id,intent,FLAGS)).build();
        nm(c).notify(id,n);
    }
    static void deliverOrArm(Context c,Book b){
        String v=b.p.getString("due",null);
        if(b.enabled()&&v!=null){
            LocalDateTime t=LocalDateTime.parse(v),now=LocalDateTime.now();
            if(!t.isAfter(now)&&t.plusHours(12).isAfter(now)){
                List<Event> items=b.schedule(t.minusSeconds(1)).get(t);
                if(items!=null&&!items.isEmpty())send(c,b,items,false);
            }
        }
        arm(c,b);
    }
    @Override public void onReceive(Context c,Intent i){
        String action=i.getAction();
        if(ACTION.equals(action)||Intent.ACTION_BOOT_COMPLETED.equals(action)||
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED".equals(action)||
            Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)||Intent.ACTION_TIME_CHANGED.equals(action)||
            Intent.ACTION_TIMEZONE_CHANGED.equals(action))deliverOrArm(c,new Book(c));
    }
}

