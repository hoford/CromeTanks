package game.chrome;

import android.content.res.AssetManager;
import android.opengl.Matrix;
import com.google.android.filament.*;
import com.google.android.filament.gltfio.*;
import java.io.*;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import static java.lang.Math.*;


final class ArcadeMenu {
 final World w;
 final Scene scene;
 final View view;
 final Camera camera;
 final AssetManager files;
 final int eye,light;
 final ArrayList<FilamentAsset> assets=new ArrayList<>();
 final float[] matrix=new float[16];
 int width,height;
 final float[] base=new float[16];
 final int wall,tank,mirror,gem,train,rod,dial,knob,bridge,bot,tracks,head,eyes,stone,bar,shell,fish,tail,planet,ship;
 final int[] wheels,coins,weights;
 final int radar,sweep;
 ArcadeMenu(World world,AssetManager files){
  this.files=files;w=world;
  scene=w.e.createScene();view=w.e.createView();eye=w.entities.create();
  camera=w.e.createCamera(eye);view.setCamera(camera);view.setScene(scene);
  light=w.entities.create();
  new LightManager.Builder(LightManager.Type.DIRECTIONAL).direction(.35f,-.92f,.35f)
   .intensity(74000).build(w.e,light);
  scene.addEntity(light);scene.setIndirectLight(w.softboxes);
  camera.setExposure(16,1f/125,100);
  wall=one("menu_wall");
  mirror=one("jade");gem=one("receiverGem");
  train=one("locomotive");rod=one("linkage");wheels=load("driver",3);
  radar=one("menu_radar");sweep=one("menu_sweep");
  dial=one("dsBezel");knob=one("dsKnob0");
  bridge=one("menu_bridge");weights=load("spanLoad1",3);
  bot=one("ttBaseMint");head=one("ttHeadMint");eyes=one("ttEyesMint");tracks=one("menu_tracks");
  tank=one("tank");stone=one("pc_stone1");
  bar=one("ax_bar2");coins=load("ax_coin",4);
  shell=one("rr_shell0");fish=one("rr_fish0");tail=one("rr_tail0");
  planet=one("orb_gas");ship=one("orb_ship0");
 }
 int one(String name){return load(name,1)[0];}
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

 // Centers and hit rectangles use a 1600 by 900 layout. Models keep their aspect.
 static final int FIRST=188, STEP=306, TOP=190, PITCH=369;
 void card(int index,float u,float v,float depth,float tilt,float yaw,float size){
  float aspect=width*9f/(height*16f);
  Matrix.setIdentityM(base,0);
  Matrix.translateM(base,0,(FIRST+STEP*(index%5)-800)*aspect+u,depth,TOP+PITCH*(index/5)-450+v);
  Matrix.rotateM(base,0,tilt,1,0,0);
  Matrix.rotateM(base,0,yaw,0,1,0);
  Matrix.scaleM(base,0,size,size,size);
 }
 void part(float x,float y,float z){Matrix.translateM(matrix,0,base,0,x,y,z);}
 void show(int id){part(0,0,0);apply(id);}
 void draw(long now){
  if(w.swap==null||height==0)return;
  float t=(now%120000000000L)*(float)(PI/60000000000.);
  double half=450.*width/height;
  camera.setProjection(Camera.Projection.ORTHO,-half,half,-450,450,1,2000);
  camera.lookAt(0,1000,0,0,0,0,0,0,-1);
  Matrix.setIdentityM(matrix,0);Matrix.scaleM(matrix,0,(float)half/800,1,1);apply(wall);
  card(0,-16,136,0,-36,42*(float)sin(t*17),183);show(mirror);
  card(0,48,104+8*(float)sin(47*t),100,-58,t*62,165);show(gem);
  card(1,0,168,0,-70,-29+8*(float)sin(20*t),235);show(train);
  float phase=t*81;
  for(int i=0;i<3;i++){
   part((i-1)*.241f,.094f,0);Matrix.rotateM(matrix,0,-phase*57.29578f,0,0,1);apply(wheels[i]);
  }
  part(.053f*(float)cos(phase),.094f-.053f*(float)sin(phase),0);apply(rod);
  card(2,0,123,0,-23,0,.89f);show(dial);
  part(0,29,0);Matrix.rotateM(matrix,0,84*(float)sin(t*29),0,1,0);apply(knob);
  part(0,51,0);apply(radar);
  part(0,55,0);Matrix.rotateM(matrix,0,-t*115,0,1,0);apply(sweep);
  card(3,0,143,0,-73,20*(float)sin(t*14),.94f);show(bridge);
  for(int i=0;i<3;i++){
   part((i-1)*48,2+23*max(0,(float)sin(38*t-i)),0);
   Matrix.scaleM(matrix,0,.4f,.4f,.4f);apply(weights[i]);
  }
  card(4,0,187,0,-73,22*(float)sin(t*18),181);show(bot);show(tracks);
  part(0,.44f+.018f*(float)sin(t*57),0);Matrix.rotateM(matrix,0,23*(float)sin(t*34),0,1,0);apply(head);
  Matrix.translateM(matrix,0,0,.148f,.266f);Matrix.scaleM(matrix,0,1,max(.09f,min(1,abs((float)sin(15*t))*16)),1);apply(eyes);
  card(5,0,152,0,-63,142+21*(float)sin(17*t),32);show(tank);
  card(6,0,158,0,-50,t*75,3.79f);show(stone);
  card(7,14,128,0,-38,24+14*(float)sin(t*26),.80f);show(bar);
  card(7,-72,168,110,-42,0,1.04f);
  for(int i=0;i<4;i++){
   part(0,15*i+(i==3?32*max(0,(float)sin(t*39)):0),0);apply(coins[i]);
  }
  card(8,-17,110,0,0,14*(float)sin(23*t),1.68f);show(shell);
  card(8,58+24*(float)sin(24*t),146+11*(float)sin(46*t),90,0,8,1.25f);
  show(fish);part(-36,0,0);Matrix.rotateM(matrix,0,26*(float)sin(t*179),0,1,0);apply(tail);
  card(9,-32,97,0,0,t*18,1.11f);show(planet);
  card(9,31+29*(float)sin(t*21),132+16*(float)cos(t*21),121,-30,27+9*(float)cos(t*21),1.85f);show(ship);
  if(w.renderer.beginFrame(w.swap,now)){w.renderer.render(view);w.renderer.endFrame();}
 }
 void close(){
  w.e.destroyView(view);w.e.destroyScene(scene);w.e.destroyCameraComponent(eye);w.entities.destroy(eye);
  w.e.destroyEntity(light);w.entities.destroy(light);
  for(FilamentAsset asset:assets)w.loader.destroyAsset(asset);
 }
}
