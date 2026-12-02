# ZonaJuegos

ZonaJuegos es una aplicación Android para organizar una colección personal de videojuegos. Combina una biblioteca local persistente, un catálogo en línea de juegos free-to-play y un sistema de cuentas con Firebase.

## Funciones

### Cuentas y perfiles

- Registro e inicio de sesión con correo y contraseña mediante Firebase Authentication.
- La sesión se conserva al cerrar y volver a abrir la aplicación.
- Cada cuenta tiene un perfil en Cloud Firestore, en la colección usuarios y con el uid como ID del documento.
- El perfil guarda el nombre, el correo y la fecha de registro.
- Las reglas de Firestore limitan la lectura y escritura del perfil al usuario autenticado correspondiente.
- La pantalla principal muestra el nombre del perfil y permite cerrar sesión.

### Biblioteca personal

- Añadir juegos manualmente con título, género, plataforma, tiempo estimado y si se han registrado logros.
- Adjuntar una carátula tomada con la cámara o elegida desde la galería.
- Consultar el juego añadido más recientemente y abrir su ficha.
- La colección se guarda en Room en el dispositivo.

### Colección y fichas

- Consultar y filtrar los juegos guardados por título, género, plataforma, estado y orden.
- Ver indicadores de colección, como total de juegos, completados y partidas.
- Abrir la ficha de cada videojuego para consultar sus datos y cambiar su estado de progreso.
- Registrar partidas, aumentar el contador de sesiones y, si se concede permiso de ubicación, guardar coordenadas aproximadas.

### Catálogo free-to-play

- Consultar juegos de FreeToGame y filtrar por plataforma o categoría.
- Abrir fichas con descripción, género, plataforma, desarrollador, editor, fecha de lanzamiento, requisitos y capturas disponibles.
- Añadir un juego del catálogo a la biblioteca local con su miniatura y enlace.
- El catálogo y las fichas descargadas se guardan en Room para permitir consultas posteriores sin conexión. Glide carga y cachea las imágenes.

FreeToGame solo proporciona títulos free-to-play. Los tiempos para completar y la información de logros se introducen manualmente cuando se conocen; la aplicación no los inventa.

### Recomendación por zona

Al pedir una recomendación, la aplicación puede solicitar permiso de ubicación aproximada. Usa las partidas guardadas localmente para buscar juegos asociados a sesiones cercanas; si no hay una ubicación disponible o no hay partidas cercanas, utiliza la colección como alternativa. Las coordenadas y el historial de partidas permanecen en Room en el dispositivo.

### Otras pantallas

- **Acerca de:** información del proyecto y atribución a FreeToGame.
- **Detalle del catálogo:** permite añadir el título a la biblioteca o abrir su página web.
- **Detalle de la biblioteca:** permite revisar el progreso y las partidas del juego.

## Cómo se relacionan las funciones

1. Login comprueba la sesión de Firebase. Una sesión existente lleva directamente a la aplicación; si no hay sesión, se muestra el formulario.
2. Registro crea la cuenta en Authentication y después guarda su perfil en Firestore usando el uid. Solo tras completar ambos pasos abre la pantalla principal.
3. MainActivity es el punto de entrada a las funciones de la app. Consulta el perfil para mostrar el saludo y conecta con Room, la cámara, la colección, el catálogo, las recomendaciones y Acerca de.
4. La biblioteca personal y las partidas usan Room. El catálogo remoto se descarga desde FreeToGame, se convierte a entidades locales y se guarda también en Room.
5. Cuando se añade un juego del catálogo a la biblioteca, se crea una entrada de biblioteca independiente. Así el catálogo en caché y la colección personal no son la misma lista.
6. Las partidas registradas enlazan con un juego mediante su ID local. La ubicación solo se solicita cuando se necesita para una recomendación o para registrar una sesión con coordenadas.
7. Cerrar sesión elimina la sesión de Firebase y vuelve a Login sin permitir regresar a la pantalla autenticada con el botón Atrás.

## Arquitectura

El flujo de datos principal es:

- Pantallas y Activities → ViewModels → Repositories → Room o FreeToGame API.
- Retrofit realiza las peticiones HTTP y Gson convierte las respuestas JSON.
- Room almacena la biblioteca, las partidas y una copia local del catálogo.
- Glide carga y cachea portadas e imágenes.
- Firebase Authentication gestiona cuentas y sesiones; Cloud Firestore almacena únicamente el perfil de cada usuario.

La biblioteca Room es local al dispositivo y, en esta versión, no está separada por uid. Por eso las cuentas usadas en un mismo dispositivo comparten esa biblioteca local. El perfil de Firestore sí está aislado por las reglas de seguridad.

## Tecnologías

- Kotlin y Android SDK.
- Layouts XML y Activities.
- AndroidX, Lifecycle y corrutinas.
- Room y KSP.
- Retrofit y Gson.
- Glide.
- Firebase Authentication y Cloud Firestore.

## Configuración y ejecución

1. Abre el proyecto en Android Studio y sincroniza Gradle.
2. Registra una app Android en Firebase con el applicationId com.example.zonajuegos.
3. Descarga el archivo google-services.json y colócalo en la carpeta app.
4. En Firebase Authentication, activa el proveedor de correo y contraseña.
5. Crea la base Cloud Firestore predeterminada en modo nativo y publica las reglas que permiten a cada usuario acceder solo a usuarios/{uid}.
6. Ejecuta la configuración app en un emulador o dispositivo.

El catálogo necesita conexión a Internet para descargar títulos por primera vez. La biblioteca local puede consultarse sin conexión después de guardar los datos.

## Atribución

El catálogo de juegos utiliza la API de [FreeToGame](https://www.freetogame.com/api-doc). Sus datos se limitan a juegos free-to-play disponibles en ese servicio.

