package game.chrome;

import java.util.Arrays;
import static game.chrome.Games.*;

class SignalTest {
 public static void main(String[] args){
  for(int l=0;l<5;l++)for(int run=0;run<100;run++){
   Games g=new Games();g.init(4,l,true);
   for(int i=0;i<g.dials();i++){
    int[] before=g.s.clone();
    g.act(1-i%2,i);
    assert Arrays.equals(g.s,before);
    assert g.s[i]!=g.code(i);
    int steps=0;
    while(g.s[i]!=g.code(i)&&steps++<g.base())g.act(i%2,i);
    assert g.s[i]==g.code(i);
    assert g.s[END]==(i==g.dials()-1?1:0);
   }
   int[] solved=g.s.clone();g.act(0,0);
   assert Arrays.equals(g.s,solved);
  }
  System.out.println("500 Deep Signal ownership and completion checks passed");
 }
}
