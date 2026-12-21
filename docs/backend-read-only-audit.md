# Auditoría backend AAX — actualización 2026-12-21

## Alcance y seguridad

Consulta de solo lectura de Cloudflare Pages, DNS, settings de zona, reglas de seguridad y esquemas D1. No se consultaron filas de usuarios, no se modificaron datos ni se aplicaron migraciones. Se revisó además el ZIP web V24.8.5 y el repositorio Android.

## Pages y origen del código

El proyecto Pages `academiaaliusx-app` está en modo de despliegue manual/ad hoc: no declara una fuente Git conectada. El deployment de producción observado más reciente tiene ID `2b2b5f27-f666-4858-911e-636a4699a430`, creado el 21-12-2026 a las 02:07 UTC. La metadata incluye el archivo de notas V24.8.5, aunque no permite comprobar el contenido de cada asset frente al ZIP fuente.

El ZIP V24.8.5 incluye `_worker.js`, pero no se puede certificar desde la metadata que sea byte por byte el Worker actualmente desplegado. Por eso el contrato API no se marca como verificado para producción.

## D1

Producción y Preview no son equivalentes. Producción contiene `users.public_id`, columnas Challonge en `tournaments` y tablas sociales/equipos/notificaciones. Preview carece de esas columnas y de varias tablas que el Worker consulta; a cambio, conserva tablas STAAX que no aparecen en la base de producción consultada.

No se encontró una tabla `schema_migrations` en las bases consultadas. La existencia de archivos SQL en el repositorio no acredita que se hayan aplicado en un orden concreto. Antes de migrar hay que comparar tablas, columnas, índices, triggers y FKs, hacer backup de staging y ejecutar solo cambios aditivos verificados.

No se leyeron filas de usuarios ni datos personales. No se ejecutó SQL de escritura.

## Seguridad Cloudflare

Se observó HTTPS forzado, SSL Full (strict), TLS mínimo 1.2, TLS 1.3 y HSTS activo. Existe un rate limit AAX para autenticación y recuperación. Los valores de secrets de producción están redactados por Cloudflare y no se copiaron ni modificaron. Preview no tiene variables/secrets equivalentes a producción.

## Contrato API

El ZIP V24.8.5 contiene el Worker y permite inspeccionar sus rutas y payloads como código fuente. Antes de integrar Android hay que confirmar que ese Worker coincide con el deployment activo y probar endpoints de lectura en Preview tras reconciliar el esquema. Las operaciones de escritura requieren pruebas controladas y autorización explícita.

## Android

El cliente nativo utiliza Kotlin y Jetpack Compose. Su MVP conserva perfil, juegos y torneos localmente; no hay cliente HTTP autenticado ni sincronización con cuentas web. `ApiEnvironment.API_CONTRACT_VERIFIED=false` se mantiene deliberadamente. El APK generado por el workflow actual es debug, no release firmado para distribución.

El workflow fallaba porque el runner utilizó Gradle 9.9.4 con Android Gradle Plugin 8.7.3/Kotlin 2.0.21. Se fija Gradle 8.9 en GitHub Actions. Se retiran los restos de Capacitor y la página `www/index.html` de redirección, que no eran utilizados por la app Compose.

## Pendiente

- Verificar el deployment Worker exacto.
- Reconciliar staging con producción sin borrar tablas STAAX ni datos.
- Probar API y autenticación en Preview.
- Implementar integración Android solo después de esas verificaciones.
- Mantener la comunidad en WhatsApp/Discord; no crear mensajería privada interna.
