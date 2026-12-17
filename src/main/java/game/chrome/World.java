package game.chrome;
import com.google.android.filament.*;
import com.google.android.filament.gltfio.*;
import android.view.SurfaceView;
import java.nio.*;
import android.opengl.Matrix;
class World implements android.view.SurfaceHolder.Callback {
 static { Filament.init(); Gltfio.init(); }
 Engine e=Engine.create();
 Renderer renderer=e.createRenderer();
 Scene scene=e.createScene();
 View view=e.createView();
 EntityManager entities=EntityManager.get();
 int eye=entities.create(),sun=entities.create();
 Camera cam=e.createCamera(eye);
 SwapChain swap;
 UbershaderProvider provider=new UbershaderProvider(e);
 AssetLoader loader=new AssetLoader(e,provider,entities);
 ResourceLoader resources=new ResourceLoader(e);
 FilamentAsset[] assets=new FilamentAsset[17];
 Texture env,mirror,depth;
 Scene puzzle=e.createScene();
 View table=e.createView();
 int tableEye=entities.create();
 Camera overhead=e.createCamera(tableEye);
 Scene surroundings=e.createScene();
 View probe=e.createView();
 int probeEye=entities.create();
 Camera lens=e.createCamera(probeEye);
 IndirectLight ambient;
 RenderTarget[] faces=new RenderTarget[6];
 static final int[][] directions={{1,0,0},{-1,0,0},{0,1,0},{0,-1,0},{0,0,1},{0,0,-1}};
 int face;
 float px=999,pz=999;
 // Capture one face per frame, using one origin for all six faces.
 void capture(float x,float z){
  if(face==0){
   if(Math.abs(px-x)+Math.abs(pz-z)<.05f)return;
   px=x;pz=z;
  }
  int[] d=directions[face];
  lens.lookAt(px,1.65,pz,px+d[0],1.65+d[1],pz+d[2],0,d[1]==0?-1:0,d[1]);
  probe.setRenderTarget(faces[face]);
  renderer.render(probe);
  face=(face+1)%6;
 }
 Skybox sky;
 IndirectLight light;
 float[] matrix=new float[16];
 ArcadeMenu menu;
 ReefRelay reef;
 AlloyExchange alloy;
 PolarClub polar;
 OrbitLinks orbit;
 TwinTreads treads;
 SpanLab span;
 DeepSignal signal;
 Brassline railway;
 World(SurfaceView surface){
  view.setCamera(cam);view.setScene(scene);
  new LightManager.Builder(LightManager.Type.SUN).direction(.5f,-1,.35f).intensity(95000).castShadows(true).build(e,sun);
  scene.addEntity(sun);cam.setExposure(16,1f/125,100);
  int n=128;
  env=new Texture.Builder().width(n).height(n).levels(1).sampler(Texture.Sampler.SAMPLER_CUBEMAP).format(Texture.InternalFormat.RGBA8).build(e);
  mirror=new Texture.Builder().width(n).height(n).levels(1).sampler(Texture.Sampler.SAMPLER_CUBEMAP)
   .usage(Texture.Usage.COLOR_ATTACHMENT|Texture.Usage.SAMPLEABLE).format(Texture.InternalFormat.RGBA8).build(e);
  depth=new Texture.Builder().width(n).height(n).levels(1).format(Texture.InternalFormat.DEPTH24).usage(Texture.Usage.DEPTH_ATTACHMENT).build(e);
  for(Texture.CubemapFace f:Texture.CubemapFace.values()){
   faces[f.ordinal()]=new RenderTarget.Builder().texture(RenderTarget.AttachmentPoint.COLOR,mirror)
    .texture(RenderTarget.AttachmentPoint.DEPTH,depth).face(RenderTarget.AttachmentPoint.COLOR,f).build(e);
  }
  probe.setCamera(lens);probe.setScene(surroundings);probe.setViewport(new Viewport(0,0,n,n));
  probe.setPostProcessingEnabled(false);probe.setShadowingEnabled(false);
  lens.setProjection(90,1,.12,400,Camera.Fov.VERTICAL);
  lens.setExposure(16,1f/125,100);
  ByteBuffer pixels=ByteBuffer.allocateDirect(n*n*24);
  int[] offsets=new int[6];
  for(int f=0;f<6;f++){
   offsets[f]=pixels.position();
   for(int y=0;y<n;y++)for(int x=0;x<n;x++){
    double u=(x+.5)*2/n-1,v=(y+.5)*2/n-1;
    double h=(f==2?1:f==3?-1:-v)/Math.sqrt(1+u*u+v*v);
    double t=Math.pow(1-Math.abs(h),5);
    pixels.put((byte)(h<0?185:12+155*t)).put((byte)(h<0?106:75+125*t)).put((byte)(h<0?42:205+45*t)).put((byte)255);
   }
  }
  pixels.flip();
  env.setImage(e,0,new Texture.PixelBufferDescriptor(pixels,Texture.Format.RGBA,Texture.Type.UBYTE),offsets);
  sky=new Skybox.Builder().environment(env).showSun(true).intensity(40000).build(e);
  light=new IndirectLight.Builder().reflections(mirror).irradiance(1,new float[]{.6f,.65f,.8f}).intensity(40000).build(e);
  scene.setSkybox(sky);scene.setIndirectLight(light);
  int i=0;
  for(String name:new String[]{"basin","tank","shot","shot","panel","jade","honey","jade","honey","jade","honey","jade","honey","source","receiver","sourceGem","receiverGem"}){
   try(java.io.InputStream in=surface.getContext().getAssets().open(name+".glb")){
    byte[] data=new byte[in.available()];new java.io.DataInputStream(in).readFully(data);
    ByteBuffer b=ByteBuffer.allocateDirect(data.length);b.put(data);b.flip();
    FilamentAsset a=loader.createAsset(b);assets[i++]=a;resources.loadResources(a);a.releaseSourceData();(i<=4?scene:puzzle).addEntities(a.getEntities());
   }catch(Exception ex){throw new RuntimeException(ex);}
  }
  // Separate illumination prevents sampling the render target while writing to it.
  ambient=new IndirectLight.Builder().reflections(env).irradiance(1,new float[]{.6f,.65f,.8f}).intensity(40000).build(e);
  surroundings.setIndirectLight(ambient);surroundings.setSkybox(sky);surroundings.addEntity(sun);
  surroundings.addEntities(assets[0].getEntities());
  studioLighting();
  menu=new ArcadeMenu(this,surface.getContext().getAssets());
  reef=new ReefRelay(this,surface.getContext().getAssets());
  alloy=new AlloyExchange(this,surface.getContext().getAssets());
  polar=new PolarClub(this,surface.getContext().getAssets());
  orbit=new OrbitLinks(this,surface.getContext().getAssets());
  treads=new TwinTreads(this,surface.getContext().getAssets());
  span=new SpanLab(this,surface.getContext().getAssets());
  signal=new DeepSignal(this,surface.getContext().getAssets());
  railway=new Brassline(this,surface.getContext().getAssets());
  table.setScene(puzzle);table.setCamera(overhead);table.setShadowingEnabled(false);
  overhead.lookAt(0,10,0,0,0,0,0,0,-1);overhead.setExposure(16,1f/125,100);
  // Match the actual surface after navigation bars and display cutouts.
  surface.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
   if(r>l&&b>t){
    int width=Math.min(1088,r-l);
    surface.getHolder().setFixedSize(width,Math.round(width*(float)(b-t)/(r-l)));
   }
  });
  surface.getHolder().addCallback(this);
 }
 void place(int id,float x,float y,float z,float a){
  Matrix.setIdentityM(matrix,0);Matrix.translateM(matrix,0,x,y,z);Matrix.rotateM(matrix,0,-a*57.29578f,0,1,0);
  TransformManager m=e.getTransformManager();m.setTransform(m.getInstance(assets[id].getRoot()),matrix);
 }
 Texture studio;
 IndirectLight softboxes;
 // Long white softboxes and blue edge lights reflected in the machined bevels.
 void studioLighting(){
  studio=studioTexture(false);
  softboxes=new IndirectLight.Builder().reflections(studio).irradiance(1,new float[]{.32f,.44f,.7f}).intensity(57000).build(e);
  puzzle.addEntity(sun);puzzle.setIndirectLight(softboxes);
 }
 Texture studioTexture(boolean rail){
  int n=64;
  Texture map=new Texture.Builder().width(n).height(n).levels(1).sampler(Texture.Sampler.SAMPLER_CUBEMAP)
   .format(Texture.InternalFormat.RGBA8).build(e);
  ByteBuffer bytes=ByteBuffer.allocateDirect(24*n*n);
  int[] offsets=new int[6];
  for(int f=0;f<6;f++){
   offsets[f]=bytes.position();
   for(int y=0;y<n;y++)for(int x=0;x<n;x++){
    float u=(x+.5f)/n,v=(y+.5f)/n;
    float stripe=u+.36f*v;
    int rgb=stripe<.28?0x234ca4:stripe<.41?0xfaffff:stripe<.64?0x020617:
     stripe<.735?0xc6eaff:stripe<.86?0x0b173d:stripe<.9?0xffffff:0x315595;
    if(f!=2&&v>.55)rgb=0x080e26;
    if(rail){
     if(f==2&&stripe>.49&&stripe<.62)rgb=0xfff6db;
     else if(f==2&&stripe>.72&&stripe<.90)rgb=0xffe8bf;
     else if(f!=2&&v>.48)rgb=0x172632;
    }
    bytes.put((byte)(rgb>>16)).put((byte)(rgb>>8)).put((byte)rgb).put((byte)255);
   }
  }
  bytes.flip();
  map.setImage(e,0,new Texture.PixelBufferDescriptor(bytes,Texture.Format.RGBA,Texture.Type.UBYTE),offsets);
  return map;
 }
 final float[] angle=new float[8],from=new float[8];
 final long[] changed=new long[8];
 int previousRound=-1,previousBits;
 float turn;
 void board(long now,int level,int bits,int round){
  if(swap==null)return;
  int[] points=Prism.paths[level];
  turn=1;
  for(int i=0;i<8;i++){
   int pos=i<points.length?points[i]:0;
   float goal=(bits&(1<<i))==0?-.785398f:.785398f;
   if(round!=previousRound){changed[i]=0;from[i]=goal;}
   else if(((previousBits^bits)&(1<<i))!=0){from[i]=angle[i];changed[i]=now;}
   float t=Math.min(1,(now-changed[i])/245000000f);
   turn=Math.min(turn,t);
   angle[i]=from[i]+(goal-from[i])*(t*t*(3-2*t));
   place(i+5,pos%5-2,i<points.length?.06f:-4,pos/5-2,angle[i]);
  }
  previousBits=bits;previousRound=round;
  float phase=(float)((now%20000000000L)*3.14159265e-10);
  for(int i=0;i<2;i++){
   float x=i==0?-3:3,z=points[i==0?0:points.length-1]/5-2;
   place(13+i,x,0,z,0);
   place(15+i,x,.21f,z,(i==0?1:-1)*phase);
  }
  if(renderer.beginFrame(swap,now)){renderer.render(table);renderer.endFrame();}
 }
 void draw(long now,float[] s,int i,boolean inspect){
  if(swap==null)return;
  int j=9-i;
  float tx=s[j],tz=s[j+1];
  if(inspect){
   double phase=now*3e-10;
   tx=5.5f;tz=(float)(19*Math.sin(phase));
   cam.lookAt(tx+6.2*Math.sin(phase*1.5),2.5,tz+6.2*Math.cos(phase*1.5),tx,1.25,tz,0,1,0);
   place(1,tx,0,tz,0);
  }else{
  cam.lookAt(s[i],2,s[i+1],s[i]+Math.sin(s[i+2]),1.986,s[i+1]-Math.cos(s[i+2]),0,1,0);
  place(1,s[j],0,s[j+1],s[j+2]);
  }
  for(int k=0;k<=9;k+=9)place(k==0?2:3,s[k+4],s[k+8]>0?1.4f:-10,s[k+5],0);
  if(renderer.beginFrame(swap,now)){capture(tx,tz);renderer.render(view);renderer.endFrame();}
 }
 public void surfaceCreated(android.view.SurfaceHolder h){swap=e.createSwapChain(h.getSurface());}
 public void surfaceChanged(android.view.SurfaceHolder h,int format,int w,int height){
  menu.resize(w,height);reef.resize(w,height);alloy.resize(w,height);polar.resize(w,height);orbit.resize(w,height);treads.resize(w,height);span.resize(w,height);signal.resize(w,height);railway.resize(w,height);
  double half=.5/.146,wide=half*w/height;
  table.setViewport(new Viewport(0,0,w,height));
  overhead.setProjection(Camera.Projection.ORTHO,-wide,wide,-.46/.146,.54/.146,.1,30);
  view.setViewport(new Viewport(0,0,w,height));cam.setProjection(58,(double)w/height,.1,400,Camera.Fov.VERTICAL);
 }
 public void surfaceDestroyed(android.view.SurfaceHolder h){if(swap!=null){e.destroySwapChain(swap);swap=null;e.flushAndWait();}}
 void close(){
  surfaceDestroyed(null);railway.close();signal.close();span.close();treads.close();orbit.close();polar.close();alloy.close();reef.close();menu.close();e.destroyView(probe);e.destroyScene(surroundings);
  for(RenderTarget target:faces)e.destroyRenderTarget(target);
  e.destroyCameraComponent(probeEye);entities.destroy(probeEye);e.destroyIndirectLight(ambient);
  e.destroyView(table);e.destroyScene(puzzle);e.destroyIndirectLight(softboxes);e.destroyTexture(studio);e.destroyCameraComponent(tableEye);entities.destroy(tableEye);
  e.destroyView(view);e.destroyScene(scene);
  for(FilamentAsset a:assets)loader.destroyAsset(a);
  resources.destroy();loader.destroy();provider.destroyMaterials();provider.destroy();
  e.destroySkybox(sky);e.destroyIndirectLight(light);e.destroyTexture(env);e.destroyTexture(mirror);e.destroyTexture(depth);
  e.destroyEntity(sun);e.destroyCameraComponent(eye);entities.destroy(sun);entities.destroy(eye);
  e.destroyRenderer(renderer);e.destroy();
 }
}
