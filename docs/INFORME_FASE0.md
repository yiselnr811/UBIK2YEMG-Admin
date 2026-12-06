# UBIK2YEMG Admin — Informe de entrega (fases 0–10 en un solo paso)

## Estado honesto
- El código **no se ha compilado ni probado** (sin red ni Gradle donde se generó). La primera ejecución de GitHub Actions dirá qué falla; corregir hasta que `build` quede en verde antes de dar nada por terminado.
- **Contrato de API NO verificado.** GitHub bloqueó la lectura de `app/api/**`. Todas las rutas y nombres de campo están en `core/network/ApiRoutes.kt` (rutas, login, cabecera de auth) y en los mapeadores tolerantes de `domain/Models.kt`. Corregir solo esos archivos tras leer el backend real.
- Autenticación asumida: `POST login` con `email`/`password` → `token` Bearer. Si el backend usa cookies, ajustar `AuthInterceptor`.

## Implementado
Auth y sesión cifrada · roles · dashboard con datos reales · productos CRUD · inventario (físico/reservado/disponible/pendiente, entradas/salidas/ajuste con `expected`) · pedidos de solo lectura con los estados reales · catálogo individual + marketplace con exclusión automática · canales/campañas · estadísticas · caché Room + cola persistente + WorkManager + Idempotency-Key · indicadores de conexión/última sincronización · CI con Debug, tests, lint y Release manual.

## Decisiones
- Inventario nunca se modifica en local: la UI solo cambia tras confirmación del servidor; offline queda "Pendiente de confirmación".
- Pedidos: sin transiciones de estado ni pagos (no verificado qué admite el backend).
- Cerrar sesión borra caché y cola pendiente (separación entre negocios).
- Release: usa secrets `YEMG_KEYSTORE_BASE64`, `YEMG_KEYSTORE_PASSWORD`, `YEMG_KEY_ALIAS`, `YEMG_KEY_PASSWORD`; renombrar en `android.yml` si los existentes tienen otros nombres.

## Riesgos / pendientes
Rutas y campos no verificados · sin idempotencia confirmada en backend · sin resolución de conflictos más allá de marcar CONFLICT · sin icono de launcher · sin pruebas de UI.
