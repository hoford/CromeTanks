package game.chrome;
import static java.lang.Math.*;
class Duel {
 // Each player has position, heading, armor, shell position, velocity and cooldown.
 final float[] state=new float[18];
 Duel(){reset();}
 void reset(){
  java.util.Arrays.fill(state,0);
  state[1]=24;state[10]=-24;state[11]=(float)PI;state[3]=state[12]=3;
 }
 float bearing(int i){
  int j=9-i;
  double a=atan2(state[j]-state[i],state[i+1]-state[j+1])-state[i+2];
  return (float)atan2(sin(a),cos(a));
 }
 int stage;
 float reload;
 void configure(int level){
  reset();stage=level;reload=1.4f;
  state[3]=state[12]=3+level/2;
  state[0]=level*1.7f;state[9]=-state[0];
 }
 int bot(){
  float a=bearing(9);
  int fire=abs(a)<.06&&reload<=0?4:0;
  return (a>.04?2:a<-.04?1:0)|fire|(stage>0&&abs(a)<.6&&hypot(state[0]-state[9],state[1]-state[10])>24-stage*3?8:0);
 }
 boolean blocked(float x,float z,float margin){
  float a=Math.abs(x),b=Math.abs(z);
  return (Math.abs(a-16)<3.54+margin&&Math.abs(b-8)<3.54+margin)
      ||(Math.abs(a-39)<7.6+margin&&Math.abs(b-36)<7.6+margin);
 }
 void step(float dt,int first,int second){
  float[] s=state;
  reload-=dt;
  if(s[3]<=0||s[12]<=0)return;
  for(int i=0;i<=9;i+=9){
   int k=i==0?first:second,j=9-i;
   s[i+2]+=dt*1.65f*((k>>1&1)-(k&1));
   float x=(float)sin(s[i+2]),z=-(float)cos(s[i+2]);
   float v=dt*10*((k>>3&1)-(k>>4&1));
   float nx=s[i]+v*x,nz=s[i+1]+v*z;
   if(!blocked(nx,nz,1.9f)&&hypot(nx,nz)<60&&hypot(nx-s[j],nz-s[j+1])>4){s[i]=nx;s[i+1]=nz;}
   s[i+8]-=dt;
   if((k&4)!=0&&s[i+8]<=0){
    if(i==9)reload=2.5f-.45f*stage;
    s[i+4]=s[i];s[i+5]=s[i+1];s[i+6]=x*55;s[i+7]=z*55;s[i+8]=2.35f;
   }
   if(s[i+8]>0){
    s[i+4]+=dt*s[i+6];s[i+5]+=dt*s[i+7];
    if(blocked(s[i+4],s[i+5],.15f)){s[i+8]=0;continue;}
    if(hypot(s[i+4]-s[j],s[i+5]-s[j+1])<1.85){
     s[i+8]=0;if(--s[j+3]==0)return;
    }
   }
  }
 }
}
