package game.chrome;

import static java.lang.Math.*;

/** Host-owned state. The first 25 slots are board cells; the rest are game-specific. */
final class Games {
 static final String[] names={"","CromeTanks","Prism Works","Brassline","Deep Signal","Span Lab","Twin Treads","Polar Club","Alloy Exchange","Reef Relay","Orbit Links"};
 static final int SIZE=64, END=63, TURN=62, MOVES=61;
 final int[] s=new int[SIZE];
 int id,l;
 boolean duo;
 static final int[][] rail={
  {10,11,6,7,8,13,14},
  {5,6,11,16,17,12,13,14},
  {15,16,11,6,7,12,17,18,13,8,9},
  {0,1,6,11,10,15,20,21,22,17,12,13,8,3,4},
  {20,21,16,15,10,5,6,1,2,7,12,17,18,13,8,9,14,19,24}
 };
 static final int[] delta={-5,1,5,-1};
 static int dir(int d){return d==-5?0:d==1?1:d==5?2:3;}
 static int track(int l,int i){
  int[] r=rail[l];int p=r[i];
  return (1<<(i==0?3:dir(r[i-1]-p)))|(1<<(i==r.length-1?1:dir(r[i+1]-p)));
 }
 static int spin(int n){return ((n<<1)&15)|(n>>3);}
 int prefix(){
  int i=0;
  while(i<rail[l].length&&s[rail[l][i]]==track(l,i))i++;
  return i;
 }
 int owner(int k){return duo?k%2:0;}
 void init(int id,int l,boolean duo){
  this.id=id;this.l=l;this.duo=duo;
  java.util.Arrays.fill(s,0);
  if(id==3){
   for(int i=0;i<rail[l].length;i++){
    int t=track(l,i);
    for(int j=0;j<1+(i*7+l)%3;j++)t=spin(t);
    s[rail[l][i]]=t;
   }
  }
  if(id==4){s[31]=(int)(random()*9000)+100;for(int i=0;i<dials();i++)s[i]=(code(i)+1+i%(base()-1))%base();}
  if(id==5){
   for(int i=0;i<posts();i++){
    int target=goal(i);
    int shift=i<2||posts()==6?1:l>0&&(target+2<=maxLoad()||target>=3)?2:0;
    s[i]=target+(target+shift<=maxLoad()?shift:-shift);
   }
  }
  if(id==6){s[0]=20;s[1]=24;s[2]=s[3]=-1;}
  if(id==7||id==10){s[30]=100;s[31]=500;s[32]=100;s[33]=500;}
  if(id==8){s[0]=s[1]=10+l*2;s[2]=s[3]=-1;}
  if(id==9){s[0]=1;s[24]=2;for(int i=0;i<l;i++)s[new int[]{12,7,17,11}[i]]=3;}
 }
 int dials(){return min(6,2+l);}
 int base(){return 4+l;}
 int code(int i){return (s[31]*(2*i+1)+i*i*7)%base();}
 int posts(){return min(6,l+3);}
 
 int goal(int i){return 1+(i*2+l+i/2+1)%maxLoad();}
 int maxLoad(){return 3+l/2;}
 int force(boolean target,boolean torque){
  int sum=0;
  for(int i=0;i<posts();i++)sum+=(target?goal(i):s[i])*(torque?(2*i-posts()+1):1);
  return sum;
 }
 boolean wall(int k){
  for(int i=0;i<l;i++)if(k==new int[]{10,14,6,8}[i])return true;
  return false;
 }
 boolean stepOk(int p,int k){
  return k>=0&&k<25&&!wall(k)&&abs(k/5-s[p]/5)+abs(k%5-s[p]%5)<=1;
 }
 void act(int p,int k){
  if(k<0||(k>=100&&id!=7&&id!=10)||s[END]!=0)return;
  switch(id){
   case 3:
    if(k>=25||s[k]==0||owner(k%5+k/5)!=p)return;
    s[k]=spin(s[k]);if(prefix()==rail[l].length)s[END]=1;break;
   case 4:
    if(k>=dials()||owner(k)!=p)return;
    s[k]=(s[k]+1)%base();s[END]=1;
    for(int i=0;i<dials();i++)if(s[i]!=code(i))s[END]=0;
    break;
   case 5:
    if(k>=posts()||owner(k)!=p)return;
    s[k]=s[k]%maxLoad()+1;
    if(force(false,false)==force(true,false)&&force(false,true)==force(true,true))s[END]=1;
    break;
   case 6:
    if(!duo)p=s[2]<0?0:1;
    if(!stepOk(p,k))return;
    s[2+p]=k;
    if(s[2]>=0&&s[3]>=0){
     s[4]=0;
     if(s[2]==s[3]||(s[2]==s[1]&&s[3]==s[0]))s[4]=1;
     else{s[0]=s[2];s[1]=s[3];}
     s[2]=s[3]=-1;
     if(s[0]==4&&s[1]==0)s[END]=1;
    }
    break;
   case 7:case 10:shot(p,k);break;
   case 8:bid(p,k);break;
   case 9:reef(p,k);break;
  }
  s[MOVES]++;
 }
 // Sealed bids. Match parts to increase the value of subsequent purchases.
 int lots(){return 5+l;}
 int kind(int lot){return (lot*7+lot/3+l)%3;}
 int value(int lot){return 2+(lot*3+l)%5;}
 void bid(int p,int k){
  if(k>s[p]||s[2+p]>=0)return;
  s[2+p]=k;
  int j=s[4];
  if(!duo)s[3]=min(s[1],max(0,(s[1]+value(j)+s[11+kind(j)]*l)/(lots()-j)+(j%3)-1));
  if(s[2]<0||s[3]<0)return;
  int win=s[2]==s[3]?j%2:s[2]>s[3]?0:1;
  s[win]-=s[2+win];s[5+win]+=value(j)+(1+l/2)*s[8+3*win+kind(j)]++;
  s[15]=s[2];s[16]=s[3];s[17]=win;
  s[2]=s[3]=-1;
  if(++s[4]==lots())finish(s[5]-s[6]);
 }
 void finish(int margin){s[END]=margin>0?1:margin<0?2:3;}
 boolean near(int a,int b){
  int dy=b/5-a/5,dx=b%5-a%5;
  return dy==0?abs(dx)==1:abs(dy)==1&&(dx==0||dx==(a/5%2==0?-1:1));
 }
 boolean legal(int p,int k){
  if(k<0||k>=25||s[k]!=0)return false;
  for(int i=0;i<25;i++)if(s[i]==p+1&&near(i,k))return true;
  return false;
 }
 int count(int p){int n=0;for(int i=0;i<25;i++)if(s[i]==p+1)n++;return n;}
 int best(int p){
  int best=-1,score=-1;
  for(int i=0;i<25;i++)if(legal(p,i)){
   int q=0;
   for(int j=0;j<25;j++)if(near(i,j))q+=s[j]==2-p?2+l:s[j]==0?1:0;
   if(q>score){best=i;score=q;}
  }
  return best;
 }
 void reef(int p,int k){
  if(p!=s[TURN]||!legal(p,k))return;
  s[k]=p+1;
  // A newly surrounded enemy shell switches sides.
  for(int i=0;i<25;i++)if(s[i]==2-p&&near(i,k)){
   int n=0;
   for(int j=0;j<25;j++)if(s[j]==p+1&&near(i,j))n++;
   if(n>=3)s[i]=p+1;
  }
  s[TURN]=1-p;
  if(best(1-p)<0)s[TURN]=p;
  if(best(s[TURN])<0)finish(count(0)-count(1));
  else if(!duo&&s[TURN]==1)reef(1,best(1));
 }
 // Aiming uses a 1000 x 1000 field. A shot is one packed coordinate pair.
 static final int[] GUARD_X={490,600,370,650},GUARD_Y={500,340,675,690};
 static final int[] ORBIT_X={480,680,290};
 static final int[] ORBIT_Y={480,690,250};
 static final int[] GATE_Y={0,-150,180,-215,190};
 int targetY(){return id==7?500:500+GATE_Y[l];}
 int targetX(){return id==7?765:875;}
 int rounds(){return id==7?3:2+l;}
 int distance(int x,int y){return (int)hypot(x-targetX(),y-targetY());}
 int rocks(){return id==7?l:min(l,3);}
 int rockX(int i){return id==7?GUARD_X[i]:ORBIT_X[i];}
 int rockY(int i){return id==7?GUARD_Y[i]:ORBIT_Y[i];}
 static int pack(int x,int y){return (x<<10)|y;}
 int predict(int p,int aim,int[] trace){
  int x0=id==7?90:s[30+p*2],y0=id==7?500:s[31+p*2];
  return predictFrom(pack(x0,y0),aim,trace);
 }
 int predictFrom(int origin,int aim,int[] trace){
  int x0=origin>>10,y0=origin&1023;
  double x=x0,y=y0,vx=((aim>>10)-x)/60,vy=((aim&1023)-y)/60;
  trace[0]=pack(x0,y0);
  for(int i=1;i<=60;i++){
   for(int j=0;j<rocks();j++){
    double dx=rockX(j)-x,dy=rockY(j)-y,r=max(1,hypot(dx,dy));
    if(id==10){
     double g=11000/max(5500,r*r);
     vx+=g*dx/r;vy+=g*dy/r;
     if(r<60){for(int t=i;t<=60;t++)trace[t]=trace[0];return -1;}
    }else if(r<85&&dx*vx+dy*vy>0){
     double m=1.73*(dx*vx+dy*vy)/(r*r);
     vx-=m*dx;vy-=m*dy;
    }
   }
   double speed=id==7?(60.5-i)/30:1;
   x+=vx*speed;y+=vy*speed;
   if(x<32||x>968)vx=-vx;
   if(y<32||y>968)vy=-vy;
   x=max(32,min(968,x));y=max(32,min(968,y));
   trace[i]=pack((int)x,(int)y);
  }
  return trace[60];
 }
 void shot(int p,int aim){
  if(p!=s[TURN]||aim<0||aim>pack(1000,1000)||(aim&1023)>1000)return;
  int[] trace=new int[61];
  int end=predict(p,aim,trace);
  s[40]=aim;s[41]=trace[0];s[42]=p;s[43]++;
  if(end<0)end=trace[0];
  int x=end>>10,y=end&1023;
  if(id==7){
   int n=s[20];
   // Polar replay data in spare frame slots: prior positions and impact steps.
   System.arraycopy(s,0,s,44,n);
   java.util.Arrays.fill(s,50,56,0);
   for(int i=0;i<n;i++){
    int a=s[i]>>10,b=s[i]&1023;
    for(int k=1;k<=60;k++)if(hypot(a-(trace[k]>>10),b-(trace[k]&1023))<76){
     s[50+i]=k;
     int dx=x-(trace[k]>>10),dy=y-(trace[k]&1023);
     s[i]=pack(max(35,min(965,a+dx)),max(35,min(965,b+dy)));
     x=trace[k]>>10;y=trace[k]&1023;break;
    }
   }
   s[n]=pack(x,y);s[20]++;
   if(s[20]>=6){
    int[] score={9999,9999};
    for(int i=0;i<6;i++)score[i%2]=min(score[i%2],distance(s[i]>>10,s[i]&1023));
    finish(score[1]-score[0]);
   }
  }else{
   s[30+p*2]=x;s[31+p*2]=y;
   // Both pilots get the same number of burns. Compare precision on a double dock.
   int a=distance(s[30],s[31]),b=distance(s[32],s[33]);
   if(p==1&&(min(a,b)<85-l*6||s[43]>=rounds()*2))finish(b-a);
  }
  s[TURN]=1-p;
 }
 void bot(){
  if(duo||s[END]!=0||s[TURN]!=1||(id!=7&&id!=10))return;
  int[] trace=new int[61];int pick=0,best=99999;
  for(int i=0;i<12+l*8;i++){
   int aim=pack(400+(i*173+s[43]*97)%560,65+(i*317+s[43]*73)%870);
   int end=predict(1,aim,trace);if(end<0)continue;
   int d=distance(end>>10,end&1023);
   if(d<best){best=d;pick=aim;}
  }
  shot(1,pick);
 }
}
