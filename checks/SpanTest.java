package game.chrome;

import java.util.Arrays;
import static game.chrome.Games.*;

class SpanTest {
 public static void main(String[] args){
  for(int stage=0;stage<5;stage++){
   Games g=new Games();g.init(5,stage,true);
   int[] before=g.s.clone();
   for(int k=0;k<g.posts();k++)g.act(1-(k%2),k);
   assert Arrays.equals(g.s,before);
   for(int k=0;k<g.posts();k++){
    int turns=0;
    while(g.s[END]==0&&g.s[k]!=g.goal(k)){
     int old=g.s[k];
     g.act(k%2,k);
     assert g.s[k]==1+old%g.maxLoad();
     assert ++turns<g.maxLoad();
    }
   }
   assert g.s[END]==1;
   assert g.force(true,false)==g.force(false,false);
   assert g.force(true,true)==g.force(false,true);
   int[] solved=g.s.clone();g.act(0,0);assert Arrays.equals(g.s,solved);
  }
  System.out.println("Span Lab ownership, wrap, balance and lockout passed");
 }
}
