package game.chrome;

import static game.chrome.Games.*;

public class PolarTest {
 public static void main(String[] args){
  Games g=new Games();
  int[] path=new int[61],prior=new int[6];
  int hits=0;
  for(int stage=0;stage<5;stage++)for(int seed=0;seed<100;seed++){
   g.init(7,stage,true);
   for(int n=0;n<6;n++){
    System.arraycopy(g.s,0,prior,0,n);
    int aim=pack(500+(seed*71+n*41)%480,230+(seed*137+n*47)%540);
    g.act(n%2,aim);
    assert g.s[20]==n+1;
    g.predictFrom(g.s[41],g.s[40],path);
    int stop=60;
    for(int i=0;i<n;i++){
     assert g.s[44+i]==prior[i];
     int k=g.s[50+i];
     if(k==0)assert prior[i]==g.s[i];
     else{
      hits++;stop=k;
      assert Math.hypot((prior[i]>>10)-(path[k]>>10),(prior[i]&1023)-(path[k]&1023))<76;
     }
    }
    assert path[stop]==g.s[n];
   }
   assert g.s[END]!=0;
  }
  assert hits>0;
  System.out.println("500 Polar matches and "+hits+" contact replays passed.");
 }
}
