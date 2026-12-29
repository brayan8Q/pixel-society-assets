# Abre los vanos de las puertas en una pieza de Meshy: corta la malla con planos (bordes rectos) y quita lo que tapa.
#   blender -b -P vanos.py -- entrada.glb salida.glb ancho|alto metros x0,x1,z0,z1,d0,d1 [otro vano …]     (metros; x desde la izquierda, z desde el piso, d desde el frente)
import bpy, bmesh, sys, time
from mathutils import Vector


def vanos(malla, k, lo, H):
    b = bmesh.new(); b.from_mesh(malla); quitadas = 0
    for x0, x1, z0, z1, d0, d1 in H:
        A = Vector((lo[0] + x0 / k, lo[1] + d0 / k, lo[2] + z0 / k)); B = Vector((lo[0] + x1 / k, lo[1] + d1 / k, lo[2] + z1 / k))
        def toca(f): return all(max(v.co[i] for v in f.verts) > A[i] and min(v.co[i] for v in f.verts) < B[i] for i in range(3))
        for i in range(3):
            for p, s in ((A, 1), (B, -1)):
                if i == 1 and s == -1: continue
                F = [f for f in b.faces if toca(f)]; n = Vector((0, 0, 0)); n[i] = 1.
                bmesh.ops.bisect_plane(b, geom=list({v for f in F for v in f.verts}) + list({e for f in F for e in f.edges}) + F, dist=1e-6, plane_co=p, plane_no=n)
        D = [f for f in b.faces if all(A[i] - 1e-5 < f.calc_center_median()[i] < B[i] + 1e-5 for i in range(3))]; quitadas += len(D); bmesh.ops.delete(b, geom=D, context='FACES')
    b.to_mesh(malla); b.free(); return quitadas


if __name__ == '__main__':
    a = sys.argv[sys.argv.index('--') + 1:]; t = time.time(); bpy.ops.wm.read_factory_settings(use_empty=True); bpy.ops.import_scene.gltf(filepath=a[0]); M = [o for o in bpy.data.objects if o.type == 'MESH']
    for o in M: w = o.matrix_world.copy(); o.parent = None; o.data.transform(w); o.matrix_world.identity()
    P = [v.co for o in M for v in o.data.vertices]; lo = [min(p[i] for p in P) for i in range(3)]; hi = [max(p[i] for p in P) for i in range(3)]
    k = float(a[3]) / (hi[0] - lo[0] if a[2] == 'ancho' else hi[2] - lo[2]); H = [tuple(map(float, h.split(','))) for h in a[4:]]
    for o in M: print('VANOS', a[0].split('/')[-1], 'caras quitadas', vanos(o.data, k, lo, H), 'quedan', len(o.data.polygons))
    for o in bpy.data.objects:
        if o not in M: bpy.data.objects.remove(o)
    bpy.ops.export_scene.gltf(filepath=a[1], export_format='GLB', export_image_format='AUTO'); print('LISTO', a[1].split('/')[-1], round(time.time() - t), 's')
