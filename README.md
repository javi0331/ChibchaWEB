# ChibchaWEB · Prototipo (3ra entrega)

Prototipo del proyecto de aula de Fundamentos de Ingeniería de Software (Universidad Distrital, prof. Henry Alberto Diosa). Implementa el inicio de sesión, el menú por rol y el ciclo de solicitudes de dominio (MOD-05).

| Caso de uso | Qué se puede hacer | Pantalla |
|---|---|---|
| Inicio de sesión (MOD-09) | Ingresar con correo y contraseña; bloqueo al 5º intento fallido seguido | UI-01 `/login` |
| CU-29 | El cliente registra una solicitud de registro o transferencia de dominio | UI-07 `/dominios/nueva` |
| CU-32 | El cliente consulta sus solicitudes; el administrador consulta todas | UI-07 y `/dominios/bandeja` |
| CU-30 | El administrador envía una solicitud registrada al registrador | `/dominios/bandeja` |

## Arquitectura

```
Navegador ──► Frontend Next.js (3000) ──/api/*──► Backend Spring Boot (8080)
                                                         │
                                                         └── H2 en archivo (backend\data)
```

- El frontend redirige `/api/*` al backend con `rewrites` de Next.js; no hace falta CORS.
- El backend sigue las capas del diseño (servicio, repositorio, dominio) con un paquete por módulo: `mod01`, `mod02`, `mod05` y `mod09`.

## Requisitos

| Herramienta | Versión | Para qué |
|---|---|---|
| JDK | 21 (por ejemplo Eclipse Temurin 21) | Backend. `JAVA_HOME` debe apuntar al JDK 21 |
| Node.js | 20.9 o superior (probado con 22) | Frontend |

Maven no hace falta: el backend trae el Maven Wrapper (`mvnw.cmd`), que descarga Maven la primera vez.

Para revisar la versión de Java en PowerShell:

```powershell
java -version
$env:JAVA_HOME
```

Ambos deben mostrar Java 21. Con Java 17 o anterior el backend no compila.

## Cómo correrlo

Se necesitan dos procesos, cada uno en su propia terminal: backend y frontend.

### 1. Backend (puerto 8080)

```powershell
cd C:\ChibchaWEB\backend
.\mvnw.cmd spring-boot:run
```

Está listo cuando aparece `Started ChibchawebApplication`. La primera vez crea la base H2 en `backend\data` y carga los datos semilla (línea `Datos semilla cargados` en la consola).

### 2. Frontend (puerto 3000)

```powershell
cd C:\ChibchaWEB\frontend
npm install
npm run dev
```

`npm install` solo hace falta la primera vez. Abre `http://localhost:3000`.

## Usuarios de prueba

Los crea `docs/modelo/sql/datos.sql`. Todos usan la contraseña `Chibcha2026*`.

| Usuario | Correo | Rol | Para probar |
|---|---|---|---|
| Sofía Vargas | `sofia.vargas@chibchaweb.co` | Administrador | Empleados, distribuidores, consultas, niveles de soporte, migración |
| Andrés Pinto | `andres.pinto@chibchaweb.co` | Empleado | Clientes, consultas, bandeja de solicitudes de dominio (envío al registrador) |
| María López | `maria.lopez@chibchaweb.co` | Responsable financiero | Cobros (cobrar pendientes) y comisiones y cheques |
| Diana Torres | `diana.torres@chibchaweb.co` | Agente de soporte, nivel N1 | Bandeja de tickets |
| Carlos Rincón | `carlos.rincon@chibchaweb.co` | Agente de soporte, nivel N2 | Bandeja de tickets, escalamiento |
| Julián Mesa | `julian.mesa@chibchaweb.co` | Agente de soporte, nivel N3 | Bandeja de tickets |
| Laura Marcela Gómez Ruiz | `laura.gomez@correo.co` | Cliente | Perfil, tarjetas, sitios web, solicitudes de dominio, tickets |
| Valeria Gómez Andrade | `valeria.gomez@correo.co` | Cliente | Igual que Laura |
| Pedro Sáenz Mora | `pedro.saenz@correo.co` | Cliente, cuenta **bloqueada** | Bloqueo por 5 intentos fallidos y recuperación de contraseña |
| TecnoRed S.A.S. | `contacto@tecnored.co` | Distribuidor PREMIUM (15 %) | Cartera de clientes y comisiones |
| RedAndina Ltda. | `gerencia@redandina.com.co` | Distribuidor BÁSICO (10 %) | Cartera de clientes y comisiones |

### Tarjetas de prueba

Solo números de prueba de las franquicias; nunca una tarjeta real.

| Franquicia | Número | Resultado en la pasarela simulada |
|---|---|---|
| VISA | `4111 1111 1111 1111` | Aprobado |
| MASTERCARD | `5555 5555 5555 4444` | Aprobado |
| DINERS | `3056 9309 0259 04` | Aprobado |
| VISA | `4000 0000 0000 0002` | Rechazado: fondos insuficientes (toda tarjeta terminada en 0002) |
| VISA | `4000 0000 0007 0005` | Rechazado: no autorizada (toda tarjeta terminada en 0005) |

Cualquier fecha de vencimiento futura y cualquier nombre de titular.

## Recorrido de prueba

1. Ingresa como **Laura**, abre **Dominios** y registra `tiendalaura` con extensión `.com.co`. La solicitud queda **Registrada**.
2. Ingresa como **Andrés Pinto**, abre la **Bandeja de solicitudes** y pulsa **Enviar al registrador**. La solicitud pasa a **Enviada** con el acuse de recibo.
3. Ingresa como **María López**, abre **Cobros** y pulsa **Cobrar pendientes**; luego abre **Comisiones** y pulsa **Calcular comisiones**.
4. Ingresa como **Laura**, abre **Soporte** y radica un ticket; queda clasificado y asignado a un agente del nivel que corresponde.

## Base de datos

El perfil por defecto es `postgres` (esquema `chibchaweb`, `ddl-auto=validate`). Carga primero `docs/modelo/sql/crear_tablas.sql` y después `docs/modelo/sql/datos.sql`. Antes de arrancar el backend define las variables de entorno (no van en el repositorio):

```powershell
$env:CHIBCHAWEB_BD_USUARIO = "..."
$env:CHIBCHAWEB_BD_CLAVE = "..."
$env:CHIBCHAWEB_CLAVE_CIFRADO = "..."
.\mvnw.cmd spring-boot:run
```

`CHIBCHAWEB_CLAVE_CIFRADO` es la clave AES-256 en Base64 con la que se cifran los números de tarjeta y el archivo de contingencia. Las tarjetas de `datos.sql` están cifradas con la clave de desarrollo; con otra clave no se pueden descifrar.

## Pruebas automáticas

```powershell
cd C:\ChibchaWEB\backend
.\mvnw.cmd test
```

Para el frontend:

```powershell
cd C:\ChibchaWEB\frontend
npm run lint
npm run build
```

## Problemas frecuentes

| Síntoma | Causa probable | Solución |
|---|---|---|
| `release version 21 not supported` al arrancar el backend | `JAVA_HOME` apunta a un JDK anterior | Instala el JDK 21 y apunta `JAVA_HOME` a él; abre una terminal nueva |
| `Port 8080 was already in use` | Otro backend sigue corriendo | Cierra la otra terminal o el proceso `java` que usa el puerto |
| La página de login dice que no puede comunicarse con el servidor | El backend no está corriendo | Arranca el backend (paso 1) |
| "Cuenta bloqueada…" | 5 intentos fallidos seguidos | Borra `backend\data` para restaurar los datos semilla (el desbloqueo por correo aún no está implementado) |

## Estructura

```
C:\ChibchaWEB
├── README.md
├── docs\bocetos\             Bocetos de interfaz (UI-01 a UI-17)
├── docs\documentation\       Diagramas del modelo estructural (Enterprise Architect)
├── backend\                  Spring Boot 3.5, Java 21, Maven Wrapper
│   └── src\main\java\co\edu\udistrital\chibchaweb
│       ├── api\              Controladores REST y filtro de sesión
│       ├── configuracion\    Datos semilla
│       └── mod01\ mod02\ mod05\ mod09\   Módulos: servicio, repositorio, dominio
└── frontend\                 Next.js 16 (App Router), React 19, TypeScript
    └── src
        ├── app\login\        UI-01
        ├── app\(portal)\     Layout autenticado, Inicio, Dominios (UI-07 y bandeja)
        ├── components\       Barra lateral, barra superior, logo, íconos, insignias
        └── lib\              Llamadas a la API, sesión, menú por rol
```
