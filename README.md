# Mis grabaciones para Android

Aplicación sin root para guardar y reproducir acciones repetitivas mediante el servicio de accesibilidad de Android (Android 8 o posterior).

## Uso

1. Instala el APK de Releases y abre **Mis grabaciones**.
2. Activa el servicio **Mis grabaciones** en los ajustes de accesibilidad. La burbuja flotante aparecerá cuando el servicio esté activo; arrástrala para moverla.
3. Abre la app que quieras usar, toca la burbuja y pulsa **Grabar**. Realiza las acciones; después toca la burbuja y **Guardar**.
4. En la app puedes renombrar o eliminar grabaciones, establecer el número de repeticiones y la cuenta atrás. Para reproducir, abre la app de destino y usa la burbuja para reproducir la última grabación, o inicia una desde la lista y vuelve a la app de destino antes de que termine la cuenta atrás. La burbuja permite detener la reproducción.
5. Para ocultar la burbuja sin desactivar accesibilidad, tócala y elige **Ocultar burbuja**. Si hay una grabación en curso se guarda; si se está reproduciendo, se detiene. Abre de nuevo la app para mostrar la burbuja.

Android no ofrece a una app normal acceso global a todos los toques de otras apps. Se registran los eventos de pulsación y desplazamiento que las apps exponen a accesibilidad, usando el centro del elemento y una aproximación del desplazamiento. Por ello no se detectan todos los gestos ni se garantiza compatibilidad con juegos, teclados, vistas personalizadas o todas las apps. Los desplazamientos sin dirección detectable se omiten. La reproducción usa coordenadas relativas: mantén la misma orientación, tamaño de pantalla y disposición; la app de destino debe estar abierta y en el estado apropiado. No se registra texto, contraseñas, imágenes ni vídeo. Las grabaciones se guardan localmente; al desinstalar la app se borran.

El servicio necesita permiso de accesibilidad para observar los eventos y ejecutar gestos. No usa Internet ni sube grabaciones.

Desde la versión 1.3, la aplicación intenta mantener la burbuja disponible mediante un servicio en primer plano con una notificación. Android o el fabricante aún pueden detener servicios, especialmente al forzar la detención de la app. El permiso de notificaciones permite mostrar el aviso del servicio.

## Compilación

Con JDK 17, Android SDK 35 y Gradle 8.9: `gradle assembleDebug`. El flujo de GitHub Actions compila un APK de lanzamiento firmado y lo publica al crear una etiqueta `v*`. La firma se configura mediante secretos de GitHub Actions; guarda una copia privada de la clave, pues se necesita para publicar actualizaciones compatibles. La versión 1.1.0 usa una firma distinta de la versión 1.0.0 de depuración: si llegaste a instalar esa versión, tendrás que desinstalarla antes (y perderás sus grabaciones). La firma no garantiza que Play Protect acepte un APK distribuido fuera de Google Play.
