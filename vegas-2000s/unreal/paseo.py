# Corre DENTRO del editor de Unreal (ue_py paseo 40 < paseo.py).
# Crea una cámara que rodea la mesa (secuencia /Game/Vegas/Paseo) y la deja reproduciéndose sola al empezar el juego.
# Los primeros H cuadros la cámara está quieta: es el tiempo que tarda la luz (Lumen) en asentarse; se cortan del video.
#   grabar:  ue_juego.sh "BugItGo 334 155 205 -15 -158 0" 65 13 30      (390 cuadros de 1920x1200 a 30 por segundo)
#   video:   ffmpeg -framerate 30 -start_number 90 -i MovieFrame%05d.png -c:v libx264 -crf 17 -pix_fmt yuv420p paseo.mp4
import math, unreal
N, FPS, H = 300, 30, 90
C = unreal.Vector(0., 20., 100.)                      # a dónde mira: centro de la mesa (cm)
def punto(t):                                          # t de 0 a 1
    s = t * t * (3 - 2 * t)                            # arranque y frenado suaves
    a = math.radians(22. + 80. * s); r = 360. - 110. * s; z = 205. - 50. * s
    return unreal.Vector(C.x + r * math.cos(a), C.y + r * math.sin(a), z)
def mira(p):
    d = C - p; h = math.hypot(d.x, d.y)
    return math.degrees(math.atan2(d.z, h)), math.degrees(math.atan2(d.y, d.x))        # cabeceo, giro
eas = unreal.get_editor_subsystem(unreal.EditorActorSubsystem)
for a in eas.get_all_level_actors():
    if a.get_actor_label() in ('cam_paseo', 'sec_paseo'): eas.destroy_actor(a)
if unreal.EditorAssetLibrary.does_asset_exist('/Game/Vegas/Paseo'): unreal.EditorAssetLibrary.delete_asset('/Game/Vegas/Paseo')
p0 = punto(0.); pi, ya = mira(p0)
cam = eas.spawn_actor_from_class(unreal.CineCameraActor, p0, unreal.Rotator(roll=0., pitch=pi, yaw=ya)); cam.set_actor_label('cam_paseo')
cc = cam.get_cine_camera_component()
fb = cc.get_editor_property('filmback'); fb.set_editor_property('sensor_width', 38.4); fb.set_editor_property('sensor_height', 24.); cc.set_editor_property('filmback', fb)
cc.set_editor_property('current_focal_length', 30.); cc.set_editor_property('current_aperture', 8.)
fs = cc.get_editor_property('focus_settings'); fs.set_editor_property('focus_method', unreal.CameraFocusMethod.DISABLE); cc.set_editor_property('focus_settings', fs)
seq = unreal.AssetToolsHelpers.get_asset_tools().create_asset('Paseo', '/Game/Vegas', unreal.LevelSequence, unreal.LevelSequenceFactoryNew())
seq.set_display_rate(unreal.FrameRate(FPS, 1)); seq.set_playback_start(0); seq.set_playback_end(N + H)
b = seq.add_possessable(cam)
tr = b.add_track(unreal.MovieScene3DTransformTrack); s = tr.add_section(); s.set_range(0, N + H)
ch = s.get_all_channels()
for f in [-H] + list(range(0, N + 1, 5)):
    p = punto(max(f, 0) / N); pi, ya = mira(p)
    for i, v in ((0, p.x), (1, p.y), (2, p.z), (3, 0.), (4, pi), (5, ya)): ch[i].add_key(unreal.FrameNumber(f + H), v)
try: cut = seq.add_track(unreal.MovieSceneCameraCutTrack)
except Exception: cut = seq.add_master_track(unreal.MovieSceneCameraCutTrack)
cs = cut.add_section(); cs.set_range(0, N + H)
cs.set_camera_binding_id(seq.get_binding_id(b))
act = eas.spawn_actor_from_class(unreal.LevelSequenceActor, unreal.Vector(0, 0, 300)); act.set_actor_label('sec_paseo'); act.set_sequence(seq)
ps = act.get_editor_property('playback_settings'); ps.set_editor_property('auto_play', True); act.set_editor_property('playback_settings', ps)
print('p0', round(p0.x), round(p0.y), round(p0.z), round(pi, 2), round(ya, 2))
print('guarda', unreal.EditorAssetLibrary.save_directory('/Game/Vegas', only_if_is_dirty=True, recursive=True), unreal.get_editor_subsystem(unreal.LevelEditorSubsystem).save_current_level())
