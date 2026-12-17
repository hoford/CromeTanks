package game.chrome;

import android.graphics.*;
import android.view.*;

final class Hud extends View {
 final Main a;
 final Cabinet cabinet;
 final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
 final int mint=0xff76f7db,amber=0xffffb55e,white=0xfff4f9ff,sub=0xffb3c6d6,ink=0xff091622;
 float w,h;
 Canvas c;
 Hud(Main app){super(app);a=app;cabinet=new Cabinet(this);p.setTypeface(Typeface.create("sans-serif-medium",0));}
 void text(String s,float x,float y,float size,int color,boolean center){
  p.setColor(color);p.setTextSize(size*h);p.setTextAlign(center?Paint.Align.CENTER:Paint.Align.LEFT);
  c.drawText(s,w*x,h*y,p);
 }
 void box(float x,float y,float r,float b,int color){
  p.setColor(color);c.drawRoundRect(x*w,y*h,r*w,b*h,h*.026f,h*.026f,p);
 }
 void button(String s,float x,float y,float r,float b,int bg){
  box(x,y,r,b,bg);text(s,(x+r)/2,(y+b)/2+.016f,.047f,bg==mint||bg==amber?ink:white,true);
 }
 protected void onDraw(Canvas canvas){
  c=canvas;w=getWidth();h=getHeight();
  if(a.inspect){button("Back",.035f,.05f,.17f,.19f,ink);return;}
  if(a.game==0){lobby();return;}
  if(SolveClock.timed(a.game)){
   if(a.game==2)prism();else cabinet.draw();
   solveHeader();
   return;
  }
  if(a.game>=3){cabinet.draw();return;}
  tanks();
 }
 void solveHeader(){
  boolean close=a.game==3&&a.world.railway.follow||a.game==5&&a.world.span.inspect||a.game==6&&a.world.treads.inspect;
  if(a.game==5||close)box(.315f,.008f,.685f,.138f,0xe009192e);
  text(Games.names[a.game],.5f,.062f,.048f,white,true);
  text(a.timer.label(),.5f,.119f,.036f,a.timer.improved()?amber:mint,true);
 }
 final int[] coop={2,3,4,5,6},versus={1,7,8,9,10};
 final Typeface brand=Typeface.create("sans-serif-black",Typeface.ITALIC);
 final Typeface label=Typeface.create("sans-serif-medium",0);
 void menuText(String str,float x,float y,float size,int color,boolean center){
  text(str,x/1600,y/900,size/900,color,center);
 }
 void menuButton(String name,int x,int right,int color){
  box(x/1600f,24/900f,right/1600f,110/900f,color);
  menuText(name,(x+right)/2f,79,34,color==mint?ink:white,true);
 }
 void lobby(){
  boolean busy=a.link!=null,guest=a.side==9;
  boolean ready=!busy||a.connected&&!guest;
  p.setTypeface(brand);
  menuText("CROME",44,90,68,white,false);
  menuText("ARCADE",44+(p.measureText("CROME")+h*.02f)*1600/w,90,68,mint,false);
  p.setTypeface(label);
  if(!busy){
   menuButton("Inspect tank",685,965,0xff162a42);
   menuText("Bluetooth",1093,77,30,sub,true);
   menuButton("Host",1210,1376,mint);menuButton("Join",1394,1560,0xff294568);
  }else{
   String status=!a.connected?guest?"Connecting…":"Waiting for a player…":guest?"Connected   /   Host picks a game":"Connected   /   Pick a game";
   menuText(status,953,79,34,mint,true);
   menuButton(a.connected?"Disconnect":"Cancel",1300,1560,0xff243a55);
  }
  for(int row=0;row<2;row++){
   int top=ArcadeMenu.TOP+row*ArcadeMenu.PITCH,color=row==0?mint:amber;
   menuText(row==0?"TOGETHER":"VERSUS",46,top-21,32,color,false);
   p.setColor(row==0?0x6640d9bd:0x66ff954b);p.setStrokeWidth(h/540);
   c.drawLine(w*.16f,h*(top-32)/900,w*.974f,h*(top-32)/900,p);
   for(int col=0;col<5;col++){
    int id=(row==0?coop:versus)[col],x=ArcadeMenu.FIRST+col*ArcadeMenu.STEP;
    menuText(Games.names[id],x,top+279,37,ready?white:sub,true);
   }
  }
 }
 void menuTap(float x,float y){
  if(y>=20&&y<=117){
   if(a.link!=null){if(x>=1300&&x<=1560)a.disconnect();}
   else if(x>=685&&x<=965)a.inspect=true;
   else if(x>=1210&&x<=1376)a.connect(1);
   else if(x>=1394&&x<=1560)a.connect(2);
   return;
  }
  if(a.link!=null&&(!a.connected||a.side!=0))return;
  for(int row=0;row<2;row++){
   float dy=y-ArcadeMenu.TOP-row*ArcadeMenu.PITCH;
   if(dy<0||dy>304)continue;
   for(int col=0;col<5;col++)if(Math.abs(x-ArcadeMenu.FIRST-col*ArcadeMenu.STEP)<=145){
    a.start((row==0?coop:versus)[col],0);return;
   }
  }
 }
 float cell(){return h*.146f;}
 final Path laser=new Path();
 final Paint glow=new Paint(3);
 final RadialGradient cyan=new RadialGradient(0,0,1,new int[]{0xeaffffff,0x9908fafa,0x3300dffb,0x0000dfff},new float[]{0,.09f,.38f,1},Shader.TileMode.CLAMP);
 final RadialGradient violet=new RadialGradient(0,0,1,new int[]{0xcaffffff,0x995448ff,0x4c992aff,0x00992aff},new float[]{0,.1f,.41f,1},Shader.TileMode.CLAMP);
 final int[] halo={0x1000caff,0x2000e1ff,0x4401faff,0xaa14ffff,0xffffffff};
 final float[] widths={.44f,.27f,.15f,.078f,.031f};
 void flare(float x,float y,float radius,Shader gradient){
  c.save();c.translate(x,y);c.scale(radius,radius);
  glow.setShader(gradient);glow.setStyle(Paint.Style.FILL);
  c.drawCircle(0,0,1,glow);c.restore();
 }
 void prism(){
  float d=cell(),ox=w*.5f-2*d,oy=h*.54f-2*d;
  int[] mirrors=Prism.paths[a.level];
  float end=oy+mirrors[mirrors.length-1]/5*d,start=oy+mirrors[0]/5*d;
  float pulse=(android.os.SystemClock.uptimeMillis()%1800)/1800f;
  float wave=(float)Math.sin(6.283*pulse);
  flare(ox-d,start,d*(.79f+.08f*wave),cyan);
  flare(ox+5*d,end,d*(a.won?1.12f:.77f),a.won?cyan:violet);
  c.save();c.clipRect(ox-1.25f*d,oy-.77f*d,ox+5.25f*d,oy+4.77f*d);
  laser.rewind();laser.moveTo(ox-d,start);
  int count=a.path[0];
  float progress=Math.min(1,a.world.turn*1.5f)*(count-1);
  for(int k=1;k<count;k++){
   float t=Math.min(1,progress-k+1);
   if(t<=0)break;
   int q=k*2-1;
   int x=a.path[q],y=a.path[q+1];
   float dx=a.path[q+2]-x,dy=a.path[q+3]-y;
   float ex=ox+d*(x+t*dx),ey=oy+d*(y+t*dy);
   laser.lineTo(ex,ey);
   if(k<count-1&&t==1&&(dx!=a.path[q+4]-a.path[q+2]||dy!=a.path[q+5]-a.path[q+3]))flare(ex,ey,d*.55f,cyan);
   if(t==1){
    float s=pulse*4-(k-1)%4;
    if(s>=0&&s<1)flare(ox+d*(x+s*dx),oy+d*(y+s*dy),d*.25f,cyan);
   }
  }
  glow.setShader(null);glow.setStyle(Paint.Style.STROKE);
  glow.setStrokeJoin(Paint.Join.ROUND);glow.setStrokeCap(Paint.Cap.ROUND);
  for(int i=0;i<halo.length;i++){
   glow.setColor(halo[i]);glow.setStrokeWidth(d*widths[i]);c.drawPath(laser,glow);
  }
  c.restore();
  for(int i=0;i<mirrors.length;i++){
   float x=ox+mirrors[i]%5*d,y=oy+mirrors[i]/5*d;
   int color=i%2==0?mint:amber;
   float bx=x-.355f*d,by=y+.335f*d;
   p.setColor(color);c.drawCircle(bx,by,.165f*d,p);
   text(i%2==0?"A":"B",bx/w,by/h+.012f,.034f,ink,true);
  }
  button("Arcade",.025f,.045f,.16f,.181f,0xff192b46);

  text("BOARD   0"+(a.level+1)+"   /   05"+(a.side==0?"  ▾":""),.035f,.37f,.036f,sub,false);
  for(int i=0;i<5;i++)box(.035f+i*.032f,.4f,.061f+i*.032f,.409f,i<=a.level?mint:0xff263857);
  text(a.connected?(a.side==0?"You own A":"You own B"):"You own A + B",.035f,.51f,.053f,a.side==0?mint:amber,false);
  text("Tap a mirror",.035f,.59f,.041f,white,false);
  text("to rotate it.",.035f,.65f,.041f,white,false);
  if(a.won){
   text("Circuit lit",.865f,.45f,.057f,mint,true);
   if(a.side==0)button(a.level==4?"Finish":"Next",.785f,.54f,.95f,.71f,mint);
   else text("Host continues",.865f,.61f,.035f,sub,true);
  }else{
   text("Light the",.87f,.47f,.043f,white,true);
   text("violet crystal",.87f,.54f,.043f,0xffcdaaff,true);
   if(a.side==0)button("Reset",.795f,.78f,.94f,.92f,0xff192b46);
  }
 }
 void tanks(){
  button("Arcade",.025f,.045f,.18f,.19f,ink);
  float[] s=a.duel.state;int i=a.side;
  box(.225f,.05f,.775f,.18f,0xcc091622);
  text("Armor  "+(int)s[i+3]+"       /       "+Math.round(Math.toDegrees(a.duel.bearing(i)))+"°       /       Rival  "+(int)s[12-i],.5f,.132f,.048f,white,true);
  if(s[3]<=0||s[12]<=0){
   box(.28f,.31f,.72f,.69f,0xf0091622);
   text(s[i+3]<=0?"Disabled":"Victory",.5f,.45f,.08f,white,true);
   if(i==0){
    button("Replay",.295f,.5f,.485f,.65f,mint);
    button(a.level==4?"Finish":"Next",.515f,.5f,.705f,.65f,amber);
   }
   else text("Waiting for host",.5f,.59f,.045f,mint,true);
   return;
  }
  text("STAGE  0"+(a.level+1)+(a.side==0?"  ▾":""),.89f,.13f,.038f,ink,true);
  text("+",.5f,.526f,.09f,ink,true);
  button("Left",.035f,.67f,.155f,.95f,0xcc091622);
  button("Fwd",.165f,.65f,.29f,.795f,0xcc091622);
  button("Rev",.165f,.805f,.29f,.95f,0xcc091622);
  button("Right",.30f,.67f,.42f,.95f,0xcc091622);
  button(s[i+8]>0?"Load":"Fire",.79f,.67f,.95f,.95f,amber);
 }
 float dragX,dragY;
 boolean dragging;
 public boolean onTouchEvent(MotionEvent e){
  int action=e.getActionMasked();float x=e.getX()/w,y=e.getY()/h;a.keys=0;
  if(action==MotionEvent.ACTION_DOWN)dragging=false;
  if(a.game==6&&a.world.treads.inspect&&a.pack.s[Games.END]==0){
   if(action==MotionEvent.ACTION_DOWN&&x>.28f&&y>.16f){
    dragging=true;dragX=x;dragY=y;
   }
   if(dragging){
    if(action==MotionEvent.ACTION_MOVE){a.world.treads.drag(x-dragX,y-dragY);dragX=x;dragY=y;}
    return true;
   }
  }
  if(action==MotionEvent.ACTION_DOWN){
   if(a.inspect){a.inspect=false;return true;}
   if(a.game==0){menuTap(x*1600,y*900);return true;}
   if(a.side==0&&((a.game==1&&x>.78&&y<.21)||(a.game==2&&x<.24&&y>.27&&y<.43))){
    a.selectStage();return true;
   }
   if(a.game>=3){cabinet.tap(x,y);if(a.game==7||a.game==8)invalidate();return true;}
   if(x<.2&&y<.2){a.home();return true;}
   if(a.game==2){
    if(x>.785&&x<.95&&a.side==0){
     if(a.won&&y>.54&&y<.71){if(a.level==4)a.home();else a.start(2,a.level+1);}
     if(!a.won&&y>.78&&y<.93)a.start(2,a.level);
    }else{
     int col=Math.round((x-.5f)*w/cell())+2,row=Math.round((y-.54f)*h/cell())+2;
     if(col>=0&&col<5&&row>=0&&row<5)a.rotate(Prism.index(Prism.paths[a.level],row*5+col),a.side/9);
    }
    return true;
   }
   if(a.duel.state[3]<=0||a.duel.state[12]<=0){
    if(a.side==0&&x>.295&&x<.705&&y>.5&&y<.65){
     if(x<.5)a.start(1,a.level);else if(a.level==4)a.home();else a.start(1,a.level+1);
    }
    return true;
   }
  }
  if(action==1||action==3||a.game!=1)return true;
  int mask=0;
  for(int i=0;i<e.getPointerCount();i++){
   if(action==6&&i==e.getActionIndex())continue;
   x=e.getX(i)/w;y=e.getY(i)/h;
   if(x>.7&&y>.55)mask|=4;
   else if(y>.62&&x<.45)mask|=x<.16?1:x>.295?2:y<.8?8:16;
  }
  a.keys=mask;return true;
 }
}
