package game.chrome;

import android.opengl.Matrix;
import android.content.res.AssetManager;
import com.google.android.filament.*;
import com.google.android.filament.gltfio.*;
import java.io.*;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import static java.lang.Math.*;

/** Dedicated Filament scene. GLB instances share their vertex and index buffers. */
final class Brassline {
 final World w;
 final Scene scene;
 final View view;
 final Camera camera;
 final Texture studio;
 final IndirectLight lights;
 final int eye;
 final ArrayList<FilamentAsset> models=new ArrayList<>();
 final AssetManager files;
 final float[] matrix=new float[16];
 final int[] straights,bends,wheels,puffs;
 final int west,east,engine,rod,car,coupler,lamp;
 final RailPath.Pose nose=new RailPath.Pose(),tail=new RailPath.Pose();
 final float[] angles=new float[25];
 final int[] target=new int[25];
 int round=-1,previous=-1;
 float travel=-.45f,speed,delay;
 long last;
 boolean follow;
 int width,height;
 boolean full;

 Brassline(World w,AssetManager files){
  this.w=w;this.files=files;
  scene=w.e.createScene();view=w.e.createView();
  eye=w.entities.create();camera=w.e.createCamera(eye);
  lamp=w.entities.create();
  LightManager.ShadowOptions shadows=new LightManager.ShadowOptions();
  shadows.mapSize=512;shadows.normalBias=.45f;
  new LightManager.Builder(LightManager.Type.DIRECTIONAL).direction(.42f,-1,.35f)
    .intensity(108000).castShadows(true).shadowOptions(shadows).build(w.e,lamp);
  studio=w.studioTexture(true);
  lights=new IndirectLight.Builder().reflections(studio).irradiance(1,new float[]{.46f,.49f,.56f}).intensity(53000).build(w.e);
  scene.addEntity(lamp);scene.setIndirectLight(lights);
  view.setCamera(camera);view.setScene(scene);view.setShadowingEnabled(true);
  camera.setExposure(16,1f/125,100);
  load("railBoard",1);
  straights=load("railLine",19);bends=load("railBend",19);
  west=load("stationWest",1)[0];east=load("stationEast",1)[0];
  coupler=load("coupler",1)[0];
  engine=load("locomotive",1)[0];car=load("tender",1)[0];
  wheels=load("driver",3);rod=load("linkage",1)[0];puffs=load("vapor",5);
 }
 int[] load(String name,int count){
  try(DataInputStream in=new DataInputStream(files.open(name+".glb"))){
   byte[] data=new byte[in.available()];in.readFully(data);
   ByteBuffer bytes=ByteBuffer.allocateDirect(data.length);bytes.put(data);bytes.flip();
   FilamentInstance[] objects=new FilamentInstance[count];
   FilamentAsset model=w.loader.createInstancedAsset(bytes,objects);
   models.add(model);w.resources.loadResources(model);model.releaseSourceData();
   int[] roots=new int[count];
   for(int i=0;i<count;i++){
    int[] entities=objects[i].getEntities();
    scene.addEntities(entities);
    if(name.startsWith("rail")||name.startsWith("station")||name.equals("vapor")){
     RenderableManager rm=w.e.getRenderableManager();
     for(int entity:entities)if(rm.hasComponent(entity))rm.setCastShadows(rm.getInstance(entity),false);
    }
    roots[i]=w.e.getTransformManager().getInstance(objects[i].getRoot());
   }
   return roots;
  }catch(IOException ex){throw new IllegalStateException(name,ex);}
 }
 void resize(int x,int y){
  width=x;height=y;viewport();
 }
 // Match the overlay cutout so hidden pixels do not need lighting or tone mapping.
 void viewport(){
  full=follow;
  // Budget the extra fill of full-screen playback on the original Pixel XL.
  if("marlin".equals(android.os.Build.DEVICE)){
   View.DynamicResolutionOptions options=new View.DynamicResolutionOptions();
   options.enabled=full;
   options.minScale=options.maxScale=full?.82f:1;
   options.homogeneousScaling=true;
   view.setDynamicResolutionOptions(options);
  }
  if(full)view.setViewport(new Viewport(0,0,width,height));
  else{
   int w=(int)Math.ceil(height*1.02);
   view.setViewport(new Viewport((width-w)/2,0,w,height));
  }
 }
 void begin(float x,float y,float z,float yaw){
  Matrix.setIdentityM(matrix,0);Matrix.translateM(matrix,0,x,y,z);
  Matrix.rotateM(matrix,0,-yaw*57.29578f,0,1,0);
 }
 void commit(int handle){w.e.getTransformManager().setTransform(handle,matrix);}
 void tile(int handle,float x,float z,float yaw){
  begin(x,0,z,yaw);commit(handle);
 }
 void updateTrack(Games g,boolean reset,float dt){
  int lines=0,turns=0;
  for(int k:Games.rail[g.l]){
   int mask=g.s[k];boolean line=mask==5||mask==10;
   int t=reset?0:target[k];
   int m=line?10:9;
   for(int j=0;j<(t%4);j++)m=Games.spin(m);
   for(int j=0;j<4&&m!=mask;j++){m=Games.spin(m);t++;}
   if(!reset&&target[k]==t&&angles[k]==t){if(line)lines++;else turns++;continue;}
   target[k]=t;
   angles[k]=reset?t:min(t,angles[k]+dt*6);
   tile(line?straights[lines++]:bends[turns++],k%5-2,k/5-2,angles[k]*1.5707963f);
  }
  if(reset){
   while(lines<straights.length)tile(straights[lines++],90,0,0);
   while(turns<bends.length)tile(bends[turns++],90,0,0);
   int[] r=Games.rail[g.l];
   tile(west,-3,r[0]/5-2,0);tile(east,3,r[r.length-1]/5-2,(float)PI);
  }
 }
 void advance(int[] r,int n,float dt,boolean reset){
  float stop=RailPath.length(r,n)+(n==r.length?.46f:-.441f);
  if(reset){travel=-.45f;speed=0;delay=.25f;previous=-1;}
  if(n!=previous){
   if(travel>stop)travel=stop;
   speed=0;delay=.18f;previous=n;
  }
  delay-=dt;
  if(delay<=0&&n>0){
   if(travel>=stop-.001f&&speed>=0){
    if(n==r.length){speed=-.01f;delay=.95f;}
    else speed=0;
   }else if(travel<=-.449f&&speed<0){speed=0;delay=.5f;}
   else{
    float sign=speed<0?-1:1;
    float left=sign<0?travel+.45f:stop-travel;
    speed=sign*min(min(1.25f,abs(speed)+dt*2.9f),(float)sqrt(max(.01f,5*left)));
    travel=max(-.45f,min(stop,travel+speed*dt));
   }
  }
  RailPath.at(r,travel,nose);RailPath.at(r,travel-.85f,tail);
 }
 void locomotive(long now){
  float spin=travel/.094f;
  begin(nose.x,.121f,nose.z,nose.yaw);commit(engine);
  for(int i=0;i<3;i++){
   begin(nose.x,.215f,nose.z,nose.yaw);
   Matrix.translateM(matrix,0,(i-1)*.241f,0,0);
   Matrix.rotateM(matrix,0,-spin*57.29578f,0,0,1);commit(wheels[i]);
  }
  begin(nose.x,.215f,nose.z,nose.yaw);
  Matrix.translateM(matrix,0,.053f*(float)cos(spin),-.053f*(float)sin(spin),0);commit(rod);
  begin(tail.x,.121f,tail.z,tail.yaw);commit(car);
  float dx=nose.x-tail.x,dz=nose.z-tail.z;
  begin((nose.x+tail.x)/2,.255f,(nose.z+tail.z)/2,(float)atan2(dz,dx));
  Matrix.scaleM(matrix,0,(float)hypot(dx,dz),1,1);commit(coupler);
  for(int j=0;j<puffs.length;j++){
   float t=((now%1400000000L)/1400000000f+j*.2f)%1;
   float scale=.115f*(float)sin(t*PI);
   begin(nose.x,.69f+t*.58f,nose.z,nose.yaw);
   Matrix.translateM(matrix,0,.237f-t*speed*.45f,0,.033f*(float)sin(7*t));
   Matrix.scaleM(matrix,0,scale,scale,scale);commit(puffs[j]);
  }
 }
 void draw(long now,Games g,int epoch){
  if(w.swap==null||height==0)return;
  float dt=min(.05f,(now-last)*1e-9f);last=now;
  boolean reset=round!=epoch;
  if(reset){follow=false;round=epoch;}
  updateTrack(g,reset,dt);advance(Games.rail[g.l],g.prefix(),dt,reset);locomotive(now);
  double aspect=(double)width/height;
  if(follow!=full)viewport();
  if(follow){
   camera.setProjection(42,aspect,.08,18,Camera.Fov.VERTICAL);
   camera.lookAt(nose.x+1.12,1.46,nose.z+1.95,nose.x-.12,.42,nose.z,0,1,0);
  }else{
   double half=450./108;aspect=Math.ceil(height*1.02)/height;
   camera.setProjection(Camera.Projection.ORTHO,-half*aspect,half*aspect,-414*.8/124,486*.8/124,.1,16);
   camera.lookAt(0,8,6,0,0,0,0,0,-1);
  }
  if(w.renderer.beginFrame(w.swap,now)){w.renderer.render(view);w.renderer.endFrame();}
 }
 void close(){
  w.e.destroyEntity(lamp);w.entities.destroy(lamp);
  w.e.destroyView(view);w.e.destroyScene(scene);w.e.destroyCameraComponent(eye);w.entities.destroy(eye);
  w.e.destroyIndirectLight(lights);w.e.destroyTexture(studio);
  for(FilamentAsset asset:models)w.loader.destroyAsset(asset);
 }
}
