# InspecTrack

App Android para gestionar **inspecciones técnicas de calle**: el supervisor importa el pedido, lo asigna, y el inspector lo resuelve en el celular aunque no tenga señal. Cuando la inspección se aprueba, el supervisor la deriva a un dibujante, que entrega el plano y cierra el circuito.

Trabajo Práctico Obligatorio — *Desarrollo de Aplicaciones I* — Facultad de Ingeniería y Ciencias Exactas, UADE. Entrega final de implementación.

| Integrante | LU |
|---|---|
| Martín Grupillo | 1180138 |
| Valentín Kiper | 1200742 |

**Repositorio:** https://github.com/margrup/esetec-inspecciones

## Índice

1. [El problema y la solución](#1-el-problema-y-la-solución)
2. [Cómo ejecutarla](#2-cómo-ejecutarla)
3. [Funcionalidades implementadas](#3-funcionalidades-implementadas)
4. [Arquitectura final](#4-arquitectura-final)
5. [Estrategia offline](#5-estrategia-offline)
6. [Seguridad y reglas por rol](#6-seguridad-y-reglas-por-rol)
7. [Tecnologías utilizadas y justificación](#7-tecnologías-utilizadas-y-justificación)
8. [Requisitos funcionales alcanzados](#8-requisitos-funcionales-alcanzados)
9. [Requisitos no funcionales alcanzados](#9-requisitos-no-funcionales-alcanzados)
10. [Decisiones relevantes](#10-decisiones-relevantes)
11. [Cambios respecto de la preentrega](#11-cambios-respecto-de-la-preentrega)
12. [Limitaciones conocidas](#12-limitaciones-conocidas)
13. [Pruebas](#13-pruebas)
14. [Forma de trabajo y uso de IA](#14-forma-de-trabajo-y-uso-de-ia)

---

## 1. El problema y la solución

**Problema.** ESETEC es una contratista de Edenor y Edesur que hace inspecciones de calle. Hoy el supervisor recibe cada pedido en un documento Word (el *SEGEN*), lo copia a un Excel y reparte los trabajos por WhatsApp. Los trabajos se pierden en el chat, se priorizan a mano y cada vencimiento es una multa. El inspector, además, trabaja muchas veces en subsuelos y salas de medidores **sin señal**.

**Solución.** InspecTrack reemplaza ese circuito por una sola app con tres roles:

| Rol | Qué hace |
|---|---|
| **Supervisor** | Importa el SEGEN (.docx), revisa los datos, asigna el trabajo a un inspector, controla el estado de todos los trabajos y deriva las inspecciones aprobadas a dibujo. |
| **Inspector** | Ve sus trabajos ordenados por vencimiento (en lista o mapa), consulta la inspección anterior del mismo pedido y registra el resultado con observaciones y fotos, con o sin conexión. |
| **Dibujante** | Ve solo los trabajos que le derivaron y entrega el dibujo marcando dónde quedó el archivo CAD (un link). |

**¿Por qué una app móvil y no web o escritorio?** El trabajo ocurre caminando la calle y en subsuelos. La app usa capacidades del dispositivo que una web no aprovecha igual: la **cámara** (fotos en el momento, sin pasarlas por WhatsApp), la **ubicación y el mapa** (armar el recorrido), el **almacenamiento local y el modo offline** (cargar resultados sin señal) y la **integración con otras apps** (abrir Google Maps hasta la dirección y llamar al cliente con un toque).

---

## 2. Cómo ejecutarla

### Requisitos

- **Android Studio** reciente, compatible con Android Gradle Plugin 9.4.
- **JDK 17 o superior.** El proyecto declara en `gradle/gradle-daemon-jvm.properties` el JDK que usa Gradle y lo descarga solo la primera vez (necesita Internet).
- **Android SDK 37** y Build-Tools 36 (se instalan desde el SDK Manager).
- Emulador o celular **Android 8.0 (API 26) o superior, con Google Play** (lo necesitan el mapa y Firebase). Se probó con un Pixel 8 virtual.

### Pasos

1. Clonar el repositorio y abrirlo en Android Studio.
2. Esperar a que termine el *Sync* de Gradle (la primera vez descarga Gradle 9.6.0 y las dependencias).
3. Elegir la configuración `app` y un dispositivo, y tocar **Run ▶**.
4. Si el dispositivo ya tenía una versión anterior instalada, **desinstalarla antes**: el build de debug se firma con la clave compartida `keystore/debug.keystore`, y Android rechaza instalar sobre una app firmada con otra clave.

### Backend y clave de Google Maps

- El proyecto Firebase ya está configurado (`app/google-services.json`). Las reglas de seguridad están en `firestore.rules` y `storage.rules`.
- Los perfiles de usuario (nombre, rol, zona y email) se cargan desde la consola de Firebase en `usuarios/{uid}`; la app no los crea.
- La clave de Google Maps viene por defecto en `local.defaults.properties` y está restringida por *package name* y SHA-1 de `keystore/debug.keystore`. Para usar otra, definir `MAPS_API_KEY` en `local.properties` (ese archivo no se sube a Git).

### Usuarios de prueba

Contraseña de todos: `demo1234`.

| Rol | Email |
|---|---|
| Supervisor | `supervisor@demo.com` |
| Inspector | `inspector@demo.com` |
| Dibujante | `dibujante@demo.com` |

### Datos de demo

1. Entrar como supervisor.
2. En el Panel, tocar **Cargar datos de demo** (solo existe en builds *debug* y necesita Internet). Sube a Firestore 8 trabajos de ejemplo asignados al inspector de prueba: pendientes vencido, de hoy, de mañana y de más adelante; una reinspección con historial; completados; uno en dibujo y uno con el dibujo entregado.
3. Los trabajos 7 y 8 se derivan al dibujante de prueba. Los trabajos usan ids fijos (`demo-1` … `demo-8`): volver a tocar el botón **los pisa con vencimientos recalculados** en lugar de duplicarlos.

### Probar la importación del SEGEN

En **Importar** (botón de importar en la barra superior del Panel) se puede elegir un `.docx` del dispositivo o, en builds debug, tocar **Usar SEGEN de ejemplo**, que lee `app/src/main/assets/segen_ejemplo.docx`. En `assets` hay un segundo archivo de prueba, `segen_ejemplo_2.docx`.

### Comandos útiles

```bash
./gradlew assembleDebug   # genera el APK de debug
./gradlew test            # corre los tests unitarios
```

En Windows: `gradlew.bat` en lugar de `./gradlew`.

> **Modo de desarrollo sin Firebase.** En `InspecTrackApp.kt`, `useRealRepositories = false` hace que el `AppContainer` use repositorios *Fake* en memoria en lugar de Firebase. La versión entregada usa Firebase (`true`).

---

## 3. Funcionalidades implementadas

### Inspector

- **Inicio de sesión** con email y contraseña. La sesión se recuerda: al abrir la app se entra directo, **incluso en modo avión**.
- **Mis trabajos (lista):** pestañas *Pendientes* y *Completados*. Los pendientes se ordenan por vencimiento; cada tarjeta muestra la dirección, el PIT, un chip de urgencia (**vencido**, **vence en menos de 48 h**, **en plazo**, siempre con texto e ícono además del color) y un chip de sincronización (*Sincronizado* / *Pendiente*).
- **Mis trabajos (mapa):** marcadores coloreados por urgencia, tarjeta inferior con el trabajo seleccionado y la ubicación propia del inspector. El permiso de ubicación se pide solo al abrir el mapa; si se rechaza, el mapa sigue funcionando y se muestra un aviso con el botón **Permitir** (que lleva a Ajustes si Android ya no vuelve a preguntar).
- **Detalle del trabajo:** datos del SEGEN (dirección, entre calles, cliente, representante técnico, teléfonos), botones **Cómo llegar** (abre Google Maps) y **Llamar** (abre el marcador, sin pedir permisos) y la **inspección anterior** del mismo pedido (por PIT de origen), aunque la haya hecho otro inspector. Si no hay, indica "Sin inspección anterior".
- **Registrar resultado:** *Aprobado* o *Rechazado*, observaciones (obligatorias si se rechaza: sin ellas el botón de confirmar no se habilita), fotos con la cámara del sistema y un **resumen para revisar antes de enviar**.
- **Guardado sin conexión:** el resultado queda en el celular como *Pendiente de sincronizar* y se envía solo cuando vuelve la señal, sin intervención del usuario.
- **Avisos de estado:** banner fijo *Sin conexión · Mostrando datos guardados*, "Actualizado por última vez" y una pantalla específica de **primer ingreso sin conexión** (cuando todavía no se descargó nada, "no tenés trabajos" sería engañoso).
- **Cerrar sesión** con confirmación; si quedan inspecciones sin enviar, el diálogo lo advierte porque sin sesión no se envían.

### Supervisor

- **Panel:** contadores de *Pendientes*, *Por vencer* y *Vencidos*; filtro por inspector y filtro *Por vencer*; lista de todos los trabajos con su estado y el inspector asignado.
- **Importar SEGEN (.docx):** lee el archivo, muestra los campos leídos, **marca los que no pudo leer** (PIT, dirección o teléfono) para completarlos a mano sin bloquear la importación, ubica la dirección en el mapa y permite elegir el inspector. Si el archivo es inválido, ofrece **elegir otro archivo** o **cargar a mano**.
- **Detalle del trabajo:** resultado del inspector con observaciones y fotos (se pueden ampliar) e inspección anterior.
- **Derivar a dibujo:** solo para inspecciones **aprobadas**, con diálogo de confirmación para evitar un toque sin querer. También se puede **cambiar el dibujante** o **cancelar la derivación**.
- Ve el link al CAD y la observación cuando el dibujo fue entregado.

### Dibujante

- **Mis dibujos:** pestañas *Para dibujar* y *Entregados*; solo ve los trabajos que le derivaron.
- **Detalle:** datos del pedido y resultado del inspector con sus fotos.
- **Entregar el dibujo:** pega el link al archivo CAD (tiene que ser `https://`; si no lo es, la app no deja enviar) y una observación opcional. La entrega también funciona sin conexión y se envía sola después.

### Ciclo de vida de un trabajo

```mermaid
stateDiagram-v2
    [*] --> PENDIENTE: el supervisor importa y asigna
    PENDIENTE --> COMPLETADO: el inspector registra el resultado
    COMPLETADO --> EN_DIBUJO: el supervisor deriva (solo aprobadas)
    EN_DIBUJO --> EN_DIBUJO: cambiar dibujante
    EN_DIBUJO --> COMPLETADO: cancelar derivación
    EN_DIBUJO --> DIBUJO_ENTREGADO: el dibujante entrega el link https
```

### Navegación

```mermaid
flowchart LR
    A[Arranque] --> L[Login]
    A -->|sesión recordada| R{Rol}
    L --> R
    R -->|Inspector| LI[Lista]
    R -->|Supervisor| P[Panel]
    R -->|Dibujante| DL[Mis dibujos]
    LI <--> M[Mapa]
    LI --> D[Detalle]
    M --> D
    D --> RG[Registrar resultado]
    P <--> I[Importar SEGEN]
    P --> SD[Detalle del trabajo]
    DL --> DD[Detalle del dibujo]
```

---

## 4. Arquitectura final

La app aplica **MVVM + Clean Architecture** en tres capas, con separación de responsabilidades y dependencias que apuntan siempre hacia el dominio.

| Capa | Responsabilidades | En el código |
|---|---|---|
| **Presentación** | UI con Jetpack Compose, estado de pantalla (`UiState`) y ViewModels. No conoce Firebase. | `presentation/` |
| **Dominio** | Modelos, reglas de negocio, casos de uso e **interfaces** de repositorio. Kotlin puro: no importa nada de `android.*`, `androidx.*` ni Firebase. | `domain/` |
| **Datos** | Implementaciones de los repositorios (Firestore, Auth, fotos, conectividad), lector del SEGEN, geocodificador y mapeos. | `data/` |

### Flujo de datos

```mermaid
flowchart LR
    UI["Presentación<br/>Screens Compose"] -->|eventos| VM["ViewModel<br/>StateFlow de UiState"]
    VM -->|invoca| UC["Casos de uso<br/>(dominio)"]
    UC --> REPO["Interfaces de repositorio<br/>(dominio)"]
    DATA["Repositorios Firestore, Auth y Fotos<br/>(datos)"] -. implementan .-> REPO
    DATA --> CACHE[("Caché local<br/>de Firestore")]
    CACHE <--> FIRE[("Firebase<br/>Auth · Firestore · Storage")]
    DATA -->|Flow| VM
    VM -->|estado| UI
```

Los datos llegan a la UI como `Flow`: los ViewModels los transforman en un `UiState` (`Loading`, `Empty`, `Content` o `Error`) que la pantalla dibuja.

### Topología de infraestructura

```mermaid
flowchart TB
    subgraph Celular["Celular Android"]
        APP["App InspecTrack<br/>Compose + ViewModels"]
        CACHE[("Caché de Firestore<br/>100 MB en disco")]
        FOTOS[("Fotos pendientes<br/>almacenamiento interno")]
        WM["WorkManager<br/>SubirFotosWorker"]
        DS[("DataStore<br/>perfil de sesión")]
        APP --- CACHE
        APP --- FOTOS
        APP --- DS
        FOTOS --- WM
    end
    subgraph Firebase["Firebase"]
        AUTH["Authentication"]
        FS[("Firestore<br/>usuarios · trabajos · resultados")]
        ST[("Storage<br/>fotos .jpg de hasta 400 KB")]
        RULES["Reglas de seguridad<br/>firestore.rules · storage.rules"]
    end
    MAPS["Google Maps SDK"]
    GEO["Geocoder del sistema"]
    EXT["Google Maps y Teléfono<br/>por Intents"]
    APP <--> AUTH
    CACHE <--> FS
    WM --> ST
    RULES -. protegen .-> FS
    RULES -. protegen .-> ST
    APP --> MAPS
    APP --> GEO
    APP --> EXT
```

### Estructura de paquetes

```
app/src/main/java/com/example/inspectrack/
├── presentation/
│   ├── navigation/     AppNavHost y rutas
│   ├── theme/          Color, tipografía y tema Material 3
│   ├── components/     JobCard, chips, banner de conexión, estados, botón principal…
│   ├── login/  arranque/
│   ├── inspector/      Lista, Mapa, Detalle, Registrar (Screen + ViewModel)
│   ├── supervisor/     Panel, Importar, Detalle
│   └── dibujante/      Lista y Detalle
├── domain/
│   ├── model/          Trabajo, Resultado, Usuario, Rol, EstadoTrabajo, Urgencia…
│   ├── usecase/        un caso de uso por archivo
│   ├── repository/     interfaces (Trabajo, Resultado, Auth, Conectividad, Foto)
│   ├── segen/          interfaz SegenReader
│   └── geo/            interfaz Geocodificador
├── data/
│   ├── repository/     Firestore*, FirebaseAuth*, AndroidConectividad* (y Fake* para desarrollo)
│   ├── firestore/      mapeos documento ↔ modelo
│   ├── fotos/          AlmacenLocalFotos, SubidorFotos, SubirFotosWorker
│   ├── segen/          DocxSegenReader
│   ├── geo/            AndroidGeocodificador
│   ├── auth/           PerfilGuardado (DataStore)
│   └── demo/           datos de demo (solo debug)
└── di/                 AppContainer (inyección manual)
```

### Reglas de negocio en el dominio

Viven en Kotlin puro y tienen tests:

- **Urgencia** (`ReglasTrabajo.kt`): *vencido* si el vencimiento ya pasó; *vence pronto* si vence dentro de las próximas 48 horas; *en plazo* en otro caso.
- **Confirmar un resultado:** un rechazo exige observaciones no vacías; una aprobación siempre puede confirmarse.
- **Derivar a dibujo:** solo trabajos completados cuya inspección fue aprobada, y solo a un usuario con rol dibujante.
- **Entregar un dibujo:** solo el dibujante asignado, solo si el trabajo está *en dibujo* y solo con un link `https://`.
- **Inspección anterior:** se busca por el PIT de origen del trabajo.

### Inyección de dependencias

`AppContainer` crea los repositorios y los casos de uso. No se usa Hilt: para el tamaño del proyecto, un contenedor manual alcanza y es más fácil de seguir. El contenedor permite cambiar todos los repositorios reales por versiones *Fake* en un solo lugar.

---

## 5. Estrategia offline

La app es **offline first** para el inspector (y para el dibujante al entregar): la información que ya se sincronizó se consulta y se modifica sin conexión, y los cambios se envían solos al volver la señal.

| Situación | Qué pasa |
|---|---|
| **Con conexión** | Las pantallas escuchan los datos en vivo desde Firestore y se actualizan solas. |
| **Pierde conexión** | Aparece el banner *Sin conexión · Mostrando datos guardados*. Se sigue leyendo lo último sincronizado desde la caché local y se pueden registrar resultados. |
| **Recupera conexión** | Las escrituras encoladas se envían, las fotos pendientes se suben y el chip pasa de *Pendiente* a *Sincronizado*. |
| **Datos locales desactualizados** | La lista muestra "Actualizado por última vez: hh:mm" y se refresca apenas hay conexión. |
| **Sin datos locales (primer ingreso)** | Pantalla "Necesitás conexión la primera vez" con botón *Reintentar*, en lugar de un vacío engañoso. |

**Qué se guarda localmente:** la caché persistente de Firestore (100 MB, en disco), las fotos pendientes de subir (almacenamiento interno de la app, no la galería) y una copia del perfil de sesión (DataStore).

**Fuente remota:** Firebase (Firestore para datos y Storage para fotos).

**Cómo se evita perder un resultado (RNF02):**

1. Las escrituras a Firestore **no esperan** al servidor: se aplican en la caché local al instante y quedan encoladas, aunque se cierre la app o se reinicie el celular.
2. Cada foto se comprime a 400 KB como máximo y se guarda en el almacenamiento interno.
3. `WorkManager` ejecuta `SubirFotosWorker` solo cuando hay red, con reintentos de espera creciente (30 s, 1 min, 2 min…), y conserva el pedido aunque se cierre la app.
4. El archivo local de una foto se borra **recién cuando** la subida a Storage y la escritura de su URL en Firestore quedaron confirmadas por el servidor. Si algo falla, el archivo queda y se reintenta.

**Errores y conflictos de sincronización:** si una lectura falla, la pantalla muestra el error con *Reintentar* (no una lista vacía). Si el servidor rechaza una escritura, se registra en el log. Cada rol modifica campos distintos de un trabajo (las reglas lo imponen, ver sección 6), lo que evita conflictos entre roles; para el mismo campo rige la política de Firestore (gana la última escritura).

---

## 6. Seguridad y reglas por rol

La autenticación usa Firebase Authentication y el **rol sale de Firestore** (`usuarios/{uid}`), no del cliente. Todo se valida en el servidor con `firestore.rules` y `storage.rules`; cualquier otra colección o ruta queda bloqueada.

| Rol | Lee | Escribe |
|---|---|---|
| **Supervisor** | Todo. | Trabajos y resultados (incluida la derivación a dibujo). |
| **Inspector** | Sus trabajos y, solo lectura, el trabajo de **PIT de origen** de alguno de los suyos (para ver la inspección anterior aunque la haya hecho otro inspector). | Solo el resultado de **sus** trabajos y, en el trabajo, únicamente el campo `estado` de `PENDIENTE` a `COMPLETADO`. No puede tocar un trabajo ya derivado a dibujo. |
| **Dibujante** | Solo los trabajos derivados a él y sus resultados. | Solo la entrega de un trabajo suyo que está *en dibujo*: `estado`, link, observación y fecha, con link `https://` validado por la regla. |

- **Fotos (Storage):** solo el inspector asignado sube fotos de su trabajo, en formato JPEG y de hasta 400 KB; nadie las borra desde la app. El supervisor, el inspector asignado y el dibujante al que se derivó el trabajo pueden leerlas.
- **Historial entre inspectores:** las reglas no pueden buscar "mis trabajos cuyo PIT de origen sea este", así que al asignar un trabajo con PIT de origen la app agrega el uid del inspector a `lectoresHistorial` del trabajo de origen. Así el permiso queda guardado y lo valida el servidor.
- **Perfiles:** nadie los escribe desde la app; se cargan desde la consola de Firebase.

---

## 7. Tecnologías utilizadas y justificación

| Tecnología | Para qué se usa y por qué |
|---|---|
| **Kotlin 2.2.10** | Lenguaje de la app. |
| **Jetpack Compose + Material 3** | UI declarativa; permite representar cada estado de pantalla (carga, contenido, vacío, error, offline) como una función del estado. |
| **Navigation Compose** | Navegación entre pantallas con argumentos (id del trabajo) y grafos por rol. |
| **ViewModel + StateFlow + Coroutines/Flow** | Estado explícito de cada pantalla y datos reactivos desde los repositorios. |
| **Firebase Authentication** | Login con email y contraseña, con sesión persistente. |
| **Cloud Firestore** | Base de datos con **caché persistente en disco y cola de escrituras sin conexión**, que resuelve la persistencia offline sin escribir una capa de sincronización propia. |
| **Firebase Storage** | Almacenamiento de las fotos de evidencia. |
| **WorkManager** | Subida de fotos con restricción de red, reintentos con espera creciente y persistencia ante cierres o reinicios. |
| **Maps Compose** (Google Maps SDK) | Mapa de trabajos y ubicación propia, con la clave guardada con *Secrets Gradle Plugin*. |
| **Coil** | Carga y visualización de las fotos de evidencia. |
| **DataStore** | Copia del perfil del usuario para arrancar la app sin conexión. |
| **Geocoder de Android** | Convierte la dirección del SEGEN en coordenadas sin usar una API paga. |
| **ZipInputStream + XmlPullParser** | Lectura del `.docx` (un ZIP con XML) sin librerías pesadas. |
| **Cámara del sistema + FileProvider** | Sacar fotos sin implementar una cámara propia ni pedir el permiso de cámara; la foto se escribe en un archivo temporal de la app. |
| **Intents** | Abrir Google Maps para llegar a la dirección y el marcador telefónico para llamar. |

**Versiones principales:** Android Gradle Plugin 9.4.1 · Gradle 9.6.0 · Compose BOM 2026.02.01 · Firebase BoM 34.4.0 · Navigation Compose 2.8.8 · WorkManager 2.10.1 · Coil 3.3.0 · `minSdk` 26 · `targetSdk` y `compileSdk` 37.

**Tecnologías de la materia que no se usaron, y por qué:**

- **Room:** la persistencia estructurada local ya la resuelve la caché de Firestore. Agregar una segunda base local duplicaba la sincronización y los casos de conflicto.
- **Retrofit:** la comunicación remota se hace con el SDK de Firebase, que ya maneja autenticación, reintentos y estado de conexión; no hay una API REST propia.
- **Hilt:** reemplazado por un `AppContainer` manual (ver sección 4).

---

## 8. Requisitos funcionales alcanzados

| ID | Requisito | Estado | Dónde está |
|---|---|---|---|
| **RF01** | Importar y asignar un trabajo desde el SEGEN | **Cumplido, con una diferencia** (ver nota) | `DocxSegenReader`, `ImportarSegenUseCase`, `AsignarTrabajoUseCase`, pantalla *Importar* |
| **RF02** | Consultar trabajos priorizados en lista y mapa | **Cumplido, con una diferencia** (ver nota) | `ObtenerTrabajosPriorizadosUseCase`, `urgencia()`, pantallas *Lista*, *Mapa* y *Panel* |
| **RF03** | Consultar el detalle con la inspección anterior | **Cumplido** | `VerHistorialUseCase`, pantalla *Detalle* |
| **RF04** | Registrar el resultado sin conexión | **Cumplido** | `RegistrarResultadoUseCase`, `FirestoreResultadoRepository`, `SubirFotosWorker`, pantalla *Registrar* |

- **RF01.** Los campos no leídos quedan marcados para completar a mano y no bloquean la importación. **Diferencia:** el SEGEN de ejemplo no trae fecha de vencimiento, por lo que la app aplica un **plazo de 3 días desde la importación** en lugar de leer el "vencimiento del proveedor".
- **RF02.** El inspector ve lista y mapa; los vencidos se marcan en rojo y los que vencen en 48 horas en amarillo, con texto e ícono. **Diferencia:** el supervisor ve todos los trabajos con su estado y filtros por inspector y por vencimiento en una **lista**; el mapa es solo del inspector.
- **RF03.** Si el PIT de origen tiene una inspección registrada, el detalle la muestra sin pasos adicionales; si no, indica "Sin inspección anterior". Sin conexión funciona con la información ya sincronizada.
- **RF04.** Al confirmar sin conexión, el resultado queda como *Pendiente de sincronizar*, no se pierde aunque se cierre la app y se envía solo al recuperar la conexión; el supervisor lo ve como *Completado*.

---

## 9. Requisitos no funcionales alcanzados

| ID | Requisito | Estado | Cómo se cumple |
|---|---|---|---|
| **RNF01** | Comportamiento offline | Cumplido | Caché persistente de Firestore: consulta, detalle con historial y carga de resultados sin conexión, una vez sincronizada la información. |
| **RNF02** | Confiabilidad | Cumplido | Escrituras encoladas en disco y fotos en almacenamiento interno hasta confirmar la subida (sección 5). |
| **RNF03** | Compatibilidad | Cumplido | `minSdk = 26` (Android 8.0). |
| **RNF04** | Rendimiento (lista en menos de 2 s con 100 trabajos) | **No medido** | No se hicieron mediciones formales en un celular de gama baja. |
| **RNF05** | Fotos de hasta 400 KB | Cumplido | `AlmacenLocalFotos` reduce el lado mayor a 1600 px y baja la calidad JPEG hasta entrar en 400 KB; `storage.rules` rechaza archivos más grandes. |
| **RNF06** | Usabilidad (acciones abajo, botones de 48 dp) | Cumplido por diseño | Botón principal fijo en la parte inferior y áreas táctiles de 48 dp; no se auditó con una herramienta. |
| **RNF07** | Accesibilidad (contraste 4,5:1; urgencia con texto e ícono) | Parcial | La urgencia se comunica con texto e ícono además del color. El contraste **no se verificó** con una herramienta. |
| **RNF08** | Seguridad | Cumplido | Autenticación obligatoria y reglas de Firestore y Storage por rol (sección 6). |
| **RNF09** | Protección de datos | Parcial | Acceso restringido por rol y fotos en almacenamiento interno (no en la galería). La copia de seguridad automática de Android sigue activa con la configuración por defecto. |
| **RNF10** | Consumo de batería | Cumplido | La ubicación se usa solo con el mapa abierto; no hay permiso de ubicación en segundo plano. |
| **RNF11** | Recuperación ante errores | Cumplido | Campos del SEGEN completables a mano; envíos de fotos con reintento automático; errores de carga con *Reintentar*. |

---

## 10. Decisiones relevantes

1. **Firestore con caché persistente en lugar de Room + Retrofit.** Resuelve la persistencia offline y la sincronización con menos código y menos casos de conflicto.
2. **Escrituras sin esperar al servidor.** Si se esperara la confirmación, la app quedaría colgada sin conexión; Firestore las aplica en local y las envía después.
3. **Fotos en archivo local + WorkManager, y borrado solo tras confirmar.** Es la forma de garantizar que una foto nunca se pierde si se corta la red o se cierra la app.
4. **Seguridad en el servidor.** El rol y los permisos se validan en las reglas de Firestore y Storage, no en la app.
5. **`lectoresHistorial` para ver la inspección anterior de otro inspector.** Habilita solo ese pedido, no todos los trabajos de otros inspectores.
6. **Perfil guardado en DataStore.** Permite abrir la app y entrar directo sin conexión.
7. **Geocoder del sistema limitado al AMBA.** Evita una API paga; se descartan resultados fuera del área para no ubicar mal un trabajo.
8. **Lector de `.docx` propio.** Un `.docx` es un ZIP con XML: se lee con `ZipInputStream` y `XmlPullParser` sin sumar librerías pesadas.
9. **Link al CAD en lugar de subir el archivo.** El dibujo se hace en una PC; la app guarda dónde quedó y deja el circuito cerrado y a la vista del supervisor.
10. **Solo las inspecciones aprobadas se derivan a dibujo.** La regla está en el caso de uso, no en la pantalla, y tiene tests.
11. **Inyección de dependencias manual.** Menos configuración y más fácil de explicar y de probar con repositorios *Fake*.
12. **Clave de debug compartida (`keystore/debug.keystore`).** Todas las computadoras del equipo generan el mismo SHA-1, así la clave de Google Maps restringida funciona en cualquiera. Es la clave pública estándar de debug de Android y **no debe usarse para publicar la app**.

---

## 11. Cambios respecto de la preentrega

| Cambio | Detalle y motivo |
|---|---|
| **Tercer rol: Dibujante** | La preentrega definía dos roles. Se agregaron el rol *Dibujante* y dos estados (*En dibujo* y *Dibujo entregado*) para cerrar el circuito: tras una inspección aprobada, el supervisor la deriva y el dibujante entrega dónde quedó el plano. Como el CAD se hace en la PC, la app solo registra el link. |
| **Nombre de la app** | El nombre provisorio *ESETEC Inspecciones* se reemplazó por **InspecTrack**: el nombre final no podía incluir el de la empresa. |
| **Vencimiento del SEGEN** | La preentrega indicaba leer la fecha de vencimiento del proveedor. El SEGEN de ejemplo no la trae, por lo que se aplica un plazo fijo de 3 días desde la importación. |
| **Panel del supervisor** | Se resolvió como lista con filtros; el mapa quedó solo para el inspector. |
| **Notificaciones** | Estaban previstas (avisar de un trabajo nuevo o por vencer) y **no se implementaron** (ver limitaciones). |

---

## 12. Limitaciones conocidas

- **No hay notificaciones push.** El inspector ve un trabajo nuevo cuando abre la app o cuando la lista se actualiza, pero no recibe un aviso.
- **El vencimiento de un trabajo importado es fijo** (3 días desde la importación) y no se edita desde la pantalla de importación.
- **El supervisor no tiene mapa**, solo lista con filtros.
- **La geocodificación necesita Internet** y solo ubica direcciones dentro del AMBA. Un trabajo que no se pudo ubicar se puede asignar igual, pero no aparece en el mapa; la pantalla de importación avisa cuando no se pudo ubicar la dirección.
- **El lector del SEGEN reconoce los campos por palabras clave** (PIT, dirección, servicio, cliente, teléfono…) y toma un único teléfono. Se probó con los documentos de ejemplo incluidos.
- **Los usuarios y sus roles se dan de alta desde la consola de Firebase**; la app no tiene administración de usuarios.
- **El primer ingreso necesita conexión** para descargar los trabajos y, sin sesión iniciada, los cambios pendientes no se envían (por eso se advierte al cerrar sesión).
- **Solo hay tema claro** y la app no se auditó con herramientas de accesibilidad ni se midió su rendimiento en celulares de gama baja (RNF04 y RNF07).
- **Las pruebas son unitarias.** No hay pruebas instrumentadas ni de UI.
- **Credenciales de entrega académica en el repositorio.** La clave de Google Maps (restringida por package y SHA-1) y la clave de debug compartida están en el repo para que el proyecto corra sin configuración. En un producto real irían fuera del repositorio.

---

## 13. Pruebas

```bash
./gradlew test
```

El proyecto incluye **78 casos de prueba unitarios** (`app/src/test`) sobre:

- **Reglas de dominio:** urgencia (vencido, 47 h, 49 h), confirmación del resultado, ordenamiento por vencimiento.
- **Casos de uso:** registrar resultado, ver historial, asignar, importar SEGEN, derivar a dibujo, cambiar dibujante y cancelar derivación, entregar dibujo, trabajos completados y del dibujante, conteo de inspecciones sin enviar.
- **Datos:** lector del `.docx` y geocodificación.
- **ViewModels y utilidades de presentación:** recuperación del login, detalle del supervisor, textos de vencimiento y primer ingreso sin conexión.

Los tests usan *Fakes* escritos a mano, sin librerías de mocking.

---

## 14. Forma de trabajo y uso de IA

- **Repositorio:** una rama por tarea (`feature/<nombre>` o `fix/<nombre>`) y ingreso a `main` mediante *pull request* con revisión. Los commits llevan prefijo (`feat:`, `fix:`, `docs:`, `refactor:`, `test:`).
- **Uso de IA.** Se usaron asistentes de IA como herramienta de consulta, revisión y diagnóstico (en Android Studio y en chat). El equipo revisa, prueba y puede explicar el código que integra al proyecto.
