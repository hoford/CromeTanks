package game.chrome;

import android.graphics.*;
import static game.chrome.Games.*;
import static java.lang.Math.*;

/** Resolution-independent tabletop controls and procedural drawing. */
final class Cabinet {
 final Main a;
 final Hud hud;
 final Games g;
 final int[] s;
 Canvas c;
 final Paint p=new Paint(3);
 final Path path=new Path();
 static final int A=0xff60f8dd,B=0xffffb766,W=0xfff2f7ff,D=0xff081728,S=0xffbed0e5;
 static final int[] tones={0,0,0,0xff10514f,0xff122961,0xff843628,0xff4b317d,0xff146b93,0xff64314a,0xff005c66,0xff291860};
 static final String[][] help={
  {},{}, {},
  {"Tap to turn","each rail.","Link both ends."},
  {"Share codes.","Tap to cycle","your dials."},
  {"Tap weights.","Match the load","and torque."},
  {"Tap a neighbor.","Swap corners.","Tap self to wait."},
  {"Aim on the ice.","Closest wins.","3 stones each."},
  {"Bid for parts.","Repeat parts","earn a bonus."},
  {"Grow next door.","Three neighbors","flip a rival."},
  {"Aim a burn.","Gravity bends it.","Reach the ring."}
 };
 int epoch=-1,me,aim=-1,bid,lastShot,oldMoves;
 float time,edited;
 final int[] preview=new int[61];
 Shader backdrop;
 Cabinet(Hud hud){this.hud=hud;a=hud.a;g=a.pack;s=g.s;p.setTypeface(Typeface.create("sans-serif-medium",0));}
 void txt(String str,float x,float y,float size,int color){
  p.setTextAlign(Paint.Align.CENTER);p.setTextSize(size);p.setColor(color);c.drawText(str,x,y,p);
 }
 void rect(float x,float y,float w,float h,float r,int color){
  p.setColor(color);c.drawRoundRect(x,y,x+w,y+h,r,r,p);
 }
 void disc(float x,float y,float r,int color){p.setColor(color);c.drawCircle(x,y,r,p);}
 void line(float x,float y,float u,float v,float width,int color){
  p.setColor(color);p.setStrokeWidth(width);p.setStrokeCap(Paint.Cap.ROUND);c.drawLine(x,y,u,v,p);
 }
 void ring(float x,float y,float r,float width,int color){
  p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);disc(x,y,r,color);p.setStyle(Paint.Style.FILL);
 }
 void jewel(float x,float y,float r,int color){
  disc(x,y+5,r+2,0x77000000);disc(x,y,r,color);
  disc(x,y+3,r*.88f,0x44000022);disc(x-r*.11f,y-r*.17f,r*.72f,color);
  disc(x-r*.31f,y-r*.39f,r*.18f,0xccffffff);ring(x,y,r,2,0x99ffffff);
 }
 void key(String label,float x,float y,float w,int color){
  rect(x-w/2,y-62,w,124,23,color);txt(label,x,y+13,37,color==A||color==B?D:W);
 }
 int tone(int n){return n==0?A:B;}
 String who(int n){return n==0?"A":"B";}
 int local(){return a.side/9;}
 float x(int i){return 552+124*(i%5);}
 float y(int i){return 238+124*(i/5);}
 void draw(){
  c=hud.c;me=local();
  c.save();c.translate((hud.w-hud.h*16/9)/2,0);c.scale(hud.h/900,hud.h/900);
  time=(android.os.SystemClock.uptimeMillis()%60000)*.001f;
  if(epoch!=a.round){
   epoch=a.round;aim=-1;bid=0;lastShot=0;oldMoves=0;edited=time;
   backdrop=new RadialGradient(810,340,1070,tones[g.id],0xff040a1a,Shader.TileMode.CLAMP);
  }
  if(oldMoves!=s[MOVES]){edited=time;oldMoves=s[MOVES];}
  if(g.id==8){market();c.restore();return;}
  if(g.id==6){treads();c.restore();return;}
  if(g.id==5){bridge();c.restore();return;}
  if(g.id==4){signal();c.restore();return;}
  if(g.id==3&&a.world.railway.follow){
   key("Board",178,97,246,0xff132b35);
   rect(1100,42,465,98,22,0xdd081728);
   txt("BRASSLINE    /    0"+(g.l+1),1332,105,38,0xffffd480);
   c.restore();return;
  }
  if(g.id==3){
  path.rewind();
  path.addRoundRect(353,127,1200,844,30,30,Path.Direction.CW);
  c.save();c.clipOutPath(path);
  p.setShader(backdrop);c.drawRect(-700,0,2300,900,p);p.setShader(null);
  for(int i=0;i<64;i++){
   float xx=(i*761%2250)-325,yy=(i*101+time*(4+i%4))%900;
   line(xx,yy,xx+36,yy-36,2,0x10ffffff);
  }
  c.restore();
  key("Train cam",192,307,305,B);
  }
  key("Arcade",181,95,242,0xff1c324d);
  txt(names[g.id],800,105,63,W);
  txt("STAGE   0"+(g.l+1)+"   /   05"+(me==0?"  ▾":""),1375,102,33,S);
  txt(a.connected?"PLAYER  "+who(me):g.id<=6?"SOLO":"SOLO   /   CPU",221,484,35,tone(me));
  for(int i=0;i<3;i++)txt(g.id==4&&!a.connected&&i==0?"Read decoder.":help[g.id][i],221,540+i*47,36,W);
  if(g.id==3)railway();
  else if(g.id==9)reef();
  else field();
  if(s[END]!=0){
   rect(1178,224,390,550,34,0xff09192e);
   String result=g.id<=6?"Complete":s[END]==3?"Draw":s[END]==me+1?"Victory":"Defeat";
   txt(result,1373,328,54,A);
   String detail="Stage "+(g.l+1)+" cleared";
   if(g.id==7||g.id==10){
    int da=g.distance(s[30],s[31]),db=g.distance(s[32],s[33]);
    if(g.id==7){
     da=db=9999;
     for(int k=0;k<6;k++){int r=g.distance(s[k]>>10,s[k]&1023);if(k%2==0)da=min(da,r);else db=min(db,r);}
    }
    detail="A  "+da+"   /   B  "+db;
    txt("Miss distance",1373,264,27,S);
   }

   if(g.id==9)detail="A  "+g.count(0)+"    /    B  "+g.count(1);
   txt(detail,1373,394,34,W);
   if(me==0){
    key(g.l==4?"Finish":"Next stage",1373,510,308,A);
    key("Replay",1373,664,308,0xff213e59);
   }else txt("Host continues",1373,510,34,S);
  }else if(me==0)key("Reset",220,748,252,0xff213e59);
  c.restore();
 }
 static final int[] PAD_X={220,351,220,89,220},PAD_Y={511,642,773,642,642};
 static final String[] PAD_LABEL={"N","E","S","W","Wait"};
 int pilot(){return a.connected?me:s[2]<0?0:1;}
 int destination(int i){
  int cell=s[pilot()];
  if(i==4)return cell;
  int k=cell+Games.delta[i];
  return g.stepOk(pilot(),k)?k:-1;
 }
 void treads(){
  int pilot=pilot(),color=tone(pilot);
  String action=s[pilot+2]<0?"Move "+who(pilot):"Queued "+who(pilot);
  if(a.world.treads.inspect){
   key("Board",178,92,244,0xee0a1a2d);
   key(action,1373,92,290,color);
   if(s[END]==0){
    rect(1058,755,480,93,20,0xc0091729);
    txt(s[4]==1?"Paths crossed!":"Drag to orbit",1298,813,35,W);
    for(int i=0;i<5;i++)key(PAD_LABEL[i],PAD_X[i],PAD_Y[i],124,destination(i)<0?0x99263445:0xf00b2033);
   }else key("Docked",800,787,308,A);
   return;
  }
  key("Arcade",181,95,242,0xff1c324d);
  txt("TWIN   /   TREADS",800,92,53,W);
  txt("STAGE   0"+(g.l+1)+"   /   05"+(me==0?"  ▾":""),1375,102,33,S);
  key("Robot cam",217,294,298,0xff254256);
  txt(a.connected?"PLAYER  "+who(me):"SOLO",218,443,37,color);
  txt("Reach your dock.",218,515,36,W);
  txt("Tap a neighbor",218,572,36,W);
  txt("or self to wait.",218,621,36,W);
  for(int i=0;i<2;i++){
   int goal=i==0?4:0;
   if(s[i]!=goal)txt(who(i),x(goal),y(goal)+9,38,D);
   int k=s[2+i];if(k>=0)ring(x(k),y(k),54,6,tone(i));
  }
  if(s[END]!=0){
   txt("Docked",1373,345,55,A);
   if(me==0){
    key(g.l==4?"Finish":"Next stage",1373,510,308,A);
    key("Replay",1373,664,308,0xff213e59);
   }else txt("Host continues",1373,510,34,S);
   return;
  }
  if(me==0)key("Reset",220,748,252,0xff213e59);
  if(s[pilot+2]<0){
   for(int i=0;i<4;i++){
    int dest=destination(i);
    if(dest>=0&&dest!=s[1-pilot]&&dest!=0&&dest!=4){
     disc(x(dest),y(dest),13,D);disc(x(dest),y(dest),8,color);
    }
   }
  }
  txt(action,1370,395,54,color);
  txt(s[4]==1?"Paths crossed!":"Move together",1370,479,37,W);
  txt("A   →   upper right",1370,584,33,A);
  txt("B   →   upper left",1370,637,33,B);
 }
 void railway(){
  int[] r=rail[g.l];int count=g.prefix();
  if(count==r.length)return;
  for(int j=0;j<r.length;j++){
   int k=r[j],owner=(k%5+k/5)%2;
   float u=800+(k%5-2)*108-34,v=y(k)+39;
   disc(u,v,17,D);ring(u,v,16,2,tone(owner));
   txt(who(owner),u,v+9,24,tone(owner));
   if(j<count)disc(u+68,v,6,A);
  }
  txt(count+" / "+r.length,1370,389,57,0xffffd185);
  txt("rails linked",1370,452,36,S);
  txt(a.connected?"Tap "+who(me)+" tiles":"Tap any rail",1370,583,36,W);
 }
 void signal(){
  int n=g.dials();
  key("Arcade",181,79,242,0xff1c324d);
  txt("D E E P   /   S I G N A L",800,102,51,W);
  txt("STAGE   0"+(g.l+1)+"   /   05"+(me==0?"  ▾":""),1375,102,33,S);
  txt("RX",205,370,23,D);
  txt(a.connected?"PLAYER  "+who(me):"SOLO",205,547,38,tone(me));
  txt(a.connected?"Tell partner":"Read the",205,601,32,W);
  txt(a.connected?"their codes.":"decoder.",205,640,32,W);
  for(int i=0;i<n;i++){
   float u=DeepSignal.x(n,i),v=DeepSignal.y(n,i);
   txt(""+s[i],u+2,v+23,62,D);txt(""+s[i],u,v+21,62,W);
   txt(who(i%2)+(i/2+1),u,v-116,31,tone(i%2));
  }
  if(s[END]==0){
   txt("DECODER",1395,305,35,A);
   int r=0;
   for(int i=0;i<n;i++)if(!a.connected||i%2!=me)
    txt(who(i%2)+(i/2+1)+"   →   "+g.code(i),1395,362+49*r++,37,tone(i%2));
   if(me==0)key("Reset",205,832,242,0xff1c324d);
   txt(a.connected?"Tap your "+who(me)+" dials     •     0 – "+(g.base()-1):"Tap a dial to cycle     •     0 – "+(g.base()-1),800,838,36,W);
  }else{
   txt("Locked on",1395,373,44,A);
   txt("Signal received",800,842,42,A);
   if(me==0){
    key(g.l==4?"Finish":"Next",1395,510,225,A);
    key("Replay",1395,664,234,0xff213e59);
   }else txt("Host advances",1395,481,30,S);
  }
 }
 void bridge(){
  if(a.world.span.inspect){
   key("Board",181,90,240,0xe3081728);
   rect(1152,42,407,92,24,0xd5081728);
   txt("SPAN LAB    /    0"+(g.l+1),1355,102,36,W);return;
  }
  int n=g.posts();
  float pitch=756f/n;
  key("Arcade",181,90,242,0xee102335);
  key("Inspect",197,286,256,0xee102335);
  rect(50,373,290,263,28,0xe209192e);
  txt(a.connected?"PLAYER  "+who(me):"SOLO",195,435,39,tone(me));
  txt("Tap a stack.",195,500,35,W);
  txt("Match both",195,551,35,W);
  txt("targets.",195,598,35,W);
  rect(568,32,464,101,28,0xe009192e);
  txt("S P A N   /   L A B",800,99,45,W);
  rect(1180,33,380,108,26,0xe009192e);
  txt("STAGE   0"+(g.l+1)+"   /   05"+(me==0?"  ▾":""),1370,100,34,S);
  for(int i=0;i<n;i++){
   float u=800+(i-(n-1)/2f)*pitch;
   rect(u-46,169,92,67,18,0xe509192e);
   txt(""+(2*i-n+1),u,216,38,W);
   rect(u-48,642,96,52,16,0xf709192e);
   txt(who(i%2)+" "+s[i],u,679,33,tone(i%2));
  }
  rect(1263,218,308,413,28,0xe809192e);
  for(int j=0;j<2;j++){
   int now=g.force(false,j==1),goal=g.force(true,j==1);
   txt(j==0?"LOAD":"TORQUE",1417,282+166*j,32,S);
   txt(now+" / "+goal,1417,359+166*j,46,now==goal?A:B);
  }
  txt("Now / Target",1417,594,31,S);
  if(s[END]!=0){
   rect(1210,212,355,555,28,0xff09192e);
   txt("Balanced",1387,335,48,A);
   txt("Stage "+(g.l+1)+" cleared",1387,400,33,W);
   if(me==0){
    key(g.l==4?"Finish":"Next",1387,510,282,A);
    key("Replay",1387,664,282,0xff213e59);
   }else txt("Host continues",1387,520,33,S);
  }else if(me==0)key("Reset",196,748,252,0xee102335);
  rect(353,791,894,83,22,0xdf081728);
  txt("Torque = sum of each load × its position",800,845,35,W);
 }
 void market(){
  boolean done=s[END]!=0;
  int lot=min(s[4],g.lots()-1),kind=g.kind(lot);
  bid=min(bid,s[me]);
  key("Arcade",181,95,242,0xff1c324d);
  txt("ALLOY   /   EXCHANGE",800,97,51,W);
  txt("STAGE   0"+(g.l+1)+"   /   05"+(me==0?"  ▾":""),1375,102,33,S);
  for(int i=0;i<2;i++){
   float x=i==0?220:1380;
   txt(who(i)+(i==me?"   /   YOU":a.connected?"":"   /   CPU"),x,186,38,tone(i));
   txt(s[i]+" credits",x,427,34,W);
   txt(s[5+i]+" pts",x,492,43,tone(i));
  }
  if(done){
   txt("AUCTION CLOSED",800,192,33,S);
   txt(s[END]==3?"Draw":s[END]==me+1?"Victory":"Defeat",800,389,54,W);
   if(me==0){
    key(g.l==4?"Finish":"Next stage",1373,731,308,A);
    key("Replay",220,731,263,0xff213e59);
   }else txt("Host continues",800,715,34,S);
  }else{
   txt("LOT  "+(lot+1)+"  /  "+g.lots(),800,186,33,S);
   int metal=kind==0?0xffffad79:kind==1?0xffcfe7ff:0xffffda62;
   txt(new String[]{"Copper","Silver","Gold"}[kind]+"    +"+g.value(lot)+" pts",800,550,42,metal);
   txt("Matching bonus  +"+((1+g.l/2)*s[8+3*me+kind]),800,600,32,W);
   boolean locked=s[2+me]>=0;
   key("−",545,707,130,0xff213e59);key("+",850,707,130,0xff213e59);
   txt(""+bid,696,729,63,W);key(locked?"Locked":"Bid",1041,707,198,locked?0xff213e59:tone(me));
   if(me==0)key("Reset",220,731,252,0xff213e59);
   txt("Tie goes to "+who(lot%2),1375,745,32,S);
  }
  txt(s[4]>0?"Last bids   A "+s[15]+"   /   B "+s[16]+"     •     "+who(s[17])+" won":"Only the winner pays. Collect matching metals for bonus points.",800,845,32,S);
 }
 float hx(int i){return ReefRelay.x(i)+800;}
 float hy(int i){return ReefRelay.z(i)+450;}
 void reef(){
  if(s[END]!=0)return;
  txt("A   "+g.count(0),1370,325,49,A);txt("B   "+g.count(1),1370,404,49,B);
  txt(s[TURN]==me?"Your move":"Rival moves",1370,536,40,W);
  txt("Tap a glowing pearl to grow your reef",800,854,34,S);
 }
 float fx(int v){return 463+v*.674f;}
 float fy(int v){return 158+v*.674f;}
 void field(){
  boolean ice=g.id==7;
  if(lastShot!=s[43]){lastShot=s[43];aim=-1;}
  if(aim>=0&&s[TURN]==me){
   g.predict(me,aim,preview);
   for(int j=0;j<=(ice?60:42);j+=3)disc(fx(preview[j]>>10),fy(preview[j]&1023),5,ice?D:W);
   ring(fx(aim>>10),fy(aim&1023),21,5,ice?D:W);
  }
  txt(s[TURN]==me?"Your turn":"Rival turn",1370,299,45,tone(s[TURN]));
  txt("Round "+min(g.rounds(),1+s[43]/2)+" / "+g.rounds(),1370,375,36,W);
  if(!ice&&s[TURN]==1&&g.distance(s[30],s[31])<85-g.l*6)txt("A docked",1370,462,38,A);
  if(s[TURN]==me)key(ice?"Launch":"Burn",1370,585,270,aim>=0?A:0xff294761);
  txt(ice?"Tap the ice to aim. Tap Launch to slide.":"Tap a point to aim. Dots show part of your flight.",800,879,30,W);
 }
 void tap(float xx,float yy){
  float u=(xx-.5f)*hud.w/hud.h*900+800,v=yy*900;
  if(g.id==3){
   if(a.world.railway.follow){a.world.railway.follow=false;return;}
   if(u<354&&abs(v-307)<75){a.world.railway.follow=true;return;}
  }
  if(g.id==5){
   if(a.world.span.inspect){a.world.span.inspect=false;return;}
   if(u>65&&u<330&&abs(v-286)<65){a.world.span.inspect=true;return;}
  }
  if(g.id==6){
   if(a.world.treads.inspect){
    if(u<315&&v<165||s[END]!=0){a.world.treads.inspect=false;return;}
    for(int i=0;i<5;i++)if(abs(u-PAD_X[i])<65&&abs(v-PAD_Y[i])<65){
     int target=destination(i);if(target>=0)a.play(target);break;
    }
    return;
   }
   if(u<373&&abs(v-294)<65){a.world.treads.openCamera(me);return;}
  }
  if(me==0&&u>1150&&v<165){a.selectStage();return;}
  if(u<315&&v<165){a.home();return;}
  if(s[END]!=0){
   if(g.id==8){
    if(me==0&&abs(v-731)<65){
     if(abs(u-220)<132)a.start(g.id,g.l);
     if(abs(u-1373)<154){if(g.l==4)a.home();else a.start(g.id,g.l+1);}
    }
    return;
   }
   if(me==0&&u>1210&&u<1535){
    if(abs(v-510)<65){if(g.l==4)a.home();else a.start(g.id,g.l+1);}
    else if(abs(v-664)<65)a.start(g.id,g.l);
   }
   return;
  }
  if(me==0&&u<350&&abs(v-(g.id==4?832:g.id==8?731:748))<65){a.start(g.id,g.l);return;}
  switch(g.id){
   case 3:
    for(int i=0;i<25;i++)if(abs(u-800-(i%5-2)*108)<54&&abs(v-y(i))<62){a.play(i);return;}break;
   case 6:
    for(int i=0;i<25;i++)if(abs(u-x(i))<62&&abs(v-y(i))<62){a.play(i);return;}break;
   case 4:
    for(int i=0;i<g.dials();i++)if(hypot(u-DeepSignal.x(g.dials(),i),v-DeepSignal.y(g.dials(),i))<115){a.play(i);return;}break;
   case 5:
    if(u>=422&&u<1178&&v>=168&&v<=697)a.play((int)((u-422)*g.posts()/756));break;
   case 8:
    if(abs(v-707)<65&&s[2+me]<0){
     if(abs(u-545)<68)bid=max(0,bid-1);
     if(abs(u-850)<68)bid=min(s[me],bid+1);
     if(abs(u-1041)<100)a.play(bid);
    }break;
   case 9:
    for(int i=0;i<25;i++)if(hypot(u-hx(i),v-hy(i))<66){a.play(i);return;}break;
   case 7:case 10:
    if(s[TURN]!=me)return;
    if(u>=463&&u<=1137&&v>=158&&v<=832)aim=pack((int)((u-463)/.674f),(int)((v-158)/.674f));
    if(abs(u-1370)<135&&abs(v-585)<65&&aim>=0){a.play(aim);aim=-1;}break;
  }
 }
}
