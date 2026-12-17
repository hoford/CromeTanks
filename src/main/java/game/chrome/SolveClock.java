package game.chrome;

/** A stage attempt uses the host's monotonic clock. Store records in centiseconds. */
final class SolveClock {
 interface Records {
  long read(String key);
  void write(String key,long value);
 }
 static boolean timed(int id){return id>=2&&id<=6;}
 static String key(int game,int stage,boolean paired){
  return (paired?"pair.":"solo.")+game+"."+stage;
 }
 final Records records;
 private String recordKey;
 private long start,elapsed,best;
 private boolean finished,improved;
 private long shown=-1;
 private String label="";
 SolveClock(Records records){this.records=records;}
 void begin(int game,int stage,boolean paired,long now){
  start=now;elapsed=0;finished=improved=false;shown=-1;
  recordKey=timed(game)?key(game,stage,paired):null;
  best=recordKey==null?0:records.read(recordKey);
 }
 void tick(long now,boolean solved){
  if(recordKey!=null&&!finished)update(Math.max(0,now-start)/10,solved);
 }
 void update(long ticks,boolean solved){
  if(recordKey==null||finished)return;
  elapsed=ticks;
  if(solved){
   finished=true;
   elapsed=Math.max(1,elapsed);
   improved=best==0||elapsed<best;
   if(improved){best=elapsed;records.write(recordKey,best);}
  }
 }
 long elapsed(){return elapsed;}
 boolean improved(){return improved;}
 long displayId(){return finished?-2:elapsed/100;}
 String label(){
  if(shown!=displayId()){
   shown=displayId();
   label=(finished?"Solved  ":"Time  ")+format(elapsed,finished)
     +(improved?"     •     New best":"     •     Best  "+(best==0?"—":format(best,true)));
  }
  return label;
 }
 static String format(long ticks,boolean precise){
  long seconds=ticks/100;
  return seconds/60+":"+two(seconds%60)+(precise?"."+two(ticks%100):"");
 }
 private static String two(long v){return v<10?"0"+v:Long.toString(v);}
}
