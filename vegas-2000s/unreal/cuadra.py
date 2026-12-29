# Corre DENTRO del editor de Unreal (buzón de órdenes):   ue_py cuadra 600 < cuadra.py
# Arma la cuadra Aladdin–Paris (blender/cuadra/arma.py con CUADRA_GLB: cuadra.glb y cuadra.json en /project/ue/in/)
# en el nivel /Game/Vegas/Cuadra. Va por pasos y cada paso se puede repetir; cuáles corren se elige en PASOS.
#   importa : nivel nuevo + importar el GLB (mallas, materiales PBR con sus texturas)
#   mats    : lo que brilla, con la misma fuerza que en Blender
#   monta   : cielo de noche, las luces del JSON, exposición fija y Lumen; imprime las cámaras
# Ejes: Blender (x oriente, y norte, z arriba) en metros -> Unreal (x, -y, z) en centímetros.
import json, math, time, unreal

PASOS = ('importa', 'mats', 'monta')
SRC, DAT, DEST, NIVEL = '/project/ue/in/cuadra.glb', '/project/ue/in/cuadra.json', '/Game/Vegas/CuadraV2', '/Game/Vegas/Cuadra3'
EXP = 2.0          # pasos de exposición (medido: con 1.2, la de Blender, el juego salía oscuro); None = la del JSON
K_BRILLO = 1.        # multiplica todo lo que brilla
K_LUZ = 1.           # multiplica todas las luces
SOMBRA_W = 2000.     # los reflectores que apuntan al piso con al menos estos watts de Blender dan sombra (luminarias de la avenida)

MEL = unreal.MaterialEditingLibrary; EAL = unreal.EditorAssetLibrary
eas = unreal.get_editor_subsystem(unreal.EditorActorSubsystem); les = unreal.get_editor_subsystem(unreal.LevelEditorSubsystem)
ar = unreal.AssetRegistryHelpers.get_asset_registry()
try: J = json.load(open(DAT))
except Exception as e: J = {'luces': [], 'camaras': {}, 'brillo': {}, 'exposicion': 1.2}; print('sin', DAT, str(e)[:80])


def ue(x, y, z): return unreal.Vector(x * 100., -y * 100., z * 100.)


def intenta(nombre, f):
    t = time.time()
    try: f(); print('PASO', nombre, 'bien', round(time.time() - t, 1), 's')
    except Exception as e: print('PASO', nombre, 'FALLO', type(e).__name__, str(e)[:400])


def de_clase(clase):
    return [a.get_asset() for a in ar.get_assets_by_path(DEST, recursive=True) if str(a.asset_class_path.asset_name) == clase]


def importa():
    if EAL.does_asset_exist(NIVEL): print('abre nivel', les.load_level(NIVEL))
    else: print('nivel nuevo', les.new_level(NIVEL))
    for a in eas.get_all_level_actors():
        if a.actor_has_tag('vegas_glb'): eas.destroy_actor(a)
    antes = set(a.get_path_name() for a in eas.get_all_level_actors())
    im = unreal.InterchangeManager.get_interchange_manager_scripted(); p = unreal.ImportAssetParameters(); p.is_automated = True
    print('importa', im.import_scene(DEST, unreal.InterchangeManager.create_source_data(SRC), p))
    n = 0
    for a in eas.get_all_level_actors():
        if a.get_path_name() not in antes:
            tags = list(a.tags); tags.append('vegas_glb'); a.set_editor_property('tags', tags); n += 1
    print('actores nuevos', n, '| mallas', len(de_clase('StaticMesh')), '| materiales', len(de_clase('MaterialInstanceConstant')), '| texturas', len(de_clase('Texture2D')))
    # sin Nanite: en esta caja (Vulkan) se dibuja la malla de respaldo y postes, puertas y barandales salen torcidos
    sms = unreal.get_editor_subsystem(unreal.StaticMeshEditorSubsystem)
    for m in de_clase('StaticMesh'):
        q = m.get_editor_property('nanite_settings')
        if q.enabled: q.enabled = False; sms.set_nanite_settings(m, q, True)
    print('guarda', les.save_current_level(), EAL.save_directory('/Game/Vegas', only_if_is_dirty=True, recursive=True))


def mats():
    mis = de_clase('MaterialInstanceConstant'); B = J.get('brillo', {}); blanca = unreal.load_asset('/Engine/EngineResources/WhiteSquareTexture'); n = 0; sin = []
    if mis:
        try: print('parámetros', [str(q) for q in MEL.get_scalar_parameter_names(mis[0].parent)][:30])
        except Exception as e: print('sin lista de parámetros', str(e)[:80])
    porn = {}
    for k in B: porn[k.lower().replace('.', '_').replace(' ', '_').replace('-', '_')] = B[k]
    for m in mis:
        nm = m.get_name().lower(); b = porn.get(nm) or porn.get(nm[3:] if nm.startswith('mi_') else nm)
        if not b: continue
        trae = any(str(q.parameter_info.name) == 'EmissiveTexture' and q.parameter_value for q in m.texture_parameter_values)
        if not trae and blanca: MEL.set_material_instance_texture_parameter_value(m, 'EmissiveTexture', blanca)
        if b[1] is not None: MEL.set_material_instance_vector_parameter_value(m, 'EmissiveFactor', unreal.LinearColor(b[1], b[2], b[3], 1.))
        MEL.set_material_instance_scalar_parameter_value(m, 'EmissiveStrength', b[0] * K_BRILLO); MEL.update_material_instance(m); n += 1
    hay = set(m.get_name().lower() for m in mis)
    print('materiales', len(mis), '| que brillan ajustados', n, 'de', len(B), '| sin encontrar', [k for k in porn if k not in hay and 'mi_' + k not in hay][:12])
    print('guarda', EAL.save_directory('/Game/Vegas', only_if_is_dirty=True, recursive=True))


def monta():
    for a in eas.get_all_level_actors():
        if a.actor_has_tag('vegas_luz'): eas.destroy_actor(a)
    def nace(clase, nombre, p=unreal.Vector(0, 0, 3000), r=unreal.Rotator(0, 0, 0)):
        a = eas.spawn_actor_from_class(clase, p, r); a.set_actor_label(nombre); a.set_editor_property('tags', ['vegas_luz']); return a
    # cielo de noche: luna tenue, atmósfera, luz ambiente capturada del cielo y una bruma que recoge el resplandor de la ciudad
    luna = nace(unreal.DirectionalLight, 'luna', r=unreal.Rotator(roll=0., pitch=-38., yaw=-60.)); c = luna.light_component
    c.set_mobility(unreal.ComponentMobility.MOVABLE); c.set_intensity(.3); c.set_light_color(unreal.LinearColor(.62, .72, 1., 1.), True)
    try: c.set_editor_property('atmosphere_sun_light', True)
    except Exception as e: print('  sin luna de atmósfera', str(e)[:60])
    nace(unreal.SkyAtmosphere, 'atmosfera')
    sk = nace(unreal.SkyLight, 'ambiente'); c = sk.light_component; c.set_mobility(unreal.ComponentMobility.MOVABLE)
    for k, v in (('real_time_capture', True), ('intensity', 4.)):
        try: c.set_editor_property(k, v)
        except Exception as e: print('  ambiente sin', k, str(e)[:60])
    fo = nace(unreal.ExponentialHeightFog, 'bruma'); c = fo.component
    for k, v in (('fog_density', .004), ('fog_height_falloff', .08), ('fog_inscattering_luminance', unreal.LinearColor(.05, .028, .06, 1.)), ('fog_max_opacity', .6)):
        try: c.set_editor_property(k, v)
        except Exception as e: print('  bruma sin', k, str(e)[:60])
    # las luces de Blender: un foco de P watts alumbra como P / (4 pi) candelas (medido con Cycles, ver LEEME)
    n = ns = 0
    for tipo, x, y, z, r, g, b, w, rad, dx, dy, dz, cono in J['luces']:
        cd = w / (4 * math.pi) * K_LUZ; foco = tipo == 'SPOT'
        if not foco and z > 7.9 and 55 < x < 74: cd *= 2.6                             # las salas de adentro: con la luz de Blender tal cual salían apagadas
        rot = unreal.Rotator(roll=0., pitch=math.degrees(math.asin(max(-1., min(1., dz)))), yaw=math.degrees(math.atan2(-dy, dx))) if foco else unreal.Rotator(0, 0, 0)
        a = nace(unreal.SpotLight if foco else unreal.PointLight, 'luz_%d' % n, ue(x, y, z), rot); a.set_folder_path('luces'); c = a.light_component
        c.set_mobility(unreal.ComponentMobility.MOVABLE); c.set_editor_property('intensity_units', unreal.LightUnits.CANDELAS); c.set_intensity(cd)
        c.set_light_color(unreal.LinearColor(r, g, b, 1.), True); c.set_source_radius(max(2., rad * 100.)); c.set_attenuation_radius(min(30000., max(600., math.sqrt(cd / .15) * 100.)))
        if foco: c.set_outer_cone_angle(min(80., cono / 2.)); c.set_inner_cone_angle(min(80., cono / 2.) * .5)
        sombra = foco and dz < -.8 and w >= SOMBRA_W; c.set_cast_shadows(sombra); ns += sombra; n += 1
    for i, (x, y) in enumerate(((58., 256.), (58., 284.), (112., 256.), (112., 284.))):       # reflectores ámbar de la torre, desde abajo
        d = (86. - x, -(270. - y), 78.); a = nace(unreal.SpotLight, 'torre_foco_%d' % i, ue(x, y, .6), unreal.Rotator(roll=0., pitch=math.degrees(math.atan2(d[2], math.hypot(d[0], d[1]))), yaw=math.degrees(math.atan2(d[1], d[0])))); c = a.light_component
        c.set_mobility(unreal.ComponentMobility.MOVABLE); c.set_editor_property('intensity_units', unreal.LightUnits.CANDELAS); c.set_intensity(4840. * K_LUZ); c.set_light_color(unreal.LinearColor(1., .5, .16, 1.), True)
        c.set_attenuation_radius(25000.); c.set_outer_cone_angle(34.); c.set_inner_cone_angle(16.); c.set_cast_shadows(False)
    print('luces', n, '| con sombra', ns)
    v = nace(unreal.PostProcessVolume, 'imagen'); v.set_editor_property('unbound', True); s = v.settings
    def pon(**kw):
        for k, x in kw.items():
            try: s.set_editor_property('override_' + k, True); s.set_editor_property(k, x)
            except Exception as e: print('  sin', k, str(e)[:70])
    pon(auto_exposure_method=unreal.AutoExposureMethod.AEM_MANUAL, auto_exposure_bias=J.get('exposicion', 1.2) if EXP is None else EXP, auto_exposure_apply_physical_camera_exposure=False,
        dynamic_global_illumination_method=unreal.DynamicGlobalIlluminationMethod.LUMEN, reflection_method=unreal.ReflectionMethod.LUMEN,
        lumen_scene_lighting_quality=2., lumen_scene_detail=2., lumen_final_gather_quality=2., lumen_reflection_quality=2., lumen_max_reflection_bounces=2,
        bloom_intensity=.5, vignette_intensity=.2, film_grain_intensity=0., scene_fringe_intensity=0., motion_blur_amount=0.)
    v.set_editor_property('settings', s)
    try: unreal.get_default_object(unreal.EditorPerformanceSettings).set_editor_property('throttle_cpu_when_not_foreground', False)
    except Exception as e: print('sin ajuste de fondo', str(e)[:80])
    # un punto de arranque del jugador, para que el juego abra parado en la banqueta
    ps = nace(unreal.PlayerStart, 'arranque', ue(23.4, 62., 1.2), unreal.Rotator(roll=0., pitch=0., yaw=-75.))
    for k, (p, m, lente) in sorted(J.get('camaras', {}).items()):      # las mismas cámaras de Blender, listas para ue_juego.sh
        d = [m[i] - p[i] for i in range(3)]; q = math.sqrt(sum(e * e for e in d)); u = ue(*p)
        print('CAM %s BugItGo %d %d %d %.2f %.2f 0 | %.2f' % (k, u.x, u.y, u.z, math.degrees(math.asin(d[2] / q)), math.degrees(math.atan2(-d[1], d[0])), math.degrees(2 * math.atan(18. / lente))))
    print('guarda', les.save_current_level())


for nombre, f in (('importa', importa), ('mats', mats), ('monta', monta)):
    if nombre in PASOS: intenta(nombre, f)
