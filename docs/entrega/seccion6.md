# 6. Aspectos tecnológicos de implementación en cada capa

Esta sección describe cómo quedó implementado el prototipo de ChibchaWEB en cada capa, con las tecnologías, las versiones y los patrones que realmente usa el código. Lo que el modelo del segundo entregable prevé y el prototipo no hace se declara de forma expresa en el apartado 6.7.

## 6.1 Visión general

El sistema se compone de un frontend web y un backend REST que se comunican por HTTP y JSON.

| Elemento | Tecnología y versión |
|---|---|
| Frontend | Next.js 16.4.5, React 19.3.0, TypeScript 5.9 (modo estricto), ESLint 9 |
| Backend | Java 21, Spring Boot 3.5.16 (Spring Framework 6.2, Tomcat 10.1), Spring Data JPA con Hibernate 6.6.53 |
| Base de datos | PostgreSQL (controlador 42.7.11) por defecto; H2 2.3.232 para desarrollo y pruebas |
| Criptografía | JCA de Java (AES-GCM, ChaCha20-Poly1305, 3DES, HMAC-SHA256) y BouncyCastle 1.86 (Argon2id, Twofish) |
| Construcción | Maven (wrapper del proyecto) y npm |

El backend se organiza **por módulo** (`mod01` a `mod09`, uno por cada módulo del modelo) y, dentro de cada módulo, por capa: `servicio`, `dominio`, `persistencia` e `integracion`. Los controladores REST y las clases de apoyo de seguridad web están en el paquete transversal `api`, y la configuración de Spring en `configuracion`. Algunos módulos tienen además un paquete `externo` con el simulador del sistema remoto que el adaptador invoca (pasarela de pagos, servicio web del registrador y exportación del sistema legado). La regla de dependencias es que los servicios dependen solo del dominio, y un módulo usa a otro únicamente a través de su interfaz de servicio.

## 6.2 Capa de presentación

**Tecnologías.** La interfaz usa el App Router de Next.js, componentes de React escritos en TypeScript y hojas de estilo por módulo (CSS Modules). No se usan bibliotecas de componentes ni de estado adicionales: las dependencias de ejecución del frontend son únicamente `next`, `react` y `react-dom`.

**Organización.** El código está en `frontend/src`:

- `app/`: rutas. Las públicas son `login`, `registro`, `recuperar` y `restablecer`; las demás están bajo el grupo `(portal)`, cuyo `layout.tsx` exige sesión y construye el menú según el rol.
- `components/`: elementos compartidos (barra lateral y superior, insignias de estado, contexto de sesión, pantalla de acceso denegado).
- `lib/`: acceso a la API (`api.ts`), manejo de sesión (`sesion.ts`), menú por rol (`menu.ts`) y un módulo de tipos y funciones por área (clientes, cobros, comisiones, dominios, tickets, consultas).

**Comunicación con el backend.** `next.config.ts` redirige (`rewrites`) toda petición `/api/*` hacia el backend en el puerto 8080, de modo que el navegador trabaja siempre con un único origen. `llamarApi` agrega la cabecera `Authorization: Bearer` con el identificador de sesión, que se guarda en `sessionStorage` (se pierde al cerrar la pestaña), y traduce los errores HTTP a mensajes para el usuario.

**Control de acceso en la interfaz.** El menú depende del rol (cliente, distribuidor, empleado, agente de soporte, responsable financiero, administrador). Esto es solo comodidad de uso: la autorización real se aplica en el servidor (apartado 6.7).

**Pantallas de este hito.**

- **UI-05, consultas** (`app/(portal)/consultas`): una página con pestañas de clientes, empleados y distribuidores. Cada pestaña filtra, pagina y muestra el detalle. Las pestañas visibles dependen del alcance del usuario: el personal interno ve todas, y el distribuidor ve su cartera de clientes y, como contratante, sus propios pagos, tickets y liquidaciones (`/api/consultas/mis-pagos`, `mis-tickets`, `mis-liquidaciones`, con el id tomado de la sesión). Consume los endpoints `/api/consultas/*` del módulo MOD-03.
- **UI-10, migración de datos legados** (`app/(portal)/migracion`, `lib/migracion.ts`, entrada "Migración" del menú del administrador): una página con tres pasos (Cargar, Validar, Consolidar). El administrador indica el nombre del archivo legado, que el servidor busca en una carpeta controlada, y la pantalla muestra el lote creado con sus cifras de control (leídos, confiables, dudosos, no confiables y consolidados) y las líneas rechazadas en la carga. La validación es reanudable: si falla a mitad, el mensaje invita a reintentar y el servidor continúa desde el último registro procesado. Después de validar se listan los registros del lote, con filtro por clasificación y el detalle de las inconsistencias de cada uno (el contenido llega con la tarjeta enmascarada). La consolidación pide confirmación explícita antes de ejecutarse, porque no se puede deshacer, y al terminar se verifica que las cifras de control cuadren. Consume los endpoints `/api/migracion/lotes` del módulo MOD-08 (apartado 6.3).

## 6.3 Capa de servicio

**Tecnologías.** Servicios Spring (`@Service`) declarados como interfaz más clase `Impl`, con dependencias inyectadas por constructor. Las transacciones se delimitan con `@Transactional` en los servicios; `spring.jpa.open-in-view` está desactivado para que la sesión de persistencia no llegue a los controladores. Las tareas periódicas usan Spring Scheduling (`@EnableScheduling` y `@Scheduled`) y todas se pueden apagar por propiedad (`programacion-activa`).

**Tareas programadas.** Ciclo y cobro de órdenes (cron diario 02:00 y 04:00), cálculo de comisiones (día 1 de cada mes a las 03:00), sincronización del archivo de contingencia (cada 60 s) y purga de sesiones vencidas (cada 10 min).

**Patrones usados en esta capa.**

- **Estrategia en comisiones.** `PoliticaComision` es una interfaz con dos implementaciones, `PoliticaComisionBasica` (10 %) y `PoliticaComisionPremium` (15 %). Un distribuidor es premium cuando su cartera supera estrictamente el umbral configurable (`chibchaweb.distribuidor.umbral-premium=100`).
- **Cadena de Responsabilidad en soporte.** `NivelSoporte` tiene tres variantes (Básico, Intermedio y Especializado) enlazadas por `siguiente`, y `ConstructorCadenaSoporte` arma la cadena a partir de los niveles guardados. `ServicioEnrutamientoImpl` asigna el ticket al agente de menor carga del nivel con rotación y, si el nivel no tiene agentes, lo deriva al siguiente. Para que dos asignaciones simultáneas no repitan la rotación, los niveles se leen con bloqueo pesimista.
- **Estrategia en migración (MOD-08).** `ReglaValidacion` es una clase abstracta con cuatro reglas: `ReglaVigenciaPaquete`, `ReglaValidezMedioPago`, `ReglaConsistenciaPlan` y `ReglaIntegridadReferencial`. Cada una clasifica un registro como CONFIABLE, DUDOSO o NO_CONFIABLE. Las reglas son entidades persistidas y `ServicioMigracionImpl` las lee del repositorio.
- **Restricciones de baja.** Las interfaces `RestriccionBaja*` permiten que cobros y tickets impidan dar de baja a un cliente sin que el servicio de clientes conozca esos módulos.

**MOD-03, consultas.** `ServicioConsultaImpl` no tiene repositorios ni dominio propio: solo compone los servicios de clientes, empleados, distribuidores, cobros, comisiones, tickets y enrutamiento (por eso el módulo tiene solo la capa `servicio`). `ControladorConsulta` aplica permisos propios `MOD03.*`. La cartera del distribuidor se **fuerza en el servidor**: un distribuidor solo recibe sus propios clientes, el detalle de un cliente ajeno responde 404 y nunca ve tarjetas. El filtro de cartera usa un campo de solo lectura `idDistribuidor` en `Cliente`, mapeado a la columna de la relación.

**MOD-08, migración.** El flujo es cargar, validar y consolidar:

1. *Carga.* Lee un archivo con formato `tipo;claveLegada;nombre=valor;...` desde una carpeta controlada y crea un `LoteMigracion`.
2. *Validación.* Aplica las reglas y registra el avance por registro. Si se interrumpe, el servicio puede **reanudar** desde `ultimoRegistroProcesado` sin reclasificar lo ya hecho. Al terminar se propaga la dependencia: un registro que dependa de uno no confiable pasa a no confiable, de modo que todo lo confiable es creable. Las **cifras de control** (totales por clasificación) deben cuadrar con el total del lote.
3. *Consolidación.* Crea clientes y sitios web únicamente a través de `ServicioCliente` y `ServicioSitioWeb`. Es **idempotente**: busca primero por documento del cliente y por nombre del sitio para no duplicar, y registrar de nuevo la consolidación con la misma cifra no cambia nada.

## 6.4 Capa de dominio

El dominio contiene las clases del modelo, las enumeraciones, los tipos de valor (`Dinero`, `Fecha`, `FechaHora`, `Direccion`, `Periodo`) y las **interfaces de repositorio** (`RepositorioCliente`, `RepositorioOrdenCobro`, `RepositorioLoteMigracion`, etc.). Son clases de Java sin anotaciones de persistencia ni de Spring: el comportamiento (validar una tarjeta, escalar un ticket, calcular una comisión, clasificar un registro) vive en las propias clases, y las reglas de negocio se prueban sin base de datos. La jerarquía de tarjetas (`TarjetaVisa`, `TarjetaMastercard`, `TarjetaDiners` sobre `TarjetaCredito`) valida cada franquicia y expone el número enmascarado.

## 6.5 Capa de persistencia

**Mapeo.** Cada módulo tiene un `orm-modNN.xml` (formato `entity-mappings` de JPA/Hibernate) que mapea las clases del dominio a tablas. Los ocho archivos se registran en `spring.jpa.mapping-resources`. Así el dominio queda sin anotaciones y el mapeo está separado del código de negocio. Se usan herencia `SINGLE_TABLE` con columna discriminadora (por ejemplo, `NivelSoporte`) y conversores de atributo para fechas y para el número de tarjeta.

**Repositorios.** Para cada interfaz de repositorio del dominio hay un `Mapeador…` en `persistencia` que la realiza, apoyado en una interfaz interna de Spring Data (`…Jpa`) con consultas con parámetros y `Specification` para las búsquedas filtradas. Los bloqueos pesimistas (`PESSIMISTIC_WRITE`) se usan donde hay riesgo de carrera: cuentas, clientes, solicitudes de dominio, órdenes de cobro, liquidaciones, tickets y niveles de soporte.

**Bases de datos.**

- *PostgreSQL* es el perfil por defecto. Aquí `spring.jpa.hibernate.ddl-auto=validate`: Hibernate **no crea ni modifica** tablas, solo comprueba que coincidan con el esquema de `docs/modelo/sql` (`crear_tablas.sql` y `datos.sql`).
- *H2* (perfil `h2`) se usa en desarrollo, con archivo local y `ddl-auto=update`, y en las pruebas automáticas, con base en memoria. En este perfil `CargadorDatosSemilla` carga roles, permisos, catálogo, niveles de soporte y reglas de migración.

**Cifrado y contingencia (MOD-09).**

- *Número de tarjeta.* `ConvertidorNumeroTarjeta` es un `AttributeConverter` que cifra con **AES-256-GCM** (IV aleatorio de 12 bytes, etiqueta de 128 bits) antes de escribir y descifra al leer. El valor guardado lleva el algoritmo y el identificador de la clave. La clave se toma de configuración, no del código. En migración, el campo del número se cifra dentro del contenido del registro legado (`ConvertidorContenidoLegado`), de modo que la base de datos nunca lo ve en claro.
- *Proxy de contingencia.* Cuando la base de datos no responde, los repositorios de cliente, sitio web, orden de cobro y solicitud de dominio, envueltos por `RepositorioClienteProxy`, `RepositorioSitioWebProxy`, `RepositorioOrdenCobroProxy` y `RepositorioSolicitudDominioProxy` (marcados `@Primary`), aceptan la operación de escritura y la guardan en un archivo cifrado. Los Proxy comparten la clase base `RepositorioConContingencia`, que detecta la caída por excepciones de conexión o tiempo de espera (5 s). `ServicioSincronizacionImpl` reintegra las operaciones pendientes cuando la base vuelve, de forma idempotente por clave natural.
- *Estrategia de cifrado.* `AlgoritmoCifrado` tiene cuatro implementaciones intercambiables por configuración: `CifradoAes256` (por defecto), `CifradoChaCha20` (ChaCha20-Poly1305), `CifradoTripleDes` y `CifradoTwofish` (este último con BouncyCastle).
- *Claves.* `AlmacenClavesEntorno` lee una clave maestra de 32 bytes desde una variable de entorno y deriva una clave distinta por algoritmo con **HKDF-SHA256** (implementado con HMAC de la JCA). Una clave derivada adicional protege la integridad del archivo: cada línea lleva un HMAC-SHA256, hay secuencia monótona y un tope de 1000 pendientes, y las líneas sin etiqueta válida se descartan.

## 6.6 Capa de integración

Los sistemas externos se acceden mediante una interfaz del dominio y un **Adaptador**, de modo que el servicio no conoce el protocolo del sistema remoto.

| Adaptador | Interfaz que realiza | Sistema externo (simulado) |
|---|---|---|
| `AdaptadorPasarelaPago` | `PasarelaPago` | `ApiPasarelaPagos`: aprueba solo las tarjetas con terminación 1111 |
| `AdaptadorRegistradorXml` y `TraductorXmlSolicitud` | `PasarelaRegistrador` | `ServicioWebRegistrador`: escribe el XML recibido en una carpeta de salida |
| `AdaptadorArchivoLegado` | `FuenteDatosLegados` | `ExportacionSistemaLegado`: lee el archivo de texto del sistema antiguo |
| `FuncionHashArgon2` | `FuncionHash` | BouncyCastle (no es remoto, pero aísla la dependencia) |

- **XML de registradores.** `TraductorXmlSolicitud` construye el documento con **DOM** (`javax.xml`), lo valida contra el esquema **XSD** `solicitud-dominio-1.0.xsd` y lo serializa con `Transformer`. Las fábricas de XML se configuran con `FEATURE_SECURE_PROCESSING` y se bloquea el acceso externo a DTD y esquemas, para evitar ataques de entidades externas. Los errores de validación se describen por campo, sin repetir datos personales.
- **Archivo legado.** `ExportacionSistemaLegado` solo abre archivos dentro de `chibchaweb.migracion.carpeta-entrada`: el nombre se valida (`[A-Za-z0-9._-]`, extensión `.csv` o `.txt`), la ruta se normaliza y se comprueba con `toRealPath` que siga dentro de la carpeta, y se limita el tamaño (5 MB), el número de líneas (50 000) y la longitud de cada línea (2000), con codificación UTF-8 estricta. Las líneas mal formadas no entran al lote y se informan como rechazadas.
- **Contraseñas.** `FuncionHashArgon2` usa **Argon2id** (versión 1.3) con sal aleatoria por cuenta y parámetros configurables (3 iteraciones y 64 MiB de memoria).

## 6.7 Seguridad, patrones y limitaciones

### Seguridad implementada

- **Sesiones.** Al iniciar sesión se genera un identificador aleatorio que viaja como `Bearer`. El servidor guarda la sesión con una huella SHA-256 del identificador, no el identificador en claro. Duran 15 min (panel de empleados) o 30 min (portal de clientes), y una tarea periódica elimina las vencidas. Al restablecer la contraseña se cierran todas las sesiones de la cuenta.
- **Filtro y permisos.** `FiltroSesion` rechaza con 401 cualquier `/api/` sin sesión válida, salvo inicio de sesión, registro, recuperación y restablecimiento. `InterceptorPermisos` exige en cada método la anotación `@RequierePermiso` (códigos como `MOD03.CONSULTAR_CARTERA`), o `@SoloSesion` o `@Publico`; si no hay ninguna, responde 403, de manera que un endpoint nuevo queda cerrado por defecto. Los permisos pertenecen a roles con herencia.
- **Bloqueo y límites.** Tras 5 intentos fallidos la cuenta se bloquea 15 minutos. `LimitadorPeticiones` limita por IP y por correo el inicio de sesión, la recuperación, el restablecimiento y el registro, y acota con un semáforo los cálculos de Argon2 simultáneos.
- **Recuperación de contraseña.** Se emite un token de un solo uso con vigencia de 30 min, almacenado como huella SHA-256.
- **Datos de tarjeta.** Se guardan cifrados (apartado 6.5) y se muestran enmascarados.
- **Concurrencia.** Bloqueos pesimistas en las operaciones críticas y un cerrojo (`ReentrantLock`) que impide dos ciclos de cobro simultáneos.

### Tabla resumen por capa

| Capa | Tecnología | Patrón o decisión principal |
|---|---|---|
| Presentación | Next.js 16.4.5, React 19.3.0, TypeScript 5.9, CSS Modules | Menú por rol, sesión en `sessionStorage`, redirección `/api` hacia el backend |
| Servicio | Spring Boot 3.5.16, Java 21, `@Transactional`, Spring Scheduling | Interfaz más `Impl`; Estrategia (comisiones, reglas de migración); Cadena de Responsabilidad (soporte); fachada de consultas (MOD-03) |
| Dominio | Java sin anotaciones de frameworks | Interfaces de repositorio en el dominio, tipos de valor, comportamiento en las clases |
| Persistencia | Spring Data JPA, Hibernate 6.6.53, `orm-mod*.xml`, PostgreSQL (`validate`), H2 | Repositorio con `Mapeador`; Proxy de contingencia; Estrategia de cifrado (AES-256-GCM, ChaCha20, 3DES, Twofish); HKDF |
| Integración | `javax.xml` (DOM, XSD), BouncyCastle 1.86 (Argon2id), E/S de archivos | Adaptador de pasarela de pagos, de registrador y de archivo legado |
| Transversal (`api`) | Spring MVC, filtro y interceptor | `@RequierePermiso`, limitador de peticiones, manejador central de errores |

### Limitaciones y riesgos aceptados

- **Sistemas externos simulados.** La pasarela de pagos aprueba solo la terminación 1111 y está disponible en todos los perfiles porque la demostración usa el perfil por defecto; no es apta para producción. El registrador solo escribe un archivo XML y el sistema legado es un archivo de texto de prueba.
- **Una sola instancia.** El cerrojo del ciclo de cobro vive en memoria y el limitador de peticiones también; no funcionan de forma coordinada si se despliega más de una instancia.
- **Carreras sin restricción única.** El consecutivo de tickets, el número de solicitudes y el control de solicitudes de dominio en curso pueden chocar bajo concurrencia; el caso del ticket responde 409. El cálculo concurrente de liquidaciones con periodos solapados de inicio distinto tampoco está cubierto.
- **Cobros.** Una orden rechazada se reintenta en cada corrida sin límite de intentos, y el importe usa `doubleValue` en el borde con la pasarela.
- **Acceso.** Para cuentas no activas se omite el cálculo de Argon2, lo que deja una diferencia de tiempos medible (oráculo de tiempos). Un tercero puede bloquear una cuenta ajena si agota los intentos; se mitiga con el límite por IP y correo.
- **Contingencia.** Solo la creación de clientes (CU-01) se acepta de punta a punta con la base totalmente caída; otras operaciones necesitan lecturas previas y devuelven 503 si la caída ocurre antes. En ese caso, la cuenta de acceso no se crea al sincronizar. Los datos personales no financieros (correo, teléfono, dirección) se guardan en claro en el archivo, y solo la tarjeta se cifra campo a campo (el archivo completo sí va cifrado).
- **Migración.** La validación es una sola transacción: una excepción conserva el avance parcial y se puede reanudar, pero no sobrevive a la caída del proceso. Las líneas rechazadas se informan solo en la respuesta de la carga. Los dominios migrados solo se marcan como consolidados porque ningún servicio permitido los crea, los clientes migrados quedan sin cuenta de acceso (no pueden iniciar sesión hasta que se les cree una), la carga es por nombre de archivo en una carpeta controlada (no por subida desde el navegador) y no existe operación de cancelar un lote. Tras validar, un registro confiable que depende de uno no confiable se degrada a no confiable (propagación de dependencias): es una decisión propia, no está en el modelo, y se tomó para que todo lo confiable se pueda crear y las cifras de control siempre cuadren. Del mismo modo, un cliente cuyo documento ya existe en producción solo se enlaza si coincide el correo o los nombres; si no, queda no confiable. En el cifrado, solo el campo `numero` del medio de pago se cifra en el contenido del registro y se enmascara en las respuestas; por eso el adaptador del archivo acepta únicamente una lista de campos conocidos por tipo de registro y rechaza cualquier otro (por ejemplo `cvv`), y no existe un control sobre datos sensibles escritos dentro de un campo permitido.
- **Alcance.** Se implementan 46 de los 61 casos de uso; los 15 diferidos quedaron fuera del alcance acordado. Las diferencias puntuales con el modelo (por ejemplo, métodos agregados para bloqueo pesimista y la armadura de la cadena de soporte en cada llamada) están registradas en la bitácora del proyecto.
- **Pruebas.** El backend cuenta con unas 115 clases de prueba (más de 700 métodos `@Test`), con pruebas de dominio, de servicio, de persistencia sobre H2 y de API. El frontend se verifica con ESLint y no tiene pruebas automáticas.
