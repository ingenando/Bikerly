# Copiloto NX 1.5.3

- Pantalla de Actualizaciones estilo actualización de Android: un solo botón
  «‹ Ajustes» (sin duplicado Volver/Cerrar), ícono grande animado, versión
  actual, estado claro de búsqueda / al día / disponible / error.
- Descarga del APK con barra de progreso, porcentaje y MB descargados.
- Revisión automática diaria con WorkManager (red conectada, batería no baja):
  notifica solo cuando hay una versión nueva en GitHub Releases, sin repetir
  la misma versión y respetando el permiso de notificaciones. Al tocar la
  notificación se abre Ajustes → Actualizaciones.
- Corrección: Finalizar viaje siempre guarda el viaje en historial (Room),
  incluso viajes cortos o sin distancia / con menos de dos puntos GPS, y
  muestra la confirmación de odómetro. Antes esos viajes se descartaban en
  silencio.
- Logs sanitizados de búsqueda, descarga, revisión automática y guardado.
