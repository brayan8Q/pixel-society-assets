# Corre DENTRO del editor de Unreal, después de cuadra.py:   ue_py piezas 900 < piezas.py
# Importa cada pieza grande (GLB de Meshy en /project/ue/in/piezas/<archivo>.glb) y la coloca a la medida real que trae cuadra.json ("piezas").
# Sin Nanite: en este equipo (Vulkan) se dibujaba su malla de respaldo, muy reducida, y las fachadas salían torcidas.
import json, os, time, unreal

SRC, DAT, DEST, NIVEL = '/project/ue/in/piezas', '/project/ue/in/cuadra.json', '/Game/Vegas/Piezas', '/Game/Vegas/Cuadra3'
SOLO = []            # nombres de archivo por importar; vacío = los que falten

MEL = unreal.MaterialEditingLibrary; EAL = unreal.EditorAssetLibrary
eas = unreal.get_editor_subsystem(unreal.EditorActorSubsystem); les = unreal.get_editor_subsystem(unreal.LevelEditorSubsystem); sms = unreal.get_editor_subsystem(unreal.StaticMeshEditorSubsystem)
ar = unreal.AssetRegistryHelpers.get_asset_registry(); D = json.load(open(DAT)); J = D['piezas']; MU = D.get('muebles', {})


def de(carpeta, clase): return [a.get_asset() for a in ar.get_assets_by_path(carpeta, recursive=True) if str(a.asset_class_path.asset_name) == clase]


def sin_nanite_al_importar():
    for ruta in ('/Interchange/Pipelines/DefaultGLTFAssetsPipeline', '/Interchange/Pipelines/DefaultAssetsPipeline'):
        try: unreal.load_asset(ruta).get_editor_property('mesh_pipeline').set_editor_property('build_nanite', False); print('importador sin Nanite', ruta)
        except Exception as e: print('  importador', ruta, str(e)[:90])


def sonidos():
    for f in ('giro', 'freno', 'premio'):
        r = f'{SRC}/{f}.wav'
        if os.path.exists(r) and not EAL.does_asset_exist(f'/Game/Vegas/Sonidos/{f}'):
            t = unreal.AssetImportTask(); t.filename = r; t.destination_path = '/Game/Vegas/Sonidos'; t.automated = True; t.save = True; unreal.AssetToolsHelpers.get_asset_tools().import_asset_tasks([t])


def importa(f):
    t = time.time(); d = f'{DEST}/{f}'; r = f'{SRC}/{f}.glb'
    if not os.path.exists(r): print('falta', r); return
    if not de(d, 'StaticMesh') or f in SOLO:
        im = unreal.InterchangeManager.get_interchange_manager_scripted(); p = unreal.ImportAssetParameters(); p.is_automated = True
        im.import_asset(d, unreal.InterchangeManager.create_source_data(r), p)
    for m in de(d, 'StaticMesh'):
        n = m.get_editor_property('nanite_settings')
        if n.enabled: n.enabled = False; sms.set_nanite_settings(m, n, True)
    print('importada', f, [(m.get_name(), m.get_num_triangles(0)) for m in de(d, 'StaticMesh')], round(time.time() - t, 1), 's', flush=True)


def coloca(nombre, v):
    M = de(f"{DEST}/{v['archivo']}", 'StaticMesh')
    if not M: print('sin malla', nombre); return
    B = [m.get_bounding_box() for m in M]; lo = [min(getattr(b.min, e) for b in B) for e in 'xyz']; hi = [max(getattr(b.max, e) for b in B) for e in 'xyz']     # cm; el frente del GLB queda en +Y
    k = v['m'] * 100. / (hi[0] - lo[0] if v['eje'] == 'ancho' else hi[2] - lo[2]); q = v['base'] * 100. / (hi[0] - lo[0]) if v['base'] else k
    ancla = unreal.Vector((lo[0] + hi[0]) / 2, hi[1] if v['ancla'] == 'frente' else (lo[1] + hi[1]) / 2, lo[2]); T = unreal.Transform(unreal.Vector(0, 0, 0), unreal.Rotator(roll=0., pitch=0., yaw=90. - v['giro']), unreal.Vector(q, q, k))
    d = T.transform_location(ancla); T.translation = unreal.Vector(v['x'] * 100. - d.x, -v['y'] * 100. - d.y, v['z'] * 100. - d.z)
    for m in M:
        a = eas.spawn_actor_from_object(m, unreal.Vector(0, 0, 0)); a.set_actor_transform(T, False, True); a.set_actor_label('pieza_' + nombre); a.set_folder_path('piezas'); a.set_editor_property('tags', ['vegas_pieza'])
        a.static_mesh_component.set_mobility(unreal.ComponentMobility.STATIC)
    o, e = a.get_actor_bounds(False); print('puesta', nombre, 'centro m', round(o.x / 100, 1), round(-o.y / 100, 1), 'medidas m', round(e.x / 50, 1), round(e.y / 50, 1), round(e.z / 50, 1), 'base z', round((o.z - e.z) / 100, 2))
    if v['brillo'] and nombre == v['archivo']: brilla(v['archivo'], *v['brillo'])


# Luz propia (valor lineal, plano: en el material del importador la textura de emisión no modula). Con más que esto se lava el color horneado.
RELLENO = {'torre': (.006, .0026, .0004), 'opera': (.004, .003, .0018), 'ala': (.004, .003, .0018), 'arco': (.005, .0036, .002), 'globo': (.012, .011, .01), 'hotel': (.008, .0045, .0018), 'alpuerta': (.004, .003, .0018), 'alcasino': (.004, .003, .0018), 'alanuncio': (.004, .003, .0018),
           'alhotel': (.008, .0048, .002), 'calle': (.001, .0008, .0006), 'gustav': (.001, .0008, .0006), 'slot1': (.0025, .0025, .0025), 'calle_al': (.002, .0017, .0013), 'columna_al': (.001, .0008, .0006), 'rocnest': (.004, .0033, .0022), 'tapete': (.003, .0027, .0022), 'candil': (.02, .016, .011)}


def brilla(archivo, c, w):
    for mi in de(f'{DEST}/{archivo}', 'MaterialInstanceConstant'):
        MEL.set_material_instance_vector_parameter_value(mi, 'EmissiveFactor', unreal.LinearColor(*RELLENO.get(archivo, (0., 0., 0.)), 1.)); MEL.set_material_instance_scalar_parameter_value(mi, 'EmissiveStrength', 1.); MEL.update_material_instance(mi)


def caja(M):
    B = [m.get_bounding_box() for m in M]; return [min(getattr(b.min, e) for b in B) for e in 'xyz'], [max(getattr(b.max, e) for b in B) for e in 'xyz']


def amuebla(nombre, v):
    """Muebles repetidos: una sola malla con muchas copias (instancias). Las maquinitas van aparte, una por una, porque se juegan."""
    M = de(f'{DEST}/{nombre}', 'StaticMesh')
    if not M: print('sin mueble', nombre); return
    lo, hi = caja(M); k = v['m'] * 100. / (hi[0] - lo[0] if v['eje'] == 'ancho' else hi[2] - lo[2]); q = k * v['ancho']; ancla = unreal.Vector((lo[0] + hi[0]) / 2, (lo[1] + hi[1]) / 2, lo[2]); brilla(nombre, *v['brillo'])
    clase = unreal.load_class(None, '/Script/Vegas.Tragamonedas') if nombre == 'slot1' else None; R = de(f'{DEST}/rodillo', 'StaticMesh') if clase else []; n = 0
    for x, y, z, g in v['puestos']:
        T = unreal.Transform(unreal.Vector(0, 0, 0), unreal.Rotator(roll=0., pitch=0., yaw=-g), unreal.Vector(q, q, k)); d = T.transform_location(ancla); p = unreal.Vector(x * 100., -y * 100., z * 100.); T.translation = p - d
        for m in M: a = eas.spawn_actor_from_object(m, unreal.Vector(0, 0, 0)); a.set_actor_transform(T, False, True); a.set_actor_label(f'{nombre}_{n}'); a.set_folder_path('muebles/' + nombre); a.set_editor_property('tags', ['vegas_pieza'])
        if clase and R:
            b = eas.spawn_actor_from_class(clase, p, unreal.Rotator(roll=0., pitch=0., yaw=-g)); b.set_actor_label(f'maquina_{n}'); b.set_folder_path('muebles/maquinas'); b.set_editor_property('tags', ['vegas_pieza'])
            for i in range(3): b.get_editor_property(f'rodillo{i}').set_static_mesh(R[0])
            for pr, arch in (('sonido_giro', 'giro'), ('sonido_freno', 'freno'), ('sonido_premio', 'premio')):
                w = unreal.load_asset(f'/Game/Vegas/Sonidos/{arch}')
                if w: b.set_editor_property(pr, w)
        n += 1
    print('mueble', nombre, n, '| medidas m', [round((hi[i] - lo[i]) * (k if i == 2 else q) / 100, 2) for i in range(3)], '| jugables' if clase else '', flush=True)


sin_nanite_al_importar()
if unreal.get_editor_subsystem(unreal.UnrealEditorSubsystem).get_editor_world().get_name() != NIVEL.split('/')[-1]: les.load_level(NIVEL)
for f in SOLO or sorted(set(v['archivo'] for v in J.values())) + sorted(MU) + ['rodillo']:
    try: importa(f)
    except Exception as e: print('FALLO', f, str(e)[:300])
for a in eas.get_all_level_actors():
    if a.actor_has_tag('vegas_pieza'): eas.destroy_actor(a)
for n, v in J.items():
    try: coloca(n, v)
    except Exception as e: print('FALLO al colocar', n, type(e).__name__, str(e)[:300])
sonidos()
for n, v in MU.items():
    try: amuebla(n, v)
    except Exception as e: print('FALLO al amueblar', n, type(e).__name__, str(e)[:300])
print('guarda', les.save_current_level(), EAL.save_directory(DEST, only_if_is_dirty=True, recursive=True))
