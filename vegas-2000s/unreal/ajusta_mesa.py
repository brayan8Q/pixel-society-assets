# Corre DENTRO del editor de Unreal, después de importa_mesa.py y monta_mesa.py.
# Corrige lo que el importador de glTF deja distinto al render de Blender. Medido comparando la misma cámara ("tres"),
# zona por zona, en valores lineales (Unreal / Blender):
#   camisa 1.13, columna 1.14, asiento 0.97  -> la exposición y las unidades de luz ya coinciden: no se tocan
#   fondo con maquinitas 0.03                -> lo que brilla (pantallas, velas, focos) sale apagado
#   paño 1.8 y amarillento (0.29, 0.33, 0.11 contra 0.10, 0.20, 0.07) -> la pelusa (sheen) entra como blanco puro
import collections
import unreal

MEL = unreal.MaterialEditingLibrary
PELUSA = {'pano': .12, 'alfombra': .15}      # cuánta pelusa se deja (1 = como llegó del glTF)
ar = unreal.AssetRegistryHelpers.get_asset_registry()
mats = [a.get_asset() for a in ar.get_assets_by_path('/Game/Vegas/MesaGLB', recursive=True)
        if str(a.asset_class_path.asset_name) == 'MaterialInstanceConstant']
blanca = unreal.load_asset('/Engine/EngineResources/WhiteSquareTexture')


def nombres(f, m):
    try: return [str(n) for n in f(m)]
    except Exception as e: return ['? ' + str(e)[:60]]


# 1) lo que brilla: se anota cómo llegó y se le pone textura blanca donde el glTF no traía ninguna
m0 = next((m for m in mats if m.get_name() == 'm_maq_b2'), None)
if m0:
    p = m0.parent; r = p
    while isinstance(r, unreal.MaterialInstance) and r.parent: r = r.parent
    print('padre', p.get_name(), '| raiz', r.get_path_name())
    print('texturas', nombres(MEL.get_texture_parameter_names, p))
    print('interruptores', nombres(MEL.get_static_switch_parameter_names, p))
    t = MEL.get_material_instance_texture_parameter_value(m0, 'EmissiveTexture')
    print('EmissiveTexture por defecto:', t.get_path_name() if t else None)
n = 0
for m in mats:
    brilla = any(str(q.parameter_info.name) == 'EmissiveStrength' for q in m.scalar_parameter_values) or \
             any(str(q.parameter_info.name) == 'EmissiveFactor' for q in m.vector_parameter_values)
    trae = any(str(q.parameter_info.name) == 'EmissiveTexture' and q.parameter_value for q in m.texture_parameter_values)
    if brilla and not trae and blanca:
        if MEL.set_material_instance_texture_parameter_value(m, 'EmissiveTexture', blanca): n += 1
        MEL.update_material_instance(m)
print('materiales que brillan con textura blanca puesta:', n)

# 2) pelusa del paño y de la alfombra
for m in mats:
    k = PELUSA.get(m.get_name())
    if k is None: continue
    c = MEL.get_material_instance_vector_parameter_value(m, 'SheenColorFactor')
    if max(c.r, c.g, c.b) > k + 1e-3:
        MEL.set_material_instance_vector_parameter_value(m, 'SheenColorFactor', unreal.LinearColor(c.r * k, c.g * k, c.b * k, 1.))
        MEL.update_material_instance(m)
    c = MEL.get_material_instance_vector_parameter_value(m, 'SheenColorFactor')
    print('pelusa', m.get_name(), round(c.r, 3), round(c.g, 3), round(c.b, 3))

# 3) qué mallas hay puestas en el nivel (para ver que las partes luminosas de las maquinitas sí están)
eas = unreal.get_editor_subsystem(unreal.EditorActorSubsystem)
cu = collections.Counter()
for a in eas.get_all_level_actors():
    if isinstance(a, unreal.StaticMeshActor) and a.static_mesh_component.static_mesh:
        cu[a.static_mesh_component.static_mesh.get_name()] += 1
print('mallas en el nivel', dict(cu))

print('guarda', unreal.EditorAssetLibrary.save_directory('/Game/Vegas', only_if_is_dirty=True, recursive=True))
