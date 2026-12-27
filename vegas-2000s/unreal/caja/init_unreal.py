# Va en <proyecto>/Content/Python/init_unreal.py: el editor lo corre al abrir.
# Buzón de órdenes: el editor ejecuta cada archivo /project/ue/cmd/*.py (una vez) y deja lo que imprime en el .out de al lado.
import unreal, os, glob, io, contextlib, traceback
_CMD = '/project/ue/cmd'
_G = {'unreal': unreal, '__name__': '__main__'}
def _tick(dt):
    try:
        for f in sorted(glob.glob(_CMD + '/*.py')):
            out = f[:-3] + '.out'
            if os.path.exists(out) or os.path.exists(out + '.tmp'):
                continue
            open(out + '.tmp', 'w').close()
            buf = io.StringIO()
            try:
                with contextlib.redirect_stdout(buf):
                    exec(compile(open(f).read(), f, 'exec'), _G)
                buf.write('\nOK\n')
            except Exception:
                buf.write('\n' + traceback.format_exc() + '\nERROR\n')
            open(out + '.tmp', 'w').write(buf.getvalue())
            os.rename(out + '.tmp', out)
            break
    except Exception:
        pass
os.makedirs(_CMD, exist_ok=True)
_h = unreal.register_slate_post_tick_callback(_tick)
unreal.log('buzon de ordenes listo en ' + _CMD)
