# Mis grabaciones para Android

Aplicación sin root para guardar y reproducir acciones repetitivas mediante el servicio de accesibilidad de Android (Android 8 o posterior).

## Uso

1. Instala el APK de Releases y abre **Mis grabaciones**.
2. Activa el servicio **Mis grabaciones** en los ajustes de accesibilidad. La burbuja flotante aparecerá cuando el servicio esté activo; arrástrala para moverla.
3. Abre la app que quieras usar, toca la burbuja y pulsa **Grabar**. Realiza las acciones; después toca la burbuja y **Guardar**.
4. En la app puedes renombrar o eliminar grabaciones, establecer el número de repeticiones y la cuenta atrás. Para reproducir, abre la app de destino y usa la burbuja para reproducir la última grabación, o inicia una desde la lista y vuelve a la app de destino antes de que termine la cuenta atrás. La burbuja permite detener la reproducción.

Android no ofrece a una app normal acceso global a todos los toques de otras apps. Se registran los eventos de pulsación y desplazamiento que las apps exponen a accesibilidad, usando el centro del elemento y una aproximación del desplazamiento. Por ello no se detectan todos los gestos ni se garantiza compatibilidad con juegos, teclados, vistas personalizadas o todas las apps. Los desplazamientos sin dirección detectable se omiten. La reproducción usa coordenadas relativas: mantén la misma orientación, tamaño de pantalla y disposición; la app de destino debe estar abierta y en el estado apropiado. No se registra texto, contraseñas, imágenes ni vídeo. Las grabaciones se guardan localmente; al desinstalar la app se borran.

El servicio necesita permiso de accesibilidad para observar los eventos y ejecutar gestos. No usa Internet ni sube grabaciones.

## Compilación

Con JDK 17, Android SDK 35 y Gradle 8.9: `gradle assembleDebug`. El flujo de GitHub Actions compila el APK y lo publica al crear una etiqueta `v*`. El APK usa la firma de depuración generada en el entorno de compilación, por lo que una compilación posterior puede requerir desinstalar la versión anterior si su firma cambia.
