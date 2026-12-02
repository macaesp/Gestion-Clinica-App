// Servicio simulado de la actividad. No lee la base de datos ni credenciales.
const http = require('node:http');
const fs = require('node:fs');
const path = require('node:path');
const datos = fs.readFileSync(path.join(__dirname, 'funcionarios.json'));
const port = Number(process.env.PORT || 3000);
const delay = Number(process.env.API_DELAY_MS || 800);
const server = http.createServer((req, res) => {
  res.setHeader('Content-Type', 'application/json; charset=utf-8');
  if (req.url !== '/funcionarios') {
    res.writeHead(404); return res.end(JSON.stringify({error: 'Endpoint no encontrado'}));
  }
  if (req.method !== 'GET') {
    res.setHeader('Allow', 'GET');
    res.writeHead(405); return res.end(JSON.stringify({error: 'Usa GET'}));
  }
  setTimeout(() => {
    if (process.env.API_ERROR === '1') {
      res.writeHead(503); res.end(JSON.stringify({error: 'Error simulado para la defensa'}));
    } else {
      res.writeHead(200); res.end(datos);
    }
  }, delay);
});
server.on('error', error => { console.error(error.message); process.exitCode = 1; });
server.listen(port, '127.0.0.1', () => console.log(`API de prueba: http://127.0.0.1:${port}/funcionarios`));
