package game.chrome;
import static game.chrome.RailPath.*;
import static java.lang.Math.*;
class TrackTest {
 public static void main(String[] args){
  Pose a=new Pose(),b=new Pose();
  for(int[] r:Games.rail){
   float end=length(r,r.length);
   at(r,-1,a);
   for(int i=1;i<=1000*(end+2);i++){
    at(r,-1+i*.001f,b);
    double d=hypot(a.x-b.x,a.z-b.z);
    assert abs(d-.001)<.000012:d;
    assert cos(a.yaw-b.yaw)>.99999;
    Pose temp=a;a=b;b=temp;
   }
   at(r,end,b);
   assert abs(b.x-2.5)<.00001&&abs(b.z-(r[r.length-1]/5-2))<.00001;
  }
  System.out.println("All five rail paths continuous in position, heading and speed.");
 }
}
