# Copiloto NX 1.2.0 — lote paquete, mapa, atajos, Drive y actualizaciones

## Cambio de paquete
- Nuevo applicationId: `com.cloudnx.copiloto` (namespace interno se mantiene `com.example` para no mover todo el código).
- Android lo trata como app nueva: antes de instalar, en la app anterior usa Ajustes → Guardar respaldo en Drive; instala la nueva, completa bienvenida mínima si lo pide y usa Restaurar respaldo. El JSON sigue compatible.
- No desinstales la anterior hasta confirmar que la nueva restauró moto, gasolina, servicios, viajes y gastos. Las fotos de documentos no viajan en el JSON.

## Google Drive automático diario
Falta OAuth real. Pasos de Nando en Google Cloud Console:
1. Crear proyecto y habilitar Google Drive API.
2. Pantalla de consentimiento OAuth externa, app "Copiloto NX", correo de soporte que no exponga datos innecesarios.
3. Credencial OAuth tipo Android: paquete `com.cloudnx.copiloto` + SHA-1 de la llave de firma usada.
4. Alcance recomendado: `drive.appdata` (carpeta privada de la app).
5. Con eso se conecta el botón "Conectar Google Drive" y el WorkManager diario sube el JSON generado.

## Actualizaciones internas
- La app busca `https://api.github.com/repos/ingenando/Bikerly/releases/latest`.
- Como el repo es privado, sin token responde 404 y la app lo explica. Nunca metas un token de GitHub en el APK.
- Opciones seguras: repo público solo para releases/APK firmado, endpoint en Cloud NX que sirva el APK, o descarga manual.
- Para publicar una Release útil: tag `v1.2.1`, adjuntar APK firmado con la misma llave siempre y notas de cambios.

## Workflow de Release (si Nando quiere crearlo; Muse no tiene permiso de workflows)
Crear `.github/workflows/release.yml` en GitHub con un workflow que compile `assembleRelease` al crear tag `v*`, firme con secretos de GitHub Actions cargados por Nando y adjunte el APK a la Release. No subir keystore ni contraseñas al repo.
