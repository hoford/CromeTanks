package game.chrome;
import static game.chrome.TreadMotion.*;
import static java.lang.Math.*;
class TreadsTest {
 public static void main(String[] args){
  Shoe a=new Shoe(),b=new Shoe();
  for(int j=-500;j<=500;j++){
   float t=j*LOOP/500;
   a.sample(t);b.sample(t+.001f);
   assert abs(hypot(a.y-b.y,a.z-b.z)-.001)<.00001;
   assert cos(a.angle-b.angle)>.999;
   b.sample(t+LOOP);assert hypot(a.y-b.y,a.z-b.z)<.00001;
  }
  TreadMotion bot=new TreadMotion();
  bot.update(20,0,true);
  bot.update(21,1,false);
  bot.update(21,245000001,false);
  float left=bot.belt(-1),right=bot.belt(1);
  assert left>0&&abs(left+right)<.0001;
  bot.update(21,700000001,false);
  assert abs(bot.belt(-1)-left-1)<.0001&&abs(bot.belt(1)-right-1)<.0001;
  assert bot.x==-1&&bot.z==2;
  for(int l=0;l<5;l++){
   Games g=new Games();g.init(6,l,true);
   g.act(0,21);assert g.s[0]==20;
   g.act(1,23);assert g.s[0]==21&&g.s[1]==23;
   g.act(0,22);g.act(1,22);
   assert g.s[4]==1&&g.s[0]==21&&g.s[1]==23;
   g.act(0,22);g.act(1,23);
   assert g.s[0]==22&&g.s[1]==23;
   g.act(0,23);g.act(1,22);assert g.s[0]==22&&g.s[1]==23&&g.s[4]==1;
  }
  System.out.println("Belt continuity, pivot, travel, collision and wait checks passed.");
 }
}
