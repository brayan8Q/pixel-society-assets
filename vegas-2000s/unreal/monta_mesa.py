# Corre DENTRO del editor de Unreal, con el nivel /Game/Vegas/Mesa abierto (después de importa_mesa.py).
# Pone las luces y cámaras de mesa.json con las mismas proporciones que en Blender, y el volumen de imagen (exposición fija, Lumen alto).
#
# Unidades (medidas con Cycles, ver exporta_mesa.py): un foco o punto de P watts de Blender alumbra como I = P / (4 pi)
# y una luz de área como un rectángulo de flujo P; lo que brilla con fuerza 1 vale 1. Aquí 1 = 1 nit, y la exposición se fija para que 1 nit dé 1.
# Ejes: Blender (x, y, z) m -> Unreal (x, -y, z) cm. Las luces y cámaras de Blender miran por su -Z con +Y arriba.
import unreal, json, math
J = json.load(open('/project/ue/in/mesa.json'))
EXP = 0.26          # pasos de exposición: 0.26 deja 1 nit en 1.0 (como la exposición 0 de Blender); subir aclara
eas = unreal.get_editor_subsystem(unreal.EditorActorSubsystem); les = unreal.get_editor_subsystem(unreal.LevelEditorSubsystem); ML = unreal.MathLibrary
for a in eas.get_all_level_actors():
    if a.actor_has_tag('vegas_luz'): eas.destroy_actor(a)
def pos(m): return unreal.Vector(m[0][3] * 100, -m[1][3] * 100, m[2][3] * 100)
def eje(m, i, s=1.): return unreal.Vector(s * m[0][i], -s * m[1][i], s * m[2][i])
def rot(m): return ML.make_rot_from_xz(eje(m, 2, -1.), eje(m, 1))
def nace(clase, m, nombre, carpeta):
    a = eas.spawn_actor_from_class(clase, pos(m), rot(m)); a.set_actor_label(nombre); a.set_folder_path(carpeta); a.set_editor_property('tags', ['vegas_luz']); return a

n = 0
for L in J['luces']:
    col = unreal.LinearColor(L['color'][0], L['color'][1], L['color'][2], 1.)
    if L['tipo'] in ('SPOT', 'POINT'):
        a = nace(unreal.SpotLight if L['tipo'] == 'SPOT' else unreal.PointLight, L['m'], L['nombre'], 'luces'); c = a.light_component
        c.set_mobility(unreal.ComponentMobility.MOVABLE); c.set_editor_property('intensity_units', unreal.LightUnits.CANDELAS); c.set_intensity(L['w'] / (4 * math.pi))
        if L['tipo'] == 'SPOT':
            medio = math.degrees(L['cono'] / 2); c.set_outer_cone_angle(medio); c.set_inner_cone_angle(medio * (1 - L['mezcla']))
        c.set_source_radius(L['radio'] * 100); c.set_attenuation_radius(1600)
    elif L['tipo'] == 'AREA':
        a = nace(unreal.RectLight, L['m'], L['nombre'], 'luces'); c = a.light_component
        c.set_mobility(unreal.ComponentMobility.MOVABLE); c.set_editor_property('intensity_units', unreal.LightUnits.LUMENS); c.set_intensity(L['w'])
        c.set_source_width(L['lado'] * 100); c.set_source_height(L['lado'] * 100); c.set_attenuation_radius(2500)
    else: continue
    c.set_light_color(col, False); c.set_cast_shadows(True); c.set_editor_property('use_temperature', False); n += 1
print('luces', n)

CAM = {}
for C in J['camaras']:
    a = nace(unreal.CineCameraActor, C['m'], 'cam_' + C['nombre'], 'camaras'); cc = a.get_cine_camera_component()
    fb = cc.filmback; fb.sensor_height = 24.; fb.sensor_width = 24. * 1.6; cc.set_editor_property('filmback', fb)       # el render de Blender es 1920x1200 con el sensor medido a lo alto
    cc.set_editor_property('current_focal_length', 12 / math.tan(math.radians(C['fov_v']) / 2)); cc.set_editor_property('current_aperture', C['f'])
    fs = cc.focus_settings; fs.focus_method = unreal.CameraFocusMethod.MANUAL; fs.manual_focus_distance = C['foco'] * 100; cc.set_editor_property('focus_settings', fs)
    CAM[C['nombre']] = a
print('camaras', sorted(CAM))

v = eas.spawn_actor_from_class(unreal.PostProcessVolume, unreal.Vector(0, 0, 0)); v.set_actor_label('imagen'); v.set_editor_property('tags', ['vegas_luz']); v.set_editor_property('unbound', True)
s = v.settings
def pon(**kw):
    for k, x in kw.items():
        try: s.set_editor_property('override_' + k, True); s.set_editor_property(k, x)
        except Exception as e: print('  sin', k, str(e)[:70])
pon(auto_exposure_method=unreal.AutoExposureMethod.AEM_MANUAL, auto_exposure_bias=EXP, auto_exposure_apply_physical_camera_exposure=False,
    dynamic_global_illumination_method=unreal.DynamicGlobalIlluminationMethod.LUMEN, reflection_method=unreal.ReflectionMethod.LUMEN,
    lumen_scene_lighting_quality=4., lumen_scene_detail=4., lumen_final_gather_quality=4., lumen_reflection_quality=4., lumen_max_reflection_bounces=3,
    bloom_intensity=.45, vignette_intensity=.3, film_grain_intensity=0., scene_fringe_intensity=0., motion_blur_amount=0., ambient_occlusion_intensity=0.)
v.set_editor_property('settings', s)
try: unreal.get_default_object(unreal.EditorPerformanceSettings).set_editor_property('throttle_cpu_when_not_foreground', False)
except Exception as e: print('sin ajuste de fondo', str(e)[:80])
print('guarda', les.save_current_level())
