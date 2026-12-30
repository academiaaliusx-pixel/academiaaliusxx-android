# Academia Alius X — Android nativo

Aplicación Android nativa construida con Kotlin y Jetpack Compose. No utiliza WebView.

## Integración API
- API base: https://academiaaliusx.com/api/
- Sesión: cookie segura HttpOnly del Worker mediante CookieJar nativo de OkHttp.
- Operaciones: login/logout, sesión actual, torneos, inscripción/retirada, clasificación, equipos, solicitud/reclamación de equipo y perfil/renombrado.
- Las escrituras envían Origin y Referer del origen AAX, requeridos por el Worker.
- No se incluyen credenciales privilegiadas ni secretos de Cloudflare, Challonge o Resend.
- No se implementa chat privado interno.

## Versión
- versionName: 24.12.1
- versionCode: 25, superior al APK anterior con versionCode 24.

## Compilación
GitHub Actions usa JDK 17 y Gradle 8.9 fijado. El workflow ejecuta pruebas JVM, genera un APK debug y verifica firma/estructura. No es un APK release firmado para Google Play.

## Límites de verificación
La implementación usa rutas y payloads observados en el Worker incluido en AAX-Web-V24.12.1. El último deployment de Pages consultado fue anterior a esa versión; el contrato de producción y los flujos autenticados deben verificarse contra el Worker realmente desplegado antes de considerar esta compilación una release definitiva.
