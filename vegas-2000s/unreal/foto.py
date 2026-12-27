# Corre DENTRO del editor de Unreal: toma una foto desde una cámara del nivel (las que pone monta_mesa.py).
# Antes de mandarlo se cambia CAMARA y SALIDA (ue_py sustituye nada: se edita el texto con sed).
import unreal
CAMARA, SALIDA, ANCHO, ALTO, ESPERA = 'cam_tres', '/project/ue/out/tres.png', 1920, 1200, 6.
eas = unreal.get_editor_subsystem(unreal.EditorActorSubsystem)
cam = next((a for a in eas.get_all_level_actors() if a.get_actor_label() == CAMARA), None)
print('camara', CAMARA, bool(cam))
if cam:
    ues = unreal.get_editor_subsystem(unreal.UnrealEditorSubsystem)
    ues.set_level_viewport_camera_info(cam.get_actor_location(), cam.get_actor_rotation())      # el visor se queda ahí para que la luz termine de asentarse
    print('foto', unreal.AutomationLibrary.take_high_res_screenshot(ANCHO, ALTO, SALIDA, camera=cam, delay=ESPERA))
