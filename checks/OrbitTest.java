package game.chrome;

import java.util.Arrays;
import static game.chrome.Games.*;

public class OrbitTest {
 public static void main(String[] args){
  Games g=new Games();
  int[] path=new int[61],replay=new int[61];
  int crashes=0,flights=0;
  for(int stage=0;stage<5;stage++){
   for(int seed=0;seed<100;seed++){
    g.init(10,stage,true);
    while(g.s[END]==0){
     int pilot=g.s[TURN],offset=30+2*pilot;
     int aim=pack((seed*127+g.s[43]*409)%1001,(seed*19+g.s[43]*53)%1001);
     int result=g.predict(pilot,aim,path);
     g.act(pilot,aim);
     int[] saved=g.s.clone();
     assert g.predictFrom(g.s[41],g.s[40],replay)==result;
     assert Arrays.equals(path,replay)&&Arrays.equals(saved,g.s);
     assert pack(g.s[offset],g.s[offset+1])==path[60];
     if(result<0){crashes++;assert path[60]==path[0];}
     else flights++;
     assert g.s[43]<=2*g.rounds();
    }
   }
  }
  assert crashes>0&&flights>0;
  System.out.println(flights+" flights and "+crashes+" planet collisions replayed correctly.");
 }
}
