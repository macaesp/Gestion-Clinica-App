const fs=require('node:fs'),path=require('node:path'),crypto=require('node:crypto');
const dir=path.resolve(__dirname,'../private');
fs.mkdirSync(dir,{recursive:true});
const salt=Buffer.alloc(16).toString('base64');
const hash=crypto.pbkdf2Sync('PruebaChat123!',Buffer.alloc(16),120000,32,'sha1').toString('base64');
fs.writeFileSync(path.join(dir,'test-accounts.json'),JSON.stringify(['a','b','c'].map(x=>({
 rut:'chat-test-'+x,nombre:'Cuenta de prueba '+x,rol:'FUNCIONARIO',activo:true,passwordHash:hash,salt
}))));
console.log('Fixture preparada en private/test-accounts.json. Usar solo con la base de datos chat-test y el puerto 3001.');
