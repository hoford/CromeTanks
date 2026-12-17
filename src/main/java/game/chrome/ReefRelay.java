package game.chrome;

import android.content.res.AssetManager;
import android.opengl.Matrix;
import com.google.android.filament.*;
import com.google.android.filament.gltfio.*;
import java.io.*;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import static java.lang.Math.*;


final class ReefRelay {
 final World w;
 final Scene scene;
 final View view;
 final Camera camera;
 final AssetManager files;
 final int eye,light;
 final ArrayList<FilamentAsset> assets=new ArrayList<>();
 final float[] matrix=new float[16];
 final int[][] shell=new int[2][],hint=new int[2][],coral=new int[3][];
 final int[] fish=new int[6],tail=new int[6],state=new int[25];
 final boolean[] legal=new boolean[25],flip=new boolean[25];
 final long[] changed=new long[25];
 final int water,sun;
 final int[] bubbles;
 int width,height,epoch=-1,moves;
 ReefRelay(World world,AssetManager files){
  this.files=files;w=world;
  scene=w.e.createScene();view=w.e.createView();eye=w.entities.create();
  camera=w.e.createCamera(eye);view.setCamera(camera);view.setScene(scene);
  light=w.entities.create();
  new LightManager.Builder(LightManager.Type.DIRECTIONAL).direction(.72f,-.42f,.58f)
   .intensity(58500).build(w.e,light);
  scene.addEntity(light);scene.setIndirectLight(w.softboxes);
  camera.setExposure(16,1f/125,100);
  sun=w.e.getLightManager().getInstance(light);
  water=load("rr_water",1)[0];
  load("rr_board",1);
  bubbles=load("rr_bubble",22);
  for(int i=0;i<3;i++)coral[i]=load("rr_coral"+i,4);
  for(int i=0;i<2;i++){
   shell[i]=load("rr_shell"+i,26);
   hint[i]=load("rr_hint"+i,25);
   int[] bodies=load("rr_fish"+i,3),tails=load("rr_tail"+i,3);
   for(int j=0;j<3;j++){fish[2*j+i]=bodies[j];tail[2*j+i]=tails[j];}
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


 static int x(int i){return -294+131*(i%5)+65*(i/5%2);}
 static int z(int i){return -216+118*(i/5);}
 void put(int root,float x,float z,float y,float yaw,float tilt,float size){
  Matrix.setIdentityM(matrix,0);
  Matrix.translateM(matrix,0,x,y,z);
  Matrix.rotateM(matrix,0,yaw,0,1,0);
  if(tilt!=0)Matrix.rotateM(matrix,0,tilt,0,0,1);
  Matrix.scaleM(matrix,0,size,size,size);apply(root);
 }
 void draw(long now,Games g,int round,int me){
  if(w.swap==null||height==0)return;
  int[] s=g.s;
  boolean reset=epoch!=round;
  if(reset||moves!=s[Games.MOVES]){
   epoch=round;moves=s[Games.MOVES];
   for(int i=0;i<25;i++){
    if(reset||state[i]!=s[i]){
     flip[i]=!reset&&state[i]>0;
     changed[i]=reset?0:now;
     state[i]=s[i];
     hide(shell[0][i]);hide(shell[1][i]);
    }
    legal[i]=s[Games.END]==0&&s[Games.TURN]==me&&g.legal(me,i);
    hide(hint[0][i]);hide(hint[1][i]);
   }
  }
  float t=(now%120000000000L)*(float)(PI/60000000000.);
  w.e.getLightManager().setDirection(sun,.36f*(float)sin(19*t),-.89f,.38f+.19f*(float)cos(27*t));
  put(water,58*(float)sin(4*t),32*(float)cos(5*t),0,0,0,1);
  int rocks=0;
  for(int i=0;i<25;i++){
   float wave=(float)sin(32*t+i);
   if(state[i]==3){
    put(coral[rocks%3][rocks/3],x(i),z(i),21,5*wave,0,1.18f);
    rocks++;
   }else if(state[i]>0){
    float f=min(1,(now-changed[i])/420000000f);
    float rise=(float)sin(PI*f);
    int team=state[i]-1;
    boolean old=flip[i]&&f<.5f;
    if(old)team=1-team;
    if(flip[i]&&!old)hide(shell[1-team][i]);
    float tilt=6*wave+(flip[i]?(old?-180*f:180*(1-f)):65*(1-f));
    if(f>=1)flip[i]=false;
    put(shell[team][i],x(i),z(i),23+50*rise,team==0?-16:16,tilt,1+.16f*rise);
   }else if(legal[i])put(hint[me][i],x(i),z(i),10,0,0,1.1f+.18f*wave);
  }
  if(rocks<4)for(int i=rocks;i<4;i++)hide(coral[i%3][i/3]);
  // Foreground coral frames the reef, outside the playable hexes.
  for(int i=4;i<12;i++){
   int side=(i%2==0?-1:1);
   put(coral[i%3][i/3],side*(744-(i/2-2)*87),444+14*(i%3),-98+i,
    side*15+4*(float)sin(t*11+i),0,2.3f+.43f*(i%3));
  }
  hide(shell[1-me][25]);
  put(shell[me][25],-580,-153,90,18*(float)sin(13*t),18*(float)cos(16*t),2.45f);
  for(int i=0;i<6;i++){
   int side=i%2==0?-1:1;
   float a=t*(4+i%3)+i*2.4f;
   float u=side*(649+179*(float)sin(a));
   float v=(i%2==0?-180:210)+55*(float)cos(a);
   float yaw=(float)toDegrees(atan2(55*sin(a),side*179*cos(a)));
   float k=.88f+.13f*(i%3);
   put(fish[i],u,v,-60, yaw,0,k);
   Matrix.setIdentityM(matrix,0);Matrix.translateM(matrix,0,u,-60,v);
   Matrix.rotateM(matrix,0,yaw,0,1,0);Matrix.translateM(matrix,0,-36*k,0,0);
   Matrix.rotateM(matrix,0,28*(float)sin(183*t+i),0,1,0);
   Matrix.scaleM(matrix,0,k,k,k);apply(tail[i]);
  }
  for(int i=0;i<bubbles.length;i++){
   float u=(i%2==0?1:-1)*(433+i*73%420+13*(float)sin(17*t+i));
   put(bubbles[i],u,490-980*((t*(7+i%5)/(float)(2*PI)+i*.387f)%1),-50,0,0,.44f+.16f*(i%5));
  }
  double half=450.*width/height;
  camera.setProjection(Camera.Projection.ORTHO,-half,half,-450,450,1,1900);
  camera.lookAt(0,900,0,0,0,0,0,0,-1);
  if(w.renderer.beginFrame(w.swap,now)){w.renderer.render(view);w.renderer.endFrame();}
 }
 void close(){
  w.e.destroyView(view);w.e.destroyScene(scene);w.e.destroyCameraComponent(eye);w.entities.destroy(eye);
  w.e.destroyEntity(light);w.entities.destroy(light);
  for(FilamentAsset asset:assets)w.loader.destroyAsset(asset);
 }
}
