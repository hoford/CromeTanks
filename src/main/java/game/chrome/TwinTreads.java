package game.chrome;

import android.content.res.AssetManager;
import android.opengl.Matrix;
import com.google.android.filament.*;
import com.google.android.filament.gltfio.*;
import java.io.*;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import static java.lang.Math.*;
import static game.chrome.TreadMotion.*;

final class TwinTreads {
 final World w;
 final Scene scene;
 final View view;
 final Camera camera;
 final AssetManager files;
 final int eye,light;
 final ArrayList<FilamentAsset> assets=new ArrayList<>();
 final float[] matrix=new float[16],base=new float[16];
 final int[] body=new int[2],head=new int[2],eyes=new int[2],links,wheels,walls;
 final TreadMotion[] bots={new TreadMotion(),new TreadMotion()};
 final Shoe shoe=new Shoe();
 int width,height,epoch=-1;
 boolean inspect;
 float orbit,tilt;
 void openCamera(int player){
  inspect=true;orbit=bots[player].yaw+.72f;tilt=.47f;
 }
 void drag(float dx,float dy){
  orbit-=dx*5;tilt=max(.16f,min(1.27f,tilt+dy*2.4f));
 }
 TwinTreads(World world,AssetManager files){
  this.files=files;w=world;
  scene=w.e.createScene();view=w.e.createView();eye=w.entities.create();
  camera=w.e.createCamera(eye);view.setCamera(camera);view.setScene(scene);
  light=w.entities.create();
  LightManager.ShadowOptions opt=new LightManager.ShadowOptions();
  opt.mapSize=512;opt.normalBias=.45f;
  new LightManager.Builder(LightManager.Type.DIRECTIONAL).direction(.58f,-1,-.38f)
   .intensity(91000).castShadows(true).shadowOptions(opt).build(w.e,light);
  scene.addEntity(light);scene.setIndirectLight(w.softboxes);
  camera.setExposure(16,1f/125,100);
  load("ttDeck",1);load("ttDocks",1);walls=load("ttBarrier",4);
  links=load("ttShoe",4*LINKS);wheels=load("ttWheel",12);
  for(int i=0;i<2;i++){
   String name=i==0?"Mint":"Solar";
   body[i]=load("ttBase"+name,1)[0];head[i]=load("ttHead"+name,1)[0];eyes[i]=load("ttEyes"+name,1)[0];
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
    if(name.equals("ttDeck")||name.equals("ttDocks")||name.equals("ttShoe")){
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
 void apply(int root){w.e.getTransformManager().setTransform(root,matrix);}
 void local(float x,float y,float z){
  Matrix.translateM(matrix,0,base,0,x,y,z);
 }
 void animate(int i,long now,boolean reset,Games game){
  TreadMotion r=bots[i];
  float oldL=r.belt(-1),oldR=r.belt(1);
  r.update(game.s[i],now,reset);
  float t=(now%12000000000L)*1e-9f+i*1.57f;
  float dock=.045f*smooth((.76f-(float)hypot(r.x-(i==0?2:-2),r.z+2))/.46f);
  Matrix.setIdentityM(base,0);
  Matrix.translateM(base,0,r.x,dock,r.z);
  Matrix.rotateM(base,0,r.yaw*57.29578f,0,1,0);
  if(reset||oldL!=r.belt(-1)||oldR!=r.belt(1)){
   local(0,0,0);apply(body[i]);
   for(int j=0;j<2;j++){
    int side=2*j-1,axle=i*2+j;
    float belt=r.belt(side);
    for(int k=0;k<3;k++){
     local(side*OFFSET,.132f,(k-1)*HALF);
     Matrix.rotateM(matrix,0,belt/R*57.29578f,1,0,0);
     apply(wheels[axle*3+k]);
    }
    for(int k=0;k<LINKS;k++){
     shoe.sample(belt+k*LOOP/LINKS);
     local(side*OFFSET,.132f+shoe.y,shoe.z);
     Matrix.rotateM(matrix,0,shoe.angle*57.29578f,1,0,0);
     apply(links[axle*LINKS+k]);
    }
   }
  }
  float lift=.438f+.012f*(float)sin(t*PI)+.014f*r.velocity*(float)sin(r.drive*27);
  float look=(float)sin(t*PI/2)*12;
  int pending=game.s[i+2];
  if(pending>=0&&pending!=r.cell){
   double a=atan2(pending%5-r.cell%5,pending/5-r.cell/5)-r.yaw;
   look=35*(float)sin(a);
  }
  local(0,lift,0);Matrix.rotateM(matrix,0,look,0,1,0);
  Matrix.rotateM(matrix,0,-9+4*r.velocity,1,0,0);apply(head[i]);
  Matrix.translateM(matrix,0,0,.148f,.266f);
  float blink=min(1,abs(t%4-2)*14);
  Matrix.scaleM(matrix,0,1,max(.09f,blink),1);apply(eyes[i]);
 }
 void draw(long now,Games game,int round,int player){
  if(w.swap==null||height==0)return;
  boolean reset=epoch!=round;
  if(reset){
   inspect=false;epoch=round;
   int count=0;
   for(int k=0;k<25;k++)if(game.wall(k)){
    Matrix.setIdentityM(matrix,0);Matrix.translateM(matrix,0,k%5-2,0,k/5-2);apply(walls[count++]);
   }
   Matrix.setIdentityM(matrix,0);Matrix.translateM(matrix,0,80,0,0);
   while(count<walls.length)apply(walls[count++]);
  }
  for(int i=0;i<2;i++)animate(i,now,reset,game);
  double aspect=(double)width/height;
  if(inspect){
   TreadMotion r=bots[player];
   double a=orbit,dist=1.91*cos(tilt);
   camera.setProjection(39,aspect,.06,26,Camera.Fov.VERTICAL);
   camera.lookAt(r.x+dist*sin(a),.37+1.91*sin(tilt),r.z+dist*cos(a),r.x,.37,r.z,0,1,0);
  }else{
   double half=450./124;
   camera.setProjection(Camera.Projection.ORTHO,-half*aspect,half*aspect,-414*.8/124,486*.8/124,.1,24);
   camera.lookAt(0,8,6,0,0,0,0,1,0);
  }
  if(w.renderer.beginFrame(w.swap,now)){w.renderer.render(view);w.renderer.endFrame();}
 }
 void close(){
  w.e.destroyView(view);w.e.destroyScene(scene);w.e.destroyCameraComponent(eye);w.entities.destroy(eye);
  w.e.destroyEntity(light);w.entities.destroy(light);
  for(FilamentAsset asset:assets)w.loader.destroyAsset(asset);
 }
}
