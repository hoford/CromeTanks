package game.chrome;

import static java.lang.Math.*;

/** Coordinates are in tiles. Quarter turns have radius 0.5 and length pi/4. */
final class RailPath {
 static final float ARC=(float)PI/4;
 static final int[] DX={0,1,0,-1},DZ={-1,0,1,0};
 static final class Pose {
  float x,z,yaw;
  void set(float x,float z,float dx,float dz){
   this.x=x;this.z=z;yaw=(float)atan2(dz,dx);
  }
 }
 static int in(int[] r,int i){return i==0?1:Games.dir(r[i]-r[i-1]);}
 static int out(int[] r,int i){return i==r.length-1?1:Games.dir(r[i+1]-r[i]);}
 static float length(int[] r,int count){
  float total=0;
  for(int i=0;i<count;i++)total+=in(r,i)==out(r,i)?1:ARC;
  return total;
 }
 static void at(int[] r,float d,Pose p){
  if(d<0){p.set(-2.5f+d,r[0]/5-2,1,0);return;}
  for(int i=0;i<r.length;i++){
   int a=in(r,i),b=out(r,i);
   float size=a==b?1:ARC;
   if(d>size){d-=size;continue;}
   float x=r[i]%5-2-.5f*DX[a],z=r[i]/5-2-.5f*DZ[a];
   if(a==b)p.set(x+d*DX[a],z+d*DZ[a],DX[a],DZ[a]);
   else{
    float u=(float)sin(2*d),v=(float)cos(2*d);
    p.set(x+.5f*(DX[a]*u+DX[b]*(1-v)),z+.5f*(DZ[a]*u+DZ[b]*(1-v)),
     DX[a]*v+DX[b]*u,DZ[a]*v+DZ[b]*u);
   }
   return;
  }
  p.set(2.5f+d,r[r.length-1]/5-2,1,0);
 }
}
