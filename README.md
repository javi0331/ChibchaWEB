# ChibchaWEB · Prototipo (entrega final)

Prototipo del proyecto de aula de Fundamentos de Ingeniería de Software (Universidad Distrital Francisco José de Caldas, prof. Henry Alberto Diosa). ChibchaWEB es una empresa de hospedaje web de Sugamuxi con clientes en Colombia y países vecinos; el sistema gestiona sus clientes, empleados y distribuidores, cobra los planes a tarjeta de crédito, tramita dominios con registradores externos, liquida comisiones, atiende tickets de soporte y migra los datos del sistema legado.

## Qué se puede hacer

El menú lateral muestra solo las opciones que el rol del usuario tiene permitidas.

| Rol | Opciones | Casos de uso principales |
|---|---|---|
| Visitante | Crear cuenta de cliente (`/registro`), iniciar sesión (`/login`), recuperar y restablecer la contraseña (`/recuperar`, `/restablecer`) | CU-01 (incluye CU-02 y CU-03), CU-49, CU-52 |
| Cliente | Mi perfil: datos, dirección y tarjetas (agregar o retirar); Mis sitios web: crear, modificar y dar de baja; Dominios: registrar o transferir y ver su estado; Pagos: histórico; Soporte: radicar tickets y seguirlos | CU-04, CU-06, CU-07, CU-08, CU-27, CU-29, CU-32, CU-38, CU-44 |
| Distribuidor | Mi cartera de clientes con vista detallada, pagos de la cartera, sus liquidaciones de comisión, soporte | CU-17, CU-18, CU-27, CU-32 |
| Empleado | Clientes, distribuidores (asociar clientes, reclasificar BÁSICO/PREMIUM), consultas con vista básica y detallada, bandeja de solicitudes de dominio (envío del XML al registrador), bandeja de tickets | CU-15, CU-16, CU-17, CU-18, CU-30, CU-32, CU-44 |
| Responsable financiero | Todo lo del empleado, más Cobros (generar el ciclo, cobrar pendientes o una orden, histórico de pagos, verificar un pago) y Comisiones (calcular, aprobar la liquidación, generar el cheque) | CU-23, CU-24, CU-25, CU-27, CU-33, CU-34, CU-35, CU-36 |
| Agente de soporte | Bandeja de los tickets asignados: registrar seguimientos, escalar al siguiente nivel y cerrar | CU-41, CU-42, CU-43, CU-44 |
| Administrador | Empleados y agentes de soporte, distribuidores (crear), consultas, bandeja de dominios, niveles de soporte (asignar agentes), migración del sistema legado (cargar, validar y consolidar) | CU-10, CU-12, CU-13, CU-16, CU-17, CU-18, CU-45, CU-46 |
| Todos con sesión | Cerrar sesión | CU-50 |

Además, el sistema ejecuta tareas programadas: generación del ciclo de cobro (02:00), cobro de órdenes pendientes (04:00), cálculo de comisiones (día 1 de cada mes, 03:00) y sincronización del archivo de contingencia (cada 60 s).

## Arquitectura

```
Navegador ──► Frontend Next.js (3000) ──/api/*──► Backend Spring Boot (8080) ──► PostgreSQL (esquema chibchaweb)
                                                        │
                                                        ├── contingencia/contingencia.log   escrituras pendientes, cifradas, si la base de datos cae
                                                        ├── salida-xml/                     solicitudes de dominio enviadas al registrador
                                                        └── migracion-entrada/              archivos del sistema legado por migrar
```

- El frontend redirige `/api/*` al backend con `rewrites` de Next.js.
- El backend sigue *Service Layer* y *Domain Model* (Fowler): un paquete por módulo (`mod01` a `mod09`) con las capas `servicio`, `integracion`, `dominio` y `persistencia`. Las interfaces de repositorio están en el dominio y sus mapeadores en la persistencia; el mapeo objeto-relacional está en `orm-modXX.xml`, sin anotaciones en el dominio.
- `api` tiene los controladores REST, el filtro de sesión, el control de permisos por rol y el limitador de peticiones.

| Módulo | Contenido |
|---|---|
| MOD-01 Gestión de clientes | Clientes, direcciones, tarjetas (VISA, MASTERCARD, DINERS), sitios web, catálogo de paquetes y planes |
| MOD-02 Empleados y distribuidores | Empleados, agentes de soporte, distribuidores y su categoría |
| MOD-03 Búsquedas y consultas | Fachada de consultas con vista básica y detallada |
| MOD-04 Procesamiento de cobros | Órdenes de cobro, pagos, adaptador de la pasarela de pagos |
| MOD-05 Solicitudes de dominio | Solicitudes, registradores, generación y validación del XML (`xsd/solicitud-dominio-1.0.xsd`) |
| MOD-06 Comisiones y cheques | Liquidaciones (10 % BÁSICO, 15 % PREMIUM) y cheques |
| MOD-07 Soporte técnico | Tickets, categorías, niveles N1, N2 y N3, seguimientos |
| MOD-08 Migración del legado | Lotes, registros legados, reglas de confiabilidad, inconsistencias |
| MOD-09 Acceso y seguridad | Cuentas, roles, permisos, sesiones, recuperación de contraseña, contingencia y cifrado |

Patrones: Método Plantilla (validación de tarjetas), Cadena de Responsabilidad (niveles de soporte), Estrategia (algoritmos de cifrado, política de comisión, reglas de validación del legado), Proxy (contingencia de la base de datos), Adaptador (pasarela de pagos, registrador, archivo legado) y Fachada (consultas).

## Requisitos

| Herramienta | Versión | Para qué |
|---|---|---|
| JDK | 21 | Backend. `JAVA_HOME` debe apuntar al JDK 21 |
| Node.js | 20.9 o superior | Frontend |
| PostgreSQL | 15 o superior (con pgAdmin) | Base de datos |

Maven no hace falta: el backend trae el Maven Wrapper (`mvnw.cmd`).

## Cómo correrlo

### 1. Base de datos

1. En pgAdmin crea la base de datos `ChibchaWEB`.
2. Abre el Query Tool sobre ella y ejecuta, en este orden, `docs/modelo/sql/crear_tablas.sql` y `docs/modelo/sql/datos.sql`. El primero crea el esquema `chibchaweb` desde cero; el segundo carga los datos de prueba.

### 2. Backend (puerto 8080)

Las credenciales y la clave de cifrado van en variables de entorno, nunca en el repositorio:

```powershell
cd C:\ChibchaWEB\backend
$env:CHIBCHAWEB_BD_USUARIO = "..."
$env:CHIBCHAWEB_BD_CLAVE = "..."
$env:CHIBCHAWEB_CLAVE_CIFRADO = "..."
.\mvnw.cmd spring-boot:run
```

- `CHIBCHAWEB_CLAVE_CIFRADO` es la clave AES-256 en Base64. Cifra los números de tarjeta y el archivo de contingencia. Las tarjetas de `datos.sql` se cifraron con la clave de desarrollo del equipo; con otra clave el sistema no puede leerlas (los cobros de esos clientes fallan), aunque las cuentas nuevas sí funcionan.
- El perfil por defecto es `postgres`, con `ddl-auto=validate`: si el esquema no coincide con el mapeo, el backend no arranca y dice qué tabla o columna falta.
- Está listo cuando aparece `Started ChibchawebApplication`.

### 3. Frontend (puerto 3000)

```powershell
cd C:\ChibchaWEB\frontend
npm install
npm run dev
```

`npm install` solo hace falta la primera vez. Abre `http://localhost:3000`.

### Perfil H2 (solo para pruebas)

Las pruebas automáticas usan el perfil `h2`, con una base en archivo que se crea sola y datos semilla propios. No se usa para la demostración.

## Usuarios de prueba

Los crea `docs/modelo/sql/datos.sql`. Todos usan la contraseña `Chibcha2026*`.

| Usuario | Correo | Rol | Para probar |
|---|---|---|---|
| Sofía Vargas | `sofia.vargas@chibchaweb.co` | Administrador | Empleados, distribuidores, consultas, niveles de soporte, migración |
| Andrés Pinto | `andres.pinto@chibchaweb.co` | Empleado | Clientes, distribuidores, consultas, bandeja de solicitudes de dominio, bandeja de tickets |
| María López | `maria.lopez@chibchaweb.co` | Responsable financiero | Cobros y comisiones y cheques |
| Diana Torres | `diana.torres@chibchaweb.co` | Agente de soporte, nivel N1 | Bandeja de tickets |
| Carlos Rincón | `carlos.rincon@chibchaweb.co` | Agente de soporte, nivel N2 | Bandeja de tickets, escalamiento |
| Julián Mesa | `julian.mesa@chibchaweb.co` | Agente de soporte, nivel N3 | Bandeja de tickets |
| Laura Marcela Gómez Ruiz | `laura.gomez@correo.co` | Cliente | Perfil, tarjetas, sitios web, dominios, pagos, tickets |
| Valeria Gómez Andrade | `valeria.gomez@correo.co` | Cliente | Igual que Laura |
| Pedro Sáenz Mora | `pedro.saenz@correo.co` | Cliente, cuenta **bloqueada** | Bloqueo tras 5 intentos fallidos y recuperación de contraseña |
| TecnoRed S.A.S. | `contacto@tecnored.co` | Distribuidor PREMIUM (15 %) | Cartera, pagos, comisiones |
| RedAndina Ltda. | `gerencia@redandina.com.co` | Distribuidor BÁSICO (10 %) | Cartera, pagos, comisiones |

### Tarjetas de prueba

Solo números de prueba de las franquicias; nunca una tarjeta real. Cualquier fecha de vencimiento futura y cualquier titular.

| Franquicia | Número | Resultado en la pasarela simulada |
|---|---|---|
| VISA | `4111 1111 1111 1111` | Aprobado |
| MASTERCARD | `5555 5555 5555 4444` | Aprobado |
| DINERS | `3056 9309 0259 04` | Aprobado |
| VISA | `4000 0000 0000 0002` | Rechazado: fondos insuficientes (toda tarjeta terminada en 0002) |
| VISA | `4000 0000 0007 0005` | Rechazado: no autorizada (toda tarjeta terminada en 0005) |

### Archivo del sistema legado

`docs/datos-prueba/exportacion_legado_prueba.csv` simula la exportación del sistema legado (41 registros, con casos confiables, dudosos y no confiables). Al arrancar, el backend lo copia a `backend/migracion-entrada`; desde **Migración** se carga, se valida y se consolida. El detalle de cada línea está en `docs/datos-prueba/README.md`.

## Recorrido de prueba

1. **Registro (CU-01):** en `/registro` crea un cliente con la tarjeta VISA de prueba. Si la dirección o la tarjeta no son válidas, el formulario marca el campo y no crea la cuenta.
2. **Bloqueo (RNF-01):** intenta entrar 5 veces con una contraseña errada; la cuenta queda bloqueada 15 minutos.
3. **Dominio (CU-29, CU-30):** entra como **Laura**, registra un dominio en **Dominios**; entra como **Andrés Pinto** y en la **Bandeja de solicitudes** pulsa **Enviar al registrador**. El XML queda en `backend/salida-xml` y la solicitud pasa a **Enviada**.
4. **Cobros (CU-24, CU-25):** entra como **María López**, abre **Cobros** y pulsa **Cobrar pendientes**; el resultado muestra los pagos aprobados y rechazados.
5. **Comisiones (CU-33, CU-34):** en **Comisiones** pulsa **Calcular comisiones**; TecnoRed queda con 15 % y RedAndina con 10 %. Aprueba una liquidación y genera su cheque.
6. **Tickets (CU-38 a CU-43):** entra como **Laura**, abre **Soporte** y radica un ticket; queda clasificado por su categoría y asignado al agente de menor carga del nivel. Entra como ese agente y escálalo o ciérralo.
7. **Contingencia (RNF-08):** con el backend corriendo, detén el servicio de PostgreSQL y modifica un dato (por ejemplo, el perfil de Laura). El sistema responde que la operación quedó pendiente; al volver a encender PostgreSQL, se sincroniza en menos de un minuto.
8. **Migración (CU-45, CU-46):** entra como **Sofía**, abre **Migración**, carga el archivo de prueba, valídalo y consolídalo.

## Pruebas automáticas

```powershell
cd C:\ChibchaWEB\backend
.\mvnw.cmd test

cd C:\ChibchaWEB\frontend
npm run lint
npm run build
```

## Problemas frecuentes

| Síntoma | Causa probable | Solución |
|---|---|---|
| `release version 21 not supported` | `JAVA_HOME` apunta a un JDK anterior | Instala el JDK 21, apunta `JAVA_HOME` a él y abre una terminal nueva |
| El backend no arranca: `Schema-validation: missing table/column` | La base no está al día con los scripts | Vuelve a ejecutar `crear_tablas.sql` y `datos.sql` |
| El backend no arranca: falta la clave de cifrado | `CHIBCHAWEB_CLAVE_CIFRADO` no está definida | Defínela en la misma terminal antes de arrancar |
| "No se pudo completar la operación" al abrir el perfil o cobrar | La clave de cifrado no es la que cifró las tarjetas de `datos.sql` | Usa la clave de desarrollo del equipo o registra un cliente nuevo |
| `Port 8080 was already in use` | Otro backend sigue corriendo | Cierra la otra terminal o el proceso `java` |
| La página de login no se comunica con el servidor | El backend no está corriendo | Arranca el backend (paso 2) |
| "Cuenta bloqueada…" | 5 intentos fallidos seguidos | Espera 15 minutos o usa **¿Olvidaste tu contraseña?** |

## Estructura

```
C:\ChibchaWEB
├── README.md
├── docs\bocetos\             Bocetos de interfaz (UI-01 a UI-17)
├── docs\documentation\       Diagramas del modelo (Enterprise Architect)
├── docs\modelo\sql\          crear_tablas.sql y datos.sql (PostgreSQL)
├── docs\datos-prueba\        Archivo del sistema legado para la migración
├── backend\                  Spring Boot 3.5, Java 21, Maven Wrapper
│   └── src\main\java\co\edu\udistrital\chibchaweb
│       ├── api\              Controladores REST, sesión, permisos, limitador de peticiones
│       ├── configuracion\    Base de datos, contingencia, tareas programadas, semillas
│       └── mod01\ … mod09\   Módulos: servicio, integracion, dominio, persistencia
└── frontend\                 Next.js 16 (App Router), React 19, TypeScript
    └── src
        ├── app\              login, registro, recuperar, restablecer y el portal autenticado
        ├── components\       Barra lateral, barra superior, buscador, insignias, íconos
        └── lib\              Llamadas a la API por módulo, sesión, menú por rol
```
