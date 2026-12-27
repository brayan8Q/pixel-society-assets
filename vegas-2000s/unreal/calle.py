# Corre DENTRO del editor de Unreal (buzón de órdenes):   ue_py calle < calle.py
# Arma la calle (lo que saca exporta_calle.js: calle.glb y calle.json en /project/ue/in/) en el nivel /Game/Vegas/Calle.
# Va por pasos y cada paso se puede repetir; cuáles corren se elige en PASOS.
#   importa : nivel nuevo + importar el GLB
#   mats    : paleta sin promedios, brillo de letreros, viento en palmeras y arbustos, focos que parpadean
#   monta   : cielo de noche, luz ambiente, faroles, exposición fija y Lumen
#   paseo   : cámara que recorre la avenida de sur a norte y se reproduce sola al empezar el juego
# Ejes: juego (x, altura, z) en metros -> Unreal (x, z, altura) en centímetros.
import json, math, time, unreal

PASOS = ('importa', 'mats', 'monta', 'paseo')
SRC, DAT, DEST, NIVEL = '/project/ue/in/calle.glb', '/project/ue/in/calle.json', '/Game/Vegas/CalleGLB', '/Game/Vegas/Calle'
EXP = 0.5            # pasos de exposición (subir aclara)
BRILLO = {'foco': 14., 'luz': 2.4, 'banado': .5, 'otro': 1.6}      # por cuánto se multiplica lo que brilla
TRAMO = (3050., 3950.)     # metros de avenida que recorre la cámara (del Aladdin al Caesars) ; ver EJE
SEG, FPS, H = 40, 30, 90   # segundos de recorrido, cuadros por segundo, cuadros quietos al inicio (la luz se asienta; se cortan)
# eje de la avenida (js/ciudad.js): metros desde el sur -> x, z del juego
EJE = [(3000, -72.4, -2998.6), (3100, -73.9, -3098.5), (3200, -75.7, -3198.5), (3300, -76.0, -3298.5), (3400, -75.7, -3398.5), (3500, -76.1, -3498.5), (3600, -76.0, -3598.5), (3700, -77.2, -3698.5), (3800, -79.8, -3798.5), (3900, -81.5, -3898.5), (4000, -78.6, -3998.4)]

MEL = unreal.MaterialEditingLibrary; EAL = unreal.EditorAssetLibrary
eas = unreal.get_editor_subsystem(unreal.EditorActorSubsystem); les = unreal.get_editor_subsystem(unreal.LevelEditorSubsystem)
ar = unreal.AssetRegistryHelpers.get_asset_registry(); at = unreal.AssetToolsHelpers.get_asset_tools()


def ue(x, y, z): return unreal.Vector(x * 100., z * 100., y * 100.)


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
    print('guarda', les.save_current_level(), EAL.save_directory('/Game/Vegas', only_if_is_dirty=True, recursive=True))


def tex_de(mi, nombres=('EmissiveTexture', 'BaseColorTexture')):
    for n in nombres:
        try:
            t = MEL.get_material_instance_texture_parameter_value(mi, n)
            if t and 'paleta' in t.get_name().lower(): return t
        except Exception: pass
    return None


def nodo(m, clase, x, y): return MEL.create_material_expression(m, clase, x, y)


def codigo(m, texto, tipo, entradas, x, y):
    c = nodo(m, unreal.MaterialExpressionCustom, x, y); c.set_editor_property('code', texto); c.set_editor_property('output_type', tipo)
    ins = []
    for n in entradas:
        i = unreal.CustomInput(); i.set_editor_property('input_name', n); ins.append(i)
    c.set_editor_property('inputs', ins); return c


def maestro(nombre):
    ruta = '/Game/Vegas/' + nombre
    if EAL.does_asset_exist(ruta): EAL.delete_asset(ruta)
    return at.create_asset(nombre, '/Game/Vegas', unreal.Material, unreal.MaterialFactoryNew())


def mat_planta(pal):
    """Color de la paleta + viento: el tronco casi no se mueve, la copa se mece y las hojas tiemblan."""
    m = maestro('M_Planta'); m.set_editor_property('two_sided', True)
    ts = nodo(m, unreal.MaterialExpressionTextureSample, -500, 0); ts.set_editor_property('texture', pal); ts.set_editor_property('sampler_source', unreal.SamplerSourceMode.SSM_WRAP_WORLD_GROUP_SETTINGS)
    MEL.connect_material_property(ts, 'RGB', unreal.MaterialProperty.MP_BASE_COLOR)
    ro = nodo(m, unreal.MaterialExpressionConstant, -300, 200); ro.set_editor_property('r', .85); MEL.connect_material_property(ro, '', unreal.MaterialProperty.MP_ROUGHNESS)
    wp = nodo(m, unreal.MaterialExpressionWorldPosition, -900, 400); op = nodo(m, unreal.MaterialExpressionObjectPositionWS, -900, 550); ti = nodo(m, unreal.MaterialExpressionTime, -900, 700)
    c = codigo(m, 'float h = max(0., WP.z - OP.z); float w = saturate(h / 900.); w = w * w; float f = OP.x * .013 + OP.y * .017; '
               'float3 d = float3(sin(T * 1.1 + f) + .45 * sin(T * 2.3 + f * 1.7), cos(T * .9 + f * 1.3) + .4 * sin(T * 2.9 + f), 0.) * 16. * w; '
               'd.z = sin(T * 5.3 + WP.x * .06 + WP.y * .08) * 2.2 * w; d.xy += sin(T * 4.1 + WP.y * .07 + WP.z * .05) * 1.6 * w; return d;',
               unreal.CustomMaterialOutputType.CMOT_FLOAT3, ['WP', 'OP', 'T'], -500, 500)
    MEL.connect_material_expressions(wp, '', c, 'WP'); MEL.connect_material_expressions(op, '', c, 'OP'); MEL.connect_material_expressions(ti, '', c, 'T')
    MEL.connect_material_property(c, '', unreal.MaterialProperty.MP_WORLD_POSITION_OFFSET)
    MEL.recompile_material(m); return m


def mat_foco(pal, k):
    """Foco de marquesina: color de la paleta por su parpadeo. uv1 = (velocidad, modo/3), uv2 = (fase, radio).
    modo 0 fijo, 1 prende y apaga, 2 pulso suave, 3 destello corto: igual que en el juego web."""
    m = maestro('M_Foco'); m.set_editor_property('shading_model', unreal.MaterialShadingModel.MSM_UNLIT)
    ts = nodo(m, unreal.MaterialExpressionTextureSample, -700, 0); ts.set_editor_property('texture', pal)
    u1 = nodo(m, unreal.MaterialExpressionTextureCoordinate, -900, 300); u1.set_editor_property('coordinate_index', 1)
    u2 = nodo(m, unreal.MaterialExpressionTextureCoordinate, -900, 450); u2.set_editor_property('coordinate_index', 2)
    ti = nodo(m, unreal.MaterialExpressionTime, -900, 600)
    c = codigo(m, 'float p = T * A.x + B.x; float modo = A.y * 3.; float s = 1.; '
               'if (modo > 2.5) s = step(.94, frac(p)); else if (modo > 1.5) s = .25 + .75 * pow(.5 + .5 * sin(6.2832 * p), 3.); else if (modo > .5) s = step(.5, frac(p)); '
               'return C * (.12 + .88 * s) * %.2f;' % k, unreal.CustomMaterialOutputType.CMOT_FLOAT3, ['C', 'A', 'B', 'T'], -400, 200)
    MEL.connect_material_expressions(ts, 'RGB', c, 'C'); MEL.connect_material_expressions(u1, '', c, 'A'); MEL.connect_material_expressions(u2, '', c, 'B'); MEL.connect_material_expressions(ti, '', c, 'T')
    MEL.connect_material_property(c, '', unreal.MaterialProperty.MP_EMISSIVE_COLOR)
    MEL.recompile_material(m); return m


def mats():
    mis = de_clase('MaterialInstanceConstant'); print('materiales', len(mis))
    # 1) paleta: sin promedios entre colores vecinos
    pal = None
    for t in de_clase('Texture2D'):
        if 'paleta' in t.get_name().lower():
            for k, v in (('mip_gen_settings', unreal.TextureMipGenSettings.TMGS_NO_MIPMAPS), ('filter', unreal.TextureFilter.TF_NEAREST), ('never_stream', True)):
                try: t.set_editor_property(k, v)
                except Exception as e: print('  paleta sin', k, str(e)[:60])
            print('paleta', t.get_name(), t.blueprint_get_size_x(), 'x', t.blueprint_get_size_y())
            if 'brillo' not in t.get_name().lower(): pal = t
    blanca = unreal.load_asset('/Engine/EngineResources/WhiteSquareTexture')
    # 2) lo que brilla: fuerza por tipo (el nombre lo pone exporta_calle.js)
    if mis:
        try: print('parámetros', [str(n) for n in MEL.get_scalar_parameter_names(mis[0].parent)][:24])
        except Exception as e: print('sin lista de parámetros', str(e)[:80])
    n = 0
    for m in mis:
        nm = m.get_name().lower()
        brilla = any(str(q.parameter_info.name) in ('EmissiveStrength', 'EmissiveFactor') for q in list(m.scalar_parameter_values) + list(m.vector_parameter_values)) or \
                 any(str(q.parameter_info.name) == 'EmissiveTexture' and q.parameter_value for q in m.texture_parameter_values)
        if not brilla: continue
        k = BRILLO['foco'] if nm.startswith('foco') else BRILLO['luz'] if '_luz_' in nm else BRILLO['banado'] if '_banado_' in nm else BRILLO['otro']
        trae = any(str(q.parameter_info.name) == 'EmissiveTexture' and q.parameter_value for q in m.texture_parameter_values)
        if not trae and blanca: MEL.set_material_instance_texture_parameter_value(m, 'EmissiveTexture', blanca)
        MEL.set_material_instance_scalar_parameter_value(m, 'EmissiveStrength', k); MEL.update_material_instance(m); n += 1
    print('materiales que brillan ajustados', n)
    # 3) viento y parpadeo: materiales propios sobre las mallas de plantas y focos
    if not pal:
        for m in mis:
            pal = tex_de(m)
            if pal: break
    print('textura paleta', pal.get_path_name() if pal else None)
    if not pal: return
    hechos = {}
    def propio(tipo):
        if tipo not in hechos:
            try: hechos[tipo] = mat_planta(pal) if tipo == 'planta' else mat_foco(pal, BRILLO['foco'])
            except Exception as e: hechos[tipo] = None; print('  material', tipo, 'FALLO', str(e)[:300])
        return hechos[tipo]
    cu = {'planta': 0, 'foco': 0}
    for sm in de_clase('StaticMesh'):
        for i, sl in enumerate(sm.static_materials):
            mi = sl.material_interface
            if not mi: continue
            nm = mi.get_name().lower(); tipo = 'planta' if nm.startswith('planta') else 'foco' if nm.startswith('foco') else None
            if not tipo: continue
            mm = propio(tipo)
            if mm: sm.set_material(i, mm); cu[tipo] += 1
            if tipo == 'planta':
                try:                                    # con Nanite el viento no deforma bien las hojas: se apaga en las plantas
                    ns = sm.get_editor_property('nanite_settings'); ns.set_editor_property('enabled', False); sm.set_editor_property('nanite_settings', ns)
                except Exception as e: print('  sin nanite', str(e)[:60])
    print('mallas con material propio', cu)
    print('guarda', EAL.save_directory('/Game/Vegas', only_if_is_dirty=True, recursive=True))


def monta():
    for a in eas.get_all_level_actors():
        if a.actor_has_tag('vegas_luz'): eas.destroy_actor(a)
    def nace(clase, nombre, p=unreal.Vector(0, 0, 3000), r=unreal.Rotator(0, 0, 0)):
        a = eas.spawn_actor_from_class(clase, p, r); a.set_actor_label(nombre); a.set_editor_property('tags', ['vegas_luz']); return a
    # cielo de noche: luna tenue, atmósfera, luz ambiente capturada del cielo y una bruma que recoge el resplandor de la ciudad
    luna = nace(unreal.DirectionalLight, 'luna', r=unreal.Rotator(roll=0., pitch=-38., yaw=-60.)); c = luna.light_component
    c.set_mobility(unreal.ComponentMobility.MOVABLE); c.set_intensity(.12); c.set_light_color(unreal.LinearColor(.62, .72, 1., 1.), False)
    try: c.set_editor_property('atmosphere_sun_light', True)
    except Exception as e: print('  sin luna de atmósfera', str(e)[:60])
    nace(unreal.SkyAtmosphere, 'atmosfera')
    sk = nace(unreal.SkyLight, 'ambiente'); c = sk.light_component; c.set_mobility(unreal.ComponentMobility.MOVABLE)
    for k, v in (('real_time_capture', True), ('intensity', 1.6)):
        try: c.set_editor_property(k, v)
        except Exception as e: print('  ambiente sin', k, str(e)[:60])
    fo = nace(unreal.ExponentialHeightFog, 'bruma'); c = fo.component
    for k, v in (('fog_density', .006), ('fog_height_falloff', .08), ('fog_inscattering_luminance', unreal.LinearColor(.05, .028, .06, 1.)), ('fog_max_opacity', .7)):
        try: c.set_editor_property(k, v)
        except Exception as e: print('  bruma sin', k, str(e)[:60])
    # faroles y focos grandes del tramo del recorrido, como luces de verdad (sin sombra: son muchas)
    try: J = json.load(open(DAT))
    except Exception as e: J = {'luces': []}; print('sin', DAT, str(e)[:60])
    z0, z1 = -EJE[-1][2] + 150, -EJE[0][2] - 150; n = 0
    for x, y, z, r, g, b, s in J['luces']:
        if not (z1 < -z < z0) or n >= 260 or y > 16. or y < 5. or abs(x - en_eje(-z)[0]) > 130.: continue      # solo los del tramo y cerca de la avenida
        a = nace(unreal.PointLight, 'farol_%d' % n, ue(x, y, z)); a.set_folder_path('faroles'); c = a.light_component
        c.set_mobility(unreal.ComponentMobility.MOVABLE); c.set_editor_property('intensity_units', unreal.LightUnits.CANDELAS); c.set_intensity(28. * s)
        c.set_light_color(unreal.LinearColor(.6 + .4 * r, .52 + .4 * g, .4 + .4 * b, 1.), False); c.set_cast_shadows(False); c.set_attenuation_radius(2800.); c.set_source_radius(18.); n += 1
    print('faroles', n, 'de', len(J['luces']))
    v = nace(unreal.PostProcessVolume, 'imagen'); v.set_editor_property('unbound', True); s = v.settings
    def pon(**kw):
        for k, x in kw.items():
            try: s.set_editor_property('override_' + k, True); s.set_editor_property(k, x)
            except Exception as e: print('  sin', k, str(e)[:70])
    pon(auto_exposure_method=unreal.AutoExposureMethod.AEM_MANUAL, auto_exposure_bias=EXP, auto_exposure_apply_physical_camera_exposure=False,
        dynamic_global_illumination_method=unreal.DynamicGlobalIlluminationMethod.LUMEN, reflection_method=unreal.ReflectionMethod.LUMEN,
        lumen_scene_lighting_quality=2., lumen_scene_detail=2., lumen_final_gather_quality=2., lumen_reflection_quality=2., lumen_max_reflection_bounces=2,
        bloom_intensity=.55, vignette_intensity=.25, film_grain_intensity=0., scene_fringe_intensity=0., motion_blur_amount=0.)
    v.set_editor_property('settings', s)
    try: unreal.get_default_object(unreal.EditorPerformanceSettings).set_editor_property('throttle_cpu_when_not_foreground', False)
    except Exception as e: print('sin ajuste de fondo', str(e)[:80])
    print('guarda', les.save_current_level())


def en_eje(s):
    for a, b in zip(EJE, EJE[1:]):
        if s <= b[0] or b is EJE[-1]:
            t = (s - a[0]) / (b[0] - a[0]); return a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t, b[1] - a[1], b[2] - a[2]


def toma(t):
    """t de 0 a 1: va por los carriles que suben al norte, a la altura de un autobús de dos pisos, y voltea a los dos lados."""
    s = TRAMO[0] + (TRAMO[1] - TRAMO[0]) * t; x, z, tx, tz = en_eje(s); q = math.hypot(tx, tz); tx /= q; tz /= q
    nx, nz = -tz, tx                                    # normal del eje: hacia el oriente
    p = ue(x + nx * 5., 7.5, z + nz * 5.)      # a 7.5 m: a la altura de la calle atravesaba los autobuses parados
    giro = math.degrees(math.atan2(tz, tx)) + 42. * math.sin(t * math.pi * 3.) * (1. - .25 * t); cabeceo = -2. + 4. * math.sin(t * math.pi * 2.)
    return p, cabeceo, giro


def paseo():
    N = SEG * FPS
    for a in eas.get_all_level_actors():
        if a.get_actor_label() in ('cam_calle', 'sec_calle'): eas.destroy_actor(a)
    if EAL.does_asset_exist('/Game/Vegas/PaseoCalle'): EAL.delete_asset('/Game/Vegas/PaseoCalle')
    p0, pi, ya = toma(0.)
    cam = eas.spawn_actor_from_class(unreal.CineCameraActor, p0, unreal.Rotator(roll=0., pitch=pi, yaw=ya)); cam.set_actor_label('cam_calle'); cc = cam.get_cine_camera_component()
    fb = cc.get_editor_property('filmback'); fb.set_editor_property('sensor_width', 38.4); fb.set_editor_property('sensor_height', 21.6); cc.set_editor_property('filmback', fb)
    cc.set_editor_property('current_focal_length', 20.); cc.set_editor_property('current_aperture', 8.)
    fs = cc.get_editor_property('focus_settings'); fs.set_editor_property('focus_method', unreal.CameraFocusMethod.DISABLE); cc.set_editor_property('focus_settings', fs)
    seq = at.create_asset('PaseoCalle', '/Game/Vegas', unreal.LevelSequence, unreal.LevelSequenceFactoryNew())
    seq.set_display_rate(unreal.FrameRate(FPS, 1)); seq.set_playback_start(0); seq.set_playback_end(N + H)
    b = seq.add_possessable(cam); tr = b.add_track(unreal.MovieScene3DTransformTrack); s = tr.add_section(); s.set_range(0, N + H); ch = s.get_all_channels()
    for f in [-H] + list(range(0, N + 1, 6)):
        p, pi, ya = toma(max(f, 0) / N)
        for i, v in ((0, p.x), (1, p.y), (2, p.z), (3, 0.), (4, pi), (5, ya)): ch[i].add_key(unreal.FrameNumber(f + H), v)
    try: cut = seq.add_track(unreal.MovieSceneCameraCutTrack)
    except Exception: cut = seq.add_master_track(unreal.MovieSceneCameraCutTrack)
    cs = cut.add_section(); cs.set_range(0, N + H); cs.set_camera_binding_id(seq.get_binding_id(b))
    act = eas.spawn_actor_from_class(unreal.LevelSequenceActor, unreal.Vector(0, 0, 300)); act.set_actor_label('sec_calle'); act.set_sequence(seq)
    ps = act.get_editor_property('playback_settings'); ps.set_editor_property('auto_play', True); act.set_editor_property('playback_settings', ps)
    print('BugItGo %d %d %d %.2f %.2f 0  | campo de visión horizontal %.1f | cuadros %d' % (p0.x, p0.y, p0.z, pi, ya, math.degrees(2 * math.atan(38.4 / 2 / 20.)), N + H))
    print('guarda', EAL.save_directory('/Game/Vegas', only_if_is_dirty=True, recursive=True), les.save_current_level())


for nombre, f in (('importa', importa), ('mats', mats), ('monta', monta), ('paseo', paseo)):
    if nombre in PASOS: intenta(nombre, f)
