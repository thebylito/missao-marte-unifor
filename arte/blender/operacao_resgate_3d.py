"""Build the rescue lander and Mars diorama, with an animated boarding ramp.
Blender --background --python arte/blender/operacao_resgate_3d.py
Game coordinates are (x, up, forward); Blender assets face -Y and stand on +Z.
"""
from pathlib import Path
import json
import math
import random
import struct
import sys
import re
import bpy
from mathutils import Vector

ROOT=Path(__file__).resolve().parents[2]
ASSETS=ROOT/'assets'/'resgate3d'
OUT=ROOT/'arte'/'entregas'/'resgate3d'
TAU=math.tau


def mat(name,color,rough=.6,metal=0,emission=0):
    m=bpy.data.materials.new(name);m.diffuse_color=(*color,1);m.use_nodes=True
    p=m.node_tree.nodes.get('Principled BSDF');p.inputs['Base Color'].default_value=(*color,1)
    p.inputs['Roughness'].default_value=rough;p.inputs['Metallic'].default_value=metal
    if emission:
        p.inputs['Emission Color'].default_value=(*color,1);p.inputs['Emission Strength'].default_value=emission
    return m


def col(name):
    c=bpy.data.collections.new(name);bpy.context.scene.collection.children.link(c);return c


def move(ob,c,name,material=None):
    for old in list(ob.users_collection):old.objects.unlink(ob)
    c.objects.link(ob);ob.name=name
    if material:ob.data.materials.append(material)
    return ob


def active(ob):
    bpy.ops.object.select_all(action='DESELECT');ob.select_set(True);bpy.context.view_layer.objects.active=ob


def cube(name,p,dims,r,m,c,parent=None):
    bpy.ops.mesh.primitive_cube_add(size=1,location=p);ob=move(bpy.context.object,c,name,m);ob.dimensions=dims
    active(ob);bpy.ops.object.transform_apply(location=False,rotation=False,scale=True)
    if r:
        bevel=ob.modifiers.new('Cantos suaves','BEVEL');bevel.width=r;bevel.segments=3
        normal=ob.modifiers.new('Normais','WEIGHTED_NORMAL');normal.keep_sharp=True
    ob.parent=parent;return ob


def sphere(name,p,size,m,c,parent=None):
    bpy.ops.mesh.primitive_uv_sphere_add(segments=24,ring_count=16,location=p)
    ob=move(bpy.context.object,c,name,m);ob.scale=size
    for f in ob.data.polygons:f.use_smooth=True
    ob.parent=parent;return ob


def cyl(name,p,r,depth,m,c,vertices=32,r2=None,parent=None):
    bpy.ops.mesh.primitive_cone_add(vertices=vertices,radius1=r,radius2=r if r2 is None else r2,depth=depth,location=p)
    ob=move(bpy.context.object,c,name,m);ob.parent=parent
    for f in ob.data.polygons:f.use_smooth=len(f.vertices)==4
    bevel=ob.modifiers.new('Borda','BEVEL');bevel.width=min(.055,r/5);bevel.segments=2
    return ob


def rod(name,a,b,r,m,c,parent=None):
    ob=cyl(name,(Vector(a)+Vector(b))/2,r,(Vector(b)-Vector(a)).length,m,c,16,parent=parent)
    ob.rotation_euler=(Vector(b)-Vector(a)).to_track_quat('Z','Y').to_euler();return ob


def ring(name,p,major,minor,m,c,parent=None):
    bpy.ops.mesh.primitive_torus_add(major_radius=major,minor_radius=minor,major_segments=48,minor_segments=8,location=p)
    ob=move(bpy.context.object,c,name,m);ob.parent=parent
    for f in ob.data.polygons:f.use_smooth=True
    return ob


def empty(name,c,p=(0,0,0)):
    ob=bpy.data.objects.new(name,None);c.objects.link(ob);ob.location=p;return ob


def mesh(name,v,f,m,c):
    me=bpy.data.meshes.new(name);me.from_pydata(v,[],f);me.update()
    ob=bpy.data.objects.new(name,me);c.objects.link(ob);me.materials.append(m);return ob


def ship():
    """Transpose the repository's original survey lander, without changing its source."""
    sys.path.insert(0,str(Path(__file__).resolve().parent))
    from nave_modelo import _parts, ship_materials, assemble
    original=ship_materials();c=COL['nave'];root=empty('nave_root',c)
    reference=empty('Geometria original / escala uniforme 0.05',c);reference.parent=root
    before=set(bpy.data.objects)
    assemble(reference,_parts(),original,55)
    originals=set(bpy.data.objects)-before
    for ob in originals:move(ob,c,ob.name)
    reference.scale=(.05,.05,.05);reference.location.z=.9
    bpy.context.view_layer.update()
    hull=next(ob for ob in originals if 'Continuous ceramic command hull' in ob.name)
    # Preserve the exact original helpers, mesh segments, bevels and materials.
    # Only the rear opening is adapted for boarding.
    active(hull)
    for mod in list(hull.modifiers):bpy.ops.object.modifier_apply(modifier=mod.name)
    # Rear boarding opening is separate from the original front service hatch.
    cutter=cube('Corte temporario / portal traseiro',(0,.62,.94),(.86,.90,1.82),.06,original['graphite'],c)
    active(cutter)
    for mod in list(cutter.modifiers):bpy.ops.object.modifier_apply(modifier=mod.name)
    band=next(ob for ob in originals if 'Cyan shoulder band' in ob.name)
    for surface in [hull,band]:
        cut=surface.modifiers.new('Abertura real para embarque','BOOLEAN');cut.operation='DIFFERENCE';cut.object=cutter
        active(surface);bpy.ops.object.modifier_apply(modifier=cut.name)
    bpy.data.objects.remove(cutter,do_unlink=True)
    cube('Portal / interior escuro',(0,.15,.94),(.84,.05,1.82),.025,original['refractory'],c,root)
    cube('Portal / soleira',(0,.61,.04),(.90,.18,.08),.02,original['graphite'],c,root)
    # Stow the boarding ramp inside the original hull, preserving its closed silhouette.
    ramp=empty('rampa_pivo',c,(0,.18,.05));ramp.parent=root
    cube('rampa',(0,0,1.05),(.84,.12,2.1),.05,original['graphite'],c,ramp)
    cube('rampa_luz',(0,-.095,1.60),(.60,.025,.04),.015,M['mint'],c,ramp)
    for sign in [-1,1]:cube('Rampa / guia '+str(sign),(sign*.37,-.075,1.05),(.025,.025,1.96),.01,M['mint'],c,ramp)
    for z in [.23,.55,.87,1.19]:cube('rampa_faixa_'+str(z),(0,.10,z),(.70,.025,.035),.01,original['metal'],c,ramp)
    poses=[(1,(0,.18,.05),0),(10,(0,.62,.05),-20),(31,(0,.62,.05),-math.degrees(math.acos(-1.15/2.1)))]
    for name,sequence in [('abrir_porta',poses),('fechar_porta',[(32-frame,loc,angle) for frame,loc,angle in reversed(poses)])]:
        act=bpy.data.actions.new(name);act.use_fake_user=True;ramp.animation_data_create();ramp.animation_data.action=act
        for frame,location,degrees in sequence:
            ramp.location=location;ramp.rotation_euler=(math.radians(degrees),0,0)
            ramp.keyframe_insert('rotation_euler',frame=frame);ramp.keyframe_insert('location',frame=frame)
        track=ramp.animation_data.nla_tracks.new();track.name=name;track.strips.new(name,1,act);track.mute=True
    ramp.animation_data.action=None;ramp.location=(0,.18,.05);ramp.rotation_euler=(0,0,0)
    # Flame node names are consumed by the renderer. The original bell remains open.
    cyl('exhaust_outer',(0,0,-.97),.18,.90,M['flame'],c,r2=.47,parent=root)
    cyl('exhaust_inner',(0,0,-.76),.09,.49,M['flame_core'],c,r2=.29,parent=root)
    root['source_identity']='arte/blender/nave_modelo.py::_parts'
    root['source_coordinate_transform']='(x,y,z)*.05 + (0,0,.9)'
    return root


def text_label(name,body,p,size,m,c,rotation=(-math.pi/2,0,0),parent=None):
    cu=bpy.data.curves.new(name,'FONT');cu.body=body;cu.size=size;cu.extrude=0;cu.resolution_u=2;cu.align_x='CENTER'
    ob=bpy.data.objects.new(name,cu);c.objects.link(ob);ob.location=p;ob.rotation_euler=rotation;cu.materials.append(m);ob.parent=parent
    return ob


def rock(c,x,z,r,h,index):
    # Varied mesas, ridges and fractured outcrops remain inside gameplay cylinders.
    rng=random.Random(index+705);v=[];f=[];n=11
    profiles=[[(0,.96),(.12,1),(.32,.95),(.37,.98),(.72,.85),(.77,.88),(.96,.68)],
              [(0,.88),(.12,.98),(.35,.78),(.40,.81),(.65,.52),(.71,.54),(.97,.20)],
              [(0,.96),(.12,.99),(.34,1),(.40,.94),(.64,.90),(.70,.72),(.87,.43)]]
    profile=profiles[index%3]
    aspect=[.92,.61,.80,.47][index%4];angles=[TAU*k/n+rng.uniform(-.08,.08) for k in range(n)]
    edges=[rng.uniform(.82,1.0) for _ in range(n)]
    for j,(height,scale) in enumerate(profile):
        for k,a in enumerate(angles):
            rr=r*scale*edges[k]
            xx=rr*math.cos(a)+(height*.18*r if index%3==1 else 0);yy=rr*math.sin(a)*aspect
            summit=(.94+.06*math.sin(a*2+index)) if j==len(profile)-1 else 1
            v.append((x+xx,-z+yy,max(-.07,h*height*summit)))
    for j in range(len(profile)-1):
        for k in range(n):f.append((j*n+k,j*n+(k+1)%n,(j+1)*n+(k+1)%n,(j+1)*n+k))
    top=len(v);v.append((x+(h*0+.18*r if index%3==1 else 0),-z,h))
    for k in range(n):f.append(((len(profile)-1)*n+k,(len(profile)-1)*n+(k+1)%n,top))
    ob=mesh('Estratos / afloramento %02d'%index,v,f,M['rock'+str(index%3)],c)
    ob.data.materials.append(M['strata']);ob.data.materials.append(M['rock_shadow'])
    for face in ob.data.polygons:
        band=face.index//n
        if band in [1,4]:face.material_index=1
        elif face.index%7==0:face.material_index=2
    bevel=ob.modifiers.new('Erosao das bordas','BEVEL');bevel.width=.12;bevel.segments=1


def terrain():
    c=COL['cenario'];rng=random.Random(71);v=[];f=[];w=50;d=60
    pads=[(0,0),(-18,30),(20,62),(-14,96)]
    for j in range(d+1):
        for i in range(w+1):
            x=-75+i*3;z=-45+j*3
            attenuation=min(1,min(max(0,math.hypot(x-a,z-b)-9)/9 for a,b in pads))
            height=-.05+attenuation*(.16*math.sin(x*.14)*math.cos(z*.105)+.08*math.sin((x+z)*.19))
            v.append((x,-z,height))
    for j in range(d):
        for i in range(w):
            a=j*(w+1)+i;f.append((a,a+w+1,a+w+2,a+1))
    ob=mesh('Planicie de poeira ondulada',v,f,M['sand'],c)
    # Explicit PBR colour survives GLB export and runtime shaders without COLOR_0.
    # The smooth height field supplies subtle shading without a checkerboard.
    for face in ob.data.polygons:face.use_smooth=True
    for i,r in enumerate(ROCKS):rock(c,*r,i)
    for i in range(14):
        a=TAU*i/14;x=math.cos(a)*93;z=50+math.sin(a)*111
        rock(c,x,z,12+rng.random()*13,10+rng.random()*15,100+i)
    for i,z in enumerate(range(5,100,6)):
        x=math.sin(z*.07)*4
        cube('Baliza rasa %02d'%i,(x,-z,.10),(.30,.65,.20),.04,M['amber'],c)
    # Geological overpass. Free passage x[-8,8], z[39,47], ceiling 12.5m; outer width x[-11,11].
    cube('Arco / bancada superior',(0,-43,14.25),(22,8,3.5),.5,M['rock1'],c)
    for height in [13.15,15.5]:cube('Arco / estrato horizontal '+str(height),(0,-43,height),(21.7,8.0,.16),.07,M['strata'],c)
    for s in [-1,1]:
        cube('Arco / pilar '+str(s),(s*9.5,-43,6.25),(3,8,12.5),.35,M['rock0'],c)
        for height in [3.6,7.9,11.6,14.9]:
            cube('Arco / veio '+str((s,height)),(s*9.5,-43,height),(2.98,8.0,.20),.06,M['strata'],c)
    for xx in [-5,5]:
        cube('Arco / refletor '+str(xx),(xx,-39.04,12.8),(1.2,.08,.20),.035,M['amber'],c)


def station(c,kind):
    s=-1 if kind!='canion' else 1;x=s*10;y=-7
    cube('Sapatas do posto',(x,y,.04),(5,5,.15),.10,M['pad'],c)
    if kind=='aurora':
        cube('Telemetria / unidade de reparo',(x,y,1.1),(3.6,2.7,2.2),.22,M['ceramic'],c)
        cube('Telemetria / painel',(x,y+1.40,1.35),(2.8,.06,.65),.08,M['glass'],c)
        rod('Telemetria / torre',(x,y,2.2),(x,y,7),.14,M['metal'],c)
        for dx in [-1.25,1.25]:rod('Telemetria / estai',(x+dx,y,2.2),(x,y,5.4),.055,M['navy'],c)
        dish=sphere('Telemetria / antena',(x,y,6.6),(1.65,.33,1.65),M['ceramic'],c);dish.rotation_euler.x=.40
        sphere('Telemetria / receptor',(x,y+.55,6.6),(.22,.22,.22),M['amber'],c)
        cube('Telemetria / caixa aberta',(x+2.7,y+.2,.45),(1,.85,.9),.08,M['amber'],c)
        title='AURORA / 01'
    elif kind=='canion':
        cube('Energia / acumulador',(x,y,1.15),(2.5,2.9,2.3),.20,M['ceramic'],c)
        for dx,tilt in [(-2.8,-.20),(2.7,.62)]:
            rod('Energia / suporte',(x+dx,y,.2),(x+dx,y,2.6),.12,M['metal'],c)
            panel=cube('Energia / painel solar avariado',(x+dx,y,2.6),(3.6,3.7,.15),.06,M['navy'],c);panel.rotation_euler.y=tilt
            # Cells live on panel local coordinates, preserving their broken tilt.
            for a in [-1.15,0,1.15]:
                cells=cube('Energia / celulas',(a,0,.10),(.98,3.42,.04),.025,M['solar'],c,parent=panel)
            rod('Energia / fio',(x+dx,y,1),(x,y,1),.035,M['dark'],c)
        title='CANION / 02'
    else:
        cube('Abrigo / capsula',(x,y,1.55),(5.0,4.5,3.1),.65,M['ceramic'],c)
        cube('Abrigo / faixa',(x,y+2.27,2.2),(4.0,.08,.35),.06,M['amber'],c)
        cube('Abrigo / porta',(x,y+2.32,.96),(1.3,.10,1.9),.12,M['navy'],c)
        cube('Abrigo / janela',(x-1.55,y+2.30,1.5),(.85,.08,.65),.12,M['glass'],c)
        rod('Abrigo / mastro',(x+2,y,2.9),(x+2,y,5),.06,M['metal'],c)
        sphere('Abrigo / sinal',(x+2,y,5),(.18,.18,.18),M['mint'],c)
        title='REFUGIO / 03'
    cube('Posto / placa',(x,y+1.95,2.8),(4,.10,.58),.04,M['navy'],c)
    text_label('Posto / identificacao',title,(x,y+2.02,2.68),.32,M['ceramic'],c)
    for xx in [-.6,.6]:
        cube('Posto / marcador',(s*7.1,y+xx,.11),(.35,.24,.22),.02,M['mint'],c)


def pad(c,base=False):
    r=8 if base else 6
    cyl('plataforma_corpo',(0,0,-.24),r,.48,M['navy'],c,64)
    cyl('plataforma_piso',(0,0,-.005),r-.30,.04,M['pad'],c,64)
    ring('anel_pouso',(0,0,.045),r-.65,.065,M['mint'] if base else M['cyan'],c)
    ring('anel_interno',(0,0,.044),r*.45,.033,M['ceramic'],c)
    for s in [-1,1]:
        cube('marca_pouso_'+str(s),(s*1.35,0,.05),(.16,2.8,.025),0,M['ceramic'],c)
    cube('marca_central',(0,0,.05),(2.75,.16,.026),0,M['ceramic'],c)
    for i in range(6):
        a=TAU*i/6;x=(r-.25)*math.cos(a);y=(r-.25)*math.sin(a)
        cyl('luz_borda_'+str(i),(x,y,.17),.11,.20,M['amber'],c,12)
        cyl('pilar_'+str(i),(x*.84,y*.84,-5),.24,10,M['metal'],c,12)
    if base:
        cube('habitat',(-11,5,1.5),(7,5,3),.5,M['ceramic'],c)
        cube('habitat_faixa',(-11,2.44,1.8),(5.8,.10,.62),.12,M['glass'],c)
        cube('habitat_porta',(-11,2.40,.70),(1.2,.10,1.6),.08,M['navy'],c)
        for x in [-14,-8]:cyl('base_suporte'+str(x),(x,5,-.5),.22,1,M['metal'],c,12)
        rod('antena_mastro',(-11,5,3),(-11,5,6.7),.10,M['metal'],c)
        sphere('antena_radar',(-11,5,6.5),(1.1,.35,1.1),M['navy'],c).rotation_euler[0]=.5
        cube('faixa_refugio',(-11,2.35,2.65),(5.6,.04,.10),.02,M['mint'],c)
        text_label('Base / identificacao','RESGATE / BASE',(-11,2.30,2.15),.43,M['ceramic'],c)
        cube('Hangar / corpo',(-13,-5,2.4),(8,6,4.8),.65,M['navy'],c)
        cube('Hangar / cobertura',(-13,-5,4.8),(8.7,6.5,.35),.15,M['ceramic'],c)
        cube('Hangar / portao',(-13,-1.94,1.7),(6,.08,3.4),.08,M['metal'],c)
        for xx in [-15.2,-13,-10.8]:cube('Hangar / painel', (xx,-1.86,1.8),(1.8,.05,2.9),.06,M['navy'],c)
        cube('Hangar / linha luminosa',(-13,-1.78,3.8),(6.6,.045,.12),.03,M['mint'],c)
        text_label('Hangar / nome','SAR / 07',(-13,-1.72,4.13),.46,M['ceramic'],c,rotation=(math.pi/2,0,math.pi))
        for xx in [-6.8,6.8]:
            rod('Base / baliza',(xx,3,0),(xx,3,1.7),.06,M['metal'],c)
            sphere('Base / farol',(xx,3,1.75),(.12,.12,.16),M['mint'],c)



def export(c,name,animations=False):
    bpy.ops.object.select_all(action='DESELECT')
    temps=[]
    if animations:
        for ob in c.objects:ob.select_set(True)
    else:
        # Bake evaluated meshes into one draw mesh per material. Originals retain modifiers.
        deps=bpy.context.evaluated_depsgraph_get();groups={}
        for ob in c.objects:
            if ob.type not in {'MESH','FONT','CURVE'}:continue
            evaluated=ob.evaluated_get(deps);me=evaluated.to_mesh()
            for face in me.polygons:
                material=me.materials[face.material_index] if me.materials else M['navy']
                verts,faces=groups.setdefault(material,([],[]));base=len(verts)
                verts.extend(tuple(ob.matrix_world @ me.vertices[k].co) for k in face.vertices)
                faces.append(tuple(base+j for j in range(len(face.vertices))))
            evaluated.to_mesh_clear()
        for material,(verts,faces) in groups.items():
            ob=mesh(name[:-4]+' / '+material.name,verts,faces,material,COL['export']);ob.select_set(True);temps.append(ob)
    bpy.ops.export_scene.gltf(filepath=str(ASSETS/name),export_format='GLB',use_selection=True,
        export_animations=animations,export_animation_mode='ACTIONS',export_anim_slide_to_zero=True,
        export_yup=True,export_apply=True,export_extras=True,export_cameras=False,export_lights=False)
    for ob in temps:bpy.data.objects.remove(ob,do_unlink=True)


def aim(ob,point):ob.rotation_euler=(Vector(point)-ob.location).to_track_quat('-Z','Y').to_euler()


def verify_exports():
    report={}
    for filename in ['nave.glb','cenario.glb','base.glb','plataforma.glb','posto_aurora.glb','posto_canion.glb','posto_avancado.glb']:
        before=set(bpy.data.objects);bpy.ops.import_scene.gltf(filepath=str(ASSETS/filename))
        imported=set(bpy.data.objects)-before;triangles=0;points=[]
        for ob in imported:
            if ob.type=='MESH':
                ob.data.calc_loop_triangles();triangles+=len(ob.data.loop_triangles)
                points.extend(ob.matrix_world @ Vector(v) for v in ob.bound_box)
        report[filename]={'triangles':triangles,'mesh_objects':sum(ob.type=='MESH' for ob in imported),
            'bounds_min':[round(min(p[i] for p in points),3) for i in range(3)],
            'bounds_max':[round(max(p[i] for p in points),3) for i in range(3)]}
        for ob in imported:bpy.data.objects.remove(ob,do_unlink=True)
    # Check the actual GLB, not only the material still present in the source scene.
    data=(ASSETS/'cenario.glb').read_bytes();length,_=struct.unpack_from('<II',data,12)
    gltf=json.loads(data[20:20+length]);ground_index=next(i for i,m in enumerate(gltf['materials']) if m['name']=='Marte areia')
    factor=gltf['materials'][ground_index]['pbrMetallicRoughness'].get('baseColorFactor')
    assert factor and all(abs(a-b)<1e-5 for a,b in zip(factor,[.29,.125,.074,1])), 'Ground must export explicit ochre PBR factor'
    ground_mesh=next(m for m in gltf['meshes'] if m['name']=='cenario / Marte areia')
    assert all(p['material']==ground_index for p in ground_mesh['primitives']), 'Ground material binding lost during batching'
    print('GROUND_GLB_VERIFIED '+json.dumps({'material_index':ground_index,'baseColorFactor':factor,'mesh':ground_mesh['name']}),flush=True)
    print('REIMPORT_VERIFIED '+json.dumps(report),flush=True)
    return report


def render():
    sc=bpy.context.scene;sc.render.engine='CYCLES';sc.cycles.device='CPU';sc.cycles.samples=24
    sc.cycles.use_denoising=True;sc.render.resolution_x=1440;sc.render.resolution_y=1080;sc.render.resolution_percentage=100
    sc.world.use_nodes=True;sc.world.node_tree.nodes['Background'].inputs['Color'].default_value=(.22,.27,.38,1)
    sc.world.node_tree.nodes['Background'].inputs['Strength'].default_value=.45
    sc.view_settings.view_transform='AgX'
    studio=COL['studio']
    bpy.ops.object.light_add(type='SUN',location=(-20,-10,30));sun=move(bpy.context.object,studio,'Sol');sun.data.energy=3
    sun.rotation_euler=(.45,-.4,-.5);sun.data.angle=.10
    bpy.ops.object.light_add(type='AREA',location=(0,-8,12));fill=move(bpy.context.object,studio,'Preenchimento');fill.data.energy=1500;fill.data.shape='DISK';fill.data.size=12;aim(fill,(0,0,0))
    bpy.ops.object.camera_add(location=(8,-11,6));camera=move(bpy.context.object,studio,'Camera');camera.data.type='ORTHO';camera.data.ortho_scale=9.2;aim(camera,(0,0,.8));sc.camera=camera
    for name,c in COL.items():c.hide_render=name not in ['nave','studio']
    sc.render.filepath=str(OUT/'nave.png');bpy.ops.render.render(write_still=True)
    ramp=bpy.data.objects['rampa_pivo'];ramp.location=(0,.62,.05);ramp.rotation_euler.x=-math.acos(-1.15/2.1)
    camera.location=(8,11,6);camera.data.ortho_scale=10;aim(camera,(0,.6,.5))
    sc.render.filepath=str(OUT/'nave_rampa.png');bpy.ops.render.render(write_still=True);ramp.rotation_euler.x=0;ramp.location=(0,.18,.05)
    # An assembled, presentation-only diorama never contaminates game exports.
    show=COL['showcase'];show.hide_render=False;COL['nave'].hide_render=True
    def instance(source,offset):
        for ob in COL[source].objects:
            if source=='nave' and ob.name.startswith('exhaust'):continue
            copy=ob.copy();copy.data=ob.data;copy.parent=None;copy.matrix_world=ob.matrix_world.copy()
            copy.location+=Vector(offset);show.objects.link(copy)
    instance('cenario',(0,0,0));instance('base',(0,0,0))
    for name,x,z,height in [('posto_aurora',-18,30,2.5),('posto_canion',20,62,5),('posto_avancado',-14,96,8)]:
        instance('plataforma',(x,-z,height));instance(name,(x,-z,height))
    instance('nave',(-18,-30,3.6))
    astronaut=ASSETS/'astronauta.glb'
    if astronaut.exists():
        before=set(bpy.data.objects);bpy.ops.import_scene.gltf(filepath=str(astronaut))
        imported=set(bpy.data.objects)-before
        for ob in imported:
            move(ob,show,'Tripulacao / '+ob.name)
        roots=[ob for ob in imported if ob.parent not in imported]
        for ob in roots:ob.location+=Vector((-14.1,-28,2.5))
        for ob in imported:
            if ob.animation_data:ob.animation_data_clear()
    camera.location=(114,78,113);camera.data.ortho_scale=173;aim(camera,(0,-47,7))
    sc.render.filepath=str(OUT/'cenario.png');bpy.ops.render.render(write_still=True)
    # Low approach emphasizes the passable arch, lander and station silhouette.
    camera.location=(49,17,43);camera.data.ortho_scale=80;aim(camera,(-4,-40,6))
    sc.render.filepath=str(OUT/'hero_resgate.png');bpy.ops.render.render(write_still=True)
    camera.location=(33,-96,28);camera.data.ortho_scale=49;aim(camera,(17,-64,6))
    sc.render.filepath=str(OUT/'posto_canion.png');bpy.ops.render.render(write_still=True)
    camera.location=(114,78,113);camera.data.ortho_scale=173;aim(camera,(0,-47,7))
    for name,c in COL.items():
        c.hide_render=name not in ['showcase','studio'];c.hide_viewport=name not in ['showcase','studio']


def render_glb_validation():
    """Render the exported payload, so source-only materials cannot hide export regressions."""
    sc=bpy.context.scene
    bpy.context.preferences.filepaths.save_version=0
    for c in sc.collection.children:c.hide_render=c.name!='studio'
    validation=col('Validacao visual dos GLBs');validation.hide_render=False
    placements=[('cenario',(0,0,0)),('base',(0,0,0)),('nave',(-18,-30,3.6))]
    for name,x,z,h in [('posto_aurora',-18,30,2.5),('posto_canion',20,62,5),('posto_avancado',-14,96,8)]:
        placements.extend([('plataforma',(x,-z,h)),(name,(x,-z,h))])
    for name,offset in placements:
        before=set(bpy.data.objects);bpy.ops.import_scene.gltf(filepath=str(ASSETS/(name+'.glb')))
        imported=set(bpy.data.objects)-before
        roots=[ob for ob in imported if ob.parent not in imported]
        for ob in imported:
            move(ob,validation,'GLB / '+ob.name)
            if ob.name.startswith('GLB / exhaust'):ob.hide_render=True
        for ob in roots:ob.location+=Vector(offset)
    camera=sc.camera;camera.location=(114,78,113);camera.data.ortho_scale=173;aim(camera,(0,-47,7))
    sc.render.filepath=str(OUT/'glb_reimport.png');bpy.ops.render.render(write_still=True)
    validation.hide_render=True;validation.hide_viewport=True
    bpy.data.collections['showcase'].hide_render=False


def main():
    global M,COL,ROCKS
    ASSETS.mkdir(parents=True,exist_ok=True);OUT.mkdir(parents=True,exist_ok=True)
    bpy.ops.object.select_all(action='SELECT');bpy.ops.object.delete(use_global=False)
    COL={name:col(name) for name in ['nave','cenario','base','plataforma','posto_aurora','posto_canion','posto_avancado','studio','export','showcase']}
    M={'ceramic':mat('Cerâmica clara',(.82,.83,.78),.36), 'navy':mat('Azul espacial',(.025,.05,.095),.43),
       'dark':mat('Borracha e interior',(.009,.015,.023),.8), 'metal':mat('Titânio',(.22,.27,.30),.32,.6),
       'glass':mat('Cabine ciano',(.025,.27,.34),.16,.22), 'cyan':mat('Sinal ciano',(.05,.52,.72),.3,emission=1.2),
       'mint':mat('Sinal de resgate',(.20,.8,.48),.4,emission=1), 'amber':mat('Âmbar',(.95,.3,.025),.42,emission=.7),
       'sand':mat('Marte areia',(.29,.125,.074),.94), 'sand_light':mat('Marte areia clara',(.32,.135,.075)),
       'sand_dark':mat('Marte areia escura',(.23,.085,.055)), 'pad':mat('Piso da plataforma',(.16,.20,.22),.84),
       'rock0':mat('Rocha ferrugem',(.30,.12,.073),.95),'rock1':mat('Rocha ocre',(.39,.17,.085),.95),
       'rock2':mat('Rocha basalto',(.20,.085,.061),.95),
       'strata':mat('Sedimento claro',(.48,.25,.15),.96), 'rock_shadow':mat('Estratos escuros',(.24,.105,.063),.97),
       'solar':mat('Celulas fotovoltaicas',(.025,.13,.23),.25,.55), 'warm_light':mat('Farois',(.88,.83,.56),.25,emission=2),
       'flame':mat('Propulsão laranja',(.9,.13,.01),.6,emission=2),
       'flame_core':mat('Propulsão núcleo',(.8,.52,.12),.5,emission=3)}
    ROCKS=[(-38,15,7,12),(-8,18,5,11),(13,22,6,13),(36,44,8,17),(-25,48,7,13),(-5,59,6,15),(2,81,7,18),(-36,86,8,15),(30,94,10,20),(-45,116,10,18)]
    ship();terrain();pad(COL['base'],True);pad(COL['plataforma'])
    for kind,key in [('aurora','posto_aurora'),('canion','posto_canion'),('avancado','posto_avancado')]:station(COL[key],kind)
    bpy.context.scene.unit_settings.system='METRIC';bpy.context.scene.render.fps=30
    export(COL['nave'],'nave.glb',True);export(COL['cenario'],'cenario.glb')
    export(COL['base'],'base.glb');export(COL['plataforma'],'plataforma.glb')
    for key in ['posto_aurora','posto_canion','posto_avancado']:export(COL[key],key+'.glb')
    meta={'units':'meters','up':'Y','ship_forward':'+Z','ship_feet_offset':1.1,'ship_ramp_node':'rampa_pivo',
          'animations':['abrir_porta','fechar_porta'],'rocks':ROCKS,'verified_reimport':verify_exports(),
          'stations':{'posto_aurora':[-18,2.5,30],'posto_canion':[20,5,62],'posto_avancado':[-14,8,96]},
          'underpass':{'x':[-11,11],'z':[39,47],'ceiling':12.5,'top':16,'clear_x':[-8,8]},
          'station_clear_landing_radius':6,'source':'arte/blender/operacao_resgate_3d.py'}
    (ASSETS/'modelos.json').write_text(json.dumps(meta,indent=2))
    render();render_glb_validation();bpy.context.preferences.filepaths.save_version=0
    note=bpy.data.texts.new('LEIA-ME');note.write('Objetos autorais para Operação Resgate 3D. Unidades em metros. Frente -Y, cima +Z no Blender. Exportação GLB: frente +Z, cima +Y. Nave com pés a -1,1 m da origem. Rampa: abrir_porta e fechar_porta. Cada coleção é exportada separadamente; studio não pertence aos assets.\n')
    bpy.ops.file.pack_all()
    bpy.ops.wm.save_as_mainfile(filepath=str(OUT/'operacao_resgate_3d.blend'))
    print('ASSETS_RESGATE_3D_OK',flush=True)


def rebuild_ship_only():
    global COL,M
    bpy.ops.wm.open_mainfile(filepath=str(OUT/'operacao_resgate_3d.blend'))
    COL={name:bpy.data.collections[name] for name in ['nave','cenario','base','plataforma','posto_aurora','posto_canion','posto_avancado','studio','export','showcase']}
    old=set(COL['nave'].objects);data={ob.data for ob in old if ob.data}
    for ob in list(bpy.data.objects):
        if ob in old or ob.data in data or ob.name.startswith('nave_root'):bpy.data.objects.remove(ob,do_unlink=True)
    for c in list(bpy.data.collections):
        if c.name.startswith(('Validacao visual dos GLBs','Comparacao / original e GLB')):
            for ob in list(c.objects):bpy.data.objects.remove(ob,do_unlink=True)
            bpy.data.collections.remove(c)
    for action in list(bpy.data.actions):
        if action.name.startswith(('abrir_porta','fechar_porta')):bpy.data.actions.remove(action)
    for c in COL.values():c.hide_viewport=False
    M={'mint':bpy.data.materials.get('Sinal de resgate'),'flame':bpy.data.materials.get('Propulsão laranja'),
       'flame_core':bpy.data.materials.get('Propulsão núcleo')}
    ship();bpy.context.view_layer.update();export(COL['nave'],'nave.glb',True)
    # Inspect the exported object, then keep the editable original collection.
    before=set(bpy.data.objects);bpy.ops.import_scene.gltf(filepath=str(ASSETS/'nave.glb'))
    imported=set(bpy.data.objects)-before;triangles=0
    for ob in imported:
        if ob.type=='MESH':ob.data.calc_loop_triangles();triangles+=len(ob.data.loop_triangles)
    for ob in imported:bpy.data.objects.remove(ob,do_unlink=True)
    print('NAVE_ORIGINAL_REIMPORTADA',triangles,flush=True)
    sc=bpy.context.scene;camera=sc.camera;sc.render.resolution_x=1440;sc.render.resolution_y=1080
    for name,c in COL.items():c.hide_render=name not in ['nave','studio']
    for ob in COL['nave'].objects:
        if ob.name.startswith('exhaust'):ob.hide_render=True
    camera.location=(7,-10,4.8);camera.data.ortho_scale=6.2;aim(camera,(0,0,1.05))
    sc.render.filepath=str(OUT/'nave.png');bpy.ops.render.render(write_still=True)
    ramp=bpy.data.objects['rampa_pivo'];ramp.location=(0,.62,.05);ramp.rotation_euler.x=-math.acos(-1.15/2.1)
    camera.location=(7,10,3.6);camera.data.ortho_scale=6.7;aim(camera,(0,.4,.9))
    sc.render.filepath=str(OUT/'nave_rampa.png');bpy.ops.render.render(write_still=True)
    camera.location=(9,-.8,2.9);camera.data.ortho_scale=6.2;aim(camera,(0,0,1.05))
    sc.render.filepath=str(OUT/'nave_perfil.png');bpy.ops.render.render(write_still=True)
    ramp.rotation_euler.x=0;ramp.location=(0,.18,.05);bpy.context.view_layer.update()
    # A front-on proof pairs the unmodified original source with the exported GLB.
    comparison=col('Comparacao / original e GLB');COL['nave'].hide_render=True
    from nave_modelo import build_ship
    before=set(bpy.data.objects);reference=build_ship();original_objects=set(bpy.data.objects)-before
    for ob in original_objects:move(ob,comparison,'Referencia / '+ob.name)
    reference.scale=(.05,.05,.05);reference.location=(-2.05,0,.9)
    before=set(bpy.data.objects);bpy.ops.import_scene.gltf(filepath=str(ASSETS/'nave.glb'))
    imported=set(bpy.data.objects)-before
    roots=[ob for ob in imported if ob.parent not in imported]
    for ob in imported:
        if ob.name.startswith('exhaust'):ob.hide_render=True
        move(ob,comparison,'Comparado / '+ob.name)
    for ob in roots:ob.location.x+=2.05
    text_label('Legenda original','ORIGINAL',(-2.05,0,-1.52),.20,M['mint'],comparison,rotation=(math.pi/2,0,0))
    text_label('Legenda replica','GLB / MESMA NAVE',(2.05,0,-1.52),.20,M['mint'],comparison,rotation=(math.pi/2,0,0))
    camera.location=(0,-15,1);camera.data.ortho_scale=8.0;aim(camera,(0,0,1))
    sc.render.filepath=str(OUT/'nave_original_comparacao.png');bpy.ops.render.render(write_still=True)
    comparison.hide_render=True;comparison.hide_viewport=True
    for ob in COL['nave'].objects:
        if ob.name.startswith('exhaust'):continue
        copy=ob.copy();copy.data=ob.data;copy.parent=None;copy.matrix_world=ob.matrix_world.copy();copy.location+=Vector((-18,-30,3.6));COL['showcase'].objects.link(copy)
    for name,c in COL.items():c.hide_render=name not in ['showcase','studio']
    camera.location=(49,17,43);camera.data.ortho_scale=80;aim(camera,(-4,-40,6))
    sc.render.filepath=str(OUT/'hero_resgate.png');bpy.ops.render.render(write_still=True)
    for name,c in COL.items():c.hide_viewport=name not in ['showcase','studio']
    bpy.context.preferences.filepaths.save_version=0;bpy.ops.file.pack_all()
    bpy.ops.wm.save_as_mainfile(filepath=str(OUT/'operacao_resgate_3d.blend'))
    print('NAVE_IDENTIDADE_ORIGINAL_OK',flush=True)


if __name__=='__main__':
    if '--ship-only' in sys.argv:rebuild_ship_only()
    else:main()
