# Hallazgos de prueba manual (7 y 8 de diciembre de 2026)

Prueba manual contra PostgreSQL (perfil postgres) con las cuentas de datos.sql y la contraseña Chibcha2026*.
Orden de corrección: CRÍTICO, luego ALTO, luego MEDIO y al final BAJO. Un commit por hallazgo con su código (H-xx).
Debajo de cada hallazgo, al corregirlo, agregar: "Corregido en <commit>: <qué se cambió>" o "No corregido: <por qué>".

---

## CRÍTICO

### H-10. Contingencia: CU-01 no funciona con la base caída
- Pantalla: registro de cliente (sin sesión).
- Pasos: con backend y frontend corriendo, detuve el servicio de PostgreSQL desde services.msc y registré un cliente nuevo con tarjeta 4111111111111111.
- Esperado: respuesta 202 en menos de 6 s, mensaje de registro pendiente y una línea cifrada ENC(...) en backend\contingencia\contingencia.log. Al encender la base, el cliente aparece una sola vez.
- Obtenido: el frontend muestra "No pudimos comunicarnos con el servidor de ChibchaWEB. Verifica que el backend esté encendido e inténtalo de nuevo." No se crea contingencia.log en ninguna carpeta del repositorio. El backend sigue vivo; en su terminal solo aparece Hikari reintentando:
  `org.postgresql.util.PSQLException: Connection to localhost:5432 refused` desde `HikariPool$PoolEntryCreator`.
- Hipótesis: la petición queda esperando el connection-timeout de Hikari (30 s por defecto), mayor que la detección de 5 s y que el tiempo de espera del frontend, así que el Proxy nunca responde 202.
- Revisar: spring.datasource.hikari.connection-timeout <= 5000 ms en el perfil postgres; que el Proxy capture ese fallo; que ninguna lectura previa al guardado (correo duplicado, catálogo, país, política de datos) corte antes del Proxy; que el timeout del fetch del frontend sea mayor que la detección; que el frontend muestre el mensaje de registro pendiente con el 202.
- Prueba nueva: integración con la base inaccesible que verifique 202 en menos de 6 s y la línea cifrada sin el número en claro.
- Al terminar: dame los pasos exactos para reproducir la demo en vivo.
- Corregido en 553344e: la causa no era el connection-timeout (ya estaba en 5000 ms) sino que el @Transactional del controlador de registro abria la conexion JDBC al iniciar la transaccion y fallaba con CannotCreateTransactionException antes de llegar al Proxy (500 sin mensaje). Ahora el DataSource se envuelve en LazyConnectionDataSourceProxy (ConfiguracionBaseDatos), el Proxy recuerda la caida dentro de la transaccion para no esperar un segundo timeout (5 s en total) y el frontend muestra el mensaje de registro pendiente al recibir 202. Prueba: ContingenciaBaseInaccesibleTest.

### H-01. Bloqueo de RNF-01 nunca ocurre: el limitador lo tapa
- Pantalla: login. Usuario: laura.gomez@correo.co.
- Pasos: 5 intentos seguidos con contraseña incorrecta.
- Esperado: intentos 1 a 4 "credenciales inválidas"; en el 5 la cuenta pasa a BLOQUEADA con fecha_bloqueo y el mensaje "Tu cuenta está bloqueada por 15 minutos por intentos fallidos. Puedes esperar o recuperar tu contraseña."; el 6 sigue mostrando ese mensaje.
- Obtenido: "Demasiadas solicitudes. Intenta de nuevo más tarde." (429). En la base, fecha_bloqueo quedó NULL: la cuenta nunca se bloqueó.
- Corrección: la cuota del limitador para login debe ser mayor que el umbral de bloqueo (por ejemplo 10 por correo cada 15 min). Prueba automática del ciclo completo 1-5-6 contra el controlador.
- **Corregido en 0668a45: la cuota del login subió de 5 a 10 por IP y correo cada 15 min (el umbral de bloqueo sigue en 5; el tope por IP no cambió). El intento 5 y los siguientes lanzan CUENTA_BLOQUEADA con el mensaje pedido; prueba del ciclo 1-5-6 en ControladorAutenticacionTest.**

---

## ALTO

### H-14. Crear empleado: el cargo es texto libre y no se asigna rol
- Pantalla: /empleados (sofia.vargas, administrador).
- Obtenido: el empleado se crea, pero el cargo se escribe a mano y no hay forma de decidir qué puede hacer en el sistema.
- Esperado: al crear un empleado se elige el rol del sistema de una lista (los roles sembrados: EMPLEADO, RESPONSABLE_FINANCIERO, AGENTE_SOPORTE, ADMINISTRADOR) y se crea su cuenta de acceso con ese rol. El cargo sigue siendo descriptivo, como dice el modelo, pero con sugerencias. Si es agente de soporte, se pide la especialidad y el nivel inicial.
- **Corregido en 8ea0c20: /empleados elige el rol de una lista y crea la cuenta con ese rol; el cargo tiene sugerencias; para AGENTE_SOPORTE se piden especialidad y nivel inicial (idNivel opcional en la API). POST /api/empleados acepta EMPLEADO, RESPONSABLE_FINANCIERO y ADMINISTRADOR; otro rol da 400.**

### H-09. Pantallas que piden el id interno del cliente
- Pantallas: Distribuidores > asociar cliente; Cobros > ver pagos de un pagador (y cualquier otra que pida un id a mano).
- Obtenido: se pide "número de cliente" (id de la base), que no aparece en ninguna pantalla.
- Esperado: buscador por nombre, documento o correo (reutilizar la búsqueda de CU-17) con selección de una lista. Al asociar a un distribuidor solo salen clientes directos (sin distribuidor).
- **Corregido en c4ae942: nuevo componente BuscadorPersona (nombre, documento o correo) en asociar cliente (solo directos y activos), historial de cobros, bandeja de dominios y filtro de Consultas. CriterioBusquedaCliente gana correo y soloDirectos; nuevo GET /api/cobros/pagadores para el responsable financiero.**

### H-12. Asociar cliente a distribuidor: no se ve el resultado
- Pantalla: /distribuidores (andres.pinto).
- Pasos: creé un distribuidor BASICO y le asocié dos clientes directos.
- Obtenido: no se ve en ninguna parte que los clientes quedaron en su cartera. (Los pagos vacíos son normales hasta generar el ciclo; en 5.1 sí apareció.)
- Esperado: tras asociar, mensaje de confirmación y la cartera visible en el detalle del distribuidor (lista de clientes, total de dominios activos y categoría).
- **Corregido en f787d24: el detalle del distribuidor y la respuesta de asociar incluyen la cartera (cliente, documento, correo, estado, dominios activos); la pantalla confirma y muestra tabla, total de dominios activos y categoría.**

### H-16. Migración: la pantalla no indica qué archivo cargar
- Pantalla: /migracion (sofia.vargas).
- Obtenido: no hay ningún archivo para escoger; no se puede probar CU-45, 46 ni la consolidación.
- Esperado: la pantalla lista los archivos disponibles en backend\migracion-entrada para escoger uno (o permite subirlo), y si no hay ninguno lo dice y explica dónde ponerlo. Copiar el archivo de prueba de docs/datos-prueba a migracion-entrada al arrancar en desarrollo.
- **Corregido en 345310e y 398279b: GET/POST /api/migracion/archivos listan y suben archivos (.csv/.txt, sin rutas, 5 MB, sin sobrescribir); /migracion tiene selector, subida y mensaje si no hay archivos; el ejemplo de docs/datos-prueba se copia a backend/migracion-entrada al arrancar también con postgres. Reinicia el backend para que aparezca.**

### H-17. Cobrar pendientes: no hay resultado ni comprobantes
- Pantalla: /cobros (maria.lopez).
- Obtenido: al cobrar varias órdenes no aparece la lista de lo que se cobró; solo se ve entrando al pagador. No se sabe dónde ver comprobantes ni cómo comprobar un rechazo (prueba con Valeria y la tarjeta 4000000000000002).
- Esperado: después de cobrar, tabla con cada orden procesada: número OC, pagador, monto, estado (APROBADO o RECHAZADO), número de comprobante si aplica y motivo si fue rechazado. Para el financiero, listado de pagos con filtro por estado y fecha.
- **Corregido en b54add3 y a0129fc: POST /api/cobros/cobrar devuelve resultados por orden (OC, pagador, monto, estado, comprobante, motivo); nuevo GET /api/cobros/pagos con filtro de estado y fechas; /cobros muestra ambas tablas. La tarjeta 4000000000000002 da "Fondos insuficientes (código 51)".**

### H-18. Comisiones: el periodo es confuso y dice que no hay nada
- Pantalla: /comisiones (maria.lopez).
- Obtenido: con un periodo que parece correcto responde que no hay nada que calcular.
- Esperado: periodo por defecto = mes calendario anterior (S12), con una línea que explique que la base son los pagos APROBADOS del distribuidor en ese periodo. Si no hay nada, decir por qué (sin pagos aprobados en el periodo, o ya liquidado).
- **Corregido en 1869a97: periodo por defecto = mes anterior, texto que explica la base (pagos APROBADOS del distribuidor, fechas inclusive, UTC) y motivoSinCalculo cuando no hay nada. No había bug de fechas: el "nada que calcular" venía de falta de pagos aprobados (ver H-20) o de una liquidación previa.**

### H-20. Datos de demo insuficientes para distribuidores y comisiones
- Obtenido: el distribuidor de prueba no tiene nada para probar 7.1 a 7.3 (cartera con sitios y dominios, pagos aprobados, liquidaciones).
- Esperado: en datos.sql, al menos un distribuidor BASICO y uno PREMIUM con cartera (clientes con sitios y dominios activos), pagos APROBADOS en el mes anterior y una liquidación en cada estado. El PREMIUM con más de 100 dominios activos para que la reclasificación tenga sentido. Avisarme para recargar la base.
- **Corregido en f800ae8: datos.sql con TecnoRed PREMIUM (111 dominios activos, cartera de 3 clientes nuevos), RedAndina BASICO (11 activos, 2 clientes nuevos), pagos APROBADOS de noviembre 2026 (bases 299.700 y 299.800, más un RECHAZADO que no cuenta) y los 5 estados de liquidación (se añadió ANULADA). Validado en PostgreSQL en memoria, no en tu base. REQUIERE RECARGA: detener backend, ejecutar crear_tablas.sql y luego datos.sql, arrancar.**

---

## MEDIO

### H-04. Permite registrar dos veces la misma tarjeta
- Pantalla: /perfil (laura.gomez).
- Obtenido: se pudo agregar exactamente la misma tarjeta dos veces.
- Esperado: rechazo con mensaje claro. Como el número va cifrado, comparar descifrando las tarjetas de ese mismo contratante (son pocas). Sin columnas nuevas.
- **Corregido en bbbb9b5: agregarMedioPago compara el número descifrado con las tarjetas del mismo contratante y responde 409 "Esa tarjeta ya está registrada en tu perfil."; sin columnas nuevas.**

### H-13. Reclasificar distribuidor no muestra evidencia
- Pantalla: /distribuidores (andres.pinto).
- Obtenido: dice que se reclasificó pero no se ve por qué.
- Esperado: mostrar total de dominios activos, umbral (100), categoría anterior, categoría nueva y fecha de vigencia.
- **Corregido en 07532ef: la respuesta de reclasificar trae totalDominiosActivos, umbral, categoriaAnterior, categoriaNueva y fechaVigenciaCategoria, y DetalleDistribuidor lo muestra.**

### H-19. Ticket cerrado no muestra sus seguimientos
- Pantalla: detalle de ticket (agentes).
- Obtenido: al cerrar el ticket ya no se ve lo que se escribió en los seguimientos.
- Esperado: la bitácora completa (acciones, comunicaciones, escalamientos y cierre, en orden cronológico) visible en el detalle también cuando el ticket está CERRADO, y visible para el cliente que lo reportó.
- Nota: el salto de N1 a N3 cuando N2 no tenía agentes es correcto según la Cadena de Responsabilidad; no cambiar.
- **No corregido: no se reprodujo el defecto. El backend ya devuelve la bitácora completa del ticket CERRADO (prueba nueva 61b523b: agente ve ACCION, COMUNICACION, ESCALAMIENTO, CIERRE en orden; el cliente ve todo menos ACCION). Solo se aclaró el texto de la pantalla. Posible causa a confirmar: el agente que escaló pierde acceso al detalle porque Alcance.admite exige ser el agente asignado; cambiarlo es una decisión de permisos tuya.**

### H-11. Al cambiar de usuario, "atrás" lleva a las pantallas del anterior
- Pasos: hice pruebas con laura.gomez, cerré sesión y entré con sofia.vargas; con "atrás" del navegador volví a las rutas de Laura (se veían vacías).
- Esperado: al cerrar sesión se limpia el estado del cliente y, al entrar, cualquier ruta que no corresponda al rol redirige al inicio de ese rol. Verificar que no queda en caché ningún dato del usuario anterior.
- **Corregido en d3220dc: cerrar sesión limpia sessionStorage, localStorage y cachés y recarga a /login; rutaPermitida redirige a /inicio toda ruta que no esté en el menú del rol; bfcache recarga; Cache-Control no-store salvo recursos estáticos. No se probó en navegador: repite cerrar sesión, entrar con otro usuario y "atrás".**

### H-08. Mis sitios web: el formulario sale abierto de entrada
- Pantalla: /sitios.
- Esperado: el formulario de creación aparece solo al dar clic en "+ Nuevo sitio web"; al dar clic en un sitio existente se abre su edición.
- **Corregido en 45c3b46: /sitios arranca sin formulario; aparece con "+ Nuevo sitio web" o al elegir un sitio, con botón Cerrar.**

### H-21. Mastercard con espacios rechazada
- Pantalla: registro y /perfil.
- Obtenido: 5306 9171 7498 7979 (Luhn válido, prefijo 53) se rechazó con espacios.
- Esperado: quitar espacios antes de validar en frontend y backend; Mastercard 51-55 y 2221-2720. Pruebas con espacios para las 3 franquicias usando solo números de prueba.
- **Corregido en 98a3e0c: el fallo estaba en /perfil (el selector arrancaba en VISA); ahora detecta la franquicia por el número, valida Luhn y Mastercard 51-55 y 2221-2720. Backend y registro ya quitaban espacios. Prueba TarjetaConEspaciosTest (VISA, Mastercard y Diners, porque el modelo no tiene Amex).**

---

## BAJO

### H-02. Texto del cuadro informativo del login
- Obtenido: dice que se envía un enlace al correo.
- Esperado: "Por seguridad, después de 5 intentos fallidos seguidos la cuenta se bloquea durante 15 minutos. También puedes desbloquearla recuperando tu contraseña."
- **Corregido en c1d6bf7: texto del cuadro informativo del login cambiado al pedido.**

### H-03. "Conexión cifrada (TLS 1.2 o superior)" en el login
- Quitarlo: el prototipo corre en http y RNF-02 no está en el alcance.
- **Corregido en eaca863: se quitó "Conexión cifrada (TLS 1.2 o superior)" del login.**

### H-05. Textos de ayuda distintos al crear y al modificar
- Las ayudas grises (formatos y ejemplos) de los formularios de cliente deben salir igual en el registro y en la modificación del perfil.
- **Corregido en eb26816: las ayudas viven en frontend/src/lib/ayudasFormulario.ts y las usan registro y perfil.**

---

## Fuera de alcance (no corregir, solo confirmar)
- CU-11 Modificar o inactivar empleado: no está en los 46 CU negociados; por eso no hay botón (prueba 4.2).
- CU-37 Registrar estado del cheque: no está en el alcance (prueba 5.6).
- Si alguno de estos sí quedó implementado en backend, dime dónde y si tiene pantalla.
- **Respuesta:** ninguno está implementado. CU-11: ServicioEmpleado no tiene actualizar ni inactivar (solo existen los métodos de dominio Empleado.actualizarDatos/cambiarCargo/inactivar/activar y AgenteSoporte.habilitar/deshabilitar, sin servicio ni controlador ni pantalla). CU-37: registrarEstadoCheque no existe en ServicioComision (solo Cheque.puedeCambiarA/cambiarEstado en el dominio, usado por la anulación al anular una liquidación); no hay endpoint ni pantalla.

## Verificado correcto (todo lo que no aparece arriba pasó)
- Registro con validación de dirección y tarjeta (CU-01, 02, 03), correo duplicado, cierre de sesión y bloqueo de rutas por rol (CU-49, 50, 61).
- Perfil, sitios (alta, cambio y baja), solicitud de dominio, histórico de pagos y ticket de cliente; todo queda en PostgreSQL (esquema chibchaweb).
- Consulta del cliente de sus solicitudes de dominio y sus tickets (CU-32, CU-44).
- La contraseña se guarda con hash y sal; las tarjetas cifradas.
- CU-29: la pantalla solo ofrece las extensiones del registrador elegido y rechaza el dominio repetido.
- Envío de solicitud XML con archivo en salida-xml (CU-30), creación de distribuidor (CU-13), consultas y detalle de cliente (CU-17, 18).
- Mover agente de nivel (CU-12).
- Generación de órdenes del ciclo (5.1), aprobación de liquidación y cheque con valor en letras (CU-35, 36).
- Clasificación, asignación, seguimiento, escalamiento y cierre de tickets (CU-39 a 43); escalamiento N1 a N3 cuando N2 no tiene agentes.
