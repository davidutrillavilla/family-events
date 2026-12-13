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

---

## 5. Guardar las skills en Google Drive

*Skill candidata: metodología de proyecto con Claude*

- El conector de Google Drive de Claude **solo ve los archivos y carpetas que ha creado él mismo**. No ve carpetas creadas a mano desde la web, aunque sean tuyas, así que con un enlace a una carpeta propia no sirve.
- Para usar una carpeta propia, como `Mi unidad\CLAUDE`, hay que instalar **Google Drive para escritorio**. Así aparece como unidad en el PC (normalmente `G:`) y Claude puede copiar ahí los archivos:

  ```powershell
  winget install --id Google.GoogleDrive --exact
  ```

  Durante la configuración, elegir la opción por defecto, *Transmitir archivos*.
