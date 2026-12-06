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

En el panel de segmentación Salen todos los clientes y los datos que completaron al registrar el perfil. También se puede filtrar por intereses.

Todos los perfiles pueden acceder las configuraciones de accesibilidad, así como a la ventana de contacto de Master Martini. Tiene los datos para llamar, enviar correos, verlo en el mapa, el sitio web, y escribir por whatsapp, enviar mensajes por dentro de la app.

Llamar abre el teléfono/teclado. Correo abre Gmail. Cómo llegar abre el mapa con la ubicación, el sitio web lleva a la página de retail oficial de la marca, y whatsapp abre la aplicación whatsapp si ésta está instalada.
Todas las opciones cuando se abren ya están con la información que corresponde (teléfono el número, cómo llegar la dirección en maps, etc).

En la información de contacto también está la opción de contacto directo, que también te lleva a Gmail.



→ Inicio (feed), recetas, perfil, accesibilidad.

Inicio tiene publicaciones realizadas por Marketing, vídeos o "estados" que no son recetas. Si haces click en el vídeo te lleva directamente a YouTube, si no tiene vídeo, sólo se ve la tarjeta con texto que no se puede abrir ni interactuar si no se es de marketing.

Recetas tiene las recetas que marketing o chefs hayan subido. Desde el feed de recetas se puede ver el título, la categoría, y un poco de la descripción, así como la imagen del vídeo si es que tiene, de no ser así se pone una imagen por defecto. Se pueden buscar recetas con texto y también tiene función por voz.
Las recetas se pueden filtrar según interés, o si ya se marcaron como favoritas. Si pinchas en una receta, se va a mostrar más información. Primero la imagen del vídeo, en la que si haces click te lleva a YouTube. Abajo, la categoría, quién la subió, y la fecha de cuándo fue. Una breve descripción de qué es, los ingredientes, la preapración.

Perfil tiene la imagen de foto de perfil, el nombre, el tipo de perfil, y una tarjeta con datos. Abajo de esta tarjeta está el botón para contactar a la marca con la información que mencionábamos anteriormente, y abajo de éste, está el botón para cerrar sesión que te lleva a pantalla de autenticación.

Accesibilidad tiene la opción de cambiar el tamaño de texto, activar y desactivar el alto contraste y la vibración ante errores. Se pueden restablecer a los valores predeterminados con el botón de abajo.

→ Vídeos con enlace que muestran el thumbnail.

→ Encuesta de interés.

→ Validación de formularios.

→ Acceso a recursos nativos como cámara, vibración, reconocimiento de voz.

→ Código de acceso para cuentas de funcionarios.



Hay cuentas demo ya creadas, aunque también se pueden crear más.

Cliente: cliente@demo.cl / Cliente123
Chef: chef@demo.cl / Chef1234 // Código de registro: CHEF2026
Marketing: mkt@demo.cl / Mkt12345  // Código de registro: MKT2026

Test unitario se ejecutan desde Antroid Studio

# entrega 2
Junto a la entrega anterior, se hicieron los siguientes cambios.

Se agregaron los microservicios martini-contact-service (puerto 8080) y  martini-content-service (puerto 8081)

Microservicios con spring boot 3 / java 17
contact → Recibe los mensajes del formulario de contacto de la app y se los entrega a Marketing.
content → Todas las recetas y publicaciones del feed van al servidor. Si hay conexión, se actualiza en todos los dispositivos. Si no hay, se muestra la última copia guardada y se muestra un aviso.

## Requisitos:
- JDK 17 
- Maven 3.9

## Ejecución
```bash
mvn spring-boot:run
```

quedan en `http://localhost:8080` y `http://localhost:8081`m

Se puede comprobar que funcionan abriendo `http://localhost:8080/api/health` y `http://localhost:8081/api/health`.


## Endpoints
| Método | Ruta | Descripción | Respuesta |
|---|---|---|---|
| GET | `/api/health` | Estado del servicio | `200 {"status":"UP"}` |
| POST | `/api/contact-messages` | Guarda un mensaje | `201` + mensaje guardado / `400` con errores por campo |
| GET | `/api/contact-messages` | Lista (más nuevos primero) | `200 [ ... ]` |
| DELETE | `/api/contact-messages/{id}` | Elimina un mensaje | `204` / `404` |
| GET | `/api/recipes` | todos | 200 lista (más nuevas primero) |
| GET | `/api/recipes/{id}` | todos | 200 / 404 |
| POST | `/api/recipes` | Chef, Marketing | 201 / 400 / 401 / 403 |
| PUT | `/api/recipes/{id}` | Marketing o autor | 200 / 400 / 403 / 404 |
| DELETE | `/api/recipes/{id}` | Marketing o autor | 204 / 403 / 404 |
| GET | `/api/posts` | todos | 200 lista (más nuevas primero) |
| POST / PUT / DELETE | `/api/posts[/{id}]` | solo Marketing | 201 / 200 / 204 |
| GET | `/api/health` | todos | 200 |



Tiene las mismas reglas de validación que el formulario de la app:
nombre 3-80 caracteres
correo con formato válido
mensaje de 10 a 2000 caracteres.

## Datos
H2 en archivo `./data/martini-contact` para que los mensajes sobrevivan a un reinicio.: `http://localhost:8080/h2-console`
(JDBC URL `jdbc:h2:file:./data/martini-contact`, usuario `sa`, sin contraseña).

## pruebas
```bash
mvn test
```

## conectar la app android
Emulador de la app apunta a `http://10.0.2.2:8080/`
Un celular real se tiene que conectar a la misma red wifi, averiguar la ip del pc (ipconfig > dirección IPv6), cambiarla en `RemoteConfig.CONTACT_SERVICE_URL` (MasterMartiniApp\app\src\main\java\cl\mastermartini\app\data\remote\Apis.kt)
 y agregarla en `res/xml/network_security_config.xml` (MasterMartiniApp\app\src\main\res\xml\network_security_config.xml).
wifi casa AP: wifi 10.242.165.191
wifi casa FG:
wifi iphone: 172.20.10.2

## LIMITACIONES!!!!!
Si no está corriendo el servidor, no funcionan algunas cosas.
De todas formas, cuando no se conecta, queda un aviso en pantalla.
Cosas que sí:
    - Iniciar sesión en cuentas de los seeders.
    - Ver y buscar recetas, favoritos, filtros.
    - Ver el feed de inicio.
    - Chef y marketing tienen crud de recetas y publicaciones.
    - Encuesta de intereses, foto de perfil con la cámara, accesibilidad, pantalla de contacto 
    (llamar, whatsapp, mapa)

Cosas que no:
    - Crear cuenta nueva.
    - Iniciar sesión en una cuenta nueva o creada en otro dispositivo.
    - El panel de marketing muestre todos los clientes.
    - Enviar o ver mensajes del formulario de contacto y guardar la encuesta en la base central.

Cosas que necesitan internet (no el servidor):
    - Ideas del mundo (TheMealDB) y miniaturas de YouTube.

Actualmente, tanto los usuarios como las recetas y publicaciones se centralizan. 

Para que se centralice tiene que estar en el mismo wifi que el servidor, con la IP del pc configurada en la app y en network_security_config.xml

