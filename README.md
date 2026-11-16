# ChibchaWEB · Prototipo (3ra entrega)

Prototipo del proyecto de aula de Fundamentos de Ingeniería de Software (Universidad Distrital, prof. Henry Alberto Diosa). Implementa el inicio de sesión, el menú por rol y el ciclo de solicitudes de dominio (MOD-05) conectado a un bus de servicios en MuleSoft.

| Caso de uso | Qué se puede hacer | Pantalla |
|---|---|---|
| Inicio de sesión (MOD-09) | Ingresar con correo y contraseña; bloqueo al 5º intento fallido seguido | UI-01 `/login` |
| CU-29 | El cliente registra una solicitud de registro o transferencia de dominio | UI-07 `/dominios/nueva` |
| CU-32 | El cliente consulta sus solicitudes; el administrador consulta todas | UI-07 y `/dominios/bandeja` |
| CU-30 | El administrador envía una solicitud registrada al registrador a través del bus | `/dominios/bandeja` |

## Arquitectura

```
Navegador ──► Frontend Next.js (3000) ──/api/*──► Backend Spring Boot (8080) ──JSON──► Bus Mule (8081) ──XML──► Registrador
                                                         │
                                                         └── H2 en archivo (backend\data)
```

- El frontend redirige `/api/*` al backend con `rewrites` de Next.js; no hace falta CORS.
- El backend sigue las capas del diseño (servicio, repositorio, dominio) con un paquete por módulo: `mod01`, `mod02`, `mod05`, `mod09` y `trv01`.
- `AdaptadorRegistradorEsb` realiza `PasarelaRegistrador` y entrega la solicitud al bus; el bus la traduce a XML y la enruta según el registrador.
- Si el bus falla, la solicitud se queda en estado REGISTRADA y la pantalla muestra el motivo (RNF-07).

## Requisitos

| Herramienta | Versión | Para qué |
|---|---|---|
| JDK | 21 (por ejemplo Eclipse Temurin 21) | Backend. `JAVA_HOME` debe apuntar al JDK 21 |
| Node.js | 20.9 o superior (probado con 22) | Frontend |
| Anypoint Studio | Con el proyecto `chibchaweb-esb` | Bus de servicios (no está en este repositorio) |

Maven no hace falta: el backend trae el Maven Wrapper (`mvnw.cmd`), que descarga Maven la primera vez.

Para revisar la versión de Java en PowerShell:

```powershell
java -version
$env:JAVA_HOME
```

Ambos deben mostrar Java 21. Con Java 17 o anterior el backend no compila.

## Cómo correrlo

Se necesitan tres procesos, cada uno en su propia terminal. El orden recomendado es bus, backend y frontend.

### 1. Bus de servicios (puerto 8081)

Abre `chibchaweb-esb` en Anypoint Studio y ejecútalo (*Run As › Mule Application*). Queda escuchando en `http://localhost:8081/solicitudes-dominio`.

El prototipo funciona sin el bus, pero el envío al registrador (CU-30) mostrará el error "El bus de servicios no responde" hasta que lo enciendas.

### 2. Backend (puerto 8080)

```powershell
cd C:\ChibchaWEB\backend
.\mvnw.cmd spring-boot:run
```

Está listo cuando aparece `Started ChibchawebApplication`. La primera vez crea la base H2 en `backend\data` y carga los datos semilla (línea `Datos semilla cargados` en la consola).

### 3. Frontend (puerto 3000)

```powershell
cd C:\ChibchaWEB\frontend
npm install
npm run dev
```

`npm install` solo hace falta la primera vez. Abre `http://localhost:3000`.

## Usuarios de prueba

Contraseña de ambos: `Chibcha2026*`

| Usuario | Correo | Rol | Qué puede hacer |
|---|---|---|---|
| Laura Marcela Gómez Ruiz | `laura.gomez@correo.co` | Cliente | Registrar solicitudes y ver las suyas (Dominios) |
| Andrés Mora | `andres.mora@chibchaweb.com` | Administrador | Ver todas las solicitudes y enviarlas al registrador (Dominios) |

## Recorrido de prueba

1. Ingresa como **Laura**, abre **Dominios** y registra `tiendalaura` con extensión `.com.co` (registrador Registro Andino S.A.S.). La solicitud aparece en "Mis solicitudes" con estado **Registrada**.
2. Cierra sesión e ingresa como **Andrés**. Abre **Dominios** (bandeja), ubica la solicitud y pulsa **Enviar al registrador**.
3. El aviso verde muestra el acuse de recibo del bus y la solicitud pasa a **Enviada**. Laura la ve igual en su lista.

Con el bus apagado, el paso 2 muestra un aviso rojo y la solicitud sigue **Registrada**; al encender el bus se puede reenviar.

## Respuestas del bus

| Respuesta del bus | Lo que ve el administrador | Estado de la solicitud |
|---|---|---|
| 202 | Aviso verde con el acuse de recibo | Enviada |
| 400 datos incompletos | "El bus de servicios rechazó la solicitud por datos incompletos…" | Sigue Registrada |
| 409 número ya entregado | "El bus ya había recibido antes la solicitud…" | Sigue Registrada |
| 422 registrador desconocido | "El bus de servicios no tiene ruta hacia el registrador…" | Sigue Registrada |
| Sin respuesta o error 5xx | "El bus de servicios no responde…" | Sigue Registrada |

La URL del bus y el tiempo de espera están en `backend\src\main\resources\application.properties` (`chibchaweb.esb.url`, `chibchaweb.esb.tiempo-espera-segundos`).

## Datos

- **Volver a los datos semilla:** detén el backend, borra la carpeta `backend\data` y vuelve a arrancarlo.
- **Consola de H2:** `http://localhost:8080/h2-console` con JDBC URL `jdbc:h2:file:./data/chibchaweb`, usuario `sa` y sin contraseña. Solo funciona mientras el backend corre.
- **PostgreSQL:** hay un perfil `postgres` listo para cuando se carguen los scripts del entregable 2. Valida el esquema en lugar de crearlo:

  ```powershell
  $env:CHIBCHAWEB_DB_URL = "jdbc:postgresql://localhost:5432/chibchaweb"
  $env:CHIBCHAWEB_DB_USUARIO = "chibchaweb"
  $env:CHIBCHAWEB_DB_CONTRASENIA = "..."
  .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=postgres"
  ```

## Pruebas automáticas

```powershell
cd C:\ChibchaWEB\backend
.\mvnw.cmd test
```

`AdaptadorRegistradorEsbTest` comprueba el mensaje enviado al bus y cada respuesta del contrato (202, 409, 422 y bus apagado) contra un bus simulado, sin necesitar Mule.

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
| La página de login dice que no puede comunicarse con el servidor | El backend no está corriendo | Arranca el backend (paso 2) |
| "El bus de servicios no responde" al enviar | Mule no está corriendo en 8081 | Ejecuta `chibchaweb-esb` en Anypoint Studio y reenvía |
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
│       ├── mod01\ mod02\ mod05\ mod09\   Módulos: servicio, repositorio, dominio
│       └── trv01\            Tipos de valor (Fecha, FechaHora, Direccion, Periodo)
└── frontend\                 Next.js 16 (App Router), React 19, TypeScript
    └── src
        ├── app\login\        UI-01
        ├── app\(portal)\     Layout autenticado, Inicio, Dominios (UI-07 y bandeja)
        ├── components\       Barra lateral, barra superior, logo, íconos, insignias
        └── lib\              Llamadas a la API, sesión, menú por rol
```
