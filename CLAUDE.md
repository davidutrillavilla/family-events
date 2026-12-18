# Family Events

App Android para móvil para gestionar eventos familiares. Es el primer proyecto Android de David.

## Datos del proyecto

- Nombre visible: **Family Events**
- Paquete (applicationId / namespace): **`com.dutrilla.familyevents`**
- `minSdk` 26 (Android 8.0) · `targetSdk` 37
- Kotlin + Jetpack Compose, scripts Gradle en Kotlin DSL (`*.gradle.kts`)
- Creado con la plantilla *Empty Activity* de Android Studio
- Emulador de pruebas: AVD `Medium_Phone_API_37.0`

## Qué es la app

- La usan **tres personas**: David y sus dos hermanas, que organizan los eventos familiares. Los tres comparten los mismos eventos, en tiempo real.
- Flujo: **login** → **lista de eventos** → **detalle del evento** (un día por tarjeta, con totales) → **ficha del día** (vermú, comida, cena y otros). Desde el detalle, **Editar** abre el formulario del evento (título, descripción y días).
- Un evento tiene **varios días** (sueltos o seguidos, máximo 31). Cada día es una **ficha** con vermú, comida, cena y **otros** (tarta, bebidas, regalos…; es opcional: no cuenta en el progreso "N de 3 organizados" y en el detalle solo sale si tiene algo). Cada apartado tiene una descripción y una **lista de gastos** (quién ha pagado y cuánto): pueden pagar varias personas. Ya no hay "encargado".
- Login con **email y contraseña** o **"Entrar con Google"** (Credential Manager). Los usuarios se crean en la consola de Firebase: no hay registro público.
- **Cuentas del evento:** los gastos se reparten **a partes iguales entre todos los miembros**. Cada persona ha pagado la suma de sus gastos; un gasto sin persona de la familia (solo en datos antiguos) sale en un aviso y no entra en el reparto. El detalle muestra el saldo de cada uno y quién paga a quién para quedar en paz.
- **Diseño:** paleta propia **terracota** (`ui/theme`), sin color dinámico, con modo claro y oscuro. Las cabeceras usan un degradado terracota → mostaza con "confeti". Los colores de los servicios son mostaza para el vermú, terracota para la comida, oliva para la cena y oscuro (con un regalo) para otros. Icono adaptativo propio, con una versión monocromo.

## Firebase

- Proyecto **`family-events-56ac6`** (plan Spark). `app/google-services.json` incluye los clientes OAuth de Google.
- Firestore en `europe-southwest1` (Madrid). Modelo:
  - `eventos/{id}`: `titulo`, `descripcion`, `fechaInicio`, `fechaFin`, `dias` (fechas ISO), `creadoPor/En` y `actualizadoPor/En`.
  - `eventos/{id}/fichas/{fecha ISO}`: mapas `vermu`, `comida`, `cena` y `otros`, cada uno con `descripcion` y `gastos` (lista de `{email, centimos}`). Las fichas antiguas pueden no tener `otros`, o tener el formato antiguo `encargado` + `precioCentimos`: se leen como un gasto de esa persona (`gastosDelFormatoAntiguo`) y pasan al formato nuevo al guardar.
  - `miembros/{email en minúsculas}`: campo `nombre`. Es la **lista de acceso**, y solo se edita desde la consola.
- **Reglas de seguridad:** solo leen y escriben los emails que están en `miembros`. La copia está en `firestore.rules`; si cambian, se pegan y publican a mano en la consola, probándolas antes en el simulador.
- Huellas registradas: la de **depuración** (`4A:5A:96:…`) y la de **publicación** (`7A:08:97:25:…`). Cada una tiene su cliente OAuth de Android en Google Cloud → Credenciales. El de publicación se creó a mano, porque Firebase no lo creó.

## Publicar una versión nueva (Firebase App Distribution)

- La clave de publicación está en `%USERPROFILE%\claves-android\family-events-release.jks` (alias `family-events`). Las contraseñas están en `keystore.properties`, que está en `.gitignore`. **Nunca leas ni muestres ese archivo**: como mucho, comprueba si las líneas están rellenas.
- Pasos:
  1. Subir `versionCode` (+1) y `versionName` en `app/build.gradle.kts`.
  2. Ejecutar `gradlew assembleRelease`: R8 está activado.
  3. David arrastra `app/build/outputs/apk/release/app-release.apk` a App Distribution, añade los testers y las notas, y pulsa Distribuir.
  4. Se actualiza desde App Tester en el móvil.
- Testers: David y sus dos hermanas. David prueba primero cada versión distribuyéndosela solo a él, y luego la reparte a ellas.
- Las acciones en la consola (usuarios, reglas, proveedores) las hace David; Claude le guía.

## Estructura del código

- `model/Evento.kt`: `Evento`, `FichaFecha`, `Servicio`, `Gasto`, `TipoServicio`.
- `data/`: `EventosRepository` (Firestore y Auth, con `callbackFlow`) y `MiembrosRepository`.
- `ui/`: ViewModels (`AuthViewModel`, `EventosViewModel`), pantallas (`LoginScreen`, `EventListScreen`, `DetalleEventoScreen`, `FichaScreen`, `EventFormScreen`), `FamilyEventsNavHost` (rutas), `BarraVolver`, `Componentes.kt` (piezas visuales compartidas) y la lógica pura `Fechas.kt`, `Dinero.kt`, `Cuentas.kt` y `Cuando.kt` (cuenta atrás y agrupación).
- `res/drawable`: iconos vectoriales propios (Material 3 1.4 ya no trae `material-icons`) y las capas del icono de la app.
- Pruebas unitarias en `app/src/test` (`FechasTest`, `DineroTest`, `CuentasTest`, `CuandoTest`). La lógica nueva va en funciones puras con sus pruebas.
- Los formularios largos llevan `imePadding()` antes de `verticalScroll` (con `enableEdgeToEdge` el teclado se dibuja encima).

## Plan por etapas

0. ✅ Ejecutar la plantilla y entender el código
1. ✅ Lista de eventos de prueba (`model/Evento.kt`, `ui/EventListScreen.kt`)
2. ✅ Pantalla de login y navegación login → lista (validación de prueba)
3. ✅ Crear y editar eventos (formulario, ViewModel, estado)
4. ✅ Firebase: login real (email/contraseña + Google), eventos de varios días con fichas, compartidos en la nube y protegidos con reglas
5. Recordatorios (notificaciones)

Además de las etapas: ✅ cuentas del evento, ✅ rediseño visual, ✅ versión firmada y App Distribution, ✅ borrar eventos (1.1), y ✅ apartado "Otros", varios gastos por apartado y el teclado sin tapar campos (1.2).

Cada etapa o mejora se hace en su propia rama y se fusiona en `main` cuando funciona. El repositorio tiene remoto en GitHub (`origin`): se sube solo cuando David lo pide.

## Cómo trabajamos

- **Por partes y con supervisión.** David quiere supervisar todo. Propón un paso pequeño, explícalo, hazlo cuando lo apruebe, enséñale el resultado y pregunta antes de seguir. Nunca desarrolles varias cosas por tu cuenta.
- **Idioma:** habla con David en español.
- **Kotlin explicado desde Java.** David domina Java pero nunca ha usado Kotlin ni Compose. Explica el código nuevo comparándolo con su equivalente en Java. No expliques conceptos básicos de programación.
- **Versiones.** Prefiere las versiones que fija la plantilla oficial y el catálogo `gradle/libs.versions.toml`. No inventes números de versión: consúltalas en Google Maven o Maven Central.
- **Compilar y probar:** con `JAVA_HOME` apuntando al `jbr` de Android Studio, ejecuta `.\gradlew.bat assembleDebug testDebugUnitTest`.
- **Privacidad:** no pidas ni muestres contraseñas ni la clave de API de `google-services.json`, y oculta los emails cuando leas los registros del emulador.

## Aprendizajes para skills

De este proyecto saldrán skills reutilizables para futuros proyectos Android.

- Anota en `docs/aprendizajes.md` cada aprendizaje según aparezca: preparación del entorno, estructura, patrones Kotlin/Compose, metodología, errores y su solución, publicación.
- Al cerrar cada etapa, convertimos esas notas en skills, que David revisa antes de darlas por buenas.
- Las skills se guardan en Google Drive, en `Mi unidad\CLAUDE`, a través de Google Drive para escritorio.
