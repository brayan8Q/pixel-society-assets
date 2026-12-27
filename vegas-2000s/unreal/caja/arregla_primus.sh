#!/bin/bash
# Compila una copia corregida de primus_vk 1.6.4 (la capa que lleva la imagen de la tarjeta NVIDIA a la pantalla del escritorio).
# La original aborta ("Layouts don't match at all") cuando las dos tarjetas redondean distinto el tamaño de la imagen,
# por ejemplo con ventanas cuyo alto no es múltiplo de 4, y con eso se cierra el editor. Deja /project/ue/primus/lib/libprimus_vk.so.1
set -e; export DEBIAN_FRONTEND=noninteractive
apt-get install -y --no-install-recommends git g++ make libvulkan-dev libx11-dev libwayland-dev libxcb1-dev libxrandr-dev
mkdir -p /project/ue/primus/lib && cd /project/ue/primus && [ -d src ] || git clone -q --depth 1 --branch v1.6.4 https://github.com/felixdoerre/primus_vk src
cd src && git checkout -q primus_vk.cpp && python3 - <<'PY'
p = 'primus_vk.cpp'; s = open(p).read()
a = '''    if(rendered_layout.size/rendered_layout.rowPitch != display_layout.size/display_layout.rowPitch){
      TRACE("Layouts don't match at all");
      throw std::runtime_error("Layouts don't match at all");
    }
'''
b = '''    // Las dos tarjetas pueden redondear distinto el alto y el ancho de la imagen (p. ej. a múltiplos de 4):
    // se copian solo las filas y los bytes que existen en las dos, en vez de abortar.
    VkDeviceSize rendered_rows = (rendered_layout.size + rendered_layout.rowPitch - 1)/rendered_layout.rowPitch;
    VkDeviceSize display_rows = (display_layout.size + display_layout.rowPitch - 1)/display_layout.rowPitch;
    VkDeviceSize copy_rows = rendered_rows < display_rows ? rendered_rows : display_rows;
'''
assert a in s; s = s.replace(a, b)
a2 = s[s.index('    if(rendered_layout.rowPitch == display_layout.rowPitch){\n      std::memcpy(display_start, rendered_start, rendered_layout.size);'):s.index('    TRACE_PROFILING_EVENT(index, "memcpy done");')]
b2 = '''    if(rendered_layout.rowPitch == display_layout.rowPitch){
      std::memcpy(display_start, rendered_start, rendered_layout.size < display_layout.size ? rendered_layout.size : display_layout.size);
    }else{
      VkDeviceSize minRowPitch = rendered_layout.rowPitch;
      if(display_layout.rowPitch < minRowPitch){
	minRowPitch = display_layout.rowPitch;
      }
      for(VkDeviceSize row = 0; row < copy_rows; row++){
	VkDeviceSize src = row * rendered_layout.rowPitch, dst = row * display_layout.rowPitch, n = minRowPitch;
	if(src + n > rendered_layout.size) n = rendered_layout.size - src;
	if(dst + n > display_layout.size) n = display_layout.size - dst;
	std::memcpy(display_start + dst, rendered_start + src, n);
      }
    }
'''
open(p, 'w').write(s.replace(a2, b2))
PY
make libprimus_vk.so && cp libprimus_vk.so /project/ue/primus/lib/libprimus_vk.so.1 && echo "LISTO: /project/ue/primus/lib/libprimus_vk.so.1"
