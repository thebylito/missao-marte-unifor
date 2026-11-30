"""Verifica os GLBs exportados por reimportação no Blender, sem alterar as entregas."""
from pathlib import Path
import json
import struct
import bpy

ROOT = Path(__file__).resolve().parents[2]
report = {}
for name in ['nave', 'cenario', 'base', 'plataforma', 'astronauta', 'posto_aurora', 'posto_canion', 'posto_avancado']:
    path = ROOT / 'assets' / 'resgate3d' / (name + '.glb')
    data = path.read_bytes()
    size = struct.unpack_from('<I', data, 12)[0]
    doc = json.loads(data[20:20 + size])
    assert all('uri' not in b for b in doc.get('buffers', [])), name
    assert all('uri' not in b for b in doc.get('images', [])), name
    for skin in doc.get('skins', []):
        assert len(skin['joints']) <= 15
    bpy.ops.object.select_all(action='SELECT')
    bpy.ops.object.delete(use_global=False)
    for a in list(bpy.data.actions):
        bpy.data.actions.remove(a)
    bpy.ops.import_scene.gltf(filepath=str(path))
    meshes = [o for o in bpy.context.scene.objects if o.type == 'MESH']
    assert meshes, name
    anim = [a.get('name') for a in doc.get('animations', [])]
    if name == 'nave':
        assert set(anim) == {'abrir_porta', 'fechar_porta'}
        pivot = bpy.data.objects.get('rampa_pivo')
        assert pivot and pivot.animation_data
        assert len(bpy.data.actions) == 2
    if name == 'astronauta':
        assert len(anim) == 8
        assert any(o.type == 'ARMATURE' for o in bpy.context.scene.objects)
    report[name] = {'bytes': len(data), 'meshes_reimportados': len(meshes),
                    'triangulos': sum(len(p.vertices)-2 for m in meshes for p in m.data.polygons),
                    'clipes': anim, 'juntas': [len(s['joints']) for s in doc.get('skins', [])],
                    'recursos_externos': False}
(ROOT / 'docs' / 'evidencias' / 'resgate3d-v2' / 'assets-verificados.json').write_text(json.dumps(report, indent=2))
print('REIMPORTACAO_RESGATE_3D_OK', json.dumps(report), flush=True)
