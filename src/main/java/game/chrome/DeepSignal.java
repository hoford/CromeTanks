package game.chrome;

import android.content.res.AssetManager;
import android.opengl.Matrix;
import com.google.android.filament.*;
import com.google.android.filament.gltfio.*;
import java.io.*;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import static java.lang.Math.*;

/** Pressure instrument panel. The dial on the left measures activity, never secret answers. */
final class DeepSignal {
 final World w;
 final Scene scene;
 final View view;
 final Camera camera;
 final Texture reflections;
 final IndirectLight lights;
 // Broad bands keep the chrome readable. A narrow off-axis highlight catches the lenses.
 Texture instrumentMap(){
  int size=96;
  Texture map=new Texture.Builder().width(size).height(size).levels(1)
   .sampler(Texture.Sampler.SAMPLER_CUBEMAP).format(Texture.InternalFormat.RGBA8).build(w.e);
  ByteBuffer bytes=ByteBuffer.allocateDirect(size*size*24);
  int[] offsets=new int[6];
  for(int f=0;f<6;f++){
   offsets[f]=bytes.position();
   for(int y=0;y<size;y++)for(int x=0;x<size;x++){
    double u=(x+.5)/size-.5,v=(y+.5)/size-.5;
    double band=u-.56*v;
    double hot=exp(-pow((band+.19)/.053,2))+.6*exp(-pow((band-.29)/.1,2));
    double fill=.07+.13*(v+.5);
    double k=f==2?fill+hot:f==3?.04:.08+.76*pow(cos((u+.17)*5.4),6);
    bytes.put((byte)min(255,k*211)).put((byte)min(255,k*247)).put((byte)min(255,k*273)).put((byte)255);
   }
  }
  bytes.flip();
  map.setImage(w.e,0,new Texture.PixelBufferDescriptor(bytes,Texture.Format.RGBA,Texture.Type.UBYTE),offsets);
  return map;
 }
 final int eye;
 final AssetManager files;
 final ArrayList<FilamentAsset> assets=new ArrayList<>();
 final int[] bezel,glass,knob=new int[6],lamp=new int[6];
 final int needle;
 final float[] matrix=new float[16],angle=new float[6],start=new float[6];
 final int[] target=new int[6];
 final long[] touched=new long[6];
 int epoch=-1;
 static float x(int count,int i){
  int cols=count==4?2:3;
  int row=min(cols,count-i/cols*cols);
  return 800+(i%cols-(row-1)*.5f)*245;
 }
 static float y(int count,int i){
  if(count<=3)return 470;
  return i<(count==4?2:3)?350:602;
 }
 DeepSignal(World world,AssetManager files){
  this.files=files;w=world;
  scene=w.e.createScene();view=w.e.createView();eye=w.entities.create();
  camera=w.e.createCamera(eye);
  view.setCamera(camera);view.setScene(scene);view.setShadowingEnabled(false);
  reflections=instrumentMap();
  lights=new IndirectLight.Builder().reflections(reflections).irradiance(1,new float[]{.34f,.43f,.49f}).intensity(62000).build(w.e);
  scene.setIndirectLight(lights);scene.addEntity(w.sun);
  camera.lookAt(0,2400,0,0,0,0,0,0,-1);camera.setExposure(16,1f/125,100);
  load("dsPanel",1);needle=load("dsNeedle",1)[0];
  bezel=load("dsBezel",6);glass=load("dsGlass",7);
  for(int side=0;side<2;side++){
   int[] k=load("dsKnob"+side,3),l=load("dsLamp"+side,3);
   for(int i=0;i<3;i++){knob[i*2+side]=k[i];lamp[i*2+side]=l[i];}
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
    scene.addEntities(objects[i].getEntities());
    roots[i]=w.e.getTransformManager().getInstance(objects[i].getRoot());
   }
   return roots;
  }catch(IOException ex){throw new IllegalStateException(name,ex);}
 }
 void resize(int width,int height){
  double half=450d*width/height;
  view.setViewport(new Viewport(0,0,width,height));
  camera.setProjection(Camera.Projection.ORTHO,-half,half,-450,450,10,5000);
 }
 void place(int handle,float x,float h,float z,float degrees,float size){
  Matrix.setIdentityM(matrix,0);Matrix.translateM(matrix,0,x,h,z);
  Matrix.rotateM(matrix,0,-degrees,0,1,0);Matrix.scaleM(matrix,0,size,1,size);
  w.e.getTransformManager().setTransform(handle,matrix);
 }
 void draw(long now,Games game,int round){
  if(w.swap==null)return;
  int n=game.dials(),base=game.base();boolean fresh=epoch!=round;
  float time=(now%20000000000L)*1e-9f,power=0;
  if(fresh)place(glass[6],-595,57,-134,0,105);
  for(int i=0;i<6;i++){
   float x=i<n?x(n,i)-800:2600,z=y(n,i)-450;
   if(fresh){
    place(bezel[i],x,12,z,0,1);
    place(glass[i],x,64,z,0,50);
    target[i]=game.s[i];angle[i]=start[i]=target[i];touched[i]=0;
   }else if(i<n&&game.s[i]!=target[i]%base){
    start[i]=angle[i];target[i]+= (game.s[i]-target[i]%base+base)%base;touched[i]=now;
   }
   if(i>=n){
    if(fresh){place(knob[i],2600,0,0,0,1);place(lamp[i],2600,0,0,0,1);}
    continue;
   }
   float t=min(1,(now-touched[i])/210000000f);
   float v=1-t;
   angle[i]=target[i]+(start[i]-target[i])*v*v*(1-2.4f*t);
   place(knob[i],x,41,z,angle[i]*360/base,1);
   float pulse=(float)sin(time*PI*2-i*.8);
   float size=game.s[Games.END]!=0?1.13f+.12f*pulse:.82f+.08f*pulse+.62f*v;
   place(lamp[i],-695+40*i,20,13,0,size);
   power=max(power,v);
  }
  float sweep=game.s[Games.END]!=0?99:-67+min(102,game.s[Games.MOVES]*4)+power*45;
  place(needle,-595,49,-134,sweep+3*(float)sin(time*PI*3),1);
  epoch=round;
  if(w.renderer.beginFrame(w.swap,now)){w.renderer.render(view);w.renderer.endFrame();}
 }
 void close(){
  w.e.destroyView(view);w.e.destroyScene(scene);w.e.destroyCameraComponent(eye);w.entities.destroy(eye);
  w.e.destroyIndirectLight(lights);w.e.destroyTexture(reflections);
  for(FilamentAsset asset:assets)w.loader.destroyAsset(asset);
 }
}
