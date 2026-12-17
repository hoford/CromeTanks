package game.chrome;
import static game.chrome.Games.*;
/** Run with assertions enabled. */
class Checks {
 static void verifySpan(Games g,int side,int i){
  if(i>=g.posts()){
   assert g.force(false,false)!=g.force(true,false)||g.force(false,true)!=g.force(true,true);
   return;
  }
  int old=g.s[i];
  for(int v=1;v<=g.maxLoad();v++){
   g.s[i]=v;verifySpan(g,side,i+2);
  }
  g.s[i]=old;
 }
 public static void main(String[] args){
  for(int l=0;l<5;l++){
   Games g=new Games();
   g.init(5,l,true);
   verifySpan(g,0,0);verifySpan(g,1,1);
   g.init(7,l,true);
   g.act(1,pack(470,450));assert g.s[43]==0;
   g.act(0,pack(470,450));g.act(0,pack(430,410));assert g.s[43]==1;
   g.init(8,l,true);
   g.act(0,30);assert g.s[2]==-1;
   g.act(0,2);g.act(0,4);assert g.s[2]==2;
   g.act(1,1);assert g.s[0]==8+2*l&&g.s[4]==1;
   g.init(10,l,true);
   if(l==0){g.act(0,pack(875,500));assert g.s[END]==0;g.act(1,pack(875,500));assert g.s[END]==3;g.init(10,l,true);}
   int[] path=new int[61];
   int best=9999;
   for(int x=50;x<=990;x+=8)for(int y=0;y<1000;y+=8){
    int hit=g.predict(0,pack(x,y),path);
    if(hit>=0)best=Math.min(best,g.distance(hit>>10,hit&1023));
   }
   System.out.println("Orbit "+(l+1)+" best opening miss distance "+best);
   Duel d=new Duel();d.configure(l);
   for(int i=0;i<1500;i++)d.step(1f/60,0,d.bot());
   assert d.state[3]==0:"AI deadlock in stage "+l;
  }
  System.out.println("Ownership, turns, bid locks and tank stages passed");
 }
}
