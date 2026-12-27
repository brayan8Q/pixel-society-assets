# Corre DENTRO del editor de Unreal (buzón de órdenes: ue_py importa < importa_mesa.py).
# Crea el nivel /Game/Vegas/Mesa, mete mesa.glb (lo que saca exporta_mesa.py) y guarda de inmediato.
import unreal, time
SRC = '/project/ue/in/mesa.glb'
les = unreal.get_editor_subsystem(unreal.LevelEditorSubsystem)
eas = unreal.get_editor_subsystem(unreal.EditorActorSubsystem)
if unreal.EditorAssetLibrary.does_asset_exist('/Game/Vegas/Mesa'): print('abre nivel', les.load_level('/Game/Vegas/Mesa'))
else: print('nivel nuevo', les.new_level('/Game/Vegas/Mesa'))
for a in eas.get_all_level_actors():                       # si ya había una importación, se quita para no duplicar
    if a.actor_has_tag('vegas_glb'): eas.destroy_actor(a)
antes = set(a.get_path_name() for a in eas.get_all_level_actors())
t = time.time()
im = unreal.InterchangeManager.get_interchange_manager_scripted()
p = unreal.ImportAssetParameters(); p.is_automated = True
print('importa', im.import_scene('/Game/Vegas/MesaGLB', unreal.InterchangeManager.create_source_data(SRC), p), round(time.time() - t, 1), 's')
n = 0
for a in eas.get_all_level_actors():
    if a.get_path_name() not in antes:
        tags = list(a.tags); tags.append('vegas_glb'); a.set_editor_property('tags', tags); n += 1
print('actores nuevos', n)
print('guarda nivel', les.save_current_level(), 'guarda carpeta', unreal.EditorAssetLibrary.save_directory('/Game/Vegas', only_if_is_dirty=True, recursive=True))
