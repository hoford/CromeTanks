package game.chrome;

import android.content.res.AssetManager;
import android.opengl.Matrix;
import com.google.android.filament.*;
import com.google.android.filament.gltfio.*;
import java.io.*;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import static java.lang.Math.*;


final class OrbitLinks {
 final World w;
 final Scene scene;
 final View view;
 final Camera camera;
 final AssetManager files;
 final int eye,light;
 final ArrayList<FilamentAsset> assets=new ArrayList<>();
 final float[] matrix=new float[16];
 final int[] planets=new int[3],ships=new int[2],display=new int[2],trace=new int[61];
 final int[][] trail=new int[2][];
 final float[] heading=new float[2];
 final int gate;
 int width,height,epoch=-1,shot,impact;
 boolean trailActive;
 long launch;

 OrbitLinks(World world,AssetManager files){
  this.files=files;w=world;
  scene=w.e.createScene();view=w.e.createView();eye=w.entities.create();
  camera=w.e.createCamera(eye);view.setCamera(camera);view.setScene(scene);
  light=w.entities.create();
  new LightManager.Builder(LightManager.Type.DIRECTIONAL).direction(.72f,-.42f,.58f)
   .intensity(109000).build(w.e,light);
  scene.addEntity(light);scene.setIndirectLight(w.softboxes);
  camera.setExposure(16,1f/125,100);
  View.BloomOptions bloom=new View.BloomOptions();
  bloom.enabled=true;bloom.resolution=160;bloom.levels=4;bloom.strength=.26f;
  view.setBloomOptions(bloom);
  load("orb_space",1);load("orb_frame",1);
  gate=load("orb_gate",1)[0];
  int i=0;
  for(String type:new String[]{"gas","ice","rock"})planets[i++]=load("orb_"+type,1)[0];
  for(i=0;i<2;i++){
   int[] roots=load("orb_ship"+i,2);
   ships[i]=roots[0];display[i]=roots[1];
   trail[i]=load("orb_trail"+i,32);
   for(int r:trail[i])hide(r);
  }
 }
 int[] load(String name,int count){
  try(DataInputStream in=new DataInputStream(files.open(name+".glb"))){
   byte[] data=new byte[in.available()];in.readFully(data);
   ByteBuffer bytes=ByteBuffer.allocateDirect(data.length);bytes.put(data);bytes.flip();
   FilamentInstance[] objects=new FilamentInstance[count];
   FilamentAsset model=w.loader.createInstancedAsset(bytes,objects);
   assets.add(model);w.resources.loadResources(model);model.releaseSourceData();
   int[] roots=new int[count];
   for(int i=0;i<count;i++){
    int[] entities=objects[i].getEntities();
    scene.addEntities(entities);
    roots[i]=w.e.getTransformManager().getInstance(objects[i].getRoot());
   }
   return roots;
  }catch(IOException ex){throw new IllegalStateException(name,ex);}
 }
 void resize(int x,int y){
  width=x;height=y;view.setViewport(new Viewport(0,0,width,height));
 }
 void apply(int root){w.e.getTransformManager().setTransform(root,matrix);}

 void hide(int root){
  Matrix.setIdentityM(matrix,0);Matrix.translateM(matrix,0,5000,0,0);apply(root);
 }
 void place(int root,float x,float y,float depth,float angle,float scale,float roll){
  Matrix.setIdentityM(matrix,0);
  Matrix.translateM(matrix,0,x,depth,y);
  Matrix.rotateM(matrix,0,-angle,0,1,0);
  Matrix.rotateM(matrix,0,roll,1,0,0);
  Matrix.scaleM(matrix,0,scale,scale,scale);apply(root);
 }
 static float x(float v){return v*.674f-337;}
 static float y(float v){return v*.674f-292;}
 static float angle(float dx,float dy){return (float)toDegrees(atan2(dy,dx));}
 void draw(long now,Games game,int round,int player){
  if(w.swap==null||height==0)return;
  int[] s=game.s;
  float t=(now%360000000000L)*1e-9f;
  if(epoch!=round||shot!=s[43]){
   if(epoch!=round){epoch=round;heading[0]=heading[1]=0;}
   shot=s[43];trailActive=shot>0;launch=now;impact=61;
   for(int[] chain:trail)for(int r:chain)hide(r);
   if(shot>0&&game.predictFrom(s[41],s[40],trace)<0){
    impact=60;
    while(impact>1&&trace[impact-1]==trace[0])impact--;
   }
  }
  for(int i=0;i<3;i++){
   if(i>=game.rocks())hide(planets[i]);
   else place(planets[i],x(game.rockX(i)),y(game.rockY(i)),0,t*(i+1)*3,.674f,0);
  }
  place(gate,x(game.targetX()),y(game.targetY()),50,t*18,.00674f*(85-game.l*6),0);
  hide(display[1-player]);
  place(display[player],-579,-150,0,-25+12*(float)sin(t),3.74f,34*(float)sin(t*.86f));
  float frame=(now-launch)/16000000f;
  int pilot=s[42];
  for(int i=0;i<2;i++){
   float u=s[30+2*i],v=s[31+2*i];
   if(shot>0&&pilot==i&&frame<min(60,impact)){
    int k=min((int)frame,impact-2);
    k=max(0,k);
    int a=trace[k],b=trace[k+1];
    float dx=(b>>10)-(a>>10),dy=(b&1023)-(a&1023);
    float f=min(1,frame-k);
    u=(a>>10)+f*dx;v=(a&1023)+f*dy;
    if(dx!=0||dy!=0)heading[i]=angle(dx,dy);
   }
   float offset=(s[30]==s[32]&&s[31]==s[33]&&(shot==0||frame>=min(60,impact)))?(i*2-1)*19:0;
   place(ships[i],x(u),y(v)+offset,90+20*i,heading[i],.96f,9*(float)sin(t*3+i));
  }
  // A fixed pool of tapered segments follows the recorded path, including bounces.
  if(trailActive){
   trailActive=frame<92;
   for(int i=0;i<32;i++){
    int root=trail[pilot][i],k=(int)frame-i;
    if(k<0||k>=60||k+1>=impact){hide(root);continue;}
    int a=trace[k],b=trace[k+1];
    float f=min(1,frame-k),dx=((b>>10)-(a>>10))*.674f*f,dy=((b&1023)-(a&1023))*.674f*f;
    float length=(float)hypot(dx,dy);
    if(length<.01f){hide(root);continue;}
    Matrix.setIdentityM(matrix,0);
    Matrix.translateM(matrix,0,x(a>>10)+dx*.5f,65,y(a&1023)+dy*.5f);
    Matrix.rotateM(matrix,0,-angle(dx,dy),0,1,0);
    Matrix.scaleM(matrix,0,length+.6f,1,3.5f*(1-i/32f));apply(root);
   }
  }
  double half=450.*width/height;
  camera.setProjection(Camera.Projection.ORTHO,-half,half,-450,450,1,2000);
  camera.lookAt(0,1000,0,0,0,0,0,0,-1);
  if(w.renderer.beginFrame(w.swap,now)){w.renderer.render(view);w.renderer.endFrame();}
 }
 void close(){
  w.e.destroyView(view);w.e.destroyScene(scene);w.e.destroyCameraComponent(eye);w.entities.destroy(eye);
  w.e.destroyEntity(light);w.entities.destroy(light);
  for(FilamentAsset asset:assets)w.loader.destroyAsset(asset);
 }
}
