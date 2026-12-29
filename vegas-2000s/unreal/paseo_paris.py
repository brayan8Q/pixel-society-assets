# Corre DENTRO del editor de Unreal, con la cuadra armada:   ue_py paseo_paris 60 < paseo_paris.py
# Cámara que camina de la banqueta al casino del Paris (secuencia /Game/Vegas/PaseoParis). Se reproduce sola al empezar el juego.
# Grabar y convertir a video: caja/graba_paseo.sh. Los primeros H cuadros la cámara está quieta (la luz se asienta) y se cortan.
import math, unreal
FPS, H, N = 30, 60, 810
#   t      x     y     z    mira x, y, z    (metros, ejes de Blender)
K = [(0., 22.5, 192., 1.85, 50., 226., 17.), (.12, 24., 198., 1.85, 46., 222., 13.), (.26, 31., 209., 1.85, 47., 222., 7.), (.36, 38.6, 219., 1.85, 54., 221., 3.4), (.46, 46.5, 220.8, 1.85, 62., 221.2, 3.2), (.54, 52.6, 220.8, 1.85, 64., 222., 3.8),
     (.63, 55.6, 221., 1.85, 66., 222.6, 6.8), (.73, 57.9, 218.6, 1.85, 69., 210., 4.6), (.82, 58.5, 215.6, 1.8, 61., 206.5, 2.4), (.9, 58.3, 213.7, 1.7, 57.8, 210.5, 1.35), (1., 57.9, 212.6, 1.55, 57.5, 210.5, 1.25)]


def interp(t):
    i = max(j for j in range(len(K) - 1) if K[j][0] <= t); a, b = K[i], K[i + 1]; p = K[max(i - 1, 0)]; q = K[min(i + 2, len(K) - 1)]; h = b[0] - a[0]; u = (t - a[0]) / h; r = []
    for c in range(1, 7):
        m0 = (b[c] - p[c]) / (b[0] - p[0]) * h; m1 = (q[c] - a[c]) / (q[0] - a[0]) * h
        r.append((2 * u**3 - 3 * u**2 + 1) * a[c] + (u**3 - 2 * u**2 + u) * m0 + (3 * u**2 - 2 * u**3) * b[c] + (u**3 - u**2) * m1)
    return r


def pose(f):
    x, y, z, mx, my, mz = interp(min(max(f, 0) / (N - 60), 1.)); z += .018 * math.sin(f * .33); dx, dy, dz = mx - x, -(my - y), mz - z
    return unreal.Vector(x * 100, -y * 100, z * 100), math.degrees(math.atan2(dz, math.hypot(dx, dy))), math.degrees(math.atan2(dy, dx))


eas = unreal.get_editor_subsystem(unreal.EditorActorSubsystem); les = unreal.get_editor_subsystem(unreal.LevelEditorSubsystem); EAL = unreal.EditorAssetLibrary
for a in eas.get_all_level_actors():
    if a.get_actor_label() in ('cam_paseo', 'sec_paseo'): eas.destroy_actor(a)
if EAL.does_asset_exist('/Game/Vegas/PaseoParis'): EAL.delete_asset('/Game/Vegas/PaseoParis')
p, pi, ya = pose(0); cam = eas.spawn_actor_from_class(unreal.CineCameraActor, p, unreal.Rotator(roll=0., pitch=pi, yaw=ya)); cam.set_actor_label('cam_paseo'); cc = cam.get_cine_camera_component()
fb = cc.get_editor_property('filmback'); fb.set_editor_property('sensor_width', 36.); fb.set_editor_property('sensor_height', 20.25); cc.set_editor_property('filmback', fb); cc.set_editor_property('current_focal_length', 20.); cc.set_editor_property('current_aperture', 11.)
fs = cc.get_editor_property('focus_settings'); fs.set_editor_property('focus_method', unreal.CameraFocusMethod.DISABLE); cc.set_editor_property('focus_settings', fs)
seq = unreal.AssetToolsHelpers.get_asset_tools().create_asset('PaseoParis', '/Game/Vegas', unreal.LevelSequence, unreal.LevelSequenceFactoryNew()); seq.set_display_rate(unreal.FrameRate(FPS, 1)); seq.set_playback_start(0); seq.set_playback_end(N + H)
b = seq.add_possessable(cam); s = b.add_track(unreal.MovieScene3DTransformTrack).add_section(); s.set_range(0, N + H); ch = s.get_all_channels(); ant = None
for f in [-H] + list(range(0, N + 1, 3)):
    p, pi, ya = pose(f)
    if ant is not None:
        while ya - ant > 180: ya -= 360
        while ya - ant < -180: ya += 360
    ant = ya
    for i, v in ((0, p.x), (1, p.y), (2, p.z), (3, 0.), (4, pi), (5, ya)): ch[i].add_key(unreal.FrameNumber(f + H), v)
try: cut = seq.add_track(unreal.MovieSceneCameraCutTrack)
except Exception: cut = seq.add_master_track(unreal.MovieSceneCameraCutTrack)
cs = cut.add_section(); cs.set_range(0, N + H); cs.set_camera_binding_id(seq.get_binding_id(b))
act = eas.spawn_actor_from_class(unreal.LevelSequenceActor, unreal.Vector(0, 0, 300)); act.set_actor_label('sec_paseo'); act.set_sequence(seq); ps = act.get_editor_property('playback_settings'); ps.set_editor_property('auto_play', True); act.set_editor_property('playback_settings', ps)
print('paseo', les.save_current_level(), EAL.save_asset('/Game/Vegas/PaseoParis'))
