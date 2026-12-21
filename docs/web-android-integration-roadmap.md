# Hoja de ruta Web + Android AAX

## Estado confirmado
- La app Android es Kotlin + Jetpack Compose y funciona como MVP local.
- El backend web está en Cloudflare Pages + D1.
- Pages usa despliegues manuales y no tiene repositorio web vinculado.
- El ZIP web V24.8.5 incluye un Worker, pero falta verificar que coincide con el código desplegado.
- Preview D1 no es equivalente a producción y necesita reconciliación.

## Secuencia segura
1. Confirmar la versión exacta del Worker que sirve producción.
2. Inventariar rutas, métodos, payloads, respuestas, cookies, caducidad de sesión y errores.
3. Reconciliar staging con producción mediante migraciones aditivas, preservando tablas STAAX y con backup.
4. Crear cliente API Android tipado, con cookie/session manager, timeout, manejo de errores y política offline.
5. Integrar login/registro/verificación y lectura/edición de perfil.
6. Integrar torneos, inscripciones, clasificaciones y resultados.
7. Integrar temporadas y calendario.
8. Probar en Preview con cuentas de prueba; no usar operaciones destructivas en producción.
9. Autorizar y validar producción tras completar las pruebas.

## Fuera de alcance
No añadir chat ni mensajes privados internos: la comunidad se comunica por sus canales externos existentes. No incluir secrets de Cloudflare/Challonge/Resend en el APK. No adivinar rutas ni payloads; usar únicamente el contrato verificado.
