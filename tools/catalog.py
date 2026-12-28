"""Offline calendar. Run with Python >= 3.9, no packages."""
from pathlib import Path
import re, json, datetime as dt, calendar
here=Path(__file__).resolve().parent
assets=here.parent/'app/src/main/assets'
dates=json.loads((here/'dates.json').read_text('utf8'))
links=json.loads((here/'links.json').read_text('utf8'))
day=dt.date
delta=dt.timedelta
base=day(2026,1,1)
final=day(2035,12,31)
first={day(2025,12,20):'十一月'}
for y,months in dates['starts'].items():
    for m,items in enumerate(months,1):
        for label,d in items:
            first[day(int(y),m,d)]=label.replace('閏','闰')
assert all((b-a).days in (29,30) for a,b in zip(list(first),list(first)[1:]))
names='正月 二月 三月 四月 五月 六月 七月 八月 九月 十月 十一月 十二月'.split()
lunar={}
for d,label in first.items():
    if not label.startswith('闰'):
        for j in range(1,30):
            t=d+delta(days=j-1)
            if base<=t<=final:lunar.setdefault((t.year,'L%02d%02d'%(names.index(label)+1,j)),[]).append(t)
(assets/'months.txt').write_text('\n'.join(str(d)+'\t'+s.replace('十一月','冬月').replace('十二月','腊月') for d,s in first.items()),'utf8')
def read(name):
    f=next((here/'source').glob(name+'*.ics'))
    text=f.read_text('utf8').replace('\n ','')
    for e in text.split('BEGIN:VEVENT\n')[1:]:
        dic=dict(l.split(':',1) for l in e.split('END:VEVENT')[0].splitlines() if ':' in l)
        title,food=dic['SUMMARY'].split('｜')
        detail=dic['DESCRIPTION'].split(r'\n')[0].split('｜')[-1]
        yield (dt.datetime.strptime(dic['DTSTART;VALUE=DATE'],'%Y%m%d').date(),title,food,detail,dic['URL'])
cn={title:(detail,url) for d,title,food,detail,url in read('中国')}
world=list(read('世界'))
for d,title,food,detail,url in world:
    if d.year==2026 or d==day(2027,1,1):
        cn[title.split(' · ')[-1]]=(detail,url)
cn['圣诞节']=cn['平安夜']
cn['冬至']=('','https://www.news.cn/politics/2023-12/21/c_1130039703.htm')
def easter(y):
    a=y%19;b,c=divmod(y,100);d,e=divmod(b,4);f=(b+8)//25;g=(b-f+1)//3
    h=(19*a+b-d-g+15)%30;i,k=divmod(c,4);l=(32+2*e+2*i-h-k)%7
    m=(a+11*h+22*l)//451
    n=h+l-7*m+114
    return day(y,n//31,n%31+1)
def weekday(y,m,start,wd):
    d=day(y,m,start)
    return d+delta(days=(wd-d.weekday())%7)
def geng(d):
    return d+delta(days=(day(2027,7,20)-d).days%10)
def when(y,k):
    if k[0]=='L': return lunar.get((y,k),[])
    if k=='E':return [lunar[y,'L0101'][0]-delta(days=1)]
    if k=='H':return [when(y,'S6')[0]-delta(days=1)]
    if k[0]=='S':
        i=int(k[1:]);return [day(y,i//2+1,dates['solar'][str(y)][i])]
    if k[0]=='M':return [day(y,m,int(k[1:])) for m in range(1,13) if calendar.monthrange(y,m)[1]>=int(k[1:])]
    if k[0]=='F':
        if k=='F2':return [geng(when(y,'S14')[0])]
        return [geng(when(y,'S11')[0])+delta(days=20+10*int(k[1:]))]
    return [day(y,int(k[:2]),int(k[2:]))]
rows=[]
top=set('冬至 元旦 平安夜 圣诞节 跨年夜 小寒 立春 情人节 元宵节 白色情人节 春分 珍珠奶茶日 立夏 520 国际茶日 儿童节 端午节 夏至 立秋 七夕 中秋节 国际咖啡日 立冬 小雪'.split())
for line in (here/'ideas.txt').read_text('utf8').splitlines():
    if not line or line.startswith('#'):continue
    rule,title,tea,tmsg,meal,mmsg,note,src=line.split('|')
    key={'北方小年':'小年','南方小年':'小年','寒露':'寒露与重阳'}.get(title,title)
    info,url=cn.get(key,('',''))
    note=note or info
    url=links.get(src,src) or url
    typ='节气' if rule.startswith('S') else '民俗' if rule[0] in 'LEFH' else '茶点' if title in ['珍珠奶茶日','国际茶日','草莓蛋糕日','国际咖啡日','世界巧克力日'] else '节日'
    assert note,title
    for y in range(2026,2036):
        for d in when(y,rule):
            rows.append([d,title,typ,int(title in top),tea,tmsg,meal,mmsg,note,url])
for old,op,food,note,url in world:
    if old.year==2026 or old.strftime('%m%d') in ['0101','1225','1231']:continue
    title=op.split(' · ')[-1]
    country=op.split(' · ')[0] if ' · ' in op else '多国'
    for y in range(2026,2036):
        if title in ('诺鲁孜节','排灯节','啤酒节开幕') and y!=2027:continue
        if title=='每月29日':ds=when(y,'M29')
        elif title=='煎饼日':ds=[easter(y)-delta(days=47)]
        elif title=='复活节翌日':ds=[easter(y)+delta(days=1)]
        elif title=='仲夏节前夜':ds=[weekday(y,6,19,4)]
        elif '八月聚会' in title:ds=[weekday(y,8,8,5)]
        elif title=='感恩节':ds=[weekday(y,10,8,0) if country=='加拿大' else weekday(y,11,22,3)]
        else:ds=[old.replace(year=y)]
        for d in ds:
            label={'每月29日':'面疙瘩之约','八月聚会（自选日）':'小龙虾之约'}.get(title,title)
            if label=='小龙虾之约':note='瑞典常在八月聚餐吃莳萝煮小龙虾。这里选了一个周六，日期可自定。'
            if label=='感恩节' or label=='圣烛节':label=country+label
            tea=['乌龙奶茶','茉莉绿茶','桂花拿铁','柠檬红茶'][d.month%4]
            msg='想去试试'+food+'，你愿意一起吗？'
            if label=='小龙虾之约':msg='今晚想去剥小龙虾，你喜欢蒜蓉的还是十三香的？'
            if label=='面疙瘩之约':msg='听说阿根廷人每月29号会吃意式面疙瘩，一起试试吗？'
            if label=='黑色情人节':msg='今天有个吃韩式炸酱面的理由，一起去吗？'
            if label=='墨西哥圣烛节':msg='发现一种特别的墨西哥玉米粽，想和你一起试试。'
            if label=='法国圣烛节':msg='今天法国人吃可丽饼，你想尝草莓的还是巧克力的？'
            rows.append([d,label,'海外',0,tea,'今天想请你喝杯'+tea+'，有空坐一会儿吗？',food,msg,country+' · '+note,url])
rows.sort(key=lambda r:(r[0],-r[3]))
assert len(set((r[0],r[1]) for r in rows))==len(rows)
for y in range(2026,2036):
    assert len([r for r in rows if r[0].year==y and r[2]=='节气'])==24
def titles(d):return [r[1] for r in rows if str(r[0])==d]
assert titles('2027-08-08')==['立秋','七夕']
assert titles('2027-10-08')==['寒露','重阳节']
assert '小满' in titles('2027-05-21') and '国际茶日' in titles('2027-05-21')
assert '冬至' in titles('2026-12-22') and '元宵节' in titles('2027-02-20')
for d,title,food,note,url in read('中国'):
    if d.year==2027:assert all(t in ''.join(titles(str(d))) for t in title.split('与')),(d,title)
(assets/'events.tsv').write_text('\n'.join('\t'.join(map(str,r)) for r in rows),'utf8')
print('Total',len(rows),'2027',sum(r[0].year==2027 for r in rows),'unique dates',len({r[0] for r in rows if r[0].year==2027}))

