package game.chrome;
import java.util.HashMap;

public class SolveClockTest {
 static class Store implements SolveClock.Records {
  HashMap<String,Long> map=new HashMap<>();
  public long read(String key){return map.getOrDefault(key,0L);}
  public void write(String key,long t){map.put(key,t);}
 }
 public static void main(String[] args){
  Store host=new Store(),peer=new Store();
  SolveClock a=new SolveClock(host),b=new SolveClock(peer);
  for(int g=1;g<=10;g++)for(int s=0;s<5;s++){
   a.begin(g,s,true,1000);b.begin(g,s,true,0);
   a.tick(4321,false);
   String key=SolveClock.key(g,s,true);
   assert host.read(key)==0;
   a.tick(62340,true);b.update(a.elapsed(),true);
   if(g<2||g>6){assert host.read(key)==0;continue;}
   assert a.label().equals(b.label())&&a.label().contains("1:01.34");
   assert host.read(key)==6134&&peer.read(key)==6134;
   a.tick(91000,true);b.update(10,true);
   assert a.elapsed()==6134&&b.elapsed()==6134;
   a=new SolveClock(host);a.begin(g,s,true,100);
   assert a.elapsed()==0&&a.label().contains("1:01.34");
   a.tick(99999,true);assert !a.improved()&&host.read(key)==6134;
   a.begin(g,s,true,0);a.tick(456,true);assert a.improved()&&host.read(key)==45;
   a.begin(g,s,false,0);assert a.label().contains("—");
   a.tick(700,true);assert host.read(key)==45;
  }
  assert host.map.size()==50&&peer.map.size()==25;
  System.out.println("Timing, persistence, restart, guest sync and 50 record slots passed.");
 }
}
