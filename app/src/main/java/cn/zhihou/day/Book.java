package cn.zhihou.day;
import java.io.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import android.content.*;

final class Book {
    static final LocalDate START=LocalDate.of(2026,1,1), END=LocalDate.of(2035,12,31);
    static class Event {
        final LocalDate date;
        final String name,kind,tea,a,meal,b,note,source;
        final boolean featured;
        Event(String[] r){
            date=LocalDate.parse(r[0]);name=r[1];kind=r[2];featured=r[3].equals("1");
            tea=r[4];a=r[5];meal=r[6];b=r[7];note=r[8];source=r[9];
        }
        boolean custom(){return kind.equals("自定");}
        String key(){return date+"_"+name;}
    }
    final SortedMap<LocalDate,List<Event>> days=new TreeMap<>();
    final TreeMap<LocalDate,String> months=new TreeMap<>();
    final SharedPreferences p;
    Book(Context c){
        p=c.getSharedPreferences("zhihou",0);
        try {
            for(String file:new String[]{"months.txt","events.tsv"}){
                try(BufferedReader in=new BufferedReader(new InputStreamReader(c.getAssets().open(file),"UTF-8"))){
                    String l;
                    while((l=in.readLine())!=null){
                        String[] parts=l.split("\t",-1);
                        if(parts.length==2)months.put(LocalDate.parse(parts[0]),parts[1]);
                        else add(new Event(parts));
                    }
                }
            }
        }catch(IOException e){throw new IllegalStateException(e);}
        for(Map.Entry<String,?> e:p.getAll().entrySet())
            if(e.getKey().startsWith("custom:"))add(new Event(e.getValue().toString().split("\t",-1)));
    }
    void add(Event e){days.computeIfAbsent(e.date,k->new ArrayList<>()).add(e.custom()?0:on(e.date).size(),e);}
    List<Event> on(LocalDate d){return days.getOrDefault(d,Collections.emptyList());}
    Event first(LocalDate d){return on(d).isEmpty()?ordinary(d):on(d).get(0);}
    String lunar(LocalDate d, boolean full){
        if(d.isBefore(START)||d.isAfter(END)) return "";
        Map.Entry<LocalDate,String> e=months.floorEntry(d);
        int n=(int)ChronoUnit.DAYS.between(e.getKey(),d);
        String s="初一 初二 初三 初四 初五 初六 初七 初八 初九 初十 十一 十二 十三 十四 十五 十六 十七 十八 十九 二十 廿一 廿二 廿三 廿四 廿五 廿六 廿七 廿八 廿九 三十".split(" ")[n];
        return full?e.getValue()+s:n==0?e.getValue():s;
    }
    static String weekday(LocalDate d){return "周"+"一二三四五六日".charAt(d.getDayOfWeek().getValue()-1);}
    static String shortDate(LocalDate d){return d.getMonthValue()+"月"+d.getDayOfMonth()+"日";}
    static String dateText(LocalDate d){return d.getYear()+"年"+shortDate(d)+"  "+weekday(d);}
    static String time(int minutes){return String.format(Locale.ROOT,"%02d:%02d",minutes/60,minutes%60);}
    static Event ordinary(LocalDate d){
        String[] teas={"桂花拿铁","茉莉奶绿","乌龙奶茶","柠檬茶","红茶拿铁","海盐奶盖","一壶清茶"};
        String[] foods={"番茄意面","一碗小面","砂锅粥","小馄饨","炭火烤肉","铜锅涮肉","粤式早茶"};
        int i=(int)Math.floorMod(d.toEpochDay(),7L);
        String t=teas[i],m=foods[(i+d.getMonthValue())%7];
        return new Event(new String[]{d.toString(),"寻常一日","日常","0",t,"想去喝杯"+t+"，你有空一起吗？",m,"有点想吃"+m+"，一起去试试？","今天没有特别的节日。挑个彼此都有空的时间，走走也好。",""});
    }
    String joined(LocalDate date){
        StringJoiner j=new StringJoiner(" · ");
        for(Event e:on(date))j.add(e.name);
        return j.length()==0?"寻常一日":j.toString();
    }
    boolean enabled(){return p.getBoolean("enabled",false);}
    int lead(){return p.getInt("lead",1);}
    int minutes(){return p.getInt("minutes",19*60+30);}
    int mode(){return p.getInt("mode",0);}
    boolean wants(Event e){
        if(p.contains("pick:"+e.key()))return p.getBoolean("pick:"+e.key(),false);
        return e.custom()||mode()==1||(mode()==0&&e.featured);
    }
    LocalDateTime notifyAt(Event e){
        String v=p.getString("at:"+e.key(),null);
        return v!=null?LocalDateTime.parse(v):e.date.minusDays(lead()).atStartOfDay().plusMinutes(minutes());
    }
    TreeMap<LocalDateTime,List<Event>> schedule(LocalDateTime after){
        TreeMap<LocalDateTime,List<Event>> result=new TreeMap<>();
        for(List<Event> group:days.tailMap(after.toLocalDate()).values())for(Event e:group){
            if(!wants(e))continue;
            LocalDateTime t=notifyAt(e);
            if(t.isAfter(after))result.computeIfAbsent(t,k->new ArrayList<>()).add(e);
        }
        return result;
    }
}

