package cn.zhihou.day;
import android.view.View;
import android.content.Context;
import android.graphics.*;
import java.util.Random;
import java.time.LocalDate;

/** A tiny seasonal landscape drawn at the actual display density. */
final class Lake extends View {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int season;
    private Canvas g;
    private Random rng;
    private int dark,shade,light,accent;
    Lake(Context c, LocalDate day){
        super(c);
        season=(day.getMonthValue()%12)/3;
        int[] palette=new int[][]{
            {0xff204575,0xff598fc4,0xffd7eaff,0xffe77758},
            {0xff214c60,0xff5ba6a3,0xffd3f3f0,0xffec8895},
            {0xff164668,0xff459bc5,0xffcef0fc,0xffe59c43},
            {0xff24446a,0xff7294ac,0xfff6e7cc,0xffdc6a36}
        }[season];
        dark=palette[0];shade=palette[1];light=palette[2];accent=palette[3];
    }
    private int alpha(int col,int a){return col&0xffffff|a<<24;}
    private void fill(int color){p.setStyle(Paint.Style.FILL);p.setShader(null);p.setColor(color);}
    private void stroke(int color,float w){
        fill(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(w);p.setStrokeCap(Paint.Cap.ROUND);
    }
    private void dot(float x,float y,float r,int col){fill(col);g.drawCircle(x,y,r,p);}
    private void wash(Path path,float y,float end,int a,int b){
        fill(a);p.setShader(new LinearGradient(0,y,0,end,a,b,Shader.TileMode.CLAMP));g.drawPath(path,p);
    }
    private float next(){return rng.nextFloat();}
    private void ridge(float start,float h,int seed,int color,boolean trees){
        Path path=new Path();path.moveTo(start,160);
        float jitter=0;
        for(int i=(int)start;i<=362;i++){
            float t=(i-start)/(360-start);
            jitter=jitter*.87f+(next()-.5f)*2.5f;
            float y=143-h*t+(float)(Math.sin(i*.064+seed)*10+Math.sin(i*.114+seed)*4+Math.sin(i*.24)*1.4)*t+jitter;
            path.lineTo(i,y);
            if(trees&&next()>.57f){
                float size=2+t*(3+next()*13);
                Path tree=new Path();tree.moveTo(i,y-size);tree.lineTo(i-size*.23f,y+.5f);tree.lineTo(i+size*.23f,y+.5f);tree.close();
                fill(alpha(dark,65+(int)(next()*90)));g.drawPath(tree,p);
            }
        }
        path.lineTo(365,163);path.close();
        wash(path,143-h,158,color,alpha(light,65));
    }
    private void spray(float x,float y,float angle,float len,float width,int depth){
        float ox=x,oy=y;
        for(int j=0;j<5;j++){
            angle+=(next()-.52f)*.6f;
            float xx=x+(float)Math.cos(angle)*len*.2f, yy=y+(float)Math.sin(angle)*len*.2f;
            stroke(alpha(dark,195),width*(1-j*.13f));g.drawLine(x,y,xx,yy,p);
            x=xx;y=yy;
            if(j%2==1&&depth>0)spray(x,y,angle+(j==1?1:-1)*(.48f+next()*.64f),len*.57f,width*.6f,depth-1);
            if(depth==0&&next()>.38){
                float r=1+next()*2.2f;
                if(season==1||season==0){
                    for(int i=0;i<5;i++)dot(x+(float)Math.sin(i*1.257)*r*.7f,y+(float)Math.cos(i*1.257)*r*.7f,r*.68f,alpha(accent,160+(int)(next()*85)));
                    dot(x,y,r*.35f,0xffffeac0);
                }else{
                    g.save();g.rotate(next()*120,x,y);fill(alpha(season==2?shade:accent,190));g.drawOval(x-r,y-r*2.7f,x+r,y+r*2.7f,p);g.restore();
                }
            }
        }
    }
    private void cup(float x,float y,float scale){
        g.save();g.translate(x,y);g.scale(scale,scale);
        fill(alpha(dark,33));g.drawOval(-34,14,37,23,p);
        fill(0xfffcfdff);g.drawOval(-34,10,32,21,p);stroke(shade,.75f);g.drawOval(-34,10,32,21,p);
        fill(shade);g.drawOval(-12,13,12,18,p);
        Path rim=new Path();rim.moveTo(-24,-7);rim.cubicTo(-23,8,-10,16,0,16);rim.cubicTo(13,16,23,7,24,-7);rim.close();
        p.setShader(new LinearGradient(-24,0,22,0,0xffffffff,0xff94b9dc,Shader.TileMode.CLAMP));p.setStyle(Paint.Style.FILL);g.drawPath(rim,p);
        stroke(dark,.8f);g.drawPath(rim,p);fill(0xffffffff);g.drawOval(-24,-13,24,-1,p);stroke(dark,.8f);g.drawOval(-24,-13,24,-1,p);
        fill(0xffc6874e);g.drawOval(-21,-10,21,-2.6f,p);fill(0xffedba73);g.drawOval(-19,-9,12,-4,p);
        for(int i=0;i<3;i++){
            Path steam=new Path();float u=-10+i*9;steam.moveTo(u,-15);
            steam.cubicTo(u+9,-24,u-10,-25,u,-34-i*3);
            stroke(0xc5ffffff,1.6f);g.drawPath(steam,p);
        }
        g.restore();
    }
    @Override protected void onDraw(Canvas c){
        g=c;rng=new Random(390+season);
        c.save();c.scale(getWidth()/360f,getHeight()/182f);
        fill(light);p.setShader(new LinearGradient(10,150,320,40,0xfff7fbff,light,Shader.TileMode.CLAMP));c.drawRect(0,0,360,182,p);
        c.save();c.scale(360f*getHeight()/(182f*getWidth()),1,249,54);
        dot(249,54,20,0x30ffffff);dot(249,54,16,0xfffffaf3);dot(249,54,13,alpha(accent,202));c.restore();
        ridge(86,95,4,alpha(shade,84),false);ridge(68,73,7,alpha(shade,170),false);
        ridge(145,52,9,alpha(dark,150),true);
        fill(light);p.setShader(new LinearGradient(0,141,0,183,alpha(light,210),0xfff4f9ff,Shader.TileMode.CLAMP));c.drawRect(0,141,360,182,p);
        for(int i=0;i<97;i++){
            float x=next()*360,y=142+next()*40;
            stroke(alpha(shade,(int)(next()*76)),next()*.7f+.3f);c.drawLine(x,y,x+next()*30,y,p);
        }
        for(int i=0;i<4;i++){
            float x=176+next()*41,y=61+next()*25;
            Path bird=new Path();bird.moveTo(x-4,y-2);bird.quadTo(x-1,y-2,x,y);bird.quadTo(x+1,y-3,x+4,y-3);
            stroke(alpha(dark,190),.85f);c.drawPath(bird,p);
        }
        spray(366,6,2.78f,71,3.3f,2);spray(371,0,2,68,3,2);
        for(int i=0;i<62;i++)dot(140+next()*225,5+next()*145,next()*1.1f+.4f,season==0?0xbfffffff:alpha(0xffffffff,120));
        fill(0xffffffff);p.setShader(new LinearGradient(55,0,205,0,0xcff7fbff,0x00f7fbff,Shader.TileMode.CLAMP));c.drawRect(0,0,360,182,p);
        cup(303,125,.88f);cup(256,138,1.08f);c.restore();
    }
}
