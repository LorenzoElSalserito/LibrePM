# Capítulo 12: Importación, exportación e integraciones

La página **Integraciones**, titulada **Integraciones y datos**, gestiona los feeds de calendario, los repositorios de código, las importaciones, las exportaciones y los perfiles de asignación.

El botón **Actualizar** de la cabecera vuelve a cargar los perfiles de asignación.

---

## Calendario externo (iCal)

LibrePM genera un **feed iCal** (estándar ICS) personal: un enlace que una aplicación de calendario, como Microsoft Outlook o Apple Calendar, lee para mostrar tus tareas y los hitos de tus proyectos.

La tarjeta **"Calendario externo (iCal)"** es la misma de **Ajustes** (Capítulo 13): lo que cambies aquí vale también allí.
*   El campo de solo lectura con el enlace y el botón **Copiar**.
*   **Regenerar token**: crea un enlace nuevo, tras confirmar. El enlace anterior deja de funcionar de inmediato y hay que actualizarlo en cada calendario donde lo añadiste.
*   **Desactivar el feed**: apaga el feed, tras confirmar. Ningún enlace funciona hasta que eliges **Activar con un enlace nuevo**.

---

## Webhooks salientes

En la tarjeta **Webhooks salientes** eliges un programa que debe enterarse de lo que pasa en tus proyectos: un chat del equipo, una hoja de cálculo, un script. Para cada destino indicas un nombre, la dirección y los eventos: proyecto creado, tarea creada, tarea completada, entregable completado, informe de la subvención enviado. Solo se envían los eventos de los proyectos que tu perfil puede leer.

*   Las direcciones públicas deben usar `https://`. Una dirección de este equipo o de la red privada solo se acepta si marcas **Permitir este equipo y la red privada**.
*   Al añadir el destino, LibrePM muestra el **secreto de firma** **una sola vez**: cópialo en el programa que recibe.
*   Cada solicitud lleva la cabecera `X-LibrePM-Signature`: `sha256=` seguido del HMAC-SHA256, calculado con el secreto, del valor de `X-LibrePM-Timestamp`, un punto y el cuerpo de la solicitud. El programa vuelve a calcular la firma y descarta las solicitudes que no coinciden. La cabecera `X-LibrePM-Event` indica de qué evento se trata.
*   Solo viajan el código, el nombre y el estado del proyecto y de la tarea, nunca descripciones, personas ni importes.
*   **Enviar una prueba** comprueba el destino al momento. En **Últimas entregas** ves el resultado de cada envío: uno fallido se reintenta solo, con una espera de un minuto hasta seis horas, y se detiene tras diez intentos. **Reintentar ahora** lo vuelve a enviar enseguida.

---

## Repositorios de código

La tarjeta **Repositorios de código** vincula el proyecto seleccionado con una carpeta Git de este ordenador, un repositorio de GitHub o un proyecto de GitLab. Necesitas el permiso para modificar el proyecto; quien lee el proyecto ve la lista y el código vinculado a las tareas.

### Vincular un repositorio

1. Pulsa **Añadir repositorio** y elige **Carpeta local**, **GitHub** o **GitLab**.
2. Para una carpeta local indica la ruta o pulsa **Elegir…**: LibrePM solo la lee, con el comando `git` instalado en el ordenador, y nunca la modifica. En una instalación de servidor solo se pueden vincular las carpetas permitidas por el administrador.
3. Para GitHub escribe `propietario/repositorio`; para GitLab la dirección de la instancia (https) y `grupo/proyecto`. El **token de acceso** es opcional y sirve para los repositorios privados: se guarda cifrado y no se vuelve a mostrar.

### Citar una tarea en el código

Cada tarea tiene un número de registro. Escribe `#12`, `LP#12` o `LP-12` en el mensaje de un commit, o en el título o la descripción de una solicitud de fusión, o usa la rama que propone LibrePM: la pestaña **Desarrollo** de la tarea muestra el **nombre de la rama** (por ejemplo `lp-12-preparar-la-sala`) para copiarlo. **Analizar** lee los últimos commits y ramas de una carpeta local; **Actualizar** pide a GitHub o GitLab las últimas solicitudes de fusión. Cada vínculo nuevo aparece en el **Historial** de la tarea.

### Webhooks firmados

En una instalación a la que GitHub o GitLab pueden llegar puedes activar **Recibir webhooks**. LibrePM muestra una sola vez la dirección y el secreto que hay que copiar en la configuración de webhooks del repositorio; cada llamada debe ir firmada con ese secreto o se rechaza. Si pierdes el secreto, genera uno nuevo al editar el repositorio. Los tokens y los secretos necesitan el llavero del sistema.

### Cuando se fusiona una solicitud

Cuando se fusiona una solicitud vinculada, el historial de la tarea lo registra y quien lleva la tarea recibe una notificación **Código**: la pestaña **Desarrollo** ofrece **Marcar como completada**. El estado nunca cambia solo.

## Exportar datos

La tarjeta **«Importar / exportar datos»** tiene dos grupos de botones. En la app de escritorio, cada botón abre el cuadro de diálogo del sistema para elegir el archivo; mientras se ejecuta se muestra un indicador de progreso y, a continuación, un mensaje con el resultado y la ruta del archivo.

### Espacio de trabajo (JSON) → Exportar JSON
El botón **«Exportar JSON»** (azul) guarda un archivo `LibrePM-export-….json` con **todos los proyectos del perfil actual**, incluidos tareas, subtareas, estado, prioridad, fechas, etiquetas y listas de comprobación. Funciona tanto con la base de datos local como con una **base de datos compartida** (MariaDB). La misma exportación está disponible en el menú del perfil, **«Exportar datos (JSON)»**.

### Tareas del proyecto (CSV) → Exportar CSV (proyecto)
El botón **«Exportar CSV (proyecto)»** (gris, icono de hoja de cálculo) exporta las tareas del **proyecto actual** a un archivo CSV que puedes abrir en Excel, LibreOffice o Google Sheets.
*   El botón está **desactivado** cuando no hay ningún proyecto seleccionado.
*   Las descripciones de varias líneas van entre comillas, para que el archivo se pueda volver a importar sin pérdidas.

---

## Importar datos

### Importar JSON
El botón **«Importar JSON»** abre un archivo creado con **«Exportar JSON»** y **añade** los proyectos que contiene como **proyectos nuevos** del perfil actual (con sus tareas, subtareas, etiquetas y listas de comprobación). Los datos existentes **no se modifican ni se eliminan**: importar dos veces el mismo archivo crea dos copias. Si el archivo no es válido, no se importa nada. Al terminar, la página se recarga para mostrar los proyectos nuevos.
*   Las etiquetas se reutilizan cuando ya tienes una con el mismo nombre. Si el nombre ya lo usa **otro perfil**, la etiqueta no se aplica y un aviso te lo indica.
*   Una **copia de seguridad cifrada** (`.enc.json`) no se puede importar aquí: usa **«Importar copia de seguridad cifrada»** en Ajustes (capítulo 13).

### Importar CSV (proyecto)
El botón **«Importar CSV (proyecto)»** añade al **proyecto actual** las tareas de un archivo CSV, por ejemplo uno creado con **«Exportar CSV (proyecto)»**. Columnas reconocidas: `title` (obligatoria), `description`, `status`, `priority`, `deadline` (YYYY-MM-DD), `estimatedEffort`. Las filas sin título se omiten y se notifican.

---

### Usuarios desde una hoja ODS o XLSX

La tarjeta **Usuarios desde una hoja de cálculo** crea de una vez los perfiles de las personas de una asociación o de un grupo de trabajo. ODS es el formato principal y se abre con LibreOffice; XLSX es la alternativa para otros programas; también se acepta un CSV con las mismas columnas. Los botones **Importar CSV** e **Importar JSON** de la tarjeta «Importar / exportar datos» no cargan este formato de usuarios: usa esta tarjeta.

1. Descarga la **Plantilla ODS** o la **Plantilla XLSX**.
2. Escribe una persona por fila en la hoja **members**, desde la tercera fila. Primera fila: nombres técnicos; segunda fila: etiquetas legibles, que no se importan. La hoja **examples** contiene ejemplos ficticios y nunca se importa; **instructions** reúne las instrucciones y el diccionario de campos (por ahora solo en italiano).
3. **Sube el archivo rellenado**: LibrePM lo lee sin guardar nada y muestra cada fila con sus problemas. Puedes corregir valores en la tabla, excluir una fila o mostrar solo las filas por corregir; tras un cambio pulsa **Revisar de nuevo las filas**.
4. Cuando todas las filas son correctas, el botón **Importar** crea los perfiles todos juntos. Si entretanto una fila deja de ser válida, por ejemplo porque alguien acaba de usar un nombre de usuario, no se crea ningún perfil y se indican las filas por corregir.

| username | displayName | email | active | accountType |
| --- | --- | --- | --- | --- |
| socio.demo01 | Socio de ejemplo 01 | socio.01@example.org | SI | PLACEHOLDER |
| volontario.demo02 | Voluntario de ejemplo 02 | | SI | PLACEHOLDER |

Los ejemplos son ficticios. `username` requiere de 3 a 50 caracteres sin espacios; `displayName` como máximo 100; el correo es opcional, como máximo 100. `active` acepta SI o NO (vacío equivale a SI). `PLACEHOLDER` crea un marcador sin credenciales que se puede asignar a equipos; `UTENTE_DA_ATTIVARE` crea un perfil que no puede entrar hasta que se active. La activación todavía no está disponible en la aplicación. En el archivo nunca van contraseñas, tokens ni códigos de recuperación. Los nombres de usuario y correos ya usados se señalan: la importación no actualiza ni fusiona perfiles existentes.

### Tareas desde OpenProject o Jira

La tarjeta **Desde OpenProject o Jira** trae al proyecto seleccionado los paquetes de trabajo exportados desde OpenProject o las incidencias exportadas desde Jira, en CSV o XLSX. El origen se reconoce por los encabezados de las columnas. Necesitas permiso para modificar las tareas del proyecto.

*   La carga es una **prueba sin escrituras**: para cada fila ves tipo, estado, prioridad, fechas, horas estimadas, responsable y tarea madre, con los avisos (estado o tipo no reconocido, fecha no válida, responsable que no es miembro del proyecto, tarea madre que falta).
*   Las filas sin título o con un identificador repetido se omiten; las tareas madre se crean antes que sus hijas y un ciclo entre tareas madre se rompe.
*   **Importar** crea las tareas todas juntas; repetir la misma solicitud no las crea dos veces.

### Páginas wiki desde Markdown

La tarjeta **Páginas wiki desde Markdown** trae a la wiki del proyecto un archivo `.md` o un archivo comprimido `.zip` de carpetas y archivos Markdown. Necesitas permiso para modificar el conocimiento del proyecto.

*   Las carpetas se convierten en el árbol de páginas; el `README.md` o el `index.md` de una carpeta es la página de la carpeta; el primer título `#` da nombre a la página.
*   Se excluyen y se señalan los archivos que no son Markdown, los ocultos, los que no están en UTF-8, los de más de 1 MB y las rutas que salen del archivo comprimido.
*   También aquí la carga no escribe nada; **Importar** crea todas las páginas juntas. Los enlaces entre archivos Markdown quedan como están y no se reescriben.

### Paquete del espacio de trabajo

La tarjeta **Paquete del espacio de trabajo** guarda todos los proyectos del perfil en un archivo `LibrePM-workspace-….zip` que contiene los datos (`workspace.json`) y una lista de control (`manifest.json`): formato, versión de LibrePM, número de proyectos y tareas y la huella SHA-256 de cada archivo.

*   **Exportar el paquete** descarga el archivo.
*   **Importar un paquete** lo comprueba entero antes de escribir nada. Si falta la lista de control, si un archivo se modificó después de la exportación, si sobran o faltan archivos o si los recuentos no coinciden, el paquete se rechaza y nada cambia. Si es válido, los proyectos se añaden como nuevos, como con **Importar JSON**. Repetir la misma solicitud, por ejemplo tras un corte de red, no importa el paquete una segunda vez.

Al final LibrePM vuelve a leer lo que ha guardado y lo compara con el archivo; la misma comparación se hace después de **Importar JSON**. Las diferencias aparecen en el recuadro descrito a continuación.

### Recuperación guiada tras una importación: solo como alternativa

La recuperación guiada es **solo una alternativa** para cuando la comparación tras una importación encuentra diferencias entre el archivo y los datos guardados: por ejemplo, un nombre acortado porque superaba la longitud permitida, o una etiqueta no aplicada porque otro perfil ya usa el nombre. El archivo queda como está. El simple cambio entre SQLite y MariaDB no es una migración y no activa esta recuperación.

En el recuadro **Para revisar tras la importación** las diferencias aparecen **de una en una**:

1. LibrePM muestra el valor **en el archivo** y el valor **guardado ahora**, con el campo ya rellenado con el valor del archivo.
2. Corrige el valor (el contador indica el límite de caracteres) y pulsa **Confirmar y volver a comprobar**. La corrección se aplica solo si nadie ha cambiado el valor entretanto; después LibrePM lo vuelve a leer y la diferencia se cierra solo si la nueva comprobación es correcta.
3. **Más tarde** pasa a la diferencia siguiente y deja abierta la actual: omitirla no equivale a resolverla. Las diferencias abiertas siguen en el recuadro, también la próxima vez que abras la página.

No se sobrescribe ningún otro campo. Si se elimina el proyecto o la tarea, la diferencia se cierra sola. Otros casos de recuperación, como un usuario que falta tras una migración de la base de datos, una pertenencia a un proyecto perdida o un correo ya usado por otro perfil, todavía no están disponibles.

---

## Perfiles de asignación de importación

La última tarjeta, **«Perfiles de asignación de importación»**, muestra los perfiles de asignación de columnas guardados para las importaciones CSV, con **Nombre**, **Tipo de entidad** y fecha de creación (**Creado**). Puedes eliminar un perfil con el icono de papelera (tras confirmar).

Si no hay perfiles, verás *«Aún no hay perfiles de asignación guardados.»* Actualmente la app no ofrece ninguna forma de crear perfiles nuevos desde esta página.

---

## También disponible en Ajustes

El feed de calendario, la exportación e importación del archivo de base de datos (.db) y la **copia de seguridad cifrada** (exportación e importación) están en **Ajustes → Copia de seguridad y sincronización** (capítulo 13). Si usas una **base de datos compartida** (MariaDB), consulta el capítulo 21.

---

## Capítulo siguiente

Consulta el capítulo 13: **Ajustes y preferencias**.
