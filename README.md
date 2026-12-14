# Master Martini
###### Nombre Asignatura:
Desarrollo de aplicaciones móviles
###### Sigla:
DSY1105 - 006D

###### Grupo 02 - Integrantes:
- Fernanda Gajardo

##### Funcionalidades
→ Tres perfiles de acceso: Cliente, Chef, Marketing.

Cliente tiene acceso a las publicaciones de inicio, a las recetas, y al quiz de intereses

Chef tiene acceso a para crear, editar y eliminar las recetas.

Marketing tiene acceso para crear, editar, y eliminar las publicaciones de inicio y las recetas. Puede ver también el panel de segmentación de clientes, con la cantidad de clientes registrados y encuestas respondidas.

En el panel de segmentación salen todos los clientes y los datos que completaron al registrar el perfil. También se puede filtrar por intereses.

Todos los perfiles pueden acceder las configuraciones de accesibilidad, así como a la ventana de contacto de Master Martini. Tiene los datos para llamar, enviar correos, verlo en el mapa, el sitio web, y escribir por whatsapp.

Llamar abre el teléfono/teclado. Correo abre Gmail. Cómo llegar abre el mapa con la ubicación, el sitio web lleva a la página de retail oficial de la marca, y whatsapp abre la aplicación whatsapp si ésta está instalada.
Todas las opciones cuando se abren ya están con la información que corresponde (teléfono el número, cómo llegar la dirección en maps, etc).

En la información de contacto también está la opción de contacto directo, que también te lleva a Gmail.

Si rellenas el formulario de contacto, el mensaje llega directo a Marketing, pero no tiene chat integrado, sino que sólo se envía el mensaje.



→ Inicio (feed), recetas, perfil, accesibilidad.

Inicio tiene publicaciones realizadas por Marketing, vídeos o "estados" que no son recetas. Si haces click en el vídeo te lleva directamente a YouTube, si no tiene vídeo, sólo se ve la tarjeta con texto que no se puede abrir ni interactuar si no se es de marketing.

Recetas tiene las recetas que Marketing o Chef hayan subido. Desde el feed de recetas se puede ver el título, la categoría, y un poco de la descripción, así como la imagen del vídeo si es que tiene, de no ser así se pone una imagen por defecto. La barra de búsqueda tiene funcionando el texto y el micrófono, si es que tiene permisos.
Las recetas se pueden filtrar según interés, o si ya se marcaron como favoritas. Si pinchas en una receta, se va a mostrar más información. Primero la imagen del vídeo, en la que si haces click te lleva a YouTube. Abajo, la categoría, quién la subió, y la fecha de cuándo fue. Una breve descripción de qué es, los ingredientes, la preapración. Marketing y Chef pueden borrar y editar las recetas.

Perfil tiene la imagen de foto de perfil, el nombre, el tipo de perfil, y una tarjeta con datos. Abajo de esta tarjeta está el botón para contactar a la marca con la información que mencionábamos anteriormente, y abajo de éste, está el botón para cerrar sesión que te lleva a pantalla de autenticación.

Accesibilidad tiene la opción de cambiar el tamaño de texto, activar y desactivar el alto contraste y la vibración ante errores. Se pueden restablecer a los valores predeterminados con el botón de abajo.

→ Vídeos con enlace que muestran el thumbnail.

→ Encuesta de interés.

→ Validación de formularios.

→ Acceso a recursos nativos como cámara, vibración, reconocimiento de voz.

→ Código de acceso para cuentas de funcionarios.

----------------------
## Requisitos:
- JDK 17
- Maven 3.9

## Ejecución
```bash
   cd martini-contact-service && mvn spring-boot:run     
   cd martini-content-service && mvn spring-boot:run     
```


## Arquitectura
| Capa | Carpeta | Qué hace |
|---|---|---|
| Pantallas | `ui/screens`, `ui/components` | Dibujan con Compose. No tienen lógica de datos. |
| ViewModels | `viewmodel` | Estado de cada pantalla (`StateFlow`) y validación de formularios. |
| Dominio | `domain` | Reglas puras y fáciles de probar: validadores, `FormState`/`Forms`, roles, categorías. |
| Repository | `data/Repository.kt` | Única puerta de entrada a los datos. Decide entre servidor y copia local. |
| Datos locales | `data/` (Room, DataStore) | Copia de usuarios, recetas, publicaciones y favoritos; sesión y accesibilidad. |
| Red | `data/remote` | Retrofit hacia los dos microservicios. `AuthInterceptor` agrega el token a cada solicitud. |


## Microservicios
| Servicio | Puerto | Qué guarda |
|---|---|---|
| `martini-contact-service` | 8080 | Usuarios, inicio de sesión (emite el JWT) y mensajes de contacto |
| `martini-content-service` | 8081 | Recetas y publicaciones del feed |

Cada uno tiene su propia base de datos H2 en archivo (`./data/...`)
### martini-contact-service
Microservicio spring boot en puerto 8080 que guarda a los usuarios y mensajes de contacto enviados en la plataforma en una base de datos central (H2 en archivo `./data/martini-contact`).
Un mensaje enviado aparece en el buzón de todos los usuarios de tipo Marketing conectados al servidor, así como los usuarios creados en la plataforma también quedan registrados sin su clave.
Trabaja junto con `martini-content-service`, ubicado en el puerti 8081, pero son dos servicios independientes, cada uno con su propia base de datos.

##### ejecución
Podemos confirmar que está funcionando en http://localhost:8080/api/health
Podemos ver la consola de base de datos H2 en http://localhost:8080/h2-console
(JDBC URL `jdbc:h2:file:./data/martini-content`, usuario `sa`, sin contraseña).

##### cómo se actualizan los dispositivos
La app consulta los endpoints cada 10 segundos mientras está abierta y al abrirla.


#### martini-content-service
Microservicio spring boot en puerto 8081 que guarda las recetas y las publicaciones del feed de la app MasterMartini en una base de datos central (H2 en archivo `./data/martini-content`).
Un cambio en un dispositivo conectado al servidor le aparece a todos los usuarios que también estén conectados.
Trabaja junto con `martini-contact-service`, ubicado en el puerto 8080, pero son dos servicios independientes, cada uno con su propia base de datos.

##### ejecución
Podemos confirmar que está funcionando en http://localhost:8081/api/health
Podemos ver la consola de base de datos H2 en http://localhost:8081/h2-console
(JDBC URL `jdbc:h2:file:./data/martini-content`, usuario `sa`, sin contraseña).

##### cómo se actualizan los dispositivos
La app consulta `GET /api/recipes` y `GET /api/posts` cada 10 segundos mientras está abierta y al abrirla.
Lo creado, editado, eliminado aparece en los demás dispositivos a los pocos segundos. si no tiene conexión, la app muestra la última copia guardada.



## Endpoints
Todos, salvo `health`, `register` y `login`, exigen `Authorization: Bearer <token>`.

| Método | Ruta | Descripción | Respuesta |
|---|---|---|---|
| GET | `/api/health` | público | 200 |
| POST | `/api/users/register` | público (Chef/Marketing con código de acceso) | 201 + token / 400 / 403 / 409 |
| POST | `/api/users/login` | público | 200 + token / 401 |
| GET | `/api/users` | sólo Marketing | 200 / 401 / 403 |
| PUT | `/api/users/{id}/quiz` | sólo el propio usuario | 200 / 401 / 403 |
| POST | `/api/contact-messages` | cualquier usuario con sesión | 201 / 400 / 401 |
| GET, DELETE | `/api/contact-messages` | sólo Marketing | 200 / 204 / 401 / 403 / 404 |
| GET | `/api/recipes`, `/api/posts` | cualquier usuario con sesión | 200 / 401 |
| POST | `/api/recipes` | Chef, Marketing | 201 / 400 / 401 / 403 |
| PUT, DELETE | `/api/recipes/{id}` | Marketing o el autor | 200 / 204 / 403 / 404 |
| POST, PUT, DELETE | `/api/posts[/{id}]` | sólo Marketing | 201 / 200 / 204 / 403 / 404 |

## Seguridad

- **JWT**: al registrarse o iniciar sesión, `martini-contact-service` entrega un token firmado (HS256, 12 horas) con el id, el rol y el nombre.
  La app lo guarda y lo envía en cada solicitud. `martini-content-service` lo valida con el mismo secreto, así que un cliente ya no puede
  declararse Marketing: un token falso, alterado o vencido recibe `401`.
- **Contraseñas**: el servidor guarda solo un hash BCrypt y nunca lo devuelve. La app guarda una copia para entrar sin conexión con
  PBKDF2-HMAC-SHA256 y una sal distinta por usuario (`PasswordHasher`).
- **Secretos fuera del código**: el secreto del JWT y los códigos de registro de Chef y Marketing no están en `application.properties` ni en el APK.
  Se definen por variables de entorno (abajo). Los valores de desarrollo viven solo en `application-dev.properties`.
- **Consola H2** desactivada por defecto; solo el perfil `dev` la enciende.
- **HTTP**: en desarrollo la app habla HTTP con el servidor del computador (permitido solo hacia ese host). Para producción hay que usar HTTPS.


## Configuración
| Qué | Dónde | Notas |
|---|---|---|
| IP del servidor para la app | `serverHost` en `gradle.properties` | Es el único lugar. Emulador: `10.0.2.2`. Celular real: IPv4 del PC en el WiFi (`ipconfig`). Genera la URL de la app y el permiso HTTP. |
| Secreto del JWT | `MARTINI_JWT_SECRET` | Mínimo 32 caracteres, **el mismo en los dos servicios**. |
| Código de registro de Chef | `MARTINI_ACCESS_CODES_CHEF` | Solo `martini-contact-service`. |
| Código de registro de Marketing | `MARTINI_ACCESS_CODES_MARKETING` | Solo `martini-contact-service`. |
| Perfil | `SPRING_PROFILES_ACTIVE` | `dev` por defecto (consola H2, datos y valores de ejemplo). En `prod` faltar una variable impide arrancar. |

Los valores de ejemplo para desarrollo están en `martini-*-service/src/main/resources/application-dev.properties`.




## pruebas
```bash
cd martini-contact-service && mvn test      # 20 pruebas
cd martini-content-service && mvn test      # 15 pruebas
```

| Prueba | Qué cubre |
|---|---|
| `UserControllerTest` | Registro, login, token, código de acceso, y permisos: solo Marketing lista usuarios, solo el dueño guarda su encuesta |
| `ContactMessageControllerTest` | Mensajes de contacto: validación y que la bandeja sea solo de Marketing |
| `RecipeControllerTest`, `PostControllerTest` | CRUD de recetas y feed, reglas por rol, tokens falsos, vencidos o ausentes |
| `RemoteRepositoryTest`, `ContentRemoteRepositoryTest` | Capa de red de la app con un servidor falso (MockWebServer): respuestas, errores 401/403/404 y token en la cabecera |
| `PasswordHasherTest` | Hash con sal, verificación y formatos inválidos |
| `FormStateTest`, `ValidatorsTest`, `DomainRulesTest` | Formularios, validadores (RUT, correo, contraseña) y reglas del dominio |


## seguridad
- `martini-contact-service` emite un token al registrarte o iniciar sesión. `martini-content-service` lo valida.
- la app lo guarda (DataStore) y lo envía en cada solicitud (`AuthInterceptor`). Antes tenía cabeceras `X-User-Id`/`X-User-Role`. se eliminaron.
- se protegieron los endpoints según el tipo de usuario.
- el token vence después de 12 horas y se cierra la sesión en la aplicación, explicando porqué pasa esto.

## configuraciones y limpieza
- la IP se escribe una sola vez: `serverHost` en `gradle-properties`. De ahí salen la URL de la app y el permiso HTTP.

## robustez
- se agregó botón reintentar en el inicio de sesión y registro cuando falla la conexión. 
- se agregaron pruebas y ahora hay un total de 95 (20 contact-service + 15 contact-service + 60 app)

## Limitaciones
Si no están corriendo los servidores, no funcionan algunas cosas.
De todas formas, cuando no se conecta, queda un aviso en pantalla.
- Cosas que sí:
- Iniciar sesión en  cuentas ya guardadas en el teléfono.
- Ver lo ya sincronizado.
- Usar la cámara, la accesibilidad y la pantalla de contacto.

- Cosas que no:
- Crear cuentas, crear/editar/eliminar recetas o publicaciones y enviar mensajes.
- Enviar mensajes
- Iniciar sesión en una cuenta nueva o creada en otro dispositivo.
- El panel de marketing muestre todos los clientes.
- Enviar o ver mensajes del formulario de contacto y guardar la encuesta en la base central.


La actualización entre dispositivos no es en tiempo real, sino que se actualiza cada 10 segundos.

Los favoritos y fotos de perfil son locales a cada dispositivo

el diseño no está adaptado a tablet.


Hay cuentas demo ya creadas, aunque también se pueden crear más con los siguientes datos:

Cliente: cliente@demo.cl / Cliente123
Chef: chef@demo.cl / Chef1234 // Código de registro: CHEF2026
Marketing: mkt@demo.cl / Mkt12345  // Código de registro: MKT2026


