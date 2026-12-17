package game.chrome;

import static game.chrome.Games.*;

public class ReefTest {
 public static void main(String[] args){
  replay(4,new int[]{1,19,6,18,2,14,3,8,5,23,4,22,10,21,15,20,9,16,13},3,12,9);
  replay(0,new int[]{5,23,6,18,12,19,13,17,16,22,1,21,10,11,14,7,9,8,2,15,3,20,4},10,11,14);
  Games g=new Games();
  for(int stage=0;stage<5;stage++){
   g.init(9,stage,true);
   int captures=0;
   while(g.s[END]==0){
    int p=g.s[TURN],k=g.best(p),n=g.count(p);
    assert g.legal(p,k);

    g.act(p,k);
    assert g.s[k]==p+1;
    captures+=g.count(p)-n-1;
    assert g.count(0)+g.count(1)==2+g.s[MOVES];
   }
   assert g.best(0)<0&&g.best(1)<0;
   System.out.println("Stage "+(stage+1)+" captures "+captures+" final "+g.count(0)+" / "+g.count(1));
  }
 }
 static void replay(int stage,int[] cells,int flips,int a,int b){
  Games g=new Games();
  g.init(9,stage,true);
  int captures=0;
  for(int i=0;i<cells.length;i++){
   int p=i%2,n=g.count(p);
   assert g.s[TURN]==p&&g.legal(p,cells[i]);
   g.act(p,cells[i]);
   captures+=g.count(p)-n-1;
  }
  assert g.s[END]!=0&&g.count(0)==a&&g.count(1)==b&&captures==flips;
 }
}
