package game.chrome;

import android.content.res.AssetManager;
import android.opengl.Matrix;
import com.google.android.filament.*;
import com.google.android.filament.gltfio.*;
import java.io.*;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import static java.lang.Math.*;

/** Model coordinates are in millimetres. The touch plane spans 1600 x 900. */
final class SpanLab {
 final World w;
 final Scene scene;
 final View view;
 final Camera camera;
 final int eye,light,deck;
 final AssetManager files;
 final ArrayList<FilamentAsset> assets=new ArrayList<>();
 final float[] matrix=new float[16];
 final int[][] loads=new int[2][];
 final float[] visible=new float[30],start=new float[30];
 final boolean[] active=new boolean[30];
 final long[] changed=new long[30];
 int epoch=-1,width,height;
 boolean inspect;
 float renderScale=1;
 long impact;
 final Texture studio;
 final IndirectLight indirect;

 SpanLab(World world,AssetManager files){
  this.files=files;w=world;
  scene=w.e.createScene();view=w.e.createView();eye=w.entities.create();
  camera=w.e.createCamera(eye);view.setCamera(camera);view.setScene(scene);
  light=w.entities.create();
  LightManager.ShadowOptions opts=new LightManager.ShadowOptions();
  opts.mapSize=512;opts.normalBias=.4f;
  new LightManager.Builder(LightManager.Type.DIRECTIONAL).direction(.54f,-1,-.54f)
   .intensity(87000).castShadows(true).shadowOptions(opts).build(w.e,light);
  studio=w.studioTexture(true);
  indirect=new IndirectLight.Builder().reflections(studio)
   .irradiance(1,new float[]{.6f,.65f,.85f}).intensity(45500).build(w.e);
  scene.addEntity(light);scene.setIndirectLight(indirect);
  camera.setExposure(16,1f/125,100);
  load("spanSky",1);load("spanBay",1);load("spanTowers",1);
  deck=load("spanTruss",1)[0];
  for(int i=0;i<2;i++)loads[i]=load("spanLoad"+i,15);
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
    if(name.equals("spanSky")||name.equals("spanBay")||name.equals("spanTowers")){
     RenderableManager rm=w.e.getRenderableManager();
     for(int e:entities)if(rm.hasComponent(e))rm.setCastShadows(rm.getInstance(e),false);
    }
    roots[i]=w.e.getTransformManager().getInstance(objects[i].getRoot());
   }
   return roots;
  }catch(IOException ex){throw new IllegalStateException(name,ex);}
 }
 void resize(int x,int y){
  width=x;height=y;view.setViewport(new Viewport(0,0,width,height));
 }
 void draw(long now,Games game,int round){
  if(w.swap==null||height==0)return;
  boolean fresh=round!=epoch;
  if(fresh){epoch=round;inspect=false;impact=0;}
  int n=game.posts();
  float pitch=756f/n;
  float elapsed=(now-impact)*1e-9f;
  float bounce=elapsed<.55f?(float)(-6*exp(-7*elapsed)*sin(32*elapsed)):0;
  // Display-only elastic recoil. The puzzle uses exact integer forces.
  TransformManager tm=w.e.getTransformManager();
  Matrix.setIdentityM(matrix,0);Matrix.translateM(matrix,0,0,bounce,0);
  tm.setTransform(deck,matrix);
  for(int col=0;col<6;col++)for(int row=0;row<5;row++){
   int k=col*5+row;
   boolean on=col<n&&row<game.s[col];
   if(fresh||on!=active[k]){
    active[k]=on;start[k]=fresh?0:visible[k];
    changed[k]=now+(fresh?row*66000000L+col*18000000L:0);
   }
   float t=max(0f,min(1f,(now-changed[k])/(on?325000000f:190000000f)));
   float last=visible[k];
   float f=on?start[k]+(1-start[k])*t*t:start[k]*(1-t);
   if(on&&last<1&&f==1)impact=now;
   visible[k]=f;
   if(!fresh&&last==f&&(f==0||elapsed>.6f))continue;
   int handle=loads[col%2][col/2*5+row];
   Matrix.setIdentityM(matrix,0);
   if(f<.001f)Matrix.translateM(matrix,0,9000,0,0);
   else{
    float drop=(1-f)*(on?116:50);
    Matrix.translateM(matrix,0,(col-(n-1)*.5f)*pitch,bounce+row*62+drop,0);
    float scale=min(1,f*5);
    if(!on)scale=f;
    Matrix.scaleM(matrix,0,pitch/126*scale,scale,scale);
   }
   tm.setTransform(handle,matrix);
  }
  double aspect=(double)width/height;
  float desired=1;
  // Reserve extra GPU time on the Pixel for moving shadows and the six-stack stage.
  if("marlin".equals(android.os.Build.DEVICE))desired=inspect?.82f:n==6?.92f:1;
  if(desired!=renderScale){
   View.DynamicResolutionOptions opt=new View.DynamicResolutionOptions();
   renderScale=desired;opt.enabled=desired<1;
   opt.minScale=opt.maxScale=desired;
   opt.homogeneousScaling=true;
   view.setDynamicResolutionOptions(opt);
  }
  if(inspect){
   double phase=2*PI*(now%24000000000L)/24000000000L;
   double angle=.71*sin(phase);
   camera.setProjection(39,aspect,12,8500,Camera.Fov.VERTICAL);
   camera.lookAt(1230*sin(angle),378+104*cos(phase),1230*cos(angle),0,150,0,0,1,0);
  }else{
   camera.setProjection(Camera.Projection.ORTHO,-450*aspect,450*aspect,-280,620,10,6200);
   camera.lookAt(0,345,2400,0,0,0,0,1,0);
  }
  if(w.renderer.beginFrame(w.swap,now)){w.renderer.render(view);w.renderer.endFrame();}
 }
 void close(){
  w.e.destroyView(view);w.e.destroyScene(scene);w.e.destroyCameraComponent(eye);w.entities.destroy(eye);
  w.e.destroyEntity(light);w.entities.destroy(light);
  w.e.destroyIndirectLight(indirect);w.e.destroyTexture(studio);
  for(FilamentAsset asset:assets)w.loader.destroyAsset(asset);
 }
}
