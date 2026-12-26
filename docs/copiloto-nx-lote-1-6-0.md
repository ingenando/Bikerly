# Copiloto NX 1.6.0

- GPS: servicio en primer plano con wake lock, START_STICKY, checkpoint cada 15 s y recuperación de viaje parcial si Android mata el proceso.
- Velocidad: suavizado según intervalo; la velocidad vieja caduca si el GPS se degrada.
- Logs: exportación con truncado `wt`, un solo encabezado, diagnóstico detallado opt-in con coordenadas solo en el log, compartir con permiso explícito.
- Diseño: Material 3 Expressive, color dinámico del fondo, Negro OLED/azul Pixel, Ajustes resumidos.
- Varias motos: migración Room v5 con `bikeId` en registros, moto activa y respaldo v2 compatible con v1.
- Perfil: agregar/cambiar moto e información de emergencia opcional solo local.
- Onboarding: sin datos de ejemplo; pregunta por copia de seguridad.
- Acerca de: créditos a Nando y Muse.

## Subida de diagnósticos a servidor (diseño, no endpoint falso)

No se incluyó un endpoint inventado. Para activarlo se necesita provisionar un receptor HTTPS en Cloud NX con: confirmación explícita por envío, límite de tamaño, retención corta, borrado tras revisión, autenticación/anti-abuso, logs sanitizados por defecto y coordenadas solo si el diagnóstico detallado está activado. Mientras tanto la app exporta/comparte el registro solo cuando el usuario lo pide.
