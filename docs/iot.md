# IoT: monitoreo de signos vitales con collares simulados

Bounded context `iot` (`com.vantara.platform.iot`). Cubre US030, US031, US044 y TS010 (EP007).
Diseño completo y decisiones en `proyecto/PROMPT-IOT-BACKEND.md` (secciones 1.3 y 2).

## Qué hace

- El ganadero **activa o quita el collar** de cada animal. Un animal tiene como máximo un collar (`COL-<arete>`).
- Con `iot.simulation.enabled=true`, cada `tick-seconds` (5 s) el backend **genera una lectura** por collar activo:
  base por animal derivada de su id, onda suave y ruido.
- Cada lectura se evalúa contra los umbrales (adulto o ternero, menor de seis meses calendario) y se guarda **solo en RAM**
  (últimas 60 por animal) para el monitor y el detalle.
- Cada 5 min se persiste **un resumen por animal** (prom/máx/mín de pulso y temperatura, n.º de muestras). Las lecturas
  individuales no se guardan nunca. Retención: 7 días (job diario a las 03:15 UTC).
- Las anomalías son **episodios**: abren tras 3 lecturas seguidas fuera de rango y se resuelven tras 3 dentro de rango.
  Un episodio puede escalar de `WARNING` a `CRITICAL`. Una anomalía crítica fuerza el volcado inmediato del intervalo.
- Al confirmar un episodio (o al escalar a crítico) se publica `AnomalyDetectedIntegrationEvent`, punto de enganche para
  la atención veterinaria automática de episodios críticos.
- **Alerta al ganadero (Fase 9):** `notifications` escucha el evento después del commit y crea un `HEALTH_ALERT` para el
  ganadero dueño, **también para advertencias**: un aviso al confirmarse el episodio y otro si escala a crítico.
  La notificación apunta al animal (`relatedEntity = Animal/<animalId>`); un fallo al notificar nunca deshace la anomalía.
- Los episodios de anomalía **no se borran** (poco volumen, historial clínico); solo los resúmenes tienen retención.
- Si livestock elimina un animal (`AnimalRemovedIntegrationEvent`), su collar se quita.

## Quién ve qué

| Rol | Ve | Gestiona collares |
|---|---|---|
| Ganadero (`ROLE_RANCHER`) | sus animales | sí, solo los propios |
| Veterinario (`ROLE_VETERINARIAN`) | animales vinculados a sus citas **programadas** (`scheduled`); una cita cancelada o completada ya no da acceso (D2, `VeterinaryContextFacade`) | no (403) |
| Otro rol | nada (403) | no |

Un animal ajeno o inexistente responde `404 ANIMAL_NOT_FOUND`. Todo pasa por `IotAccessPolicy`, que hoy permite a
cualquier ganadero o veterinario; ahí se conectará el plan de pago (D10, Fase 13).

## API (`/api/v1/iot`, JWT)

| Método y ruta | Rol | Respuesta |
|---|---|---|
| `GET /vitals` | ganadero / veterinario | `200 VitalsResource` |
| `GET /animals/{animalId}/vitals` | idem | `200 AnimalVitalsDetailResource`, `404` |
| `GET /anomalies?animalId=&from=&to=&severity=` | idem | `200 AnomalyResource[]` (más recientes primero) |
| `GET /reports?period=1h\|6h\|24h` | idem | `200 IotReportResource` (por defecto `1h`) |
| `GET /devices` | ganadero | `200 DeviceResource[]` |
| `PUT /devices/{animalId}` | ganadero dueño | `200 DeviceResource` (idempotente) |
| `DELETE /devices/{animalId}` | ganadero dueño | `204`, `404 DEVICE_NOT_FOUND` |
| `POST /animals/{animalId}/simulations` `{ "scenario": "FEVER" }` | ganadero dueño | `202`, `404 SIMULATION_NOT_FOUND` si la simulación está apagada |

Errores en el esquema único `{ code, message, details }`. Sin token: `401`.

### Ejemplo: `GET /vitals`

```json
{
  "summary": { "monitored": 2, "normal": 1, "warning": 0, "critical": 1, "noSignal": 0 },
  "animals": [
    {
      "animalId": "5f0c...", "earTag": "A-001", "name": "Lola", "lotId": "9a1...", "lotName": "Lote Norte",
      "breed": "Brahman", "ageGroup": "ADULT",
      "device": { "id": 1, "animalId": "5f0c...", "serial": "COL-A-001", "active": true, "status": "ONLINE",
                  "battery": 98, "signal": 84, "lastSeenAt": "2026-11-30T15:04:05Z", "activatedAt": "2026-11-30T13:00:00Z" },
      "latest": { "heartRate": 61, "temperature": 38.5, "recordedAt": "2026-11-30T15:04:05Z" },
      "status": "NORMAL",
      "thresholds": {
        "heartRate":   { "min": 48, "max": 84, "criticalMin": 40, "criticalMax": 110 },
        "temperature": { "min": 38.0, "max": 39.5, "criticalMin": 37.5, "criticalMax": 40.5 }
      },
      "heartRateSeries": [60, 61, 62],
      "temperatureSeries": [38.4, 38.5, 38.5]
    },
    { "animalId": "77b...", "earTag": "A-002", "name": "Nube", "device": null, "latest": null,
      "status": "NO_DEVICE", "heartRateSeries": [], "temperatureSeries": [] }
  ],
  "generatedAt": "2026-11-30T15:04:07Z"
}
```

### Ejemplo: `GET /reports?period=6h`

```json
{
  "period": "6h", "from": "2026-11-30T09:04:07Z", "to": "2026-11-30T15:04:07Z",
  "rows": [
    { "animalId": "5f0c...", "earTag": "A-001", "name": "Lola", "lotName": "Lote Norte",
      "heartRate": { "avg": 61.3, "max": 124.0, "min": 55.0 },
      "temperature": { "avg": 38.52, "max": 41.1, "min": 38.3 },
      "sampleCount": 4320, "anomalies": 1 }
  ]
}
```

## Reglas

| Concepto | Regla |
|---|---|
| Umbrales adulto | pulso 48-84 (crítico <40 o >110); temperatura 38-39,5 (crítico <37,5 o >40,5) |
| Umbrales ternero | pulso 70-120 (crítico <55 o >140); temperatura 38,5-39,5 (crítico <38 o >40,5) |
| Ternero | `hoy < fechaNacimiento + 6 meses` (misma regla que livestock y la web app) |
| Estado | sin collar activo `NO_DEVICE`; collar `OFFLINE`, señal 0, sin lectura o lectura de más de 120 s `NO_SIGNAL`; si no, el peor valor |
| Resumen del hato | `monitored` cuenta solo animales con collar activo |
| Reporte | animales que tienen o tuvieron collar; promedio ponderado por muestras, máx de máximos, mín de mínimos, más el intervalo abierto en RAM |
| Escenarios demo | `FEVER` (temperatura sobre el límite crítico, pulso +14), `TACHYCARDIA` (pulso sobre el límite crítico), `NO_SIGNAL` (el collar deja de transmitir); duran 24 lecturas (~2 min) |

## Configuración

| Propiedad | Variable | Por defecto |
|---|---|---|
| `iot.simulation.enabled` | `IOT_SIMULATION_ENABLED` | `false` |
| `iot.simulation.tick-seconds` | `IOT_SIMULATION_TICK_SECONDS` | `5` |
| `iot.simulation.scenario-ticks` | `IOT_SIMULATION_SCENARIO_TICKS` | `24` |
| `iot.summary.interval-minutes` | `IOT_SUMMARY_INTERVAL_MINUTES` | `5` |
| `iot.retention-days` | `IOT_RETENTION_DAYS` | `7` |
| `iot.anomaly.confirm-readings` / `clear-readings` | `IOT_ANOMALY_CONFIRM_READINGS` / `..._CLEAR_READINGS` | `3` / `3` |
| `iot.status.stale-seconds` | `IOT_STATUS_STALE_SECONDS` | `120` |
| `iot.live.buffer-size` | `IOT_LIVE_BUFFER_SIZE` | `60` |

En local, la simulación se enciende sin tocar `application-dev.properties`:

```powershell
$env:IOT_SIMULATION_ENABLED="true"
.\mvnw.cmd spring-boot:run
```

## Persistencia

Tablas nuevas (Hibernate las crea con `ddl-auto=update`; ninguna tabla existente cambia):

| Tabla | Clave / índices |
|---|---|
| `iot_devices` | único `animal_id`; índice `rancher_id` |
| `telemetry_summaries` | único `(animal_id, interval_start)` con upsert; índice `interval_start` (retención) |
| `iot_anomalies` | índices `(animal_id, detected_at)` y `resolved_at` |

Volumen: 12 collares ≈ 3.500 resúmenes/día, ≈ 25.000 filas con 7 días de retención.

## Despliegue (AWS)

- **Una sola instancia con la simulación activa**: el buffer en RAM y los schedulers no se coordinan entre instancias.
  Con varias instancias, `IOT_SIMULATION_ENABLED=true` solo en una (el upsert ya evita resúmenes duplicados).
- Todo en UTC (`Clock` compartido); los intervalos se alinean a múltiplos de 5 min.
- Apagado ordenado: `@PreDestroy` vuelca los intervalos abiertos; dar al menos 30 s de gracia al detener.
- Logs solo de transiciones (collar activado o quitado, episodio abierto, escalado o resuelto) y errores.
- Fuera de demo, dejar la simulación apagada.


## Atención veterinaria automática

Al abrir un episodio `CRITICAL` o escalar de `WARNING` a `CRITICAL`, el backend busca citas anteriores del mismo
animal y ganadero. Elige la más reciente cuyo veterinario sigue habilitado para iniciar sesión, tiene rol veterinario
y perfil; ante empate usa el identificador de cita. No selecciona profesionales sin relación previa. La cita se crea
con `origin = IOT`, estado `scheduled`, fecha `scheduledAt` igual a la detección del episodio en UTC y el ganadero
como solicitante; se enlaza el animal y se notifica al veterinario asignado con `relatedEntity = Appointment/<id>`.

Si no existe un profesional elegible, se persiste `PENDING_ASSIGNMENT` y se avisa al ganadero; no se crea cita ni se
notifica a ningún veterinario. La decisión queda en `iot_cares`, con clave primaria `anomaly_id` y referencia opcional
a la cita. **No existe todavía una interfaz de consulta o resolución de esta cola**: la notificación avisa al ganadero,
pero una cita creada manualmente no actualiza automáticamente la decisión pendiente.

La ingesta bloquea el collar en la base de datos y comprueba los episodios abiertos antes de crear uno. El procesador
bloquea la anomalía y usa su identificador como clave única de atención; los reintentos del mismo episodio no crean
otra cita, incluso si la anterior se completa o cancela. Una anomalía resuelta seguida por un episodio nuevo tiene un
identificador distinto. La anomalía, decisión, cita, vínculo y aviso veterinario participan en la transacción de ingesta;
un fallo los revierte. La alerta anterior del ganadero conserva su propia transacción posterior al commit. Los contadores
de confirmación y resolución siguen en memoria: se mantiene la restricción de una sola instancia simuladora y no se
promete coordinación completa de lecturas entre múltiples instancias.

**Contrato:** `GET /api/v1/appointments` puede devolver el nuevo valor `IOT` en el campo `origin` existente, sin cambios
estructurales. El origen `IOT` está reservado para citas automáticas y no se admite al crear una cita por POST. El cliente debe aceptar ese valor para identificarlo y mostrarlo; las notificaciones y la asociación de
animales usan sus endpoints existentes. No se cambió el valor predeterminado de `IOT_SIMULATION_ENABLED`.

### Migración del origen de citas en MySQL

Para actualizar una base existente, usa la [migración de origen IoT](../database/migrations/2026-11-30-appointments-origin-iot.sql). El script de creación `database/veterinary-and-health.sql` recrea tablas y se reserva para instalaciones de demostración.

1. Selecciona la base de VANTARA. Ejecuta `SELECT DATABASE(), VERSION(), @@version_comment` y `SHOW CREATE TABLE appointments`. Verifica MySQL 8.0.16 o superior, InnoDB y el `CHECK` de `origin`. Guarda la definición para comparar también la clave primaria y el `CHECK` de `status`.
2. Desde la raíz del backend, ejecuta en modo batch el archivo con el cliente `mysql`, indicando la conexión y la base. Por ejemplo, en una shell con redirección de entrada, `mysql -u USUARIO -p vantara_platform < database/migrations/2026-11-30-appointments-origin-iot.sql`. La cuenta necesita permisos para alterar la tabla y crear, ejecutar y eliminar el procedimiento auxiliar.
3. Compara el `SHOW CREATE TABLE` final con el inicial. Un único `ALTER TABLE` sustituye la comprobación de los dos orígenes anteriores por `ck_appointments_origin` con los tres valores. Una segunda ejecución reconoce esa definición y omite el `ALTER`.

Si la comprobación previa señala una definición desconocida, revisa el esquema antes de continuar. Un fallo en modo batch puede dejar el procedimiento auxiliar. Verifica su definición con `SHOW CREATE PROCEDURE migrate_20261130_appointments_origin_iot` y, si corresponde a este archivo, retíralo con `DROP PROCEDURE migrate_20261130_appointments_origin_iot` antes de reintentar.
