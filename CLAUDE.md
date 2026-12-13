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

- La usan **tres personas**: David y sus dos hermanas, que organizan los eventos familiares. Los tres comparten los mismos eventos.
- Flujo: al abrir la app, **pantalla de login**. Tras entrar, **lista de eventos** creados.
- Autenticación y datos: **Firebase** (Authentication + Firestore), para que los tres vean y editen los mismos eventos. Se conecta en la etapa 4; antes, login con validación de prueba.
- Tipos de login: **email y contraseña** desde la etapa 2; **"Entrar con Google"** se añade en la etapa 4. La app acabará teniendo los dos.

## Plan por etapas

0. ✅ Ejecutar la plantilla y entender el código
1. ✅ Lista de eventos de prueba (`model/Evento.kt`, `ui/EventListScreen.kt`)
2. ✅ Pantalla de login y navegación login → lista (validación de prueba)
3. ✅ Crear y editar eventos (formulario, ViewModel, estado)
4. Firebase: login real (email/contraseña + Google) y eventos compartidos en la nube
5. Recordatorios (notificaciones)

Cada etapa se hace en su propia rama (`etapa-N-...`) y se fusiona en `main` cuando funciona.

## Cómo trabajamos

- **Por partes y con supervisión.** David quiere supervisar todo. Propón un paso pequeño, explícalo, hazlo cuando lo apruebe, enséñale el resultado y pregunta antes de seguir. Nunca desarrolles varias cosas por tu cuenta.
- **Idioma:** habla con David en español.
- **Kotlin explicado desde Java.** David domina Java pero nunca ha usado Kotlin ni Compose. Explica el código nuevo comparándolo con su equivalente en Java. No expliques conceptos básicos de programación.
- **Versiones.** Prefiere las versiones que fija la plantilla oficial y el catálogo `gradle/libs.versions.toml`. No inventes números de versión.

## Aprendizajes para skills

De este proyecto saldrán skills reutilizables para futuros proyectos Android.

- Anota en `docs/aprendizajes.md` cada aprendizaje según aparezca: preparación del entorno, estructura, patrones Kotlin/Compose, metodología, errores y su solución, publicación.
- Al cerrar cada etapa, convertimos esas notas en skills, que David revisa antes de darlas por buenas.
- Las skills se guardan en Google Drive, en `Mi unidad\CLAUDE`, a través de Google Drive para escritorio.
