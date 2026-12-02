# API simulada de funcionarios

Desde la raíz del proyecto: `node api-simulada/server.cjs`.

GET http://127.0.0.1:3000/funcionarios devuelve el array de `funcionarios.json`. En Android Emulator se usa http://10.0.2.2:3000/funcionarios. Reiniciar el servicio después de editar el JSON. No requiere npm install.

Variables opcionales: PORT (3000), API_DELAY_MS (800), API_ERROR (1 para simular HTTP 503). El servidor escucha solo en 127.0.0.1. Contiene únicamente datos ficticios, no autenticación ni información clínica real.

Ver `docs/DEFENSA_DSY1105.md` para ejecutar, explicar y modificar la integración.
