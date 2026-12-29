# Corre DENTRO del editor de Unreal:   ue_py epic 300 < epic.py     (con el nivel /Game/Vegas/Cuadra abierto)
# Pone en la cuadra los coches y la gente de los paquetes gratuitos de Epic (City Sample Vehicles / City Sample Crowds),
# que se bajan con Fab al proyecto (Content/CitySampleVehicles y Content/CitySampleCrowd) y NO van en este repositorio.
# Mismas reglas de colocación que blender/cuadra (coches.py `trafico` y la gente de arma.py). Se puede repetir: borra lo que puso antes.
# Ejes: Blender (x oriente, y norte, z arriba) en metros -> Unreal (x, -y, z) en centímetros.
import math, random, unreal

PASOS = ('coches', 'gente')
Z0 = .15
eas = unreal.get_editor_subsystem(unreal.EditorActorSubsystem); les = unreal.get_editor_subsystem(unreal.LevelEditorSubsystem)
EAL = unreal.EditorAssetLibrary; ar = unreal.AssetRegistryHelpers.get_asset_registry()


def ue(x, y, z): return unreal.Vector(x * 100., -y * 100., z * 100.)


def limpia(tag):
    n = 0
    for a in eas.get_all_level_actors():
        if a.actor_has_tag(tag): eas.destroy_actor(a); n += 1
    return n


def coches(semilla=9, y0=-70., y1=450., medio=1.6, carril=3.6):
    # Los Blueprints de los coches piden el plugin ChaosVehicles; aquí van parados, así que se usa la malla estática completa (SM_*_LOD, Nanite).
    print('quita', limpia('vegas_coche'))
    M = []
    for a in ar.get_assets_by_path('/Game/CitySampleVehicles', recursive=True):
        n = str(a.asset_name)
        if str(a.asset_class_path.asset_name) == 'StaticMesh' and n.startswith('SM_veh') and n.endswith('_LOD') and 'trailer' not in n.lower(): M.append(a.get_asset())
    M.sort(key=lambda m: m.get_name()); print('mallas de coche', [m.get_name() for m in M])
    if not M: return
    chicos = [m for m in M if 'Car' in m.get_name()] or M; grandes = [m for m in M if m not in chicos]
    rnd = random.Random(semilla); n = 0
    for k in range(4):
        for norte in (True, False):
            x = (medio + (k + .5) * carril) * (1 if norte else -1); y = y0 + rnd.uniform(0, 20)
            while y < y1:
                m = rnd.choice(grandes) if grandes and rnd.random() < .14 else rnd.choice(chicos)
                a = eas.spawn_actor_from_class(unreal.StaticMeshActor, ue(x + rnd.uniform(-.25, .25), y, Z0), unreal.Rotator(roll=0., pitch=0., yaw=-90. if norte else 90.))
                a.static_mesh_component.set_static_mesh(m); a.set_actor_label('coche_%d' % n); a.set_folder_path('coches'); a.set_editor_property('tags', ['vegas_coche'])
                n += 1; y += rnd.uniform(14., 60.) + (6. if m in grandes else 0.)
    print('coches', n)


def gente(semilla=4):
    print('quita', limpia('vegas_gente'))
    C = EAL.load_blueprint_class('/Game/CitySampleCrowd/Blueprints/BP_CrowdCharacter')
    if not C: print('sin BP_CrowdCharacter'); return
    AN = {}
    for a in ar.get_assets_by_path('/Game/CitySampleCrowd/Character/Anims/Loco', recursive=True):
        n = str(a.asset_name)
        if str(a.asset_class_path.asset_name) == 'AnimSequence' and ('_N_Walk_F' in n or '_N_Idle' in n): AN.setdefault(n[:3], {}).setdefault('anda' if 'Walk' in n else 'para', []).append(a)
    print('juegos de animación', {k: (len(v.get('anda', [])), len(v.get('para', []))) for k, v in AN.items()})
    rnd = random.Random(semilla); n = 0; fallas = set()
    def pon(x, y, giro, z=0., anda=True):
        nonlocal n
        a = eas.spawn_actor_from_class(C, ue(x, y, Z0 + z), unreal.Rotator(roll=0., pitch=0., yaw=-math.degrees(giro) - 90.))
        a.set_actor_label('peaton_%d' % n); a.set_folder_path('gente'); a.set_editor_property('tags', ['vegas_gente']); n += 1
        try: a.set_editor_property('random_options', True); a.rerun_construction_scripts()
        except Exception as e: fallas.add('azar ' + str(e)[:80])
        try:
            cs = a.get_components_by_class(unreal.SkeletalMeshComponent); lider = cs[0]; nm = (cs[1].get_skinned_asset().get_name() if len(cs) > 1 and cs[1].get_skinned_asset() else 'm_tal_nrw').lower().split('_')
            clave = nm[0][0].upper() + 'T' + {'nrw': 'N', 'ovw': 'O', 'unw': 'U'}.get(nm[2] if len(nm) > 2 else 'nrw', 'N')
            J = AN.get(clave) or AN.get(clave[0] + 'TN') or next(iter(AN.values())); L = J.get('anda' if anda else 'para') or J.get('para') or J.get('anda')
            an = rnd.choice(L).get_asset(); lider.set_animation_mode(unreal.AnimationMode.ANIMATION_SINGLE_NODE)
            d = unreal.SingleAnimationPlayData(); d.anim_to_play = an; d.saved_looping = True; d.saved_playing = True; d.saved_position = rnd.uniform(0., .9) * an.get_play_length()
            lider.set_editor_property('animation_data', d)
        except Exception as e: fallas.add('anim ' + type(e).__name__ + ' ' + str(e)[:120])
        return a
    y = -40.
    while y < 430.:                                         # banqueta oriente: van y vienen, a veces en pareja o grupo
        k = rnd.choice((1, 1, 2, 2, 3)); norte = rnd.random() < .5; x = rnd.uniform(19.6, 24.6)
        for j in range(k): pon(x + j * rnd.uniform(.55, .75), y + rnd.uniform(-.4, .4), (math.pi if norte else 0.) + rnd.uniform(-.15, .15))
        y += rnd.uniform(2.5, 9.)
    y = -40.
    while y < 430.: pon(rnd.uniform(-25.5, -18.5), y, rnd.choice((0., math.pi)) + rnd.uniform(-.2, .2)); y += rnd.uniform(6., 20.)   # banqueta poniente
    for i in range(22): pon(rnd.uniform(54., 73.), rnd.choice((rnd.uniform(211.6, 213.), rnd.uniform(216.2, 217.), rnd.uniform(227.2, 228.), rnd.uniform(231., 231.8))), rnd.uniform(0, 6.28), .12, False)      # adentro: casino del Paris
    for i in range(34): pon(rnd.uniform(53., 79.), rnd.choice((rnd.uniform(87.2, 88.6), rnd.uniform(96.9, 98.6), rnd.uniform(102., 103.4), rnd.uniform(107.8, 111.), rnd.uniform(115.5, 117.5), rnd.uniform(129.4, 131.), rnd.uniform(135.6, 136.8))), rnd.uniform(0, 6.28), 2.54, False)      # y del Aladdin
    for i in range(14): pon(rnd.uniform(32., 38.), rnd.uniform(119., 131.), rnd.uniform(0, 6.28), 2.4, False)                        # plaza elevada del Aladdin, frente a la torre de entrada
    print('gente', n, '| fallas', sorted(fallas)[:6])


for nombre, f in (('coches', coches), ('gente', gente)):
    if nombre in PASOS:
        try: f(); print('PASO', nombre, 'bien')
        except Exception as e: print('PASO', nombre, 'FALLO', type(e).__name__, str(e)[:400])
print('guarda', les.save_current_level())
