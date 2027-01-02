// saca los datos de los lugares como JSON, para las herramientas de Python
global.window=global;require('../../monito/gente/lugares.js');process.stdout.write(JSON.stringify(window.LUGARES));
