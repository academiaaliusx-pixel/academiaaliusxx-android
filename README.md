# Academia Alius X — Android nativo

Aplicación Android nativa construida con Kotlin y Jetpack Compose. No utiliza WebView, Capacitor ni redirecciones a la web.

## Estado real

Esta rama contiene el MVP nativo. El perfil, los juegos seleccionados, las inscripciones y los torneos creados se guardan localmente en el dispositivo. Los torneos integrados son datos de demostración. La aplicación todavía no está conectada a las cuentas ni a los torneos reales de la web.

No presentar este APK como integrado con AAX hasta completar autenticación, sincronización y pruebas end-to-end con el backend desplegado.

## Seguridad e integración

- HTTPS obligatorio; no se permite tráfico cleartext.
- No se incluyen credenciales privilegiadas en el APK.
- `ApiEnvironment.API_CONTRACT_VERIFIED` permanece en `false` hasta confirmar que el código Worker revisado coincide con el despliegue de Pages.
- La base de Preview debe reconciliarse con producción antes de probar operaciones reales.
- La persistencia local y la copia de seguridad manual siguen disponibles como modo offline.

## Build

GitHub Actions usa JDK 17 y Gradle 8.9 fijado, compatible con Android Gradle Plugin 8.7.3. El workflow ejecuta pruebas unitarias, genera un APK **debug** y verifica firma y contenido del archivo. Este artefacto no es un APK release firmado para Google Play.

## Próximas fases

1. Confirmar el contrato real de Pages Worker.
2. Reconciliar D1 Preview de forma aditiva y con respaldo.
3. Añadir cliente API tipado, cookies/sesión y estados de error.
4. Integrar autenticación y perfil.
5. Integrar torneos, inscripciones y resultados.
6. Integrar temporadas y calendario.
7. Mantener la comunicación comunitaria mediante los canales externos existentes; no añadir chat privado interno.
