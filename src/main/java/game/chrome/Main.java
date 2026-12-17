package game.chrome;

import android.app.*;
import android.bluetooth.*;
import android.view.*;
import android.os.SystemClock;

public class Main extends Activity implements Choreographer.FrameCallback {
 SolveClock timer;
 final Games pack=new Games();
 long botAt;
 final Duel duel=new Duel();
 final int[] path=new int[201];
 World world;
 Hud hud;
 volatile int keys;
 int game,round,level,bits,remote,side;
 boolean connected,inspect,won;
 long last,started;
 ArcadeLink link;
 BluetoothAdapter adapter;
 public void onWindowFocusChanged(boolean focused){
  super.onWindowFocusChanged(focused);
  if(focused)getWindow().getDecorView().setSystemUiVisibility(5894);
 }
 public void onCreate(android.os.Bundle b){
  super.onCreate(b);
  android.content.SharedPreferences times=getSharedPreferences("solve_times",MODE_PRIVATE);
  timer=new SolveClock(new SolveClock.Records(){
   public long read(String key){return times.getLong(key,0);}
   public void write(String key,long value){times.edit().putLong(key,value).apply();}
  });
  getWindow().addFlags(128);
  getWindow().getDecorView().setSystemUiVisibility(5894);
  SurfaceView surface=new SurfaceView(this);
  setContentView(surface);world=new World(surface);
  hud=new Hud(this);addContentView(hud,new ViewGroup.LayoutParams(-1,-1));
 }
 ArcadeLink.Frame frame(){return new ArcadeLink.Frame(game,round,level,bits,duel.state,pack.s,timer.elapsed());}
 void disconnect(){
  ArcadeLink old=link;link=null;if(old!=null)old.stopLink();
  connected=false;side=0;start(0,0);
 }
 void start(int id,int stage){
  if(side!=0)return;
  game=id;level=stage;round++;inspect=false;keys=remote=0;duel.configure(stage);
  pack.init(id,stage,connected);botAt=0;
  bits=Prism.initial(level);won=false;
  timer.begin(id,stage,connected,SystemClock.elapsedRealtime());
  if(link!=null)link.state=frame();
 }
 void input(int epoch,int input,int action){
  if(epoch!=round)return;
  remote=input&31;
  if(action==2000000)start(0,0);
  else if(action>=0&&game>=3)act(1,action);
  else if(action>=0&&game==2)rotate(action,1);
 }
 void rotate(int i,int player){
  if(won||i<0||i>=Prism.paths[level].length||(connected&&(i&1)!=player))return;
  if(side==9)send(i);
  else{bits^=1<<i;won=Prism.trace(level,bits,path);timer.tick(SystemClock.elapsedRealtime(),won);}
 }
 void act(int player,int action){
  pack.act(player,action);
  if(SolveClock.timed(game))timer.tick(SystemClock.elapsedRealtime(),pack.s[Games.END]!=0);
 }
 void play(int action){if(side==9)send(action);else act(0,action);}
 void send(int action){if(link!=null)link.actions.add(((long)round<<32)|action);}
 void home(){if(side==9)send(2000000);else start(0,0);}
 public void onBackPressed(){
  if(game!=0||inspect)home();else if(link!=null)disconnect();else finish();
 }
 void selectStage(){
  if(side!=0||game==0)return;
  int current=game;
  String[] stages={"01","02","03","04","05"};
  if(SolveClock.timed(current))for(int i=0;i<stages.length;i++){
   long best=timer.records.read(SolveClock.key(current,i,connected));
   stages[i]+="     Best   "+(best==0?"—":SolveClock.format(best,true));
  }
  new AlertDialog.Builder(this).setTitle(Games.names[current]+"  /  Restart at stage")
   .setItems(stages,(d,i)->{
    if(game==current&&side==0)start(current,i);
   }).setNegativeButton("Cancel",null).show();
 }
 void connect(int choice){
  if(android.os.Build.VERSION.SDK_INT>=31&&checkSelfPermission("android.permission.BLUETOOTH_CONNECT")!=0){
   requestPermissions(new String[]{"android.permission.BLUETOOTH_CONNECT"},choice);return;
  }
  adapter=getSystemService(BluetoothManager.class).getAdapter();
  if(adapter==null){fail("Bluetooth unavailable");return;}
  if(!adapter.isEnabled()){startActivityForResult(new android.content.Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE),choice);return;}
  if(choice==1){open(null);return;}
  BluetoothDevice[] devices=adapter.getBondedDevices().toArray(new BluetoothDevice[0]);
  String[] names=new String[devices.length];
  for(int i=0;i<devices.length;i++)names[i]=devices[i].getName();
  new AlertDialog.Builder(this).setTitle(names.length==0?"Pair phones first":"Choose the host").setItems(names,(d,i)->open(devices[i]))
   .setPositiveButton("Pair in Settings",(d,i)->startActivity(new android.content.Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)))
   .setNegativeButton("Cancel",null).show();
 }
 protected void onActivityResult(int request,int result,android.content.Intent data){
  super.onActivityResult(request,result,data);if(result==RESULT_OK)connect(request);
 }
 public void onRequestPermissionsResult(int request,String[] names,int[] result){
  if(result.length>0&&result[0]==0)connect(request);else fail("Nearby devices permission needed for Bluetooth");
 }
 void fail(String message){android.widget.Toast.makeText(this,message,1).show();disconnect();}
 void open(BluetoothDevice peer){
  started=SystemClock.elapsedRealtime();side=peer==null?0:9;
  link=new ArcadeLink(this,adapter,peer,frame());link.start();
 }
 int overlayRound=-1,overlayMove=-1;
 boolean overlayCamera;
 int menuStatus=-1;
 long timerDisplay=-1;
 public void doFrame(long time){
  float dt=Math.min(.033f,(time-last)*1e-9f);last=time;
  if(link!=null){
   long now=SystemClock.elapsedRealtime();
   if((connected&&now-link.heartbeat>8000)||(!connected&&now-started>90000))fail("Bluetooth timed out");
  }
  long remoteTime=0;
  if(connected&&side==9){
   ArcadeLink.Frame f=link.state;
   remoteTime=f.elapsed;
   if(round!=f.round||game!=f.game||level!=f.level){
    keys=0;
    timer.begin(f.game,f.level,true,0);
   }
   game=f.game;round=f.round;level=f.level;bits=f.bits;
   if(game>=3){
    pack.id=game;pack.l=level;pack.duo=true;
    System.arraycopy(f.board,0,pack.s,0,Games.SIZE);
   }
   if(game==1)System.arraycopy(f.tank,0,duel.state,0,18);
  }else if(game==1)duel.step(dt,keys,connected?remote:duel.bot());
  if(game>=3&&!connected&&pack.s[Games.TURN]==1){
   if(botAt==0)botAt=time+1200000000L;
   if(time>=botAt){pack.bot();botAt=0;}
  }
  if(game==2)won=Prism.trace(level,bits,path);
  if(SolveClock.timed(game)){
   boolean solved=game==2?won:pack.s[Games.END]!=0;
   if(side==0)timer.tick(SystemClock.elapsedRealtime(),solved);
   else timer.update(remoteTime,solved);
  }
  if(connected&&side==0)link.state=frame();
  if(game==0&&!inspect)world.menu.draw(time);else if(game==2)world.board(time,level,bits,round);else if(game==3)world.railway.draw(time,pack,round);else if(game==4)world.signal.draw(time,pack,round);else if(game==5)world.span.draw(time,pack,round);else if(game==6)world.treads.draw(time,pack,round,side/9);else if(game==7)world.polar.draw(time,pack,round,side/9);else if(game==8)world.alloy.draw(time,pack,round,side/9,hud.cabinet.epoch==round?hud.cabinet.bid:0);else if(game==10)world.orbit.draw(time,pack,round,side/9);else if(game==9)world.reef.draw(time,pack,round,side/9);else world.draw(time,duel.state,side,inspect||game==0);
  // Animated Filament scenes need a fresh overlay only when controls change.
  boolean closeUp=game==3?world.railway.follow:game==5?world.span.inspect:game==6&&world.treads.inspect;
  int status=game==0?(inspect?8:0)+(link!=null?4:0)+(connected?2:0)+(side==9?1:0):-1;
  long clock=SolveClock.timed(game)?timer.displayId():-1;
  if(game==0){
   if(menuStatus!=status)hud.invalidate();
   overlayRound=-1;
  }else if((game<3||game>9)||overlayRound!=round||overlayMove!=(game==7?pack.s[43]:pack.s[Games.MOVES])||overlayCamera!=closeUp||clock!=timerDisplay){
   overlayRound=(game>=3&&game<=9)?round:-1;overlayMove=game==7?pack.s[43]:pack.s[Games.MOVES];overlayCamera=closeUp;
   hud.invalidate();
  }
  timerDisplay=clock;menuStatus=status;
  Choreographer.getInstance().postFrameCallback(this);
 }
 protected void onResume(){super.onResume();Choreographer.getInstance().postFrameCallback(this);}
 protected void onPause(){keys=remote=0;Choreographer.getInstance().removeFrameCallback(this);super.onPause();}
 protected void onDestroy(){disconnect();world.close();super.onDestroy();}
}
