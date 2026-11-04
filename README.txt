INSPECTRACK - SISTEMA DE GESTION DE INSPECCIONES TECNICAS

InspecTrack es una aplicación nativa para Android desarrollada en Kotlin con Jetpack Compose y Firebase, orientada a la gestión y registro de inspecciones técnicas en terreno.

El sistema maneja dos roles de usuario:
- Supervisor: administra el panel con contadores y filtros, importa archivos SEGEN (.docx) y asigna los trabajos a los inspectores.
- Inspector: visualiza sus inspecciones asignadas, consulta el historial previo por PIT, registra veredictos con fotos y observaciones en campo, y sincroniza los datos.

--------------------------------------------------------------------------------
ARQUITECTURA Y TECNOLOGIAS UTILIZADAS
--------------------------------------------------------------------------------
- Lenguaje: Kotlin
- Interfaz de Usuario: Jetpack Compose con Material 3
- Arquitectura: MVVM / StateFlow / Clean Architecture
- Persistencia y Backend:
  * Firebase Firestore: Base de datos NoSQL con caché persistente offline.
  * Firebase Authentication: Autenticación por email y contraseña.
  * Firebase Storage: Almacenamiento de fotografías de evidencia.
- Procesamiento de Archivos: Lector ZipInputStream + XmlPullParser nativo para archivos Word (.docx) de SEGEN.
- Sincronización en Segundo Plano: WorkManager (SubirFotosWorker).

--------------------------------------------------------------------------------
GUIA PASO A PASO PARA PROBAR LA APP (PARA EL PROFESOR)
--------------------------------------------------------------------------------

CREDANCIALES DE PRUEBA:
- Supervisor: supervisor@demo.com | Contraseña: demo1234
- Inspector:  inspector@demo.com  | Contraseña: demo1234


1. PRUEBA COMO SUPERVISOR (Panel, Asignaciones e Importacion SEGEN):

a) Iniciar sesión con supervisor@demo.com / demo1234.
b) Cargar datos de prueba: En el Panel principal, presionar el botón "Cargar datos de demo" para subir a Firestore los 6 trabajos iniciales.
c) Revisar el Panel: Comprobar los contadores globales (Pendientes, Por vencer, Vencidos) y verificar que cada tarjeta muestra el nombre del inspector asignado (ej: Juan Pérez), traído dinámicamente desde la colección usuarios de Firestore.
d) Importación de Word SEGEN real:
   - Presionar el ícono de Importar SEGEN en la barra superior.
   - Presionar "Elegir archivo .docx".
   - En la carpeta "Descargas" (Downloads) del dispositivo/emulador encontrarán 2 archivos de prueba incluidos:
     * segen_ejemplo.docx (Av. Santa Fe 3200, cliente Fábrica de Insumos S.R.L.)
     * segen_ejemplo_2.docx (Av. Corrientes 1450, cliente Distribuidora Norte S.A.)
   - Seleccionar cualquiera de los dos. La app descomprimirá y leerá dinámicamente los 10 campos del documento Word.
   - Seleccionar un inspector del desplegable y presionar "Asignar trabajo" (ubicado en la barra fija inferior).
   - Al volver al Panel, comprobar que el nuevo trabajo aparece asignado al inspector elegido.


2. PRUEBA COMO INSPECTOR (Historial, Registro y Completados):

a) Cerrar sesión del supervisor e iniciar sesión con inspector@demo.com / demo1234.
b) Navegar entre las pestañas "Pendientes" y "Completados" en la pantalla principal.
c) Comprobar Historial de Inspección Anterior por PIT:
   - En la lista de Pendientes, abrir el trabajo de Alberdi 1450 (PIT 2600035902, cuya inspección origen es la 2600034871).
   - Desplazarse hasta la sección "Inspección Anterior" en el Detalle.
   - Verificar que se muestra la tarjeta de la visita previa (RECHAZADO, fecha y observaciones), confirmando que el inspector actual puede consultar el historial del PIT aunque la visita anterior la haya realizado otro inspector.
d) Registrar una Inspección:
   - Seleccionar cualquier trabajo pendiente y presionar "Registrar resultado".
   - Elegir el veredicto (Aprobado o Rechazado), escribir las observaciones en el campo de texto y adjuntar/tomar fotos.
   - Presionar "Confirmar inspección".
e) Ver trabajos completados:
   - Ir a la pestaña "Completados" y abrir el trabajo de Av. Carabobo 520.
   - Verificar que figura con el encabezado "Completado el dd/MM/yyyy HH:mm", veredicto APROBADO y sus observaciones correspondientes.


3. FUNCIONAMIENTO SIN CONEXION (OFFLINE):
- La app guarda los datos en la caché de disco de Firestore. Si se desactiva Internet, se pueden seguir consultando los trabajos y registrando resultados. Al recuperar la conexión, WorkManager sube automáticamente las fotos y datos pendientes.


REQUISITOS DE ENTORNOS Y RECOMPILACION:
- JDK 11 / 17.
- SDK Mínimo: Android 8.0 (API 26).

