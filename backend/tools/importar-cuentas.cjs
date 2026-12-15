// Copia las cuentas del dispositivo elegido. No muestra ni cambia contraseñas.
// Uso desde backend: node tools/importar-cuentas.cjs SERIAL RUTA_ADB
const fs = require('node:fs');
const path = require('node:path');
const os = require('node:os');
const {execFileSync} = require('node:child_process');
const {DatabaseSync} = require('node:sqlite');
const serial = process.argv[2];
const adb = process.argv[3] || 'adb';
if (!serial) throw new Error('Indica el serial del emulador o dispositivo.');
const root = path.resolve(__dirname, '..');
const temp = fs.mkdtempSync(path.join(os.tmpdir(), 'clinica-accounts-'));
const run = args => execFileSync(adb,['-s',serial,...args],{maxBuffer:64*1024*1024,stdio:['ignore','pipe','pipe']});
let database;
try {
    run(['shell','am','force-stop','com.example.gestionclinica']);
    const names=run(['shell','run-as','com.example.gestionclinica','ls','databases']).toString().split(/\s+/);
    for (const name of ['gestion_clinica.db','gestion_clinica.db-wal','gestion_clinica.db-shm']) {
        if(names.includes(name)) fs.writeFileSync(path.join(temp,name),run(['exec-out','run-as','com.example.gestionclinica','cat','databases/'+name]));
    }
    database=new DatabaseSync(path.join(temp,'gestion_clinica.db'));
    const rows=database.prepare('SELECT rut,nombre,rol,activo,passwordHash,salt FROM usuarios').all()
        .map(row=>({...row,activo:Boolean(row.activo)}));
    if(!rows.length) throw new Error('No hay cuentas para importar.');
    fs.mkdirSync(path.join(root,'private'),{recursive:true});
    fs.writeFileSync(path.join(root,'private','accounts.json'),JSON.stringify(rows),{mode:0o600});
    console.log('Cuentas preparadas para importar: '+rows.length+'. Reinicia Spring Boot con --chat.accounts-file=private/accounts.json');
} finally {
    if(database) database.close();
    // temp fue creado por este proceso dentro del directorio temporal.
    fs.rmSync(temp,{recursive:true,force:true});
}
