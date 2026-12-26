# Copiloto NX 1.4.0

## GPS
- Se eliminó la regla fija de 18 m que descartaba tramos válidos a 60 km/h
  con actualizaciones de 1 s (~16.7 m), causando velocidad 0 y mitad de distancia.
- Nuevo análisis por tramo según tiempo, velocidad derivada, velocidad del
  sensor y precisión GPS. La distancia creíble se cuenta también a baja velocidad.
- Servicio en primer plano con actualizaciones de 1 s, velocidad suavizada sin
  caída instantánea a cero, métricas incrementales (sin reanalizar todo el viaje
  en cada punto) y publicación de puntos al mapa cada 5 s.
- Odómetro en vivo desde GPS y confirmación/corrección contra el tablero al
  finalizar; el viaje se guarda antes de pedir la confirmación.

## Mapa y detalle
- MapView se crea una vez y se reutiliza; ya no se recrea por punto ni se
  registra la carga de tiles en cada actualización.
- Mapa de detalle no interactivo dentro de la lista: sin congelamiento al
  hacer scroll. Pines propios Inicio (▶ verde) y Meta (⚑ azul).
- Resumen, gráficas, tipos de vía, promedio y altitud se recalculan desde los
  mismos puntos normalizados, también en viajes viejos.

## Registros
- Encabezado con app/versión, Android, dispositivo y fecha; permisos y batería;
  resumen GPS aceptados/rechazados con precisión/velocidad/distancia/intervalo,
  sin coordenadas; errores de mapa con límite de frecuencia; crashes saneados;
  rotación a 512 KiB y exportación.

## Firma y actualizaciones
- Firma release solo desde variables de entorno de GitHub Actions
  (`ANDROID_KEYSTORE_PATH`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`,
  `ANDROID_KEY_PASSWORD`). Sin secretos, release queda sin firmar en vez de fallar.
- El actualizador lee la última Release pública y prefiere `Copiloto-NX.apk`.

## Workflow pendiente (lo pega el dueño del repo)
Muse no tiene permiso para subir archivos de workflow. Crear/editar
`.github/workflows/android.yml` con el YAML entregado junto a este lote:
compila debug en cada push, compila release firmado desde los secretos,
verifica la firma con apksigner y, solo con tag `v*`, publica la Release
con el asset `Copiloto-NX.apk`. No crear tag hasta ver una corrida verde
con firma verificada.

## Otros
- Mantenimiento pregunta última vez (km/fecha) y calcula el próximo sin asumir hoy.
- Historial de gasolina visual: estación, Magna/Premium, barra de llenado.
- Apariencia Negro OLED / Blanco / Sistema (defecto Negro OLED) y tutorial rápido.
- Sin datos reales sembrados.
