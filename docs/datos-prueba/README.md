# Archivo legado de prueba (MOD-08)

`exportacion_legado_prueba.csv` simula la exportación del sistema legado de hosting. UTF-8, una línea por registro, separador `;`, formato `TIPO;claveLegada;campo=valor;...`. Todas las tarjetas son de prueba públicas (4111111111111111, 5555555555554444, 36227206271667) y los paquetes salen del catálogo semilla (Chibcha-Plata, Chibcha-Oro, Chibcha-Platino).

Para usarlo, copiarlo a la carpeta de entrada (`chibchaweb.migracion.carpeta-entrada`, por defecto `backend/migracion-entrada`) y llamar a `POST /api/migracion/lotes` con `{"nombreArchivo": "exportacion_legado_prueba.csv"}`. La prueba `ControladorMigracionTest` hace esto y verifica cada línea.

Resultado esperado: 41 registros leídos, 2 líneas rechazadas (32 y 33), 24 CONFIABLE, 3 DUDOSO, 14 NO_CONFIABLE; al consolidar, `totalConsolidados` = 24 y `cuadraControl` = true.

| Líneas | Qué ejercitan | Clasificación |
|---|---|---|
| 1-5 | Cliente completo con sitio, contrato, dominio y tarjeta VISA válida | CONFIABLE |
| 6-10 | Cliente con sitio WINDOWS, contrato anual y dos tarjetas (Mastercard y Diners) | CONFIABLE |
| 11, 15 | Cliente y su tarjeta válida | CONFIABLE |
| 12, 14 | Sitio y dominio cuyo único contrato es dudoso: dependen de algo no confiable (R-INT-01 extendida) | NO_CONFIABLE |
| 13 | Paquete inexistente `Chibcha-Bronce` (R-VIG-01) | DUDOSO |
| 16 | Tarjeta Mastercard con prefijo de Visa (R-MED-01) | NO_CONFIABLE |
| 17, 20 | Cliente y su tarjeta válida | CONFIABLE |
| 18 | Sitio cuyo único contrato es dudoso | NO_CONFIABLE |
| 19 | Periodicidad de 2 meses, no existe el plan (R-PLA-01) | DUDOSO |
| 21 | Tarjeta que no pasa Luhn (R-MED-01) | NO_CONFIABLE |
| 22 | Próximo cobro que no corresponde a la periodicidad (R-PLA-01); el sitio 1 sigue confiable por su contrato de la línea 3 | DUDOSO |
| 23 | Tarjeta vencida (R-MED-01) | NO_CONFIABLE |
| 24, 25, 26, 27 | Sitio, dominio, contrato y medio de pago huérfanos: su cliente o sitio no está en el lote (R-INT-01) | NO_CONFIABLE |
| 28, 29 | Cliente cuya única tarjeta no pasa Luhn: el perfil exige un medio de pago confiable | NO_CONFIABLE |
| 30, 31 | Cliente sin dirección (no se puede crear en producción) y su tarjeta | NO_CONFIABLE |
| 32 | Tipo de registro desconocido: línea rechazada, no entra al lote | rechazada |
| 33 | Campo sin formato `nombre=valor`: línea rechazada | rechazada |
| 34-37 | Referencia cruzada válida hacia adelante: el sitio de la línea 34 apunta al cliente de la línea 36 | CONFIABLE |
| 38-43 | Cliente ya existente en la semilla (Laura Gómez, 1052345678) con su sitio `tiendalaura` y un sitio nuevo `laurablog`: al consolidar no se duplican | CONFIABLE |

Al consolidar se crean 5 clientes nuevos (líneas 1, 6, 11, 17 y 36) y 4 sitios nuevos (`anaartesanias`, `brunoconsultores`, `fincaeljardin`, `laurablog`). Los dominios se marcan consolidados sin crear nada, porque los dominios nacen de MOD-05.
