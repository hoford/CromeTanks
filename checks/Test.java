package game.chrome;
class Test {
 public static void main(String[] args){
 Duel d=new Duel();
 for(int i=0;i<600;i++)d.step(1f/60,4,0);
 assert d.state[12]==0;
 d.reset();for(int i=0;i<600;i++)d.step(1f/60,0,d.bot());
 assert d.state[3]==0;
 d.reset();for(int i=0;i<600;i++)d.step(1f/60,16,0);
 assert d.state[1]<=60&&d.state[1]>59;
 assert d.blocked(16,-8,0) && d.blocked(-39,36,0) && !d.blocked(0,0,0);
 d.reset();d.state[0]=16;d.step(.03f,4,0);for(int i=0;i<12;i++)d.step(.03f,0,0);assert d.state[8]<=0;
 for(int level=0;level<Prism.paths.length;level++){
  int[] trace=new int[201];int start=Prism.initial(level),solutions=0;
  assert !Prism.trace(level,start,trace);
  for(int b=0;b<(1<<Prism.paths[level].length);b++)if(Prism.trace(level,b,trace)){
   solutions++;assert ((start^b)&85)!=0 && ((start^b)&170)!=0 : "single player solution "+level;
  }
  assert solutions>0;
 }
 System.out.println("Passed");
 }}
