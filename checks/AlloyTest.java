package game.chrome;

import static game.chrome.Games.*;

public class AlloyTest {
 public static void main(String[] args){
  Games g=new Games();
  for(int stage=0;stage<5;stage++)for(int seed=0;seed<100;seed++){
   g.init(8,stage,true);
   int[] total={0,0},cash={10+2*stage,10+2*stage};
   int[][] bars=new int[2][3];
   for(int j=0;j<g.lots();j++){
    int a=(seed+j*5)%(cash[0]+1),b=(seed*3+j*11)%(cash[1]+1);
    int first=seed%2;
    g.act(first,first==0?a:b);
    g.act(first,0);
    assert g.s[4]==j&&g.s[2+first]==(first==0?a:b);
    g.act(1-first,first==0?b:a);
    int winner=a==b?j%2:a>b?0:1,m=g.kind(j);
    cash[winner]-=winner==0?a:b;
    total[winner]+=g.value(j)+(1+stage/2)*bars[winner][m]++;
    assert g.s[17]==winner&&g.s[15]==a&&g.s[16]==b;
    for(int p=0;p<2;p++){
     assert g.s[p]==cash[p]&&g.s[5+p]==total[p];
     assert g.s[8+p*3+m]==bars[p][m];
    }
    assert bars[0][m]+bars[1][m]<=5;
   }
   assert g.s[END]==(total[0]==total[1]?3:total[0]>total[1]?1:2);
  }
  System.out.println("500 auctions passed including locks, budgets, metal bonuses and tie resolution.");
 }
}
