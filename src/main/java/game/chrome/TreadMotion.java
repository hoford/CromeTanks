package game.chrome;
import static java.lang.Math.*;

/** Distances in tile units. +Z is south and local forward. */
final class TreadMotion {
 static final int LINKS=18;
 static final float R=.111f, HALF=.218f, OFFSET=.296f;
 static final float ARC=(float)(PI*R), LOOP=4*HALF+2*ARC;
 static float smooth(float t){t=max(0,min(1,t));return t*t*(3-2*t);}
 static final class Shoe {
  float y,z,angle;
  void sample(float d){
   float t=d%LOOP;if(t<0)t+=LOOP;
   if(t<2*HALF){y=R;z=t-HALF;angle=0;}
   else if(t<2*HALF+ARC){
    angle=(t-2*HALF)/R;y=R*(float)cos(angle);z=HALF+R*(float)sin(angle);
   }else if(t<4*HALF+ARC){
    y=-R;z=3*HALF+ARC-t;angle=(float)PI;
   }else{
    angle=(t-4*HALF)/R;y=R*(float)cos(angle);z=-HALF+R*(float)sin(angle);
   }
  }
 }
 int cell;
 long since;
 float x,z,yaw,drive,ox,oz,heading,turn,odometer,velocity;
 void update(int next,long time,boolean reset){
  if(reset){
   cell=next;x=ox=cell%5-2;z=oz=cell/5-2;
   drive=odometer=turn=yaw=heading=velocity=0;since=time;return;
  }
  if(cell!=next){
   since=time;cell=next;ox=x;oz=z;heading=yaw;odometer=drive;
   double change=atan2(cell%5-2-x,cell/5-2-z)-yaw;
   turn=(float)atan2(sin(change),cos(change));
  }
  float elapsed=(time-since)*1e-9f;
  yaw=heading+turn*smooth(elapsed/.245f);
  float t=(elapsed-.245f)/.43f,f=smooth(t);
  float dx=cell%5-2-ox,dz=cell/5-2-oz;
  x=ox+dx*f;z=oz+dz*f;
  drive=odometer+f*(float)hypot(dx,dz);
  velocity=t>0&&t<1?4*t*(1-t):0;
 }
 float belt(int side){return drive-side*OFFSET*yaw;}
}
