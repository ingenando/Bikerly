# Copiloto NX 1.5.0 — Respaldo real en Google Drive

- Autorización con AuthorizationClient y un solo alcance: `drive.appdata`.
- Cliente OAuth Android reconocido por paquete `com.cloudnx.copiloto` y SHA-1 de la llave release; no hay client secret en la app ni en el repositorio.
- Ajustes: conectar/desconectar cuenta, respaldar ahora, restaurar último respaldo y respaldo diario automático con WorkManager cuando la cuenta está conectada.
- El respaldo vive en `appDataFolder`, la carpeta privada de la app en Drive, como `copiloto-nx-respaldo.json`. Si ya existe, se actualiza el mismo archivo.
- Se conserva el respaldo manual JSON con selector de archivos.
- Estado y errores cortos en Ajustes; logs sanitizados sin correos, tokens ni contenido del respaldo.
- Las fotos de documentos/recibos no viajan en el JSON, solo sus metadatos.

## Prueba en teléfono

1. Instalar la versión firmada 1.5.0 sobre la anterior.
2. Ajustes → Conectar Google Drive y autorizar la cuenta de prueba.
3. Respaldar ahora y confirmar el mensaje de éxito y la hora del último respaldo.
4. Activar Respaldo diario.
5. Restaurar último respaldo solo si se acepta reemplazar los datos locales.
6. Desconectar y confirmar que el respaldo diario se apaga.
