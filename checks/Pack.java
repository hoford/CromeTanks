package game.chrome;
import static game.chrome.Games.*;
class Pack {
 public static void main(String[] args){
  for(boolean duo:new boolean[]{false,true})for(int l=0;l<5;l++)for(int id=3;id<=10;id++){
   Games g=new Games();g.init(id,l,duo);int[] s=g.s;
   if(id==3){
    for(int k:rail[l])for(int i=0;i<4&&g.prefix()<rail[l].length&&rail[l][g.prefix()]==k;i++)g.act(g.owner(k),k);
   }
   if(id==4)for(int i=0;i<g.dials();i++)for(int t=0;t<10&&s[i]!=g.code(i);t++)g.act(g.owner(i),i);
   if(id==5)for(int i=0;i<g.posts();i++)for(int t=0;t<10&&s[i]!=g.goal(i);t++)g.act(g.owner(i),i);
   if(id==6){
    int[] a={21,22,23,18,17,12,7,2,3,4},b={19,18,17,12,11,11,12,7,2,1,0};
    for(int t=0;t<b.length;t++){g.act(0,a[Math.min(t,9)]);g.act(duo?1:0,b[t]);}
   }
   if(id==7||id==10)for(int i=0;i<14;i++){g.act(s[TURN],pack(798,485));g.bot();}
   if(id==8)for(int i=0;i<10;i++){g.act(0,1);if(duo)g.act(1,0);}
   if(id==9)for(int i=0;i<26;i++)g.act(s[TURN],g.best(s[TURN]));
   if(s[END]==0)throw new Error("unsolved "+id+" stage "+l+" "+java.util.Arrays.toString(s));
  }
  System.out.println("80 solo and paired game/level simulations passed");
 }
}
