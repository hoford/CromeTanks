import io,numpy as np
from PIL import Image
import math,random,json,struct,base64
random.seed(7)
parts={}
def body(m,x,y,z,w,h,d,t=.85,n=8):
 def ring(i,s):
  a=(i+.5)*2*math.pi/n
  return (x+w*s*math.cos(a),y+h*(s==t),z+d*s*math.sin(a))
 for i in range(n):
  a,b,c,e=ring(i,1),ring(i+1,1),ring(i+1,t),ring(i,t)
  for p,q,r in [(a,e,b),(b,e,c),(e,(x,y+h,z),c)]:
   u,v=[[k-j for j,k in zip(p,end)] for end in (q,r)]
   normal=[u[j-2]*v[j-1]-u[j-1]*v[j-2] for j in range(3)]
   length=math.sqrt(sum(k*k for k in normal))
   for point in (p,q,r): parts.setdefault(m,[]).append((point,[k/length for k in normal]))
def save(name):
 buf=bytearray()
 views=[]; acc=[]; prim=[]; mats=[]
 for i,(m,rows) in enumerate(parts.items()):
  color,metal,rough=[([.86,.9,.96],1,.105),([.04,.06,.08],.14,.65),([1,.09,.012],.25,.32),([1,1,1],0,1),([.37,.24,.24],0,1),([.53,.34,.26],0,1),([.003,.005,.014],.78,.45),([.014,.035,.07],.72,.27),([.02,.84,.62],.25,.22),([1,.39,.045],.25,.22),([.02,.87,1],.12,.09),([.61,.09,1],.12,.11),([.14,.22,.38],.97,.22),
    ([1,.57,.135],1,.19),([.012,.082,.076],.36,.3),([.19,.066,.026],.015,.64),
    ([.64,.018,.012],.46,.22),([.012,.022,.03],.54,.26),([1,.87,.42],.05,.16),
    ([.89,.94,1],0,.95),([.005,.013,.017],.01,1),
    ([.007,.031,.041],.58,.39),([.025,.09,.104],.58,.29),([.21,.4,.52],.22,.065),
    ([.001,.006,.012],.04,.55),([.75,.68,.47],.08,.56),([.4,.56,.64],.92,.24),
    ([.007,.9,.66],0,.21),([1,.38,.02],0,.21),([.01,.65,.5],0,.3),([1,.36,.02],0,.3),
    ([.84,.88,.94],.96,.19),([.09,.18,.24],.82,.26),([.028,.68,.54],.31,.23),
    ([1,.32,.025],.28,.24),([.55,.084,.024],.56,.3),([.25,.35,.4],.42,.56),
    ([1,1,1],0,1),([.018,.08,.13],.48,.37),([.105,.104,.18],0,1),
    ([.23,.16,.21],0,1),
    ([.008,.65,.49],.04,.19),([1,.285,.007],.05,.21),([.007,.013,.023],.12,.54),
    ([.052,.077,.13],.45,.39),([.16,.24,.32],.46,.34),([.25,.092,.61],.27,.26),
    ([.002,.007,.016],.38,.16),([.76,.86,.96],.97,.155)][m]
  mats.append(dict(doubleSided=True,pbrMetallicRoughness=dict(baseColorFactor=color+[1],metallicFactor=metal,roughnessFactor=rough)))
  if m in (23,29,30):
   mats[-1]['alphaMode']='BLEND'
   mats[-1]['pbrMetallicRoughness']['baseColorFactor'][3]=.18 if m==23 else .72
  if m in (27,28): mats[-1]['emissiveFactor']=color
  if m==13: mats[-1]["pbrMetallicRoughness"]["baseColorFactor"]=[1,.62,.16,1]
  if m==18: mats[-1]['emissiveFactor']=[1,.75,.29]
  if m==19:
   mats[-1]['alphaMode']='BLEND'
   mats[-1]['pbrMetallicRoughness']['baseColorFactor'][3]=.28
  if m in (10,11):
   mats[-1]['alphaMode']='BLEND'
   mats[-1]['pbrMetallicRoughness']['baseColorFactor'][3]=.58
  if m in (8,9,10,11):
   mats[-1]['emissiveFactor']=[v*.55 for v in color]
  prim.append(dict(attributes=dict(POSITION=len(acc),NORMAL=len(acc)+1),material=i))
  if name.startswith(('ds','span','tt','orb_','pc_','ax_','rr_','menu_')) or name in ('railBoard','railBend','railLine','stationWest','stationEast','locomotive','tender','coupler','linkage','vapor','driver'):
   if name!='vapor': mats[-1]['doubleSided']=False
   # Reuse identical vertices within each primitive, preserving hard normals.
   unique={};indices=[]
   for pos,norm in rows:
    key=(tuple(pos),tuple(norm))
    indices.append(unique.setdefault(key,len(unique)))
   prim[-1]['indices']=len(acc)
   acc.append(dict(bufferView=len(views),componentType=5123,count=len(indices),type='SCALAR'))
   views.append(dict(buffer=0,byteOffset=len(buf),byteLength=len(indices)*2,target=34963))
   buf.extend(struct.pack('<'+'H'*len(indices),*indices))
   buf.extend(bytes(-len(buf)%4))
   rows=list(unique)
   prim[-1]['attributes']=dict(POSITION=len(acc),NORMAL=len(acc)+1)
  for data in zip(*rows):
   views.append(dict(buffer=0,byteOffset=len(buf),byteLength=len(data)*12))
   acc.append(dict(bufferView=len(acc),componentType=5126,count=len(data),type='VEC3',min=list(map(min,zip(*data))),max=list(map(max,zip(*data)))))
   for row in data: buf.extend(struct.pack('<3f',*row))
  if name=='rr_board' and m in (21,22):
   mats[-1]['pbrMetallicRoughness'].update(baseColorFactor=[.004,.038,.061,1] if m==22 else [.01,.094,.12,1],roughnessFactor=.68,metallicFactor=.06)
  if name.startswith('rr_shell') and m==37:
   mats[-1]['pbrMetallicRoughness'].update(metallicFactor=.41,roughnessFactor=.20)
   prim[-1]['attributes']['COLOR_0']=len(acc)
   acc.append(dict(bufferView=len(views),componentType=5126,count=len(rows),type='VEC3'))
   views.append(dict(buffer=0,byteOffset=len(buf),byteLength=len(rows)*12))
   for (x,y,z),normal in rows:
    t=.5+.5*math.cos(.14*z+.04*x+normal[0]*2)
    c=(.04+.31*t,.94-.32*t,.59+.4*t) if name.endswith('0') else (1,.23+.48*t,.04+.19*(1-t))
    buf.extend(struct.pack('<3f',*c))
  if name in ('rr_water','menu_wall'):
   mats[-1]['extensions']={'KHR_materials_unlit':{}}
   mats[-1]['pbrMetallicRoughness']['baseColorTexture']=dict(index=0)
   prim[-1]['attributes']['TEXCOORD_0']=len(acc)
   acc.append(dict(bufferView=len(views),componentType=5126,count=len(rows),type='VEC2'))
   views.append(dict(buffer=0,byteOffset=len(buf),byteLength=len(rows)*8))
   for (x,y,z),_ in rows:buf.extend(struct.pack('<2f',.5+x/1600,.5+z/900) if name=='menu_wall' else struct.pack('<2f',.5+x/2690,.5+z/1130))
  if name=='ax_coin' and m==13:
   mats[-1]['pbrMetallicRoughness'].update(metallicFactor=.72,roughnessFactor=.26)
  if name.startswith('ax_bar') and m==31:
   mats[-1]['pbrMetallicRoughness'].update(baseColorFactor=([1,.32,.145,1],[.86,.94,1,1],[1,.63,.095,1])[int(name[-1])],metallicFactor=.80,roughnessFactor=.235)
  if name.startswith('pc_') and m==37:
   sky=name=='pc_sky'
   ice=name=='pc_ice'
   if sky:mats[-1]['extensions']={'KHR_materials_unlit':{}}
   if ice:mats[-1]['alphaMode']='BLEND'
   mats[-1]['pbrMetallicRoughness']=dict(baseColorTexture=dict(index=0),baseColorFactor=[1,1,1,.56 if ice else 1],metallicFactor=.13 if ice else .03,roughnessFactor=.16 if ice else .22)
   prim[-1]['attributes']['TEXCOORD_0']=len(acc)
   acc.append(dict(bufferView=len(views),componentType=5126,count=len(rows),type='VEC2'))
   views.append(dict(buffer=0,byteOffset=len(buf),byteLength=len(rows)*8))
   for (x,y,z),_ in rows:
    uv=(.5+x/2400,.5+(z+300)/1132) if sky else (.5+x/674,.5+z/842.5) if ice else ((x+.45*y)/54,(z+.82*y)/54)
    buf.extend(struct.pack('<2f',*uv))
  if name.startswith(('orb_gate','orb_ship','orb_trail')) and m in (27,28):
   mats[-1]['emissiveFactor']=[0,.68,.43] if m==27 else [1,.21,.005]
   mats[-1]['pbrMetallicRoughness']['baseColorFactor']=[0,.41,.32,1] if m==27 else [.8,.14,.002,1]
  if name.startswith('orb_trail'):
   mats[-1]['emissiveFactor']=[.012,1,.62] if name.endswith('0') else [1,.48,.06]
  if name in ('orb_space','orb_gas','orb_ice','orb_rock'):
   if name=='orb_space':mats[-1]['extensions']={'KHR_materials_unlit':{}}
   mats[-1]['pbrMetallicRoughness']['baseColorTexture']=dict(index=0)
   prim[-1]['attributes']['TEXCOORD_0']=len(acc)
   acc.append(dict(bufferView=len(views),componentType=5126,count=len(rows),type='VEC2'))
   views.append(dict(buffer=0,byteOffset=len(buf),byteLength=len(rows)*8))
   for (x,y,z),_ in rows:buf.extend(struct.pack('<2f',.5+x/2400,.5+z/900) if name=='orb_space' else struct.pack('<2f',.5+x/122,.5+z/122))
  if m==37 and name=='spanSky':
   mats[-1]['extensions']={'KHR_materials_unlit':{}}
   mats[-1]['pbrMetallicRoughness']['baseColorTexture']=dict(index=0)
   prim[-1]['attributes']['TEXCOORD_0']=len(acc)
   acc.append(dict(bufferView=len(views),componentType=5126,count=len(rows),type='VEC2'))
   views.append(dict(buffer=0,byteOffset=len(buf),byteLength=len(rows)*8))
   for (x,y,z),_ in rows:buf.extend(struct.pack('<2f',.5+math.atan2(x,-z)/5,.48-y/5600))
  if m in (3,29,30):
   mats[-1]['pbrMetallicRoughness']['baseColorTexture']=dict(index=0)
   prim[-1]['attributes']['TEXCOORD_0']=len(acc)
   acc.append(dict(bufferView=len(views),componentType=5126,count=len(rows),type='VEC2'))
   views.append(dict(buffer=0,byteOffset=len(buf),byteLength=len(rows)*8))
   for (x,y,z),_ in rows: buf.extend(struct.pack('<2f',x/19,z/19) if m==3 else struct.pack('<2f',.5+x/64,.5+z/64))
 model=dict(asset=dict(version='2.0'),scene=0,scenes=[dict(nodes=[0])],nodes=[dict(mesh=0)],meshes=[dict(primitives=prim)],materials=mats,accessors=acc,bufferViews=views,buffers=[dict(byteLength=len(buf),uri='data:application/octet-stream;base64,'+base64.b64encode(buf).decode())])
 if name in ('orb_space','orb_gas','orb_ice','orb_rock','rr_water','menu_wall') or name.startswith('pc_') and 37 in parts:
  png=io.BytesIO()
  (arcadeMap() if name=='menu_wall' else reefWater() if name=='rr_water' else polarMap(name) if name.startswith('pc_') else orbitMap(name)).save(png,format='JPEG',quality=92)
  model.update(images=[dict(bufferView=len(views),mimeType='image/jpeg')],textures=[dict(source=0)])
  if name in ('orb_space','pc_sky','rr_water','menu_wall'):model.update(extensionsUsed=['KHR_materials_unlit'])
  views.append(dict(buffer=0,byteOffset=len(buf),byteLength=png.tell()))
  buf.extend(png.getvalue());buf.extend(bytes(-len(buf)%4))
  model['buffers'][0]['byteLength']=len(buf)
 if name=='spanSky':
  v,u=np.mgrid[0:1:256j,0:1:256j]
  colors=np.array([[21,41,78],[60,87,132],[211,121,119],[255,180,111],[255,204,135],[89,93,135]])
  tone=np.stack([np.interp(v,[0,.38,.51,.555,.58,1],c) for c in colors.T],axis=-1)
  dist=np.hypot((u-.518)*2.86,v-.529)
  tone+=np.exp(-dist*24)[:,:,None]*[85,94,73]
  tone[dist<.013]=[255,251,213]
  png=io.BytesIO()
  Image.fromarray(tone.clip(0,255).astype('uint8')).save(png,format='PNG')
  model.update(extensionsUsed=['KHR_materials_unlit'],images=[dict(bufferView=len(views),mimeType='image/png')],textures=[dict(source=0)])
  views.append(dict(buffer=0,byteOffset=len(buf),byteLength=png.tell())
  )
  buf.extend(png.getvalue());buf.extend(bytes(-len(buf)%4))
  model['buffers'][0]['byteLength']=len(buf)
 if name.startswith('dsLamp'):
  y,x=np.mgrid[-31.5:32,-31.5:32]
  halo=np.full((64,64,4),255,dtype='uint8')
  halo[:,:,3]=np.maximum(0,np.exp(-(x*x+y*y)/260)-.022)*255
  png=io.BytesIO()
  Image.fromarray(halo).save(png,format='PNG')
  model.update(images=[dict(bufferView=len(views),mimeType='image/png')],textures=[dict(source=0)])
  views.append(dict(buffer=0,byteOffset=len(buf),byteLength=png.tell()))
  buf.extend(png.getvalue());buf.extend(bytes(-len(buf)%4))
  model['buffers'][0]['byteLength']=len(buf)
 if name=='basin':
  rng=np.random.default_rng(5)
  v,u=np.mgrid[:768,:768]*math.tau/768
  phase=23*v+2*np.sin(3*u+np.sin(v*4))+1.3*np.sin(6*u+v*2)+.65*np.cos(11*u-v*3)
  tone=12*np.sin(phase)+5*np.sin(phase*2)+6*np.cos(3*u+v)+rng.normal(0,13,u.shape)
  sand=np.clip(tone[:,:,None]+[209,163,107],0,255).astype('uint8')
  png=io.BytesIO()
  Image.fromarray(sand).save(png,format='JPEG',quality=92)
  model.update(images=[dict(bufferView=len(views),mimeType='image/jpeg')],textures=[dict(source=0)])
  views.append(dict(buffer=0,byteOffset=len(buf),byteLength=png.tell()))
  buf.extend(png.getvalue())
  buf.extend(bytes(-len(buf)%4))
  model['buffers'][0]['byteLength']=len(buf)
 del model["buffers"][0]["uri"]
 j=json.dumps(model).encode(); j+=b" "*(-len(j)%4)
 open("src/main/assets/"+name+".glb","wb").write(struct.pack("<4s4I",b"glTF",2,28+len(j)+len(buf),len(j),0x4e4f534a)+j+struct.pack("<I4s",len(buf),b"BIN\0")+buf)
 parts.clear()
body(3,0,-1,0,230,1,230,.98,24)
for i in range(86):
 a=i*2.4
 body(4+i%2,145*math.cos(a),-3,145*math.sin(a),34,random.uniform(12,44),32,.08,6)
for i in range(48):
 a=i*math.pi/24
 body(2,62*math.cos(a),0,62*math.sin(a),.25,2,.25)
# Twin pylons and perimeter pyramids
for sign in (-1,1):
 for end in (-1,1):
  x,z=16*sign,8*end
  body(1,x,0,z,5,1,5,.87,4)
  body(0,x,1,z,4.3,9,4.3,.65,4)
  body(2,x,10,z,2.8,.36,2.8,.95,4)
  body(1,x,10.36,z,2.8,3,2.8,.3,4)
  body(0,sign*39,0,end*36,12,17,12,.015,4)
save('basin')

# Smooth elliptical armor with rolled edges and turned gun parts.
def turned(m,x,y,z,w,d,profile,axis=1,n=24):
 def vertex(i,k):
  a=math.tau*i/n
  h,r=profile[k]
  lo,hi=profile[max(0,k-1)],profile[min(len(profile)-1,k+1)]
  slope=(hi[1]-lo[1])/(hi[0]-lo[0])
  c,s=math.cos(a),math.sin(a)
  def orient(a,b,c): return [(b,a,c),(a,b,c),(a,c,b)][axis]
  pt=orient(w*r*c,h,d*r*s)
  normal=orient(c/w,-slope,s/d)
  length=math.sqrt(sum(t*t for t in normal))
  return tuple(a+b for a,b in zip((x,y,z),pt)),[t/length for t in normal]
 for k in range(len(profile)-1):
  for i in range(n):
   a,b,c,e=vertex(i,k),vertex(i+1,k),vertex(i+1,k+1),vertex(i,k+1)
   parts.setdefault(m,[]).extend([a,e,b,b,e,c] if axis==1 else [a,b,e,b,c,e])
for side in (-1,1):
 x=side*1.37
 body(1,x,.02,0,.72,.94,3.05,.99,4)
 for i in range(6):
  z=i*.69-1.72
  turned(0,x,.48,z,.42,.42,[(-.52,.08),(-.51,.9),(-.46,1),(.46,1),(.51,.9),(.52,.08)],0,12)
  turned(1,x+side*.51,.48,z,.22,.22,[(-.04,.02),(-.02,1),(.02,1),(.04,.02)],0,10)
 for i in range(7):
  body(1,x,.08+i*.13,0,.74,.088,3.1,.99,4)
 turned(0,x,0,0,.63,2.93,[(.9,.84),(1,1),(1.16,.98),(1.24,.76),(1.25,.01)])
 body(2,x,1.04,-2.78,.42,.12,.15,.98,4)
 body(1,side*.72,2,-.81,.36,.34,.55,.92,4)
 body(2,side*.72,2.06,-1.21,.23,.14,.08,.98,4)
turned(0,0,0,0,1.58,2.52,[(.36,.74),(.74,1),(1.05,.99),(1.39,.78),(1.42,.01)])
body(1,0,1.4,0,1.04,.16,1.04,.98,24)
turned(0,0,0,0,1.29,1.48,[(1.54,.78),(1.66,.96),(1.84,1),(2.05,.95),(2.32,.7),(2.43,.43),(2.44,.01)])
body(1,0,2.42,0,.55,.1,.57,.84,16)
body(0,-.54,2.28,.4,.028,1.1,.028,.6)
for m,r,a,b in [(0,.16,-3.6,-1),(1,.3,-1.8,-1),(0,.24,-3.92,-3.44),(2,.25,-3.69,-3.6),(1,.17,-3.94,-3.91)]:
 turned(m,0,1.88,0,r,r,[(a,.01),(a+.008,.94),(a+.012,1),(b,.99)],2,16)
save('tank')
body(2,0,0,0,.24,.38,.24)
save('shot')
# Sapphire glass console, recessed tile centers, polished metal surround.
body(6,0,-.3,0,18,.23,7,.98,4)
for m,w,y in [(12,3.74,-.07),(0,3.69,-.045),(6,3.65,-.02)]:
 body(m,0,y,0,w,.025,w,.997,4)
for x in range(-2,3):
 for z in range(-2,3):
  body(7,x,.01,z,.685,.045,.685,.93,4)
  body(12,x,.055,z,.05,.01,.05,.78,6)
for x in range(-2,2):
 for z in range(-2,2):
  body(0,x+.5,.01,z+.5,.032,.036,.032,.64,6)
save('panel')
for i,name in enumerate(('jade','honey')):
 for m,y,r,t in [(6,0,.485,.95),(12,.04,.46,.91),(8+i,.08,.408,.92),(6,.12,.36,.95),(12,.16,.287,.84)]:
  body(m,0,y,0,r,.04,r,t,32)
 for k in range(12):
  a=k*math.pi/6
  body(0,.429*math.cos(a),.07,.429*math.sin(a),.016,.018,.016,.92,6)
 # Convex chrome blade, contrasting inset and end bearings.
 body(6,0,.202,0,.76,.038,.212,.95,4)
 body(0,0,.24,0,.737,.063,.178,.81,4)
 body(12,0,.303,0,.54,.009,.072,.94,4)
 body(0,0,.312,0,.53,.025,.064,.65,4)
 for x in [-.465,.465]:
  body(0,x,.235,0,.096,.09,.096,.69,16)
  body(8+i,x,.325,0,.054,.025,.054,.78,10)
 save(name)
for i,name in enumerate(('source','receiver')):
 body(12,0,.01,0,.42,.08,.42,.88,12)
 body(0,0,.09,0,.366,.06,.366,.86,12)
 body(6,0,.15,0,.31,.05,.31,.97,12)
 body(10+i,0,.2,0,.27,.36,.27,.04,6)
 save(name)
 # Two staggered crowns reveal internal facets through the blended shell.
 body(10+i,0,0,0,.34,.35,.34,.57,6)
 body(10+i,0,.35,0,.194,.17,.194,.025,6)
 save(name+'Gem')

# Tabletop miniatures. Dimensions are in local model units.
def drum(m,y,r,h,t=.9,x=0,z=0,n=24):
 body(m,x,y,z,r,h,r,t,n)
def box(m,x,y,z,a,b,c):
 body(m,x,y,z,a*1.414,b,c*1.414,.965,4)
# Brassline locomotive
box(12,0,-.26,0,.67,.22,.26)
box(9,0,-.06,0,.63,.075,.27)
box(8,-.35,0,0,.22,.39,.25)
box(6,-.35,.1,0,.15,.24,.266)
box(0,-.35,.39,0,.29,.06,.29)
turned(0,.22,.125,0,.2,.2,[(-.33,.01),(-.3,1),(.22,1),(.28,.81),(.29,.01)],0,16)
drum(12,.22,.09,.23,1.24,.38)
drum(9,.45,.14,.055,.93,.38)
for z in [-.27,.27]:
 for x in [-.44,-.04,.36]:
  turned(1,x,-.27,z,.178,.178,[(-.07,.02),(-.06,1),(.06,1),(.07,.02)],2,14)
  turned(9,x,-.27,z,.11,.11,[(-.08,.02),(-.074,1),(.074,1),(.08,.02)],2,14)
save('train')
# Diving bell
drum(0,-.5,.49,.1)
drum(9,-.4,.44,.59,.89)
drum(0,.19,.4,.18,.65)
drum(12,.37,.27,.095)
for i in range(4):
 a=i*math.pi/2
 x,z=.4*math.cos(a),.4*math.sin(a)
 for r,m,d in [(.2,0,.99),(.15,10,1.15)]:
  turned(m,x*d,-.06,z*d,r,r,[(-.08,.05),(-.03,1),(.03,1),(.08,.05)],2 if i%2 else 0,16)
drum(8,.465,.105,.1)
save('bell')
# Cable drum and load
for y in [-.44,.33]:
 drum(0,y,.53,.108,.97)
drum(12,-.36,.29,.7)
for i in range(9):drum(9,-.34+i*.074,.355,.066,.97)
drum(12,.44,.22,.055)
drum(0,.495,.14,.07,.87,n=6)
save('spool')
# Tiny tracked rover
for x in [-.37,.37]:
 box(1,x,-.42,0,.13,.28,.35)
 for j in range(7):box(12,x,-.39,-.31+j*.1,.146,.248,.026)
box(8,0,-.33,0,.32,.42,.31)
drum(0,.08,.18,.09)
box(0,0,.15,0,.415,.34,.31)
for z in [-.3,.3]:
 box(6,0,.21,z,.35,.214,.038)
 for x in [-.17,.17]:box(8,x,.26,z,.052,.107,.055)
drum(12,.49,.016,.15,.81,.16)
drum(9,.638,.063,.07,.8,.16)
save('rover')
# Curling stone
turned(12,0,0,0,.64,.64,[(-.26,.2),(-.24,.75),(-.15,.97),(0,1),(.14,.94),(.2,.76),(.21,.01)])
drum(0,-.06,.65,.09,.99)
drum(2,.205,.46,.086,.83)
box(2,.22,.286,0,.083,.15,.09)
box(2,0,.42,0,.315,.089,.083)
save('stone')
# Copper gear train
for j in range(3):
 y=-.35+j*.245
 drum([9,0,12][j],y,.48,.195,.95)
 for i in range(12):
  a=math.pi*i/6+j
  drum([9,0,12][j],y,.117,.18,.92,.49*math.cos(a),.49*math.sin(a),6)
drum(0,.337,.254,.091)
drum(6,.428,.14,.017,.9,n=6)
save('alloy')
# Iridescent sea anemone
drum(12,-.41,.445,.16)
for i in range(10):
 a=math.pi*i/5
 drum(10+i%2,-.29,.206,.42+.23*(i%2),.09,.432*math.cos(a),.432*math.sin(a),5)
turned(0,0,.14,0,.35,.35,[(-.35,.02),(-.29,.6),(-.13,.94),(0,1),(.14,.92),(.29,.58),(.35,.02)])
save('pearl')
# Orbiter
drum(0,-.22,.205,.52,.92,n=10)
drum(9,-.33,.215,.115)
drum(12,-.44,.173,.11,.68)
drum(8,-.51,.095,.08,1.4)
drum(0,.3,.19,.32,.035)
for x in [-1,1]:
 box(0,.43*x,-.045,0,.275,.075,.246)
 for i in range(3):
  for j in range(3):box(12,(.26+i*.165)*x,.03,.15*(j-1),.074,.025,.068)
save('orbiter')

# Brassline. One unit is the distance between tile centers.
def slab(m,x,y,z,a,h,b,t=.99):
 body(m,x,y,z,a*math.sqrt(2),h,b*math.sqrt(2),t,4)
slab(20,0,-.53,0,75,.19,75)
slab(17,0,-.34,0,2.68,.095,2.68,.99)
slab(13,0,-.245,0,2.65,.085,2.65,.984)
slab(6,0,-.16,0,2.56,.06,2.56)
for x in range(-2,3):
 for z in range(-2,3):
  slab(14,x,-.1,z,.493,.10,.493,.958)
  drum(17,.0002,.071,.008,.85,x,z,12)
  drum(13,.009,.037,.007,.88,x,z,6)
for x in range(-2,2):
 for z in range(-2,2):drum(13,-.06,.026,.072,.84,x+.5,z+.5,8)
for k in [-1,1]:
 slab(13,2.528*k,-.078,0,.014,.071,2.52)
 slab(13,0,-.078,2.528*k,2.52,.071,.014)
save('railBoard')

def rotate_parts(start,ax,az,a,axis=1):
 c,s=math.cos(a),math.sin(a)
 def tr(v,dx=0,dz=0):
  x,y,z=v
  if axis==2:return (x*c-y*s+dx,x*s+y+dz,z)
  return (x*c-z*s+dx,y,x*s+z*c+dz)
 for m,rows in parts.items():
  j=start.get(m,0)
  rows[j:]=[(tr(p,ax,az),tr(n)) for p,n in rows[j:]]
def marker():return {m:len(rows) for m,rows in parts.items()}
for curve in (False,True):
 def sample(t,d):
  if not curve:return (t-.5,d,0)
  a=math.pi*.5*t
  return (-.5+(.5+d)*math.sin(a),-.5+(.5+d)*math.cos(a),-a)
 ties=6 if curve else 7
 for i in range(ties):
  mark=marker()
  slab(15,0,.002,0,.046,.044,.228,.92)
  for side in (-1,1):drum(13,.046,.018,.012,.8,0,side*.189,4)
  rotate_parts(mark,*sample((i+.5)/ties,0))
 # Constant gauge through a quarter-circle, with a chamfer on each rail head.
 for side in (-1,1):
  sections=10 if curve else 1
  profile=[(-.036,.046),(-.022,.071),(-.031,.111),(-.022,.121),(.022,.121),(.031,.111),(.022,.071),(.036,.046)]
  for j in range(sections):
   for (d,h),(f,k) in zip(profile,profile[1:]):
    face=[]
    for u,v,y in [(j,d,h),(j,f,k),(j+1,f,k),(j+1,d,h)]:
     x,z,a=sample(u/sections,side*.139+v)
     length=math.hypot(k-h,f-d)
     face.append(((x,y,z),((k-h)*math.sin(a)/length,(f-d)/length,-(k-h)*math.cos(a)/length)))
    parts.setdefault(13,[]).extend(face[i] for i in (0,1,2,0,2,3))
 save('railBend' if curve else 'railLine')

for i,name in enumerate(['West','East']):
 slab(17,-.325,-.33,0,.825,.314,.355)
 slab(13,-.29,-.09,0,.79,.026,.36)
 for j in range(11):slab(15,.43-.143*j,-.013,0,.048,.058,.248,.92)
 for z in (-.139,.139):slab(13,-.29,.045,z,.79,.076,.03,.999)
 slab(8+i,-1.12,0,0,.04,.18,.325)
 for z in [-.275,.275]:
  drum(13,.0,.061,.19,.85,-.07,z)
  drum(8+i,.19,.051,.07,.8,-.07,z)
 save('station'+name)

# Steam engine: bright red cab, rolled roof, riveted boiler, whistle and lantern.
slab(17,0,.102,0,.396,.061,.155)
slab(16,0,.163,0,.404,.036,.17)
slab(13,0,.199,0,.41,.014,.176)
slab(16,-.245,.214,0,.132,.253,.15)
for z in (-.15,.15):
 for x in (-.31,-.185):
  slab(13,x,.296,z,.05,.125,.009)
  slab(17,x,.306,z,.039,.104,.014)
 slab(13,-.245,.239,z,.13,.013,.013)
slab(13,-.245,.459,0,.166,.018,.186)
slab(16,-.245,.477,0,.171,.043,.194,.90)
for x in [-.35,-.28,-.21,-.14]:slab(13,x,.519,0,.009,.008,.158)
def barrel(m,x,y,r,w):
 turned(m,x,y,0,r,r,[(-w,.03),(-w*.99,.91),(-w*.88,1),(w*.88,1),(w*.99,.91),(w,.03)],0,18)
barrel(16,.113,.312,.117,.236)
for x in (-.086,0,.14,.26,.336):barrel(13,x,.312,.124,.013)
barrel(17,.361,.312,.112,.022)
barrel(13,.389,.312,.066,.009)
barrel(18,.404,.312,.045,.012)
drum(13,.413,.056,.064,.66,.04)
drum(17,.421,.048,.129,1.52,.237)
drum(13,.546,.079,.023,.96,.237)
drum(6,.569,.056,.003,.98,.237)
for z in [-.104,.104]:
 slab(13,.111,.335,z,.217,.013,.011)
 slab(17,.405,.107,z,.034,.052,.034)
save('locomotive')
# Wheelset pivots about the Z axle, independent of boiler pitch.
for z in [-.148,.148]:
 for m,r,w in [(13,.094,.019),(16,.073,.023),(17,.033,.026)]:
  turned(m,0,0,z,r,r,[(-w,.01),(-.9*w,1),(.9*w,1),(w,.01)],2,16)
 for j in range(4):
  mark=marker()
  slab(13,0,-.005,z,.068,.01,.025)
  rotate_parts(mark,0,0,math.pi*j/4,2)
 drum(0,-.01,.015,.022,.99,0,z)
save('driver')
for z in [-.184,.184]:
 slab(0,0,-.009,z,.251,.018,.01)
 for x in [-.241,0,.241]:slab(13,x,-.016,z,.015,.032,.012)
save('linkage')
slab(16,0,.11,0,.233,.12,.164)
slab(13,0,.23,0,.239,.021,.168)
slab(6,0,.251,0,.228,.02,.15)
for i in range(32):
 drum(17,.27,.048,random.uniform(.022,.066),.49,random.uniform(-.2,.2),random.uniform(-.10,.10),6)
for x in [-.18,.18]:
 for z in [-.14,.14]:
  turned(17,x,.088,z,.088,.088,[(-.026,.03),(-.022,1),(.022,1),(.026,.03)],2,12)
save('tender')
slab(17,0,-.018,0,.50,.036,.031)
save("coupler")
turned(19,0,0,0,1,1,[(-1,.05),(-.62,.8),(0,1),(.62,.8),(1,.04)],1,9)
save('vapor')

# Deep Signal. Local units match the 1600 x 900 touch layout.
def pin(x,z,y):
 drum(26,y,10,4,.85,x,z,12)
 slab(6,x,y+4,z,6,.55,1.6)
def rim(m,x,z,y,r,h,shrink=.93):
 drum(m,y,r,h,shrink,x,z,48)
def radial(m,x,z,y,radialPos,angle,w,d,h=1):
 mark=marker()
 slab(m,0,y,-radialPos,w,h,d,.975)
 rotate_parts(mark,x,z,angle)
def housing(x,z,w,h):
 for m,y,sz in [(6,0,0),(26,4,5),(21,8,8)]:
  slab(m,x,y,z,w-sz,4,h-sz,.994)
 for a in (-1,1):
  for b in (-1,1):pin(x+a*(w-29),z+b*(h-29),12)
slab(20,0,-12,0,2000,12,700)
housing(0,0,395,303)
housing(-595,0,179,303)
housing(595,0,179,303)
for x in (-595,595):
 for k in range(6):
  slab(6,x,12,208+9*k,100,1,2)
for x in (-1045,1045):
 for i in range(6):
  slab(17,x,0,-415+148*i,211,4,62)
  for j in range(7):slab(20,x,4,-435+148*i+7*j,145,1,2)
# Recessed decoder window and bank of pilot lamps.
slab(26,595,12,-14,143,4,203)
slab(20,595,16,-14,136,2,197)
for i in range(6):
 x=-695+40*i
 rim(26,x,13,12,16,4)
 rim(6,x,13,16,13,3)
# Analog carrier meter.
rim(6,-595,-134,12,127,8)
turned(0,-595,20,-123,122,122,[(0,.998),(4,1),(10,.984),(14,.95),(15,.90)],1,64)
rim(13,-595,-134,34,111,1,.99)
rim(17,-595,-134,34,111,6)
rim(25,-595,-134,40,104,3)
for j in range(31):
 a=(j-15)*.14
 radial(16 if j>=25 else 6,-595,-134,43,86,a,2 if j%5 else 3,6 if j%5 else 13)
rim(13,-595,-134,44,17,7)
rim(6,-595,-134,51,10,4)
for x in (-312,312):
 for j in range(5):slab(17,x,12,-272+j*5,32,1,1)
save('dsPanel')
slab(16,0,0,-29,3,2,58)
save('dsNeedle')
# Convex glazing with a rolled outer shoulder.
turned(23,0,0,0,1,1,[(0,1),(3,.98),(7,.88),(10,.62),(12,.25),(12.4,.01)],1,36)
save('dsGlass')
# Machined collar, reflective knurling and recessed display.
rim(6,0,0,0,108,6)
rim(26,0,0,6,103,8)
turned(0,0,14,0,97,97,[(0,1),(2,.995),(5,.975),(6,.951),(6.3,.92)],1,52)
rim(6,0,0,20,90,3)
rim(24,0,0,23,84,4)
for j in range(32):radial(26,0,0,28,75,j*math.pi/16,1.2,4)
save('dsBezel')
for i in (0,1):
 turned(0,0,0,0,68,68,[(0,1),(6,.99),(10,.945),(11,.89),(11.2,.79)],1,48)
 for j in range(28):radial(17,0,0,8,63,j*math.pi/14,1.25,2.75,3.4)
 rim(27+i,0,0,11,57,2,.98)
 rim(6,0,0,13,52,5)
 rim(24,0,0,18,46,2)
 slab(27+i,0,1,-76,5,7,13)
 save('dsKnob'+str(i))
 rim(27+i,0,0,0,11,6,.73)
 rim(18,0,0,6,5,1)
 rim(29+i,0,0,8,32,.1,.999)
 save('dsLamp'+str(i))

# Span Lab. The deck origin is the upper load-bearing face.
def spanBeam(x,y,X,Y,z,r,m=31,tube=False):
 mark=marker()
 half=math.hypot(X-x,Y-y)/2
 if tube:
  turned(m,0,0,z,r,r,[(-half,1),(half,1)],0,8)
 else:
  slab(26,0,-r*.77,z,half,1.54*r,r*.42,.999)
  for side in [-1,1]:slab(m,0,side*r-r*.14,z,half,.28*r,r,.999)
 rotate_parts(mark,(x+X)/2,(y+Y)/2,math.atan2(Y-y,X-x),2)
def rivet(x,y,z,r=5):
 turned(31,x,y,z,r,r,[(0,1),(3,1),(4,.73),(4.1,.01)],2,8)
for sign in (-1,1):
 x=433*sign
 for z in (-87,87):
  slab(36,x,-425,z,43,295,44,.8)
  slab(32,x,-145,z,44,33,47)
  slab(35,x,-112,z,23,561,24,.75)
  slab(31,x,-109,z+23,9,544,3,.83)
  for y in [-107,4,395,435]:
   slab(32,x,y,z,25,16,26)
   rivet(x,y+8,z+26)
  drum(18,451,9,13,.72,x,z,10)
  spanBeam(x,413,sign*869,0,z,5,tube=True)
  for j in range(1,6):
   t=j/6
   spanBeam(x+436*sign*t,0,x+436*sign*t,413*(1-t),z,2,tube=True)
  slab(32,sign*750,-50,z,300,40,10)
 slab(35,x,393,0,21,25,98)
 slab(31,x,418,0,23,6,100)
 slab(32,x,-139,0,44,30,134)
# Paired suspended main strands behind the operating area.
for z in (-97,-69):
 def height(x):return 190+229*(x/433)**2
 for i in range(32):
  x=-433+i*866/32
  X=x+866/32
  spanBeam(x,height(x),X,height(X),z,6,31,True)
 for i in range(1,12):
  x=-433+i*866/12
  spanBeam(x,0,x,height(x),z,2.8,31,True)
  drum(13,height(x)-6,7,11,.96,x,z,8)
for j in [-1,1]:
 slab(32,1400*j,-24,0,967,24,86,.999)
 slab(26,1400*j,-7,0,967,7,87,.999)
 slab(36,925*j,-404,0,64,380,109,.89)
 slab(32,925*j,-48,0,68,24,112)
 for k in range(4):
  x=(1110+k*315)*j
  drum(39,-515,376,482, .71,x,-48,7)
  drum(40,-465,229,398, .72,x+94*j,152,7)
  for z in (-80,80):
   slab(13,x,0,z,2,16,3)
   drum(18,16,4,6,.85,x,z,8)
save('spanTowers')
slab(32,0,-19,0,434,18,86)
slab(26,0,-3,0,430,3,83)
for z in [-79,79]:
 spanBeam(-430,-16,430,-16,z,12)
 spanBeam(-430,-112,430,-112,z,9)
 for i in range(8):
  x=-424+i*106
  spanBeam(x,-20,x+53,-108,z,8)
  spanBeam(x+53,-108,x+106,-20,z,8)
  slab(32,x+53,-123,z,14,22,11)
  slab(32,x,-28,z,14,22,13)
  rivet(x+53,-112,z+11);rivet(x,-17,z+13)
 for i in range(24):slab(18,-403+i*35,-10,z+12,6,4,2)
save('spanTruss')
for side in [0,1]:
 # Recessed enamel load cases with corner guards and steel lifting plates.
 slab(17,0,0,0,49,6,48)
 slab(33+side,0,6,0,52,49,52,.965)
 slab(31,0,55,0,50,4,50)
 slab(33+side,0,59,0,46,3,45)
 for x in [-44,44]:
  slab(31,x,6,0,4,50,53)
  for y in [13,47]:slab(17,x,y,53,2.5,5,1.25)
 slab(17,0,22,52,16,15,2)
 slab(31,0,29,54,13,5,2)
 save('spanLoad'+str(side))
for i in range(2):
 for j in range(43):
  x=j*134-2800
  drum(39+i,-590,random.uniform(210,420),random.uniform(370,565),.19,x,-790-i*550,7)
slab(38,0,-370,1000,5200,16,2650,.999)
for i in range(90):
 x=random.uniform(-2000,2000);z=random.uniform(-800,1700)
 slab(26,x,-354,z,random.uniform(8,55),.8,2)
save('spanBay')
# Curved backdrop surrounds the complete orbit, including wide displays.
parts[37]=[]
for j in range(32):
 for i,y in [(0,-2800),(1,-2800),(1,2600),(0,-2800),(1,2600),(0,2600)]:
  a=(j+i-16)*.15
  sn,cs=math.sin(a),math.cos(a)
  parts[37].append(((3200*sn,y,-3200*cs),(-sn,0,cs)))
save('spanSky')

# Twin Treads. A board cell is one metre. Rounded rectangles with rolled edges.
def molded(m,x,y,z,w,d,r,profile,n=4):
 rings=[]
 for h,b in profile:
  pts=[]
  for i,(sx,sz) in enumerate(((1,1),(-1,1),(-1,-1),(1,-1))):
   for j in range(n+1):
    a=(i+j/n)*math.pi/2
    pts.append((x+sx*(w-r)+(r-b)*math.cos(a),y+h,z+sz*(d-r)+(r-b)*math.sin(a)))
  rings.append(pts)
 def tri(a,b,c):
  u,v=[[k-j for j,k in zip(a,end)] for end in (b,c)]
  norm=[u[j-2]*v[j-1]-u[j-1]*v[j-2] for j in range(3)]
  length=math.sqrt(sum(t*t for t in norm))
  for p in (a,b,c):parts.setdefault(m,[]).append((p,[t/length for t in norm]))
 for i in range(len(rings[0])):
  for lo,hi in zip(rings,rings[1:]):
   tri(lo[i-1],hi[i-1],lo[i]);tri(lo[i],hi[i-1],hi[i])
  tri(rings[-1][i-1],(x,y+profile[-1][0],z),rings[-1][i])
  tri(rings[0][i],(x,y+profile[0][0],z),rings[0][i-1])
def cap(m,x,y,z,w,h,d,r,b):
 molded(m,x,y,z,w,d,r,[(0,b),(b,0),(h-b,0),(h,b)])
slab(20,0,-.52,0,20,.12,20)
cap(43,0,-.38,0,2.74,.19,2.74,.2,.04)
cap(48,0,-.19,0,2.705,.046,2.705,.18,.016)
cap(47,0,-.153,0,2.655,.064,2.655,.155,.016)
for x in range(-2,3):
 for z in range(-2,3):
  molded(44 if (x+z)%2 else 45,x,-.09,z,.485,.485,.074,[(0,0),(.062,0),(.09,.022)],2)
  for side in (-1,1):
   slab(43,x+side*.385,.0004,z,.013,.003,.065)
  drum(44,x,.001,z,.036,.004,.93,n=8)
for side in (-1,1):
 for i in range(-2,3):
  slab(26,side*2.57,-.087,i,.026,.006,.27)
  slab(26,i,-.087,side*2.57,.27,.006,.026)
  for j in range(3):
   slab(27 if side>0 else 28,i+(j-1)*.155,-.079,side*2.57,.055,.009,.013)
for x in [-2.56,2.56]:
 for z in [-2.56,2.56]:
  drum(48,-.092,.062,.019,.91,x,z,10)
  drum(43,-.073,.029,.002,.98,x,z,6)
save('ttDeck')
for i in (0,1):
 x=-2 if i else 2
 for m,r,y in [(43,.46,0),(27+i,.416,.012),(47,.35,.024),(41+i,.275,.036)]:
  drum(m,y,r,.012,.99,x,-2,32)
save('ttDocks')
cap(43,0,0,0,.436,.23,.436,.09,.032)
cap(48,0,.22,0,.4,.036,.4,.065,.016)
cap(46,0,.25,0,.384,.085,.384,.067,.022)
for k in range(-2,3):
 mark=marker()
 slab(43,0,.335,0,.213,.004,.026)
 rotate_parts(mark,k*.062,k*.096,-.48)
for x in (-.3,.3):
 for z in (-.3,.3):drum(48,.335,.026,.009,.8,x,z,6)
save('ttBarrier')
# One belt shoe reused for every link. Its local +Y is the outer normal.
slab(43,0,-.019,0,.089,.031,.042,.965)
slab(1,0,.012,0,.082,.008,.016,.93)
save('ttShoe')
# Road wheel rotates about the local X axle.
for m,r,b in [(43,.102,.068),(48,.091,.079),(12,.071,.084),(13,.028,.09)]:
 turned(m,0,0,0,r,r,[(-b,.025),(-b*.98,.93),(-b*.86,1),(b*.86,1),(b*.98,.93),(b,.025)],0,14)
for s in (-1,1):
 for i in range(3):
  a=i*math.tau/3
  slab(48,s*.085,.051*math.sin(a)-.007,.051*math.cos(a),.002,.013,.007)
save('ttWheel')
for player,name in enumerate(('Mint','Solar')):
 shell=41+player
 cap(43,0,.085,0,.242,.16,.318,.068,.023)
 cap(shell,0,.193,0,.238,.158,.323,.087,.032)
 cap(48,0,.33,0,.221,.033,.294,.058,.012)
 for s in (-1,1):
  # Suspension arms and headlight pods
  for z in [-.216,.216]:
   turned(12,0,.126,z,.055,.055,[(-.29,1),(.29,1)],0,10)
  slab(48,s*.145,.226,.316,.056,.066,.015)
  slab(18,s*.145,.239,.333,.04,.039,.006)
  for j in range(3):slab(43,s*.122,.21+j*.031,-.32,.058,.015,.006)
 drum(12,.36,.167,.064,.92)
 drum(48,.418,.152,.052,.99)
 save('ttBase'+name)
 # Shell, chrome visor seal, ear pivots and a roof stripe.
 w=.292 if player==0 else .277
 r=.121 if player==0 else .065
 molded(shell,0,0,0,w,.229,r,[(0,.048),(.026,.014),(.06,0),(.235,0),(.275,.011),(.301,.038),(.31,.061)],6)
 cap(48,0,.042,.171,.249,.217,.078,.061,.02)
 cap(47,0,.056,.186,.235,.19,.078,.059,.021)
 for s in (-1,1):
  for m,radius,b in [(48,.094,.031),(43,.073,.038),(27+player,.039,.046)]:
   turned(m,s*w,.143,-.024,radius,radius,[(-b,.03),(-b*.85,1),(b*.85,1),(b,.03)],0,16)
  if player:cap(shell,s*.21,.23,-.113,.034,.164,.051,.023,.012)
  else:slab(48,s*.087,.31,0,.017,.005,.147)
 if not player:
  drum(43,.303,.041,.035,.85,-.153,-.1,10)
  drum(48,.338,.012,.104,.92,-.153,-.1,8)
  turned(27,-.153,.442,-.1,.036,.036,[(-.032,.08),(-.019,.93),(.014,1),(.035,.08)],1,10)
 else:
  for j in range(3):slab(47,0,.31,-.073+j*.067,.099,.006,.014)
 for j in range(-2,3):slab(43,j*.055,.132,-.23,.012,.055,.004)
 save('ttHead'+name)
 for s in [-1,1]:
  cap(27+player,s*.096,-.048,0,.033,.098,.014,.013,.006)
 save('ttEyes'+name)

# Orbit Links. Procedural dust clouds, storm bands and ice shelves.
def orbitMap(name):
 rng=np.random.default_rng(73)
 w,h=(1152,432) if name=='orb_space' else (192,192)
 y,x=np.mgrid[:h,:w]/h-.5
 x-=(w/h-1)*.5
 def noise(n):
  a=rng.normal(size=(n,int(n*w/h))).astype('float32')
  return np.asarray(Image.fromarray(a).resize((w,h),Image.Resampling.BICUBIC))
 f=sum(noise(n)*(.67**i) for i,n in enumerate([6,13,25,50,100,200]))
 if name=='orb_space':
  band=np.exp(-abs(y+.36*x+.091*f)*6)
  rgb=[4,7,20]+(band*(1+.31*f))[:,:,None]*[44,27,86]+np.exp(-abs(y+.36*x-.1+.04*f)*18)[:,:,None]*[8,33,58]
  for i in range(1100):
   j,k=rng.integers(2,h-2),rng.integers(2,w-2)
   rgb[j,k]+=rng.uniform(60,255)
   if i%22==0:
    rgb[j-1:j+2,k]+=[69,88,120]
    rgb[j,k-1:k+2]+=[69,88,120]
 else:
  if name=='orb_gas':
   a=y+.32*x+.018*f+.05*np.sin(10*x)*np.exp(-60*(y-.05)**2)
   v=.52+.28*np.sin(47*a)+.13*np.sin(118*a)+.08*np.sin(265*a)
   rgb=[141,41,24]+v[:,:,None]*[130,179,138]
  elif name=='orb_ice':
   rgb=[12,69,146]+(.5+.26*f+.15*np.cos(30*y+f))[:,:,None]*[170,179,124]
  else:
   rgb=[66,24,124]+(.44+.28*f)[:,:,None]*[163,144,119]
   rgb[abs(f)<.14]=[255,184,114]
  rgb*=np.clip(.88-.54*(x+y),.28,1.12)[:,:,None]
  rgb+=np.hypot(x,y)[:,:,None]**9*36000
 return Image.fromarray(rgb.clip(0,255).astype('uint8'))

# Flat sky and open navigation frame in HUD units.
slab(37,0,-300,0,1201,1,451,.9992)
save('orb_space')
for side in [-1,1]:
 slab(32,side*339,-10,45,2,2,340)
 slab(32,0,-10,45+side*339,340,2,2)
 for i in range(-5,6):
  slab(23 if i else 27,side*339,-7,45+i*63,3,2,1)
  slab(23 if i else 27,i*63,-7,45+side*339,1,2,3)
save('orb_frame')
for name in ['gas','ice','rock']:
 turned(37,0,0,0,60,60,[(60*math.sin(a),math.cos(a)) for a in np.linspace(-1.567,1.567,29)],1,48)
 save('orb_'+name)
for i in range(48):
 a=math.tau*i/48
 start={m:len(parts.get(m,[])) for m in range(49)}
 slab(27 if i%4 else 31,0,0,100,6,4,9 if i%4 else 18)
 rotate_parts(start,0,0,a)
save('orb_gate')
for i in range(2):
 # Swept chrome outriggers around a tinted cockpit and twin ion turbines.
 turned(31,0,0,0,12,8,[(-31,.65),(-23,1),(9,.88),(34,.03)],0)
 turned(47,5,6,0,8,6,[(-14,.1),(-6,1),(4,.88),(16,.03)],0)
 for side in [-1,1]:
  start={m:len(parts.get(m,[])) for m in range(49)}
  slab(48,-6,0,side*16,10,3,13,.71)
  slab(27+i,-8,3,side*16,3,1,12,.84)
  rotate_parts(start,0,side*7,-side*.66)
  z=side*21
  turned(31,-16,1,z,6,6,[(-13,.77),(-10,1),(4,1),(22,.09)],0,16)
  for k in range(3):turned(7,-25+k*4,1,z,6.3,6.3,[(-1,.95),(0,1),(1,.95)],0,16)
  turned(27+i,-30,1,z,5,5,[(-7,.04),(0,1),(2,.98)],0,16)
  slab(27+i,-9,6,z,7,1,1.7)
  slab(27+i,-15,8,side*6,7,1,2)
 save('orb_ship'+str(i))
 slab(27+i,0,0,0,.51,1,1)
 slab(10 if not i else 19,0,-1,0,.52,.5,2.35)
 save('orb_trail'+str(i))

# Polar Club. The camera projects 1.25 depth units onto one screen unit.
def polarMap(name):
 from PIL import ImageDraw
 rng=np.random.default_rng(121)
 if name=='pc_sky':
  y,x=np.mgrid[0:1:420j,0:1:1120j]
  veil=.35+.14*np.cos(x*12)+.032*np.sin(x*51)
  light=np.exp(-abs(y-veil)*10)*(.75+.13*np.cos(410*x+3*y)+.11*np.sin(181*x))
  rgb=[4,14,37]+light[:,:,None]*[12,120,100]+y[:,:,None]*[27,49,80]
  for _ in range(800):rgb[rng.integers(220),rng.integers(1120)]+=rng.uniform(40,175)
  for i in range(3):
   ridge=.55+.075*i+.075*np.sin(x*24+i*8)+.04*np.sin(x*70+i)+.012*np.cos(x*201)
   rgb[y>ridge]=[13-i*4,40-i*9,68-i*11]
   rgb[(y>ridge)&(y<ridge+.016)]+=[12,19,27]
 elif name=='pc_ice':
  im=Image.new('RGB',(768,768),(162,209,229))
  draw=ImageDraw.Draw(im,'RGBA')
  for x in [69,210,587]:draw.line((x,0,x,768),(21,88,145,132),3)
  draw.line((0,384,768,384),(26,81,121,120),2)
  for r,c in [(145,'#1764ae'),(105,'#edf8fc'),(66,'#da2747'),(20,'white')]:
   draw.ellipse((587-r,384-r,587+r,384+r),fill=c)
  for i in range(2900):
   x,y=rng.integers(768,size=2)
   draw.line((x,y,x+rng.integers(-100,101),y+rng.integers(-70,71)),(255,255,255,int(rng.integers(6,52))))
  y,x=np.mgrid[:768,:768]
  rgb=np.array(im)+rng.normal(0,4,(768,768,1))+np.maximum(0,np.cos((x+.28*y)*.034))[:,:,None]**10*18
 else:
  f=rng.normal(size=(160,160))
  for n in [32,70]:
   f+=np.asarray(Image.fromarray(rng.normal(size=(n,n)).astype('float32')).resize((160,160)))
  rgb=[87,91,99]+f[:,:,None]*38
  rgb[f>2.4]=[222,215,197]
  rgb[f< -1.8]=[18,22,25]
 return Image.fromarray(rgb.clip(0,255).astype('uint8'))

slab(37,0,-401,-300,1202,1,564,.999)
save('pc_sky')
# Single transparent surface above the reflected stone instances.
corners=[(-337,0,-421.25),(-337,0,421.25),(337,0,421.25),(337,0,-421.25)]
parts[37]=[(corners[i],(0,1,0)) for i in (0,1,2,0,2,3)]
save('pc_ice')
slab(36,0,-100,-75,344,1,430,.999)
for s in [-1,1]:
 slab(48,s*342,-10,0,5,15,430)
 slab(48,0,-10,s*427,347,15,6)
 for i in range(-5,6):
  slab(27 if i%2 else 28,s*342,5,i*76,3,1,14)
  slab(27 if i%2 else 28,i*61,5,s*427,12,1,3)
save('pc_rim')
for i in range(3):
 turned(37,0,0,0,25.6,25.6,[(0,.63),(2,.84),(5,.96),(8,1),(14,1),(18,.94),(21,.76),(22,.45),(22.1,.01)],1,40)
 drum(48,8,25.8,3,.999,n=40)
 drum(7,21,16,1.5,.97,n=36)
 color=[41,42,12][i]
 drum(color,22,14,3,.87,n=36)
 if i<2:
  cap(color,-9,24,0,3.7,9,4,2,.8)
  cap(color,1,31,0,15,5,4,3,1.5)
  cap(48,9,24,0,2.5,1.5,2.5,1,.4)
  cap(48,1,35.9,0,6,.55,1.1,.6,.2)
 else:
  for k in [-1,1]:
   start={m:len(parts.get(m,[])) for m in [48]}
   slab(48,0,25,0,10,1,2)
   rotate_parts(start,0,0,k*.7854)
 save('pc_stone'+str(i))

# Alloy Exchange. Table coordinates use the same 4:3 elevation as Polar Club.
def auctionTray(x,v,w,d,accent):
 z=(v-450)*1.25
 cap(6,x,-25,z,w+8,21,d+8,24,4)
 cap(accent,x,-7,z,w,5,d,20,1)
 cap(14,x,-4,z,w-5,4,d-5,16,1)
for i in range(3):
 molded(31,0,0,0,130,66,23,[(0,4),(5,0),(44,13),(49,19)],6)
 # Embossed assay mark and purity strokes
 drum(31,49,34,1,.96,n=6)
 drum(7,50,28,1,.94,n=6)
 for j in range(i+1):
  slab(31,(j-i/2)*11,51,0,4,2,12,.87)
 for side in [-1,1]:
  for j in range(3):slab(31,side*(68+j*9),49,0,2,1.6,21-4*j)
 save('ax_bar'+str(i))
drum(13,0,39,10,.998,n=36)
drum(35,10,35,1,.996,n=36)
drum(13,11,31,1,.97,n=36)
drum(13,12,19,2,.87,n=6)
drum(35,14,10,1,.95,n=6)
save('ax_coin')
slab(24,0,-60,-45,1500,5,735)
for s in [-1,1]:
 for x in [399,413,1000,1015]:slab(32,x*s,-54,-40,2,2,690)
 for j in range(9):slab(13,406*s,-52,-560+j*130,8,1,3)
 for x in [355,925]:
  for y in [-410,380]:drum(48,-54,7,3,.92,s*x,y,12)
for side in [-1,1]:
 auctionTray(580*side,315,157,76,27 if side<0 else 28)
 auctionTray(580*side,598,157,57,32)
 auctionTray(283*side,410,76,70,13)
z=-104
for m,h,r,d in [(6,-42,169,20),(13,-22,163,6),(32,-16,160,15),(7,-1,154,3),(13,2,140,2),(14,4,136,2)]:
 drum(m,h,r,d,.994,0,z,72)
for i in range(48):
 a=math.tau*i/48
 start=marker()
 slab(13,0,3,z+148,2,2,5 if i%4==0 else 3)
 rotate_parts(start,0,z,a)
save('ax_table')

# Reef Relay. Warped interference ripples and shafts of light on the seabed.
def reefWater():
 y,x=np.mgrid[0:1:480j,-1.2:1.2:1152j]
 u=x+.034*np.sin(23*y+6*x)+.015*np.cos(47*x+9*y)
 v=y+.029*np.sin(25*x+11*y)+.012*np.cos(36*y-19*x)
 waves=np.sin(42*u)+np.sin(38*v)+np.cos(32*(u+v))
 foam=np.exp(-abs(waves)*5)
 rays=np.maximum(0,np.cos(23*(x+.48*y)+np.sin(47*x+23*y)))**5
 rgb=[2,14,38]+(1-y)[:,:,None]**2*[2,102,108]+(rays*(1-y)**2)[:,:,None]*[45,66,58]+(foam*(1-y))[:,:,None]*[8,44,51]
 return Image.fromarray(rgb.clip(0,255).astype('uint8'))
slab(37,0,-181,0,1342,1,564,.999)
save('rr_water')
for i in range(25):
 x=-294+131*(i%5)+65*(i//5%2)
 z=-216+118*(i//5)
 drum(6,-22,74,12,.98,x,z,6)
 drum(26,-10,72,6,.98,x,z,6)
 drum(21,-4,69,5,.97,x,z,6)
 drum(22,1,60,1,.97,x,z,6)
save('rr_board')
for team in range(2):
 # Each scallop rib has its own curved crest and a common hinge.
 for k in range(-5,6):
  a=k*.188
  start=marker()
  turned(37,0,0,0,8,12,[(-84+abs(k)*3,.05),(-78+abs(k)*3,.71),(-60,1),(-39,.95),(-16,.52),(0,.12)],2,12)
  rotate_parts(start,0,37,a)
 drum(27+team,3,12,8,.8,0,33,16)
 save('rr_shell'+str(team))
 drum(27+team,3,13,9,.82,n=16)
 drum(48,12,7,2,.9,n=12)
 save('rr_hint'+str(team))
def pod(m,x,y,z,w,h,d,n=10):
 turned(m,x,y,z,w,d,[(-h,.03),(-.7*h,.72),(0,1),(.7*h,.72),(h,.03)],1,n)
# Staghorn coral and rimmed tube sponges.
for i in range(3):
 m=[16,46,34][i]
 for j in range(-2,3):
  a=j*.51
  start=marker()
  h=49-abs(j)*5
  turned(m,0,0,0,6,6,[(-h,.35),(-h+3,.73),(-19,.84),(0,1)],2,8)
  pod(m,0,0,-h,4,4,4,7)
  for s in [-1,1]:
   for t in range(1,5):pod(m,s*t*2,0,-15-t*4,5-t*.38,4,5,7)
  rotate_parts(start,0,15,a)
 for x,z,r in [(-14,17,11),(7,22,12),(21,10,9)]:
  drum(m,0,r,14,.96,x,z,12)
  drum(18,14,r,2,.94,x,z,12)
  drum(6,16,r*.67,1,.96,x,z,12)
 save('rr_coral'+str(i))
for i in range(2):
 m=[34,46][i]
 for s in [-1,1]:
  pod(13,-4,0,s*14,15,3,9)
 turned(m,0,0,0,12,17,[(-37,.15),(-21,.64),(-4,.99),(14,1),(30,.54),(36,.04)],0,16)
 for x,r in [(-14,.88),(13,1.04)]:
  turned(31,x,0,0,12*r,17*r,[(-4,.96),(0,1),(4,.98)],0,16)
 for s in [-1,1]:
  pod(31,23,8,s*8,5,3,5)
  pod(6,24,11,s*8,3,2,3)
 save('rr_fish'+str(i))
 turned(m,0,0,0,5,16,[(-23,.96),(-20,1),(-4,.25),(2,.13)],0,12)
 save('rr_tail'+str(i))
pod(23,0,0,0,8,8,8)
pod(27,-3,6,-3,1.6,1.6,1.6)
save('rr_bubble')

# Arcade: one procedural luminous backdrop shared by all ten rotating models.
def arcadeMap():
 y,x=np.mgrid[0:900,0:1600]
 rgb=np.zeros((900,1600,3))+[5,10,23]
 rgb+=np.exp(-x[:,:,None]/630-y[:,:,None]/280)*[6,38,49]
 rgb+=np.exp(-(1600-x[:,:,None])/550-(900-y[:,:,None])/330)*[32,9,22]
 rgb[(x+y)%41==0]+=[3,5,7]
 hues=[[95,51,211],[198,78,21],[0,139,171],[43,91,183],[7,146,117],
       [179,48,25],[37,129,190],[189,107,12],[0,128,144],[102,49,192]]
 for i,color in enumerate(hues):
  col=np.array(color)
  cx,cy=188+306*(i%5),342+369*(i//5)
  X,Y=x[cy-155:cy+155,cx-149:cx+149]-cx,y[cy-155:cy+155,cx-149:cx+149]-cy
  tile=rgb[cy-155:cy+155,cx-149:cx+149]
  dx,dy=abs(X)-123,abs(Y)-130
  r=np.hypot(dx.clip(0),dy.clip(0))+np.minimum(np.maximum(dx,dy),0)-22
  f=np.exp(-((X/134)**2+((Y+27)/104)**2))
  field=[10,17,32]+f[:,:,None]*col*.86
  field+=np.exp(-((X+Y*.6+55)/55)**2-((Y+125)/116)**2)[:,:,None]*col*.26
  field+=np.exp(-abs(r[:,:,None])/12)*col*.15
  field[(Y>76)]*=.48
  field[abs(Y-76)<1.1]+=col*.35
  field[abs(r)<1.35]+=[31,44,54]+col*.29
  field[(Y< -148)&(abs(X)<42)]+=col+[36,50,56]
  radius=np.hypot(X/121,(Y-34)/28)
  field[radius<1]*=.55
  field+=np.exp(-abs(radius[:,:,None]-1)*21)*(col+[42,56,63])
  field+=np.exp(-abs(radius[:,:,None]-1)*5)*col*.45
  tile[r<=0]=field[r<=0]
 return Image.fromarray(rgb.clip(0,255).astype('uint8'))
corners=[(-800,-290,-450),(-800,-290,450),(800,-290,450),(800,-290,-450)]
parts[37]=[(corners[i],(0,1,0)) for i in (0,1,2,0,2,3)]
save('menu_wall')
# Compact suspension bridge with heavy cables that remain legible on a small card.
for x in [-85,85]:
 for z in [-22,22]:
  slab(35,x,-30,z,6,124,6,.9)
  slab(48,x,-30,z+6,2,124,1)
  drum(28,94,4,6,.8,x,z,10)
 slab(13,x,76,0,6,9,26)
for z in [-21,21]:
 for j in range(-8,8):
  a,b=j*10.625,(j+1)*10.625
  spanBeam(a,39+a*a*.0065,b,39+b*b*.0065,z,1.9,31,True)
  if j%2==0:spanBeam(a,0,a,39+a*a*.0065,z,1.2,31,True)
 spanBeam(-85,86,-126,0,z,2,31,True)
 spanBeam(85,86,126,0,z,2,31,True)
slab(32,0,-12,0,129,12,26)
for z in [-26,26]:slab(13,0,-8,z,129,5,1)
save('menu_bridge')
for side in [-1,1]:
 cap(43,.296*side,.015,0,.09,.232,.329,.075,.014)
 for i in range(3):
  turned(48,.296*side,.13,(i-1)*.218,.09,.09,[(-.1,.8),(-.09,1),(.09,1),(.1,.8)],0,12)
save('menu_tracks')
# Animated scope within the actual Deep Signal bezel.
for r in [17,31,44]:
 for j in range(32):radial(8,0,0,0,r,math.tau*j/32,math.pi*r/32,1.1,1)
for x,z in [(-24,4),(14,-18),(6,33)]:drum(28,1,4,2,.92,x,z,10)
save('menu_radar')
slab(27,0,0,-21,2.3,2,22)
drum(18,2,5,1,.97,n=16)
save('menu_sweep')
