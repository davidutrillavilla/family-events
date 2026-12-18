# Aprendizajes del proyecto Family Events

Notas que se van acumulando durante el proyecto y que más adelante se convertirán en skills para futuros proyectos Android.

Cada sección indica la skill a la que podría ir.

---

## 1. Preparar el entorno Android en Windows

*Skill candidata: preparar entorno Android*

### Qué hace falta

Basta con instalar **Android Studio**, que lo trae todo:

- Java (JDK): viene dentro, en `C:\Program Files\Android\Android Studio\jbr`. En 2026 es OpenJDK 25.
- Android SDK, emulador e imagen del sistema: los descarga el asistente de la primera vez.
- Gradle: no se instala aparte. Cada proyecto trae su propio *Gradle wrapper* (`gradlew`), que descarga la versión adecuada la primera vez que se compila.

### Instalación

1. Instalar Android Studio con winget:

   ```powershell
   winget install --id Google.AndroidStudio --exact
   ```

   El instalador ocupa unos 1,3 GB y pide permiso de administrador y aceptar la licencia del SDK.

2. Abrir Android Studio y seguir el asistente:
   - Elegir **"Do not import settings"**.
   - Elegir **Standard**.
   - Aceptar las licencias. Puede haber varias en la lista de la izquierda.

   Descarga unos 3–4 GB más. La imagen del sistema para el emulador pesa unos 2,1 GB.

### Si el asistente parece colgado

La barra de progreso del asistente se actualiza poco y parece parada. Para saber si sigue avanzando, mira el archivo que se está descargando:

- Está en `%LOCALAPPDATA%\Android\Sdk\.temp\PackageOperation01\*.asdownload`.
- Mide su tamaño dos veces con unos segundos de diferencia. Si crece, va bien.

Después de descargar, el asistente descomprime e instala, y durante ese rato también parece quieto. No pulsar **Cancel**.

### Comprobar que el entorno está completo

| Qué comprobar | Dónde |
|---|---|
| Android Studio | `C:\Program Files\Android\Android Studio` |
| Java | `...\Android Studio\jbr\bin\java.exe -version` |
| SDK | `%LOCALAPPDATA%\Android\Sdk` |
| Plataformas | `Sdk\platforms` (p. ej. `android-37.0`) |
| Build-tools | `Sdk\build-tools` |
| adb | `Sdk\platform-tools\adb.exe version` |
| Emulador | `Sdk\emulator\emulator.exe -version` |
| Móvil virtual (AVD) | `emulator.exe -list-avds` (el asistente crea `Medium_Phone_API_xx`) |
| Licencias aceptadas | `Sdk\licenses\android-sdk-license` |
| Virtualización activa | `(Get-CimInstance Win32_ComputerSystem).HypervisorPresent` → `True` |

Las *command-line tools* del SDK no vienen con el asistente Standard. Son opcionales y se instalan desde el SDK Manager si se necesitan.

### Compilar desde la terminal, sin abrir Android Studio

```powershell
$env:JAVA_HOME = "$env:ProgramFiles\Android\Android Studio\jbr"
.\gradlew.bat assembleDebug testDebugUnitTest
```

El APK queda en `app\build\outputs\apk\debug\app-debug.apk`.

---

## 2. Crear un proyecto nuevo

*Skill candidata: arrancar proyecto Android*

### Decidir antes de crear

Hay tres datos que cuesta cambiar después, así que se deciden antes de abrir el asistente:

- **Nombre visible** de la app.
- **Paquete** (`applicationId`): debe ser único y propio, por ejemplo `com.dutrilla.<app>`. **Nunca** `com.example`, que Google Play no acepta.
- **SDK mínimo**: API 26 (Android 8.0) cubre prácticamente todos los móviles actuales.

### Crearlo con el asistente

Conviene crearlo con el asistente de Android Studio en lugar de escribir los archivos a mano, porque la plantilla fija versiones compatibles entre sí de Gradle, del plugin de Android y de Compose.

1. Ir a **New Project → Empty Activity**, la plantilla con Compose.
2. Rellenar:
   - Name.
   - Package name.
   - Save location.
   - Minimum SDK.
   - Build configuration language: **Kotlin DSL**.

**Errores que cometimos:**

- **Package name:** el asistente propone `com.example.<nombre>`. Hay que escribir el paquete propio a mano.
- **Save location:** el asistente propone una subcarpeta (`...\FamilyEvents`) y la ubicación por defecto es `C:\Users\<usuario>\AndroidStudioProjects`. Hay que revisarla antes de pulsar Finish.

### Cambiar el paquete después de crear el proyecto

Si se quedó `com.example`:

1. Cerrar el proyecto en Android Studio.
2. En `app/build.gradle.kts`, cambiar `namespace` y `applicationId`.
3. Mover las carpetas `com/example/<app>` a `com/<nuevo>/<app>` en:
   - `app/src/main/java`
   - `app/src/test/java`
   - `app/src/androidTest/java`
4. Cambiar `package` e `import` en todos los `.kt`. La prueba `ExampleInstrumentedTest` también comprueba el nombre del paquete como texto.
5. Volver a abrir el proyecto, hacer *Sync Project with Gradle Files* y compilar para comprobar.

### Primer commit en git

- En un repositorio recién creado, la rama `main` no tiene commits. Hasta que exista el primer commit **no se puede crear otra rama** desde ella, porque una rama es solo un puntero a un commit.
- Por eso el primer commit, el proyecto tal como sale de la plantilla, va directamente a `main`. Después ya se trabaja con ramas.
- Antes de hacerlo, comprueba con `git add --dry-run .` qué va a entrar.
  - `local.properties` debe quedar fuera, porque tiene la ruta del SDK de tu PC. El `.gitignore` de la plantilla ya lo excluye.
  - El *Gradle wrapper* (`gradlew`, `gradle/wrapper/*`) sí debe entrar.

---

## 2b. Patrones Kotlin y Compose (etapa 1: lista)

*Skill candidata: patrones Kotlin/Compose para quien viene de Java*

### Organización del código

- `model/` contiene los datos (`Evento.kt`).
- `ui/` contiene las pantallas (`EventListScreen.kt`).
- `ui/theme/` contiene el tema y viene de la plantilla.
- Nombres: el dominio en español (`Evento`, `titulo`) y lo técnico en inglés (`EventListScreen`, `model`, `ui`).

### Modelo de datos

- **`data class`** sustituye al POJO de Java: constructor, getters, `equals`, `hashCode` y `toString` en una sola línea. Los `val` son campos `final`.
- **Campo opcional:** `val descripcion: String? = null`. El `?` permite `null` y el `= null` lo deja como valor por defecto, así que no hacen falta constructores sobrecargados.
- **Poner un `id` desde el principio**, aunque al pintar no se necesite. Lo pedirán la edición, la base de datos y el `key` de las listas.
- **`listOf(...)`** crea una lista inmutable, como `List.of(...)` en Java. Una variable de nivel superior equivale a un `static final`.
- **Fechas:** `java.time.LocalDate` funciona tal cual desde la API 26.
  - Para formatearlas en español, usar `DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("es-ES"))`.
  - No usar `Locale("es","ES")`: está marcado como obsoleto desde Java 19.

### Listas en Compose

- **`LazyColumn`** sustituye a `RecyclerView`/`JList`: solo crea los elementos visibles y no necesita adaptador ni *ViewHolder*.
- **`items(lista, key = { it.id }) { elemento -> ... }`** recorre la lista elemento a elemento. El `key` permite a Compose seguir cada elemento cuando la lista cambia.
- Espaciado: `contentPadding = PaddingValues(16.dp)` y `verticalArrangement = Arrangement.spacedBy(12.dp)`.
- **`Card` + `Column`**: una tarjeta de Material con sus elementos apilados en vertical.
- **`campo?.let { Text(it) }`** pinta el elemento solo si el campo no es `null`, sin dejar líneas vacías.

### Sintaxis Kotlin que aparece todo el rato

- **Lambda al final:** `f(a) { ... }` es lo mismo que `f(a, { ... })`. Por eso el código de Compose parece bloques, pero son llamadas.
- **`it`:** nombre automático del parámetro de una lambda con un solo parámetro.
- **Argumentos con nombre y valores por defecto:** sustituyen a las sobrecargas y a los *builders*.
- **`16.dp`:** una *extension property*, es decir, una propiedad añadida a `Int` sin herencia. `dp` es la unidad independiente de la densidad de pantalla.

### Flujo de trabajo

- Cada pantalla tiene una función `@Preview` que la dibuja en Android Studio sin arrancar el emulador: botón **Split**.
- Construir cada pantalla en su propio archivo, recibiendo los datos por parámetro (`EventListScreen(eventos)`). Así se puede probar con datos de ejemplo y conectar los datos reales después.
- Compilación rápida para comprobar el código sin generar el APK: `gradlew compileDebugKotlin`.

---

## 2c. Estado y formularios en Compose (etapa 2: login)

*Skill candidata: patrones Kotlin/Compose para quien viene de Java*

### Estado

- **`var x by remember { mutableStateOf(valorInicial) }`**: un valor observable que sobrevive a los redibujados. Cuando cambia, Compose vuelve a llamar a la función y redibuja la pantalla.
  - **`mutableStateOf`** crea la "caja" observable.
  - **`remember`** la conserva entre llamadas. Sin `remember` se crearía una caja nueva vacía cada vez.
  - **`by`**: delegación. Permite usar `x` en lugar de `x.value`.
- **Imports obligatorios para el `by`:** `androidx.compose.runtime.getValue` y `setValue`. Si faltan, el error del compilador es confuso. Android Studio los ofrece con Alt+Enter.
- **Estado anulable:** con `mutableStateOf<String?>(null)` hay que poner el tipo, porque con solo `null` Kotlin no puede deducirlo.
- **`rememberSaveable`** en lugar de `remember` para el estado que debe sobrevivir al **girar el móvil**: Android recrea la Activity al girar. Probarlo siempre con el botón de rotar del emulador.

### Campos de texto "controlados"

- El `OutlinedTextField` **no guarda su texto**: muestra `value` y avisa con `onValueChange`.
  - Si no actualizas el estado en `onValueChange`, el usuario teclea y no aparece nada.
  - Es lo contrario de `JTextField.getText()` en Swing.
- Opciones útiles:
  - `singleLine = true` para una sola línea.
  - `keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)` para que el teclado tenga la @ a mano.
  - `KeyboardType.Password` para contraseñas.
  - `visualTransformation = PasswordVisualTransformation()` muestra la contraseña como puntos.

### Validación con mensajes de error

- **Un error por campo**, como estado `String?`: `null` es "sin error" y si no, contiene el mensaje.
- `isError = error != null` pinta el campo en rojo.
- `supportingText = error?.let { { Text(it) } }` pinta el mensaje debajo.
  - Recibe una **función que dibuja**, por eso hay dobles llaves.
- Borrar el error en `onValueChange` (`{ x = it; xError = null }`), para que desaparezca en cuanto el usuario corrige.
- **Validar al pulsar el botón**, no mientras se escribe, para no marcar en rojo un email a medio teclear.
- Validar el email con **`android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()`** y aplicar `trim()` antes.
- La contraseña de **Firebase Auth** necesita como **mínimo 6 caracteres**: validarlo ya en la app.
- Botón desactivado mientras falten datos: `enabled = a.isNotBlank() && b.isNotBlank()`. Se recalcula solo.

### Sintaxis Kotlin

- **`if/else` es una expresión** y devuelve valor: `val e = if (ok) null else "Error"`. Sustituye al ternario `? :` de Java, que no existe en Kotlin.
- **Constantes:** `private const val NOMBRE = 6` es el `private static final` de Java.
- **Parámetros de tipo función:** `onLogin: (email: String, password: String) -> Unit` equivale a un `BiConsumer<String, String>` de Java.
  - La pantalla no decide qué pasa al entrar, lo decide quien la usa. Así es reutilizable y se puede probar.
- **`_`** ignora parámetros de una lambda: `{ _, _ -> }`.

### Navegación sencilla

- Con 2 pantallas sin "volver atrás" entre ellas, como login → lista, basta un **estado + `if`**:
  - `if (logueado) EventListScreen(...) else LoginScreen(onLogin = { _, _ -> logueado = true })`.
  - No hace falta `startActivity` ni una librería.
- Con más pantallas y el botón Atrás entre ellas, como lista → formulario → volver, conviene la librería **Navigation Compose**.

### Vista previa interactiva

- El icono ☝ sobre la `@Preview` permite escribir y pulsar en la vista previa sin arrancar el emulador. Para las acciones se pasa una lambda vacía: `LoginScreen(onLogin = { _, _ -> })`.

---

## 2d. Navegación, ViewModel y formularios (etapa 3: crear y editar)

*Skill candidata: patrones Kotlin/Compose para quien viene de Java*

### Dependencias

- **No inventar versiones.** Las versiones estables actuales están en Google Maven: `https://dl.google.com/android/maven2/<grupo con />/<artefacto>/maven-metadata.xml`. Hay que descartar `alpha`, `beta` y `rc`.
- La plantilla de Android Studio trae **algunas versiones antiguas** (en 2026: `lifecycle` 2.6.1, `core-ktx` 1.10.1, `activity-compose` 1.8.0). Revisarlas al empezar; actualizarlas en un paso aparte para no mezclar cambios.
- **Las librerías `androidx.lifecycle` deben ir todas en la misma versión.** Usar una sola entrada `lifecycle = "x.y.z"` en `[versions]` y que todas la referencien.
- Catálogo `gradle/libs.versions.toml`:
  - Equivale al `<dependencyManagement>` de Maven.
  - En `build.gradle.kts`, los guiones del nombre pasan a puntos: `androidx-navigation-compose` se escribe `libs.androidx.navigation.compose`.
  - Tras cambiarlo, hay que pulsar **Sync Now** en Android Studio.
- Librerías usadas:
  - `androidx.navigation:navigation-compose` (2.10.2).
  - `androidx.lifecycle:lifecycle-viewmodel-compose` (2.11.1).
- Los **iconos de Material no vienen incluidos**: son la librería `material-icons-core`/`-extended`. Sin ella, se puede usar texto, como `Text("+")`.

### ViewModel

- Guarda los datos de las pantallas y **sobrevive al girar el móvil**. Se obtiene en Compose con `val vm: MiViewModel = viewModel()`.
- Patrón de exposición:
  - `private val _x = MutableStateFlow(...)` es lo que modifica el ViewModel.
  - `val x: StateFlow<...> = _x.asStateFlow()` es la vista de solo lectura que ven las pantallas.
- Modificar con `_x.update { lista -> lista + nuevo }`, creando **listas nuevas** inmutables. Si se modifica la lista existente, nadie se entera del cambio.
- Para que un orden se mantenga siempre, se aplica en cada modificación con una función de extensión privada: `private fun List<Evento>.ordenados() = sortedBy { it.fecha }`.
- En la pantalla: `val eventos by vm.eventos.collectAsState()`.
- `?:` ("Elvis") da un valor por defecto si algo es `null`: `maxOfOrNull { it.id } ?: 0`.

### Navigation Compose

- `NavHost(navController, startDestination = ...) { composable("ruta") { Pantalla(...) } }` asocia rutas a pantallas, como los `@GetMapping` de una web.
- **Las rutas y los nombres de argumentos van como constantes**, nunca como texto suelto repetido.
- `navController.navigate("ruta")` apila la pantalla; el botón Atrás vuelve a la anterior.
- `navController.popBackStack()` vuelve a la anterior por código, por ejemplo tras pulsar Guardar o Cancelar.
- **Login → lista:**
  - Se navega con `navigate(LISTA) { popUpTo(LOGIN) { inclusive = true } }`, que quita el login de la pila.
  - Así, Atrás en la lista sale de la app.
- **Argumento opcional:**
  - La ruta es `"evento?id={id}"`, con `arguments = listOf(navArgument("id") { type = NavType.IntType; defaultValue = -1 })`.
  - `navigate("evento")` crea y `navigate("evento?id=3")` edita.
  - Se lee con `entrada.arguments?.getInt("id")`.
- **Se pasa el `id`, no el objeto.** La pantalla busca los datos en el ViewModel, igual que en una web.
- **Las pantallas no conocen ni el ViewModel ni el `navController`.** Reciben datos y callbacks (`onGuardar`, `onCancelar`, `onEventoClick`). Toda la conexión está en el `NavHost`.
- Las rutas tipadas con clases `@Serializable` existen, pero necesitan el plugin de serialización de Kotlin. Para pocas pantallas basta con rutas de texto.

### Formularios

- **Un formulario para crear y para editar:** `eventoInicial: Evento?`. Con `null` crea; con un evento, rellena los campos y cambia el encabezado.
- Todo el estado del formulario va con **`rememberSaveable`**, para no perder lo escrito al girar el móvil. Admite `LocalDate`, porque es `Serializable`.
- Para editar se usa **`copy()`** de la `data class`: `evento.copy(titulo = t, fecha = f)` crea una copia con esos campos cambiados y mantiene el `id`.
- `descripcion.trim().ifEmpty { null }` guarda `null` en lugar de texto vacío.
- **Smart cast:** Kotlin no da por no nula una variable de estado (`var` con `by`) aunque se compruebe. Hay que copiarla antes a un `val` local: `val f = fecha; if (f != null) usar(f)`.
- Con muchos campos, el formulario lleva `Modifier.verticalScroll(rememberScrollState())`.
- Los textos de varias líneas se hacen con `minLines = 3` en `OutlinedTextField`.

### Selector de fecha (Material 3)

- `DatePickerDialog` + `DatePicker(state = rememberDatePickerState(...))` son API experimental. Hay que poner `@OptIn(ExperimentalMaterial3Api::class)` en la función que los usa, no en todo el archivo.
- **Trabaja en milisegundos UTC**, no en `LocalDate`. Para convertir:
  - `LocalDate` → milisegundos: `fecha.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()`.
  - Milisegundos → `LocalDate`: `Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()`.
  - Hay que usar UTC en los dos sentidos; con la zona local, la fecha puede salir un día desplazada.
- Para abrir el calendario se usa un **botón** ("Elegir fecha" / "Fecha: …"). Un `OutlinedTextField(readOnly = true)` no recibe bien los toques.
- El calendario sale en el idioma del sistema del móvil, no en el de la app.

### Listas con acciones

- Tarjeta pulsable: `Card(onClick = ...)`, que incluye el efecto de onda.
- Botón flotante "crear": `FloatingActionButton` dentro de un `Box`, con `Modifier.align(Alignment.BottomEnd)`.
  - Hay que dar a la lista un `contentPadding` inferior extra (unos 88 dp) para que el botón no tape la última tarjeta.

---

## 2e. Firebase: login real y datos compartidos (etapa 4)

*Skill candidata: Firebase Auth + Firestore en una app Android pequeña*

### Poner Firebase en el proyecto

1. En la consola de Firebase: crear el proyecto y registrar la app Android con el **mismo paquete** que `namespace`/`applicationId`.
2. Descargar `google-services.json` a la carpeta **`app/`** del proyecto, no a la raíz.
3. En Gradle:
   - Plugin `com.google.gms.google-services`: `apply false` en el `build.gradle.kts` de la raíz y aplicado en el de `app`.
   - Dependencias: `platform(firebase-bom)` + `firebase-auth` + `firebase-firestore` (sin versión, la pone el BoM) + `kotlinx-coroutines-play-services` para usar `.await()`.
4. **Versiones:** consultarlas siempre en Google Maven o Maven Central, nunca de memoria. Con PowerShell: `Invoke-WebRequest https://dl.google.com/android/maven2/<grupo con />/<artefacto>/maven-metadata.xml` y leer las versiones estables (sin alpha, beta ni rc).

**Error típico:** `Module was compiled with an incompatible version of Kotlin. The binary version of its metadata is 2.4.0, expected version is 2.2.0`. El Firebase reciente está compilado con un Kotlin más nuevo que el de la plantilla de Android Studio. **Solución:** subir la versión de Kotlin en `libs.versions.toml`, por ejemplo de 2.2.10 a 2.4.21. No hay que bajar Firebase.

### Authentication

- Para una app familiar, **no se pone registro público**: los usuarios se crean en la consola (Authentication → Usuarios → Agregar usuario), y Claude no ve ni pide las contraseñas.
- Firebase recuerda la sesión en el móvil: `auth.currentUser != null` al arrancar → se entra directo a la lista.
- Los errores se traducen por tipo de excepción: `FirebaseAuthInvalidCredentialsException`/`InvalidUserException` → "Email o contraseña incorrectos", `FirebaseNetworkException` → sin conexión, `FirebaseTooManyRequestsException` → demasiados intentos.
- **No pulsar "Actualizar para habilitar"** (Identity Platform). No hace falta y cambia el plan.

### Firestore: estructura

- Al crear la base de datos se elige la región, que no se puede cambiar (para España, `europe-southwest1`, Madrid), y el **modo producción**, que deniega todo hasta escribir reglas.
- Modelo usado:
  - `eventos/{id}`: datos generales y lista `dias` en texto ISO.
  - `eventos/{id}/fichas/{fecha ISO}`: un documento por día, con un mapa por servicio.
  - `miembros/{email en minúsculas}`: con el campo `nombre`.
- **Fechas** como texto ISO (`"2026-12-13"`): se ordenan bien como texto y se leen fácilmente en la consola.
- **Dinero** en céntimos (`Long`). Nunca `Double`.
- Usar el día como id de la ficha evita duplicados y permite ordenar con `orderBy(FieldPath.documentId())`.

### Firestore: reglas de seguridad

- **Las reglas no se heredan en subcolecciones.** `match /eventos/{id}` no cubre `eventos/{id}/fichas/...`: hace falta un `match /fichas/{fichaId}` dentro, con su propio `allow`.
- **Lista de acceso con `exists()`.** Que solo entren los emails de `miembros`:
  ```
  function esMiembro() {
    return request.auth != null && request.auth.token.email != null
      && exists(/databases/$(database)/documents/miembros/$(request.auth.token.email.lower()));
  }
  ```
  - `miembros` se lee desde la app y **solo se escribe desde la consola** (`allow write: if false`).
  - Dar acceso a alguien nuevo = crear su usuario y añadir su email a `miembros`.
  - Quien entre con un email que no está en `miembros` (también con Google) verá la app vacía.
- **Probar siempre en el simulador** ("Zona de pruebas de reglas") **antes de publicar**: un email permitido → Permitido; uno inventado → Denegado; escribir en `miembros` → Denegado. Si algo va mal, el historial de la izquierda permite volver atrás.
- Guardar una copia de las reglas en el repo (`firestore.rules`) aunque se publiquen a mano.

### Consola de Firestore: trampas

- Al añadir un campo, **la casilla de arriba es el nombre del campo** y el valor va en la caja de abajo. Es fácil escribir el valor ("David") como nombre del campo: entonces la app no encuentra `nombre`. Un campo mal nombrado no se renombra: se borra y se crea otro.
- No existe el tipo "number": los enteros son **int64/integer**, y los decimales, **double**. Para céntimos, entero.
- Un campo guardado como `null` cambia de tipo con el lápiz ✏️ de ese campo.

### Entrar con Google (Credential Manager)

1. **Huella SHA-1 del certificado de depuración:** `.\gradlew.bat :app:signingReport`.
   - `keytool -list -v` **falla en Windows en español** (`MissingFormatArgumentException`), y ni `-J-Duser.language=en` lo arregla. Usar `signingReport`.
   - La huella no es secreta. El certificado de publicación tendrá otra huella, que también habrá que añadir.
2. Consola: Configuración del proyecto → Tus apps → **Agregar huella digital** (SHA-1 y SHA-256).
3. Authentication → Método de acceso → **Google → Habilitar**. Pide un **nombre público del proyecto**: poner uno reconocible ("Family Events"), porque es lo que sale en la ventana de elegir cuenta. Si no, saldrá `project-809…`.
4. **Volver a descargar `google-services.json`**: el nuevo trae los `oauth_client` (tipo 1 = Android con la huella, tipo 3 = Web). El plugin genera `R.string.default_web_client_id` a partir del tipo 3.
5. Librerías: `androidx.credentials:credentials` + `credentials-play-services-auth` + `com.google.android.libraries.identity.googleid:googleid`.
6. Código:
   - `GetSignInWithGoogleOption.Builder(webClientId)` → `CredentialManager.create(activity).getCredential(activity, peticion)`.
   - Comprobar que es `CustomCredential` del tipo `TYPE_GOOGLE_ID_TOKEN_CREDENTIAL` → `GoogleIdTokenCredential.createFrom(data).idToken`.
   - Después, `auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null))`.
   - El `Context` tiene que ser la **Activity** (`LocalContext.current`). Se pasa a la función, no se guarda en el ViewModel.
   - `GetCredentialCancellationException` (el usuario cerró la hoja) → sin mensaje de error. `NoCredentialException` → "No hay cuentas de Google en este dispositivo".
   - Al salir: `auth.signOut()` + `clearCredentialState(...)`, para poder elegir otra cuenta.
7. Si el email de Google coincide con un usuario de email y contraseña, Firebase los enlaza: es el mismo usuario.
8. **El emulador necesita una cuenta de Google** (Ajustes → Contraseñas y cuentas).
9. Tras tocar archivos de Gradle, Android Studio muestra "Gradle files have changed…": pulsar **Sync Now**.

---

## 2f. Patrones Kotlin y Compose (etapa 4)

*Skill candidata: patrones Kotlin/Compose con datos en tiempo real*

### Corrutinas

- `.await()` convierte una `Task` de Firebase en una llamada `suspend`: el código se lee de arriba abajo, sin listeners.
- En un `catch (e: Exception)` hay que **volver a lanzar `CancellationException`** (con un `catch` antes del general). Si no, una corrutina cancelada se trata como un error.
- `viewModelScope.launch { }` lanza el trabajo y lo cancela solo cuando el ViewModel muere.
- `LaunchedEffect(clave) { }` ejecuta código cuando cambia la clave. Por ejemplo, navegar cuando `logueado` pasa a true.
- Lógica común en una función que recibe una lambda `suspend` (`intentarEntrar { ... }`): el equivalente en Java sería un *template method*.

### Datos en tiempo real con Flow

- **`callbackFlow` + `awaitClose`** convierte un listener (`addSnapshotListener`, `AuthStateListener`) en un `Flow`:
  ```kotlin
  fun observar(): Flow<List<X>> = callbackFlow {
      val registro = coleccion.addSnapshotListener { snap, error ->
          if (error != null) { close(error); return@addSnapshotListener }
          trySend(snap!!.documents.map { ... })
      }
      awaitClose { registro.remove() } // al dejar de escuchar, se quita el listener
  }
  ```
- **`flatMapLatest`** sobre el usuario: con sesión se escucha Firestore; sin sesión, `flowOf(emptyList())`. Al cerrar sesión se deja de escuchar solo. Necesita `@OptIn(ExperimentalCoroutinesApi::class)`.
- **`.catch { emit(valorPorDefecto) }`** en cada Flow de Firestore. Un error de permisos en un Flow sin `catch` **cierra la app**.
- `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), inicial)` convierte el Flow en `StateFlow`. Los 5 segundos evitan reconectar al girar el móvil.
- En Compose: `flow.collectAsState(initial = null)`. `null` significa "cargando" y muestra la ruedita.
- Un Flow creado dentro de un composable se envuelve en `remember(id) { ... }`, para no crear uno nuevo en cada repintado.
- La pantalla de detalle busca el evento en la lista observada, no en una copia. Así se actualiza sola si otra persona lo edita.

### Escrituras

- **`db.batch()`**: varias escrituras atómicas (crear el evento y sus fichas; añadir y borrar días). O se hacen todas, o ninguna.
- **Guardar solo lo que cambió.** `update("cena", mapa)` de un único campo, para no pisar lo que otra persona edita a la vez. Con `data class`, comparar es simplemente `nuevo != original`.
- `FieldValue.serverTimestamp()` para `creadoEn`/`actualizadoEn`: la hora la pone el servidor, no el móvil.

### Estado que sobrevive al girar el móvil

- `rememberSaveable` solo sabe guardar tipos simples. Para listas o clases propias:
  - `Saver(save = { lista → ArrayList<String> }, restore = { ... })`.
  - O, más corto, `listSaver(save = { listOf(a, b, c) }, restore = { X(it[0], it[1], it[2]) })`.
- `rememberSaveable(stateSaver = MiSaver) { mutableStateOf(...) }` para un `MutableState` de una clase propia.

### Calendarios y fechas

- `DateRangePicker` para elegir varios días seguidos. Se generan los días con `generateSequence(inicio) { it.plusDays(1) }.takeWhile { it <= fin }`.
- **Calendarios en español:** el `title` y el `headline` por defecto salen en el idioma del sistema. Se pasan unos propios ("Elige los días", "Toca el primer día") y `showModeToggle = false` para quitar el modo teclado.
- **Resumen de días honesto:** "4 – 30 de diciembre" engaña si el 4 es un día suelto. Se agrupan los días seguidos en tramos: "4 y 27 – 30 de diciembre de 2026 · 5 días".
- Fechas con el día de la semana: `DateTimeFormatter.ofPattern("dd/MM/yy EEEE", Locale.forLanguageTag("es-ES"))` + `uppercase()` → "13/12/26 DOMINGO".

### Dinero

- Céntimos `Long` → texto: `BigDecimal.valueOf(centimos, 2)` y un `DecimalFormat("#,##0.00")` con símbolos `es-ES` → "1.234,56 €". El patrón es fijo para que salga igual en todos los móviles.
- Texto escrito → céntimos: validar con una regex (`\d{1,7}([.,]\d{1,2})?`), cambiar la coma por un punto, `BigDecimal(...).movePointRight(2).longValueExact()`.
- El precio se edita como **texto** y se convierte al guardar. Si no, no se podría escribir "12," a medias.
- **Prueba de ida y vuelta:** `precioACentimos(x.aTextoEditable()) == x` para varios valores.

### Interfaz

- **Desplegable:** `ExposedDropdownMenuBox` + `OutlinedTextField(readOnly = true)` con `Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)` + `ExposedDropdownMenu`. Se muestra el nombre y se guarda el email.
- **Barra superior reutilizable** con un parámetro de interfaz: `fun ConBarraVolver(titulo, onVolver, contenido: @Composable (Modifier) -> Unit)`.
  - Al contenido se le pasa `Modifier.weight(1f)`.
  - `TopAppBar(windowInsets = WindowInsets(0))` si ya hay un `Scaffold` que deja hueco para la barra de estado.
- **Iconos:** Material 3 1.4 **ya no incluye `material-icons`**. En lugar de añadir esa librería, se crea un vector en `res/drawable` (con `android:autoMirrored="true"` para las flechas) y se usa `Icon(painterResource(R.drawable.x), ...)`.
- Si una pantalla no tiene flecha, solo se sale con el Atrás de Android. Los usuarios no lo encuentran: poner siempre flecha en las pantallas secundarias.

---

## 2g. Cuentas del evento y diseño visual (después de la etapa 4)

*Skills candidatas: lógica de negocio probada con pruebas unitarias y diseño visual con Material 3*

### Lógica en funciones puras

- El cálculo de cuentas (`calcularCuentas`) y el de cuenta atrás y agrupación (`momento`, `agruparEventos`) son **funciones puras**: reciben datos y devuelven datos, sin Firebase ni Compose. Por eso se prueban con JUnit, sin emulador.
- Los parámetros como `hoy: LocalDate = LocalDate.now()` o `hora: Int` permiten fijar la fecha en las pruebas y en las vistas previas.
- **Reparto a partes iguales, al céntimo:** `base = total / n`, `sobrante = total % n`, y los primeros `sobrante` pagan un céntimo más. La suma cuadra siempre.
- **Pocas transferencias:** se ordenan los que deben y los que tienen que recibir de mayor a menor, y se emparejan. Cada pago es `min(debe, recibe)`. Con N personas salen como mucho N − 1 transferencias.
- **Probar propiedades, no solo valores:** "al aplicar las transferencias todos quedan a cero" y "el reparto suma el total". Esa comprobación se hace en todos los casos.
- `sealed interface Momento { Futuro, EnCurso, Pasado }`: el `when` obliga a tratar todos los casos, como un *sealed* de Java 17 con *records*.

### Diseño con Material 3

- **Identidad propia:** desactivar el color dinámico (`dynamicColor`), que toma los colores del fondo de pantalla, y definir un `lightColorScheme`/`darkColorScheme` completo, incluidos los `surfaceContainer*`. Se pide a la persona que elija entre 3 paletas descritas.
- **Contraste:** comprobar el color principal con texto blanco, con un mínimo de 4,5:1. El terracota de marca #C0583A daba 4,47:1, así que se usó #B04F33 para botones y barras.
- **Tipografía con jerarquía** sin fuentes externas: `Typography().headlineSmall.copy(fontWeight = Bold, letterSpacing = ...)`.
- **Formas:** `Shapes(...)` en el tema, con tarjetas de 16 dp y campos de 10 dp.
- **Todas las pantallas usan `MaterialTheme.colorScheme.x`**, nunca colores fijos. Así, cambiar el tema lo cambia todo, como una hoja de estilos.
- **Componentes de marca en un solo archivo** (`Componentes.kt`): fondo con degradado y confeti (`Modifier.fondoFestivo`), hoja de calendario, etiqueta, avatar con color estable por persona (`hashCode` del email) e iconos de color por servicio.
- **Técnicas usadas:**
  - `Brush.linearGradient` y `drawBehind { drawCircle(...) }` para el fondo decorado.
  - `Modifier.layout { }` propio para montar una tarjeta sobre la cabecera (`solapar`).
  - `derivedStateOf` para encoger el botón flotante al desplazar la lista.
  - `Modifier.animateItem()` en las listas.
  - `imePadding()` para que el teclado no tape el formulario.
  - Funciones locales (`fun intentarEntrar()` dentro de un composable).
  - `Icon(..., tint = Color.Unspecified)` para conservar los colores de un logotipo.
- **Pedir más imaginación:** si el resultado es correcto pero plano, añadir una cabecera con saludo según la hora, el próximo evento destacado con cuenta atrás, insignias de calendario, estados vacíos con ilustración, "HOY" resaltado y progreso de cada día.

### Icono de la app

- Icono adaptativo con dos capas vectoriales de 108×108 (fondo y figura). Todo lo importante va en la **zona segura**: un círculo de radio 33 en el centro.
- Añadir una capa `<monochrome>` propia para los iconos temáticos de Android 13+, con huecos recortados mediante `fillType="evenOdd"`.
- Para ver el icono tal como lo dibuja el sistema, sin efectos del launcher: `adb shell am start -a android.settings.APPLICATION_DETAILS_SETTINGS -d package:<paquete>`.

### Revisar en el emulador

- Instalar y abrir sin Android Studio: `adb install -r app-debug.apk` y `adb shell am start -S -n <paquete>/.MainActivity`.
- Si la captura sale negra, la pantalla está apagada: `adb shell input keyevent KEYCODE_WAKEUP`.
- No iniciar sesión por la persona: si la pantalla que hay que revisar necesita sesión, se le pide que entre ella.

---

## 2h. Publicar con Firebase App Distribution y borrar eventos

*Skills candidatas: publicar una app Android a probadores sin Google Play; borrar documentos con subcolecciones en Firestore*

### Firma de publicación

- La **clave de firma** (`.jks`) es el "DNI" de la app. Todas las versiones deben firmarse con la misma clave; si se pierde, hay que desinstalar y volver a instalar. Se guarda fuera del proyecto (`%USERPROFILE%\claves-android`) y con una copia de seguridad.
- La crea la persona con `keytool -genkeypair ... -alias <alias> -keyalg RSA -keysize 2048 -validity 10000`. La contraseña la escribe ella en la terminal: **Claude no la ve nunca**.
- En PowerShell, la opción `-J-Duser.language=en` hay que ponerla **entre comillas simples**, porque si no la parte por el punto. Con `keytool` en español falla (`MissingFormatArgumentException`).
- Las contraseñas van en `keystore.properties`, en la raíz del proyecto, y ese archivo va en `.gitignore` junto con `*.jks`. `build.gradle.kts` lo lee con `java.util.Properties`. Si no existe, la versión release sale sin firmar y no da error.
- Para comprobar que las contraseñas están rellenas sin leerlas: un `-match` en PowerShell que diga solo "rellena" o "VACÍA".
- La vista "Android" de Android Studio no muestra los archivos de la raíz: se abren con `notepad` o cambiando la vista a "Project".
- La huella se saca con `gradlew :app:signingReport`, en la variante `release`. Para comprobar con qué clave está firmado un APK: `apksigner verify --print-certs`.

### Entrar con Google en la versión firmada

- Hay que añadir la SHA-1 y la SHA-256 de la clave de publicación en Firebase, sin borrar la de depuración.
- **Trampa:** añadir la huella en Firebase **no creó** el cliente OAuth de Android. Hubo que crearlo a mano en Google Cloud → Credenciales → ID de cliente de OAuth → Android, con el paquete y la SHA-1. Después hay que esperar unos minutos.
- **Síntoma:** eliges la cuenta y no pasa nada. Credential Manager devuelve `GetCredentialCancellationException` (*"[16] Account reauth failed"*), el mismo error que cuando el usuario cierra la hoja, y la app lo trataba como una cancelación y no mostraba nada.

### R8 y la versión release

- R8 (`optimization { enable = true }`) elimina el código que no se usa, acorta los nombres y optimiza, igual que ProGuard en Java. El APK pasó de 20,6 MB (depuración) a 6,9 MB.
- Hay que probar la versión release en un dispositivo real, porque R8 puede romper librerías que usan reflexión. En este caso no hizo falta ninguna regla.

### App Distribution

- Ciclo: compilar con `assembleRelease`, arrastrar el APK a la consola (App Distribution → Versiones), añadir los testers y las notas, y pulsar **Distribuir**. El tester recibe un email, instala **App Tester** y desde ahí instala la app, permitiendo "orígenes desconocidos" y aceptando el aviso de Play Protect.
- **Cada versión nueva necesita un `versionCode` mayor.** Se instala encima de la anterior y se conserva la sesión, porque la firma es la misma.
- Probarlo primero con uno mismo como único tester antes de invitar a nadie.
- La consola nueva de Firebase tiene el menú plegado: es más fácil dar el enlace directo (`console.firebase.google.com/project/<id>/appdistribution`) o usar la lupa.
- La pestaña "Testers y grupos" puede no aparecer al principio: los testers se pueden añadir al distribuir la versión.

### Borrar en Firestore

- **Firestore no borra en cascada.** Al borrar un documento, sus subcolecciones quedan huérfanas. Hay que leer los documentos hijos y borrarlos con el padre en un **lote** (`batch`): todo o nada.
- En la navegación, primero se vuelve atrás (`popBackStack`) y luego se borra, para que la pantalla no se quede mostrando algo que ya no existe.
- Pedir confirmación con `AlertDialog` explicando qué se pierde y que no se puede deshacer. El botón de confirmar va en rojo, con `colorScheme.error`. El diálogo se muestra **mientras** una variable de estado valga `true`, que se guarda con `rememberSaveable`.
- Un parámetro con valor por defecto (`mensajeError: String = "..."`) sustituye a una sobrecarga de método de Java.

---

## 2i. Ampliar el modelo sin romper los datos (versión 1.2)

*Skills candidatas: cambiar el modelo de datos de una app con Firestore en producción; formularios con listas en Compose*

### Añadir un valor a un enum ("Otros")

- Si el código recorre `TipoServicio.entries` (como `values()` en Java) en lugar de nombrar cada caso, un valor nuevo entra solo en los totales, las cuentas y el guardado.
- Un `when` que se usa como expresión sobre un enum **tiene que cubrir todos los casos**. Si falta uno, Kotlin no compila: es una red de seguridad que el `switch` de Java no daba.
- Una propiedad del enum con valor por defecto (`val opcional: Boolean = false`) marca los casos especiales sin tocar los demás. En Java harían falta dos constructores.
- **Preguntar las decisiones con un ejemplo concreto**, no en abstracto. "¿Cuenta en el progreso?" no se entendió; "un día con vermú, comida y cena saldría como 3 de 4, como si faltara algo" sí.

### Cambiar el formato de los datos con datos ya guardados

- Se cambió encargado + precio por una **lista de gastos** (`gastos: [{email, centimos}]`), para que en un mismo apartado puedan pagar varias personas.
- **Leer los dos formatos:** si no existe la lista `gastos`, se convierte el formato antiguo con una función pura (`gastosDelFormatoAntiguo`), que tiene sus pruebas. No hace falta migrar nada en la consola.
- Al guardar se reescribe el apartado entero (`update` del campo `vermu`, `comida`...), así que **pasa solo al formato nuevo**.
- Firestore devuelve las listas como `List<*>` de `Map<*, *>`, y los números como `Long`. Se convierten con `as?` y `mapNotNull`, de forma que un dato raro se ignora en lugar de cerrar la app.
- Un campo que no existe (por ejemplo, `otros` en las fichas antiguas) se lee como `null`, y el apartado sale vacío.
- El dinero se guarda siempre en céntimos (`Long`). El precio del apartado es una propiedad calculada: `val totalCentimos get() = gastos.sumOf { it.centimos }`.

### Editar una lista en un formulario de Compose

- El estado es una `List` inmutable de filas (`EdicionGasto(email, importeTexto)`). Para añadir, quitar o cambiar una fila se crea una lista nueva (`+`, `filterIndexed`, `toMutableList().also { it[i] = nuevo }`), y Compose repinta.
- **Guardar la lista al girar el móvil:** un `listSaver` que la aplana a `[descripcion, email1, importe1, email2, importe2...]` y la reconstruye con `chunked(2)`.
- Una función local dentro del bucle (`fun cambiar(nuevo)`) evita repetir el código que reemplaza la fila.
- La validación se hace al pulsar Guardar: las filas vacías se ignoran, y las incompletas se marcan en rojo con un mensaje que pone un ejemplo ("12,50").
- Proponer como pagador a la persona que tiene la sesión abierta.

### El teclado tapa los campos

- Con `enableEdgeToEdge()`, Android **no encoge** la pantalla al sacar el teclado, aunque el manifiesto diga `adjustResize`. El teclado se dibuja encima.
- Solución: `Modifier.imePadding()` en la columna que se desplaza, antes de `verticalScroll`. Así se reserva abajo el alto del teclado, y Compose lleva a la vista el campo en el que escribes.
- Hay que ponerlo en **todos** los formularios largos (la ficha y el formulario del evento). En el login ya estaba.

---

## 3. Integrar Claude en el proyecto

*Skill candidata: arrancar proyecto Android, o una skill de metodología*

### CLAUDE.md en la raíz del proyecto

Claude lo lee automáticamente al trabajar en esa carpeta. Debe incluir:

- Datos del proyecto: nombre, paquete, versiones de SDK, tecnología y emulador.
- Forma de trabajar: pasos pequeños supervisados, idioma y cómo explicar el código.
- La regla de anotar aprendizajes en `docs/aprendizajes.md`.

### Claude Code dentro de Android Studio

1. Ir a **File → Settings → Plugins → Marketplace** y buscar "Claude Code".
2. Instalar **"Claude Code [Beta]" de Anthropic PBC**, que es el oficial. **No** instalar los de terceros que salen antes en la búsqueda ("Claude Code with GUI", "CC GUI"…), porque tienen acceso a tu código y a tu PC.
   - Tiene peor nota porque no trae una ventana de chat propia: Claude Code se ejecuta en la terminal y el plugin lo conecta con el editor (diferencias, archivo abierto, selección).
3. Requisito: tener Claude Code instalado en el PC (comando `claude`).
4. Reiniciar Android Studio, abrir la pestaña **Terminal** y ejecutar `claude`. Aparece como conectado al IDE.

---

## 4. Metodología de trabajo

*Skill candidata: metodología de proyecto con Claude*

- **Pasos pequeños y supervisados.** Proponer un paso, explicarlo, hacerlo con aprobación, enseñar el resultado y preguntar antes de seguir.
- **Aprender Kotlin desde Java.** Si ya se domina Java, explicar cada pieza nueva comparándola con su equivalente en Java. Lo realmente nuevo es Jetpack Compose, no Kotlin.
- **Repartir las tareas.** Claude prepara comandos, comprueba el entorno y revisa resultados. Las licencias, los inicios de sesión y las decisiones son de la persona.
- **Anotar los aprendizajes mientras se trabaja**, no al final, y convertirlos en skills al cerrar cada etapa.
- **Ver el emulador sin captura.** Si la persona pregunta por algo de la pantalla y no llega la imagen, Claude puede capturar el emulador: `adb exec-out screencap -p > pantalla.png` (`adb` está en `%LOCALAPPDATA%\Android\Sdk\platform-tools`). Para ver errores: `adb logcat -d`, filtrando por `Firestore` o `PERMISSION_DENIED`, y ocultando los emails.
- **Commits intermedios en la rama de la etapa**, uno por paso probado. Así se puede volver atrás y el historial cuenta cómo se construyó.
- **Hablar siempre en el idioma de la persona**, también en los resúmenes largos.

---

## 5. Guardar las skills en Google Drive

*Skill candidata: metodología de proyecto con Claude*

- El conector de Google Drive de Claude **solo ve los archivos y carpetas que ha creado él mismo**. No ve carpetas creadas a mano desde la web, aunque sean tuyas, así que con un enlace a una carpeta propia no sirve.
- Para usar una carpeta propia, como `Mi unidad\CLAUDE`, hay que instalar **Google Drive para escritorio**. Así aparece como unidad en el PC (normalmente `G:`) y Claude puede copiar ahí los archivos:

  ```powershell
  winget install --id Google.GoogleDrive --exact
  ```

  Durante la configuración, elegir la opción por defecto, *Transmitir archivos*.
