# ZonaJuegos

ZonaJuegos es una aplicación Android para organizar una colección personal de videojuegos. Combina una biblioteca local persistente, un catálogo en línea de juegos free-to-play y un sistema de cuentas con Firebase.

## Funciones

### Cuentas y perfiles

- Registro e inicio de sesión con correo y contraseña mediante Firebase Authentication.

<img width="654" height="194" alt="Captura de pantalla 2026-12-01 210736" src="https://github.com/user-attachments/assets/8246f119-b563-4655-b0a1-76357acfacd0" />
<img width="965" height="560" alt="Captura de pantalla 2026-12-01 210813" src="https://github.com/user-attachments/assets/0e9b7f23-e12d-4522-8059-1b4bc50d9f48" />
<img width="956" height="556" alt="Captura de pantalla 2026-12-01 210803" src="https://github.com/user-attachments/assets/c3b2b14b-312b-46e7-9664-c6cc5d0bc225" />
<img width="958" height="473" alt="Captura de pantalla 2026-12-01 210749" src="https://github.com/user-attachments/assets/7ad8e7f4-5466-49ea-80e0-4697db52707c" />

  
- La sesión se conserva al cerrar y volver a abrir la aplicación.
- Cada cuenta tiene un perfil en Cloud Firestore, en la colección usuarios y con el uid como ID del documento.
- El perfil guarda el nombre, el correo y la fecha de registro.
- Las reglas de Firestore limitan la lectura y escritura del perfil al usuario autenticado correspondiente.
- La pantalla principal muestra el nombre del perfil y permite cerrar sesión.

<img width="423" height="621" alt="Captura de pantalla 2026-12-02 230037" src="https://github.com/user-attachments/assets/9d279b21-e44e-49a4-b063-8798d075fc36" />


### Biblioteca personal

- Añadir juegos manualmente con título, género, plataforma, tiempo estimado y si se han registrado logros.
- Adjuntar una carátula tomada con la cámara o elegida desde la galería.
- Consultar el juego añadido más recientemente y abrir su ficha.
- La colección se guarda en Room en el dispositivo.

<img width="445" height="780" alt="Captura de pantalla 2026-12-02 230119" src="https://github.com/user-attachments/assets/87efb1a7-c4d3-4f9a-927d-fce0787de8d0" />
<img width="452" height="375" alt="Captura de pantalla 2026-12-02 230131" src="https://github.com/user-attachments/assets/c707c09f-a9eb-4b53-8b29-837a489d4b84" />



### Colección y fichas

- Consultar y filtrar los juegos guardados por título, género, plataforma, estado y orden.
- Ver indicadores de colección, como total de juegos, completados y partidas.
- Abrir la ficha de cada videojuego para consultar sus datos y cambiar su estado de progreso.
- Registrar partidas, aumentar el contador de sesiones y, si se concede permiso de ubicación, guardar coordenadas aproximadas.

<img width="452" height="992" alt="Captura de pantalla 2026-12-02 230148" src="https://github.com/user-attachments/assets/7f68ce90-84ab-4bdb-8832-bed6c28bbcb6" />

### Catálogo free-to-play

- Consultar juegos de FreeToGame y filtrar por plataforma o categoría.
- Abrir fichas con descripción, género, plataforma, desarrollador, editor, fecha de lanzamiento, requisitos y capturas disponibles.
- Añadir un juego del catálogo a la biblioteca local con su miniatura y enlace.
- El catálogo y las fichas descargadas se guardan en Room para permitir consultas posteriores sin conexión. Glide carga y cachea las imágenes.

<img width="446" height="994" alt="Captura de pantalla 2026-12-02 230207" src="https://github.com/user-attachments/assets/ea5aff2e-0cb2-4e1c-85ae-a76f646c8266" />


FreeToGame solo proporciona títulos free-to-play. Los tiempos para completar y la información de logros se introducen manualmente cuando se conocen; la aplicación no los inventa.

### Recomendación por zona

Al pedir una recomendación, la aplicación puede solicitar permiso de ubicación aproximada. Usa las partidas guardadas localmente para buscar juegos asociados a sesiones cercanas; si no hay una ubicación disponible o no hay partidas cercanas, utiliza la colección como alternativa. Las coordenadas y el historial de partidas permanecen en Room en el dispositivo.

<img width="451" height="570" alt="Captura de pantalla 2026-12-02 230229" src="https://github.com/user-attachments/assets/2f81499b-9d34-44de-8953-e55fc6386360" />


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
