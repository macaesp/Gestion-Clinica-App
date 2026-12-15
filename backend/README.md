# Backend Spring Boot — Gestión Clínica

API local de consulta y chat entre las cuentas existentes. Reemplaza el servidor Node en la ejecución habitual; la carpeta api-simulada se conserva como referencia histórica.

## Ejecutar
Requiere Java 21 o 25 y Maven 3.6.3 o posterior.
Desde esta carpeta:

```powershell
mvn clean verify
java -jar target/backend-1.0.0.jar
```

También se puede iniciar con `mvn spring-boot:run`. Para detenerlo: Ctrl+C.
No ejecutar Node y Spring Boot a la vez: ambos usan el puerto 3000.
Si el puerto está ocupado, detener el proceso correspondiente antes de iniciar el backend.

## Conexión con Android
- PC: GET http://127.0.0.1:3000/funcionarios
- Android Emulator: GET http://10.0.2.2:3000/funcionarios
- En la app: abrir el directorio remoto y pulsar Actualizar lista o Reintentar.
- Un teléfono físico no usa 10.0.2.2; esta configuración está preparada para el emulador.

Se mantiene el mismo puerto, ruta y JSON de FuncionarioDto: no hace falta cambiar la URL de Retrofit.

## Código para la defensa
FuncionarioController recibe GET /funcionarios → FuncionarioService → FuncionarioRepository carga funcionarios.json → Jackson transforma la lista en JSON.
En Android: Retrofit → Repository → ViewModel → StateFlow → Compose.
El endpoint /funcionarios es de solo lectura y contiene tres registros ficticios; el chat utiliza las cuentas importadas. No es un CRUD remoto ni una base de datos clínica. Los registros y documentos locales siguen guardándose en Room.

Para demostrar Error y Reintentar: detener Spring Boot, actualizar la lista en la app, esperar el error, volver a iniciar Spring Boot y pulsar Reintentar.
Para cambiar los datos: editar src/main/resources/funcionarios.json y volver a compilar/iniciar.

## Pruebas
`mvn verify` prueba con un servidor HTTP real en un puerto aleatorio: JSON y campos requeridos por Android, HTTP 405 para POST y HTTP 404 para rutas desconocidas.
En la raíz Android: `.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest`.

Spring Boot 3.5.16: https://docs.spring.io/spring-boot/3.5/system-requirements.html

## Chat entre cuentas existentes
Consulta en línea y la pestaña Mensajes muestran las cuentas activas importadas del dispositivo. Cada usuario entra con su contraseña habitual. El servidor comprueba el remitente y permite leer solamente sus conversaciones. No se inventan enfermeros ni respuestas automáticas.

Los mensajes se guardan en data/chat.mv.db; no eliminar esta carpeta. Las sesiones duran 8 horas y se invalidan al reiniciar el servidor. La pantalla consulta nuevos mensajes cada 2 segundos mientras está visible; no hay notificaciones cuando la app está cerrada.

Para importar o actualizar cuentas locales (Node 22.13+; aplicación debug, cierra la app antes):

    node tools/importar-cuentas.cjs SERIAL RUTA_ADB
    java -jar target/backend-1.0.0.jar --chat.accounts-file=private/accounts.json

La importación conserva los hashes PBKDF2 y no copia documentos ni expedientes. private y data se excluyen de Git. Al cambiar contraseñas o activar/desactivar cuentas locales, repetir la importación y reiniciar el servidor. El RUT identifica la misma cuenta entre importaciones; los IDs locales de Room no se usan como identidad de red.

Al iniciar normalmente no hace falta volver a importar:

    java -jar target/backend-1.0.0.jar

Funciona entre emuladores de este PC. Para dispositivos físicos o uso fuera del PC se requiere publicar el servidor con HTTPS y configurar la URL; no se ha publicado un servicio externo.

## Verificar el chat desde Android
Las pruebas unitarias de Android cubren autenticación de la API, recepción, reintentos, borradores y cierre de sesión.
Las pruebas HTTP del backend comprueban intercambio, privacidad, validación y revocación de sesiones.

Para la prueba de red del emulador, iniciar un segundo servidor aislado (no importar estos usuarios en la base de datos habitual):

    node tools/preparar-chat-pruebas.cjs
    java -jar target/backend-1.0.0.jar --server.port=3001 --spring.datasource.url=jdbc:h2:file:./data/chat-test --chat.accounts-file=private/test-accounts.json

Desde la raíz Android:

    .\gradlew.bat connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.chatBackendUrl=http://10.0.2.2:3001/

ChatBackendInstrumentedTest intercambia mensajes entre tres sesiones de prueba mediante Retrofit y Spring Boot.
ChatScreenInstrumentedTest verifica abrir conversación, recibir y enviar en Compose con datos aislados.
Sin el argumento chatBackendUrl se omite la prueba de red externa. Las demás pruebas pueden ejecutarse normalmente.

La base del servidor habitual es data/chat.mv.db; la base de pruebas es data/chat-test.mv.db. No mezclar ambas.
