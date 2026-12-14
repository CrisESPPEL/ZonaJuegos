# ZonaJuegos

**ZonaJuegos** es una aplicación Android dedicada al mundo de los videojuegos. Permite consultar juegos, gestionar una biblioteca personal y compartir contenido e interactuar con otros usuarios.

## Funcionalidades y pantallas

- **Inicio:** pantalla principal de la aplicación.
- **Catálogo:** consulta de videojuegos mediante una API externa.
- **Biblioteca:** gestión de juegos y partidas.
- **Comunidad:** publicaciones, imágenes, likes y comentarios.
- **Conversaciones:** chat privado entre usuarios.
- **Perfil:** consulta y edición del perfil personal.
- **Usuarios:** búsqueda y consulta de otros perfiles.
- **Ubicación:** recomendaciones relacionadas con la zona.

## Capturas


<img width="619" height="1315" alt="Captura de pantalla 2026-12-14 014159" src="https://github.com/user-attachments/assets/686b696a-2d6a-4054-8d3e-d62f1a8814ac" />

<img width="618" height="1314" alt="Captura de pantalla 2026-12-14 014247" src="https://github.com/user-attachments/assets/9f70975a-6a76-4abd-83d5-05ceef622dd4" />

<img width="610" height="1309" alt="Captura de pantalla 2026-12-14 014315" src="https://github.com/user-attachments/assets/981ffea2-02b7-4351-8777-85a0e97cac8e" />

<img width="623" height="1319" alt="Captura de pantalla 2026-12-14 014335" src="https://github.com/user-attachments/assets/24da8059-c709-4d65-9ed5-eb2abd716b19" />

<img width="612" height="1311" alt="Captura de pantalla 2026-12-14 014354" src="https://github.com/user-attachments/assets/bef5b84d-cafb-41a4-b1d2-4603ad800f29" />

<img width="614" height="1313" alt="Captura de pantalla 2026-12-14 014407" src="https://github.com/user-attachments/assets/d87c59b4-60d7-40bf-aa68-e74e2e12ca68" />

<img width="607" height="1309" alt="Captura de pantalla 2026-12-14 014455" src="https://github.com/user-attachments/assets/3a8cae6a-5bb8-4211-a026-2cc46522a216" />

<img width="610" height="1311" alt="Captura de pantalla 2026-12-14 014509" src="https://github.com/user-attachments/assets/df05c4c6-dcfa-4dac-969b-eac69c30a764" />


## APIs y servicios utilizados

- **FreeToGame API:** consulta de información de videojuegos.
- **Firebase Authentication:** registro e inicio de sesión.
- **Cloud Firestore:** almacenamiento de datos y funciones sociales.
- **Cloudinary:** almacenamiento de imágenes.
- **Room:** persistencia de datos locales.

## Cómo ejecutar la aplicación

1. Clonar el repositorio:
   ```bash
   git clone https://github.com/CrisESPPEL/ZonaJuegos.git
   ```
2. Abrir el proyecto con Android Studio.
3. Comprobar que `app/google-services.json` está configurado.
4. Sincronizar Gradle.
5. Ejecutar la aplicación en un emulador o dispositivo Android.

## Estructura del proyecto

El código se organiza en capas:

- `data/`: entidades, fuentes de datos y repositorios.
- `ui/`: Activities, Fragments, ViewModels y adaptadores.
- `res/`: layouts, imágenes, textos y recursos visuales.
- `test/`: pruebas unitarias e instrumentales.

La capa **data** gestiona los datos y servicios externos; la capa **ui** controla la interfaz y la interacción con el usuario.
