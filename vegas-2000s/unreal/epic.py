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
    print('quita', limpia('vegas_coche'))
    M = []
    for a in ar.get_assets_by_path('/Game/CitySampleVehicles', recursive=True):
        n = str(a.asset_name)
        if str(a.asset_class_path.asset_name) == 'SkeletalMesh' and n.startswith('SKM_veh') and 'trailer' not in n.lower(): M.append(a.get_asset())
    M.sort(key=lambda m: m.get_name()); print('mallas de coche', [m.get_name() for m in M])
    if not M: return
    chicos = [m for m in M if 'Car' in m.get_name()] or M; grandes = [m for m in M if m not in chicos]
    rnd = random.Random(semilla); n = 0
    for k in range(4):
        for norte in (True, False):
            x = (medio + (k + .5) * carril) * (1 if norte else -1); y = y0 + rnd.uniform(0, 20)
            while y < y1:
                m = rnd.choice(grandes) if grandes and rnd.random() < .14 else rnd.choice(chicos)
                a = eas.spawn_actor_from_class(unreal.SkeletalMeshActor, ue(x + rnd.uniform(-.25, .25), y, Z0), unreal.Rotator(roll=0., pitch=0., yaw=-90. if norte else 90.))
                a.skeletal_mesh_component.set_skinned_asset_and_update(m); a.set_actor_label('coche_%d' % n); a.set_folder_path('coches'); a.set_editor_property('tags', ['vegas_coche'])
                n += 1; y += rnd.uniform(14., 60.) + (6. if m in grandes else 0.)
    print('coches', n)


def gente(semilla=4):
    print('quita', limpia('vegas_gente'))
    C = EAL.load_blueprint_class('/Game/CitySampleCrowd/Blueprints/BP_CrowdCharacter')
    if not C: print('sin BP_CrowdCharacter'); return
    rnd = random.Random(semilla); n = 0
    def pon(x, y, giro, z=0.):
        nonlocal n
        a = eas.spawn_actor_from_class(C, ue(x, y, Z0 + z + .9), unreal.Rotator(roll=0., pitch=0., yaw=-math.degrees(giro) - 90.))
        a.set_actor_label('peaton_%d' % n); a.set_folder_path('gente'); a.set_editor_property('tags', ['vegas_gente']); n += 1
        return a
    y = -40.
    while y < 430.:                                         # banqueta oriente: van y vienen, a veces en pareja o grupo
        k = rnd.choice((1, 1, 2, 2, 3)); norte = rnd.random() < .5; x = rnd.uniform(19.6, 24.6)
        for j in range(k): pon(x + j * rnd.uniform(.55, .75), y + rnd.uniform(-.4, .4), (math.pi if norte else 0.) + rnd.uniform(-.15, .15))
        y += rnd.uniform(2.5, 9.)
    y = -40.
    while y < 430.: pon(rnd.uniform(-25.5, -18.5), y, rnd.choice((0., math.pi)) + rnd.uniform(-.2, .2)); y += rnd.uniform(6., 20.)   # banqueta poniente
    print('gente', n)


for nombre, f in (('coches', coches), ('gente', gente)):
    if nombre in PASOS:
        try: f(); print('PASO', nombre, 'bien')
        except Exception as e: print('PASO', nombre, 'FALLO', type(e).__name__, str(e)[:400])
print('guarda', les.save_current_level())
