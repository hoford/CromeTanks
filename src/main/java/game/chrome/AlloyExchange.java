package game.chrome;

import android.content.res.AssetManager;
import android.opengl.Matrix;
import com.google.android.filament.*;
import com.google.android.filament.gltfio.*;
import java.io.*;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import static java.lang.Math.*;


final class AlloyExchange {
 final World w;
 final Scene scene;
 final View view;
 final Camera camera;
 final AssetManager files;
 final int eye,light;
 final ArrayList<FilamentAsset> assets=new ArrayList<>();
 final float[] matrix=new float[16];
 final int[][] bars=new int[3][];
 final int[] coins;
 final float[] slide=new float[36];
 int width,height,epoch=-1,sold;
 long award,previous;
 AlloyExchange(World world,AssetManager files){
  this.files=files;w=world;
  scene=w.e.createScene();view=w.e.createView();eye=w.entities.create();
  camera=w.e.createCamera(eye);view.setCamera(camera);view.setScene(scene);
  light=w.entities.create();
  LightManager.ShadowOptions shadow=new LightManager.ShadowOptions();
  shadow.mapSize=1024;
  new LightManager.Builder(LightManager.Type.DIRECTIONAL).direction(.22f,-.80f,.60f)
   .intensity(42000).castShadows(!"marlin".equals(android.os.Build.DEVICE)).shadowOptions(shadow).build(w.e,light);
  scene.addEntity(light);scene.setIndirectLight(w.softboxes);
  camera.setExposure(16,1f/125,100);
  load("ax_table",1);
  coins=load("ax_coin",36);
  for(int i=0;i<3;i++)bars[i]=load("ax_bar"+i,6);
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


 void put(int root,float x,float row,float lift,float yaw,float size){
  Matrix.setIdentityM(matrix,0);
  Matrix.translateM(matrix,0,x,lift,(row-450)*1.25f);
  Matrix.rotateM(matrix,0,yaw,0,1,0);
  if(size>.5f&&row==367)Matrix.rotateM(matrix,0,5,1,0,0);
  Matrix.scaleM(matrix,0,size,size,size);apply(root);
 }
 static float ease(float f){
  f=max(0,min(1,f));return f*f*(3-2*f);
 }
 void draw(long now,Games g,int round,int me,int bid){
  if(w.swap==null||height==0)return;
  int[] s=g.s;
  if(epoch!=round){
   epoch=round;sold=s[4];award=0;
   java.util.Arrays.fill(slide,0);
   for(int[] metal:bars)for(int r:metal)hide(r);
  }
  if(sold!=s[4]){sold=s[4];award=now;}
  float age=award==0?10:(now-award)*1e-9f;
  float step=min(1,(now-previous)/245000000f);previous=now;
  float turn=(now%12000000000L)*3e-8f;
  int next=sold<g.lots()?g.kind(sold):-1;
  int last=sold==0?-1:g.kind(sold-1);
  for(int m=0;m<3;m++){
   float scale=ease((age-.34f)/.42f);
   if(m==next&&scale>.001f)put(bars[m][0],0,367,15+3*(float)sin(toRadians(turn*3)),turn,scale);
   else hide(bars[m][0]);
   int slot=1;
   for(int p=0;p<2;p++){
    int side=p*2-1,n=s[8+p*3+m];
    for(int j=0;j<n;j++){
     boolean newest=p==s[17]&&m==last&&j==n-1;
     float f=newest?ease(age/.73f):1;
     float lift=15*(1-f)+j*18*f+112*4*f*(1-f);
     put(bars[m][slot++],(side*580+(m-1)*96)*f,367+230*f,lift,turn*(1-f),1-.66f*f);
    }
   }
   while(slot<6)hide(bars[m][slot++]);
  }
  // Reserve only the local offer. Both amounts become public on settlement.
  for(int p=0;p<2;p++){
   int side=p*2-1;
   int paid=sold>0&&s[17]==p?s[15+p]:0;
   int balance=s[p]+(age<.68f?paid:0);
   int offer=age<.48f?s[15+p]:p==me&&next>=0?min(s[p],bid):0;
   for(int j=0;j<18;j++){
    int i=p*18+j;
    if(j>=balance){hide(coins[i]);slide[i]=0;continue;}
    boolean spent=j>=s[p];
    boolean selected=spent||j>=balance-offer;
    slide[i]=max(0,min(1,slide[i]+(selected?step:-step)));
    float f=ease(slide[i]),sink=spent?ease((age-.43f)/.25f):0;
    float x=side*580+(j%3-1)*94;
    float y=(j/3)*15*(1-f)+(balance-j-1)*10*f+70*4*f*(1-f);
    if(sink>.995f)hide(coins[i]);
    else put(coins[i],x+(side*283-x)*f,315+95*f,y,15*j+180*f,(1-.22f*f)*(1-sink));
   }
  }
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
