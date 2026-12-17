package game.chrome;

import android.bluetooth.*;
import java.io.*;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;

/** One secure, ordered RFCOMM session for all games. Only the host simulates. */
final class ArcadeLink extends Thread {
 static final UUID SERVICE=UUID.fromString("ac126221-9891-4ace-b253-a959cca74162");
 static final int VERSION=0x43415204;
 static final class Frame {
  final int game,round,level,bits;
  final long elapsed;
  final float[] tank;
  final int[] board;
  Frame(int game,int round,int level,int bits,float[] tank,int[] cells,long elapsed){
   this.elapsed=elapsed;
   board=game>=3?cells.clone():null;
   if(game==8&&board[2]>=0)board[2]=-2;
   this.game=game;this.round=round;this.level=level;this.bits=bits;this.tank=tank.clone();
  }
  Frame(DataInputStream in)throws IOException{
   game=in.readUnsignedByte();round=in.readInt();level=in.readUnsignedByte();bits=in.readInt();
   if(game>10||level>=Prism.paths.length)throw new IOException("Invalid game");
   elapsed=SolveClock.timed(game)?in.readLong():0;
   if(elapsed<0)throw new IOException("Invalid solve time");
   tank=new float[18];
   board=game>=3?new int[Games.SIZE]:null;
   if(board!=null)for(int i=0;i<board.length;i++)board[i]=in.readInt();
   if(game==1)for(int i=0;i<18;i++)tank[i]=in.readFloat();
  }
  void write(DataOutputStream out)throws IOException{
   out.writeByte(game);out.writeInt(round);out.writeByte(level);out.writeInt(bits);
   if(SolveClock.timed(game))out.writeLong(elapsed);
   if(board!=null)for(int v:board)out.writeInt(v);
   if(game==1)for(float f:tank)out.writeFloat(f);
  }
 }
 final Main app;
 final BluetoothAdapter adapter;
 final BluetoothDevice peer;
 final ConcurrentLinkedQueue<Long> actions=new ConcurrentLinkedQueue<>();
 volatile Frame state;
 volatile boolean stopped;
 volatile BluetoothSocket socket;
 volatile BluetoothServerSocket server;
 volatile long heartbeat;
 ArcadeLink(Main app,BluetoothAdapter adapter,BluetoothDevice peer,Frame initial){
  this.app=app;this.adapter=adapter;this.peer=peer;state=initial;
 }
 void stopLink(){
  stopped=true;
  try{if(server!=null)server.close();}catch(IOException ignored){}
  try{if(socket!=null)socket.close();}catch(IOException ignored){}
 }
 void post(Runnable r){app.runOnUiThread(()->{if(app.link==this)r.run();});}
 public void run(){
  try{
   if(peer==null){
    server=adapter.listenUsingRfcommWithServiceRecord("Crome Arcade",SERVICE);
    if(stopped)return;
    socket=server.accept();server.close();
   }else{
    socket=peer.createRfcommSocketToServiceRecord(SERVICE);
    if(stopped)return;
    socket.connect();
   }
   if(stopped)return;
   DataInputStream in=new DataInputStream(new BufferedInputStream(socket.getInputStream()));
   DataOutputStream out=new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
   out.writeInt(VERSION);out.flush();
   if(in.readInt()!=VERSION)throw new IOException("Version mismatch");
   heartbeat=android.os.SystemClock.elapsedRealtime();
   post(()->app.connected=true);
   while(!stopped){
    if(peer==null){
     int round=in.readInt(),input=in.readUnsignedByte(),action=in.readInt();
     post(()->app.input(round,input,action));
     state.write(out);out.flush();
    }else{
     Long event=actions.poll();
     out.writeInt(event==null?state.round:(int)(event>>32));
     out.writeByte(app.keys);out.writeInt(event==null?-1:event.intValue());out.flush();
     state=new Frame(in);
     Thread.sleep(state.game==1?12:32);
    }
    heartbeat=android.os.SystemClock.elapsedRealtime();
   }
  }catch(Exception ex){
   android.util.Log.w("CromeArcade","Session ended",ex);
   post(()->app.fail("Version mismatch".equals(ex.getMessage())?"Update Crome Arcade on both devices.":"Connection ended. Host again and rejoin."));
  }finally{stopLink();}
 }
}
