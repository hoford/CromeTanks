package game.chrome;

import android.content.res.AssetManager;
import android.opengl.Matrix;
import com.google.android.filament.*;
import com.google.android.filament.gltfio.*;
import java.io.*;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import static java.lang.Math.*;


final class PolarClub {
 final World w;
 final Scene scene;
 final View view;
 final Camera camera;
 final AssetManager files;
 final int eye,light;
 final ArrayList<FilamentAsset> assets=new ArrayList<>();
 final float[] matrix=new float[16];
 final int[][] stones=new int[3][];
 final int[] trace=new int[61];
 int width,height,epoch=-1,count,stop;
 long launch;
 boolean settled,ready;

 PolarClub(World world,AssetManager files){
  this.files=files;w=world;
  scene=w.e.createScene();view=w.e.createView();eye=w.entities.create();
  camera=w.e.createCamera(eye);view.setCamera(camera);view.setScene(scene);
  light=w.entities.create();
  new LightManager.Builder(LightManager.Type.DIRECTIONAL).direction(.72f,-.42f,.58f)
   .intensity(74000).build(w.e,light);
  scene.addEntity(light);scene.setIndirectLight(w.softboxes);
  camera.setExposure(16,1f/125,100);
  load("pc_sky",1);
  place(load("pc_rim",1)[0],0,56.25f,0,1,1);
  place(load("pc_ice",1)[0],0,56.25f,0,1,1);
  for(int i=0;i<3;i++)stones[i]=load("pc_stone"+i,i==2?8:9);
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

 void place(int root,float x,float z,float angle,float scale,float mirror){
  Matrix.setIdentityM(matrix,0);
  Matrix.translateM(matrix,0,x,0,z);
  Matrix.rotateM(matrix,0,angle,0,1,0);
  Matrix.scaleM(matrix,0,scale,scale*mirror,scale);apply(root);
 }
 void stone(int team,int slot,float u,float v,float angle){
  int[] roots=stones[team];
  float x=u*.674f-337,z=(v*.674f-292)*1.25f;
  place(roots[2*slot],x,z,angle,1,1);
  place(roots[2*slot+1],x,z,angle,1,-1);
 }
 void remove(int team,int slot){
  hide(stones[team][2*slot]);hide(stones[team][2*slot+1]);
 }
 void draw(long now,Games game,int round,int player){
  if(w.swap==null||height==0)return;
  int[] s=game.s;
  boolean fresh=epoch!=round||count!=s[20];
  if(fresh){
   settled=false;ready=false;
   hide(stones[1-player][8]);
   epoch=round;count=s[20];launch=now;stop=60;
   if(count>0){
    game.predictFrom(s[41],s[40],trace);
    // The rules resolve contacts in stone order. The last hit sets the resting point.
    for(int i=0;i<count-1;i++)if(s[50+i]>0)stop=s[50+i];
   }
   for(int i=0;i<4;i++){
    if(i<game.rocks())stone(2,i,game.rockX(i),game.rockY(i),45);
    else remove(2,i);
   }
  }
  float frame=min(60,(now-launch)/17500000f);
  // Only the thrown stone and stones it hit need new transforms during a slide.
  if(fresh)for(int i=count;i<6;i++)remove(i%2,i/2);
  for(int i=0;!settled&&i<count;i++){
   if(!fresh&&i!=count-1&&s[50+i]==0)continue;
   int a=s[i],b=a;
   float f=0,spin=0;
   if(i==count-1){
    float k=min(frame,stop);
    int j=min(59,(int)k);
    a=trace[j];b=trace[j+1];f=k-j;
    spin=(i%2==0?1:-1)*360*(k/60)*(2-k/60);
   }else if(s[50+i]>0){
    a=s[44+i];
    float r=frame>=60?1:max(0,(frame-s[50+i])/max(1f,60-s[50+i]));
    f=r*(2-r);spin=180*f;
   }
   stone(i%2,i/2,(a>>10)*(1-f)+(b>>10)*f,(a&1023)*(1-f)+(b&1023)*f,spin+23*i);
  }
  settled=frame>=60;
  boolean showNext=count<6&&(count==0||frame>12);
  if(fresh||showNext!=ready){
   ready=showNext;
   for(int team=0;team<2;team++){
    if(ready&&team==s[Games.TURN])stone(team,3,90,500,0);
    else remove(team,3);
   }
  }
  Matrix.setIdentityM(matrix,0);
  Matrix.translateM(matrix,0,-579,0,-105);
  Matrix.rotateM(matrix,0,-25,1,0,0);
  Matrix.rotateM(matrix,0,(now%12000000000L)*3e-8f,0,1,0);
  Matrix.scaleM(matrix,0,4.8f,4.8f,4.8f);apply(stones[player][8]);
  double half=450.*width/height;
  camera.setProjection(Camera.Projection.ORTHO,-half,half,-450,450,1,2200);
  camera.lookAt(0,800,600,0,0,0,0,1,0);
  if(w.renderer.beginFrame(w.swap,now)){w.renderer.render(view);w.renderer.endFrame();}
 }
 void close(){
  w.e.destroyView(view);w.e.destroyScene(scene);w.e.destroyCameraComponent(eye);w.entities.destroy(eye);
  w.e.destroyEntity(light);w.entities.destroy(light);
  for(FilamentAsset asset:assets)w.loader.destroyAsset(asset);
 }
}
