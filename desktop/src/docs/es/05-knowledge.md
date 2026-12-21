# Capítulo 5: Notas, indicadores y gestión de datos

Las **notas** guardan documentos e información vinculados a proyectos o tareas. Este capítulo también trata los indicadores, Markdown y las herramientas de exportación.


---

## Notas

Las **notas** son páginas en las que puedes escribir lo que quieras, en Markdown.
Ejemplo: «Ideas para el nuevo logotipo», «Acta de la reunión», «Por qué elegimos este proveedor».

Ve a la página **«Notas»** de la barra lateral: el título de la página es **«Notas y feed»**.

> **Hace falta un proyecto:** la página Notas trabaja siempre en el contexto del **proyecto actual**. Si todavía no tienes ningún proyecto, verás el mensaje *«Selecciona o crea un proyecto para gestionar las notas.»*
La búsqueda de la página Notas incluye las notas compartidas del proyecto según los permisos de acceso. La búsqueda personal devuelve solo tus propias notas no eliminadas, por título o contenido; `%`, `_` y `!` son caracteres literales y no amplían los resultados.


### Cómo crear una nota
1. Haz clic en **«Nueva nota»** arriba a la derecha.
2. Un cuadro de diálogo te pide:
    *   **Título** (obligatorio): ponle un nombre (p. ej., «Ideas para el logotipo»).
    *   **Tipo de nota**: ¿qué clase de nota es? Elige entre *Memorándum* (predeterminado), *Justificación*, *Nota de reunión*, *Nota de riesgo*, *Nota de convocatoria*, *Nota de patrocinador*, *Nota de auditoría*, *Decisión* y *Resumen*.
    *   **Asociar a**: vincula la nota al **Proyecto actual** o a una **Tarea específica**.
    *   Si eliges «Tarea específica», aparece un desplegable con las tareas del proyecto.
3. Haz clic en **«Crear nota»**.

> **Consejo:** si ya has filtrado la barra lateral por una tarea, el cuadro de diálogo preselecciona esa tarea.

También puedes crear notas en otras partes de la app: desde la pestaña de notas del **editor de tareas** (capítulo 3) y desde el cuadro **«Notas del proyecto»** del Panel (ver más abajo).

### Vincular notas
Las notas no viven en el vacío: siempre están vinculadas a un **proyecto** o a una **tarea**.
Ejemplo: la nota «Ideas para el logotipo» pertenece al proyecto «Sitio web».

### Notas compartidas con el equipo
Las notas se comparten con todos los **miembros del proyecto** (capítulo 6):
*   Todos los miembros (Propietario, Editor o Lector) pueden **leer** las notas del proyecto y de sus tareas.
*   Solo el **autor** de una nota puede editarla o eliminarla.
*   Cuando alguien crea una nota, los demás miembros del proyecto reciben una **notificación** en la campana.

> **Notas y mensajes no son lo mismo:** las notas son documentos vinculados a un proyecto o a una tarea. Para una conversación libre con el equipo, usa la página **Mensajes** (capítulo 19).

### Ámbitos de las notas (feed)
La página Notas tiene una barra lateral izquierda con tres **botones de ámbito**:
*   **Todas**: todas las notas de los proyectos de los que eres miembro.
*   **Bandeja de entrada**: notas escritas por **otros** miembros en tus proyectos.
*   **Enviadas**: notas escritas por **ti**.

> **Nota:** el feed incluye notas de **todos** los proyectos a los que perteneces, no solo del actual. Al cambiar el ámbito se restablece el filtro de contexto.

### Filtros
Debajo de los botones de ámbito puedes acotar aún más la lista:
*   **Todos los contextos**: el feed del ámbito seleccionado.
*   **Proyecto**: solo las notas vinculadas directamente al proyecto actual.
*   **Tarea**: solo las notas de una tarea (aparece un desplegable **«Seleccionar tarea...»** para elegirla).
*   **Todos los tipos**: un menú para mostrar un solo tipo de nota (p. ej., solo *Decisión*).
*   **Solo evidencias** (icono de escudo): muestra solo las notas marcadas como evidencia.

Arriba a la derecha hay también un campo **«Buscar notas...»** que filtra las notas por título y contenido.

### La lista de notas
Cada nota de la lista muestra su título, una vista previa del contenido y la fecha de la última modificación. Además:
*   Un **borde izquierdo verde** señala tus notas y uno **gris** las notas de otras personas (en estas también se muestra el nombre del autor).
*   Un icono de escudo señala una nota de **Evidencia** y un candado una nota **Congelada**.

### El editor
Cuando seleccionas una nota, el área principal muestra un editor Markdown. Tienes **tres modos** (botones arriba a la derecha):
*   **Editor**: escribe y edita el código fuente Markdown.
*   **Editor + vista previa**: el editor y la vista previa en directo, uno al lado del otro.
*   **Vista previa**: solo el resultado final.

Junto al título puedes cambiar el **tipo** de la nota. El botón **«Guardar»** se vuelve **verde** cuando hay cambios sin guardar y muestra **«Guardado»** cuando todo está al día.

> **Solo lectura**: si otra persona escribió una nota, puedes leerla pero no editarla. Aparece una insignia **«Solo lectura»** junto al título y el editor solo muestra la vista previa.

### Evidencias, congelación y revisiones
En tus propias notas dispones de algunas herramientas de gobernanza:
*   **Marcar como evidencia** (icono de escudo): marca la nota como prueba documental (p. ej., un acta que debes conservar). Vuelve a hacer clic para **«Quitar evidencia»**.
*   **Congelar nota** (icono de candado): bloquea la nota. Una nota **Congelada** no se puede editar hasta que la desbloquees con **«Descongelar nota»**.
*   **Revisiones** (icono de reloj, disponible para todos): abre el panel del historial. Cada vez que guardas un cambio en el contenido, LibrePM registra una revisión numerada. Haz clic en una revisión para volver a cargarla en el editor y luego haz clic en **«Guardar»** para restaurarla.

### Eliminar notas
Puedes eliminar las notas de las que eres autor haciendo clic en el **icono de papelera** de la nota en la lista. Se te pedirá confirmación.

### Quién lee una nota
El botón junto al tipo de la nota indica quién puede leerla; el autor lo cambia en cualquier momento:
*   **Todos en el proyecto**: quien lee el proyecto, como antes.
*   **Equipo del proyecto**: solo los miembros que pueden escribir notas.
*   **Roles elegidos**: solo los roles que marques (propietario, administrador, editor, lector y los roles del catálogo).

El autor siempre lee sus propias notas. Quien no puede leer una nota no la ve en las listas, la búsqueda, el feed ni las notificaciones.

---

## Wiki, documentos y archivo de ficheros

Arriba en la página Notas, con un proyecto abierto, cuatro botones cambian la vista: **Notas**, **Wiki**, **Documentos** y **Archivos**. Las vistas siguen el rol en el proyecto: quien no tiene acceso a la wiki y los documentos ve un mensaje que lo explica.

### Wiki del proyecto
Las páginas forman un árbol: **Nueva página** crea una página arriba, **Nueva subpágina** una página bajo la abierta. El texto es Markdown, con vista previa.
*   `[[Título]]` enlaza otra página del proyecto; si la página no existe, la vista previa lo indica.
*   `{{tasks}}` inserta la tabla de tareas del proyecto. Filtros: `status`, `type`, `priority`, `tag`, `assignee` (un nombre o `me`), `due=overdue`, `limit`. Ejemplo: `{{tasks status="En curso" assignee=me}}`. La tabla se actualiza sola y no ejecuta código.
*   Cada guardado es una nueva **versión**. En **Historial** comparas dos versiones línea a línea y **recuperas** una versión anterior, que pasa a ser la más reciente: no se pierde nada.
*   Si alguien guarda la página mientras escribes, tu guardado se rechaza y el texto sigue en pantalla: copia lo que necesites y recarga la página.

### Registro de documentos
El registro reúne los documentos de trabajo del proyecto: tipo (plan, informe, contrato, entregable, política, acta, otro), estado (borrador, en revisión, aprobado, sustituido), versión, responsable, vencimiento y archivo adjunto.
Un documento puede cumplir un **requisito de una convocatoria** (Capítulo 15): cuando pasa a **Aprobado**, el requisito se marca. Vincular un requisito corresponde a quien puede cambiar convocatorias.

### Archivo de ficheros
La vista **Archivos** lista todos los archivos del proyecto y de sus tareas, con tamaño, autor y fecha.
*   **Comprobar todos los archivos** vuelve a leer cada archivo y lo compara con la huella tomada al subirlo: *Íntegro*, *Modificado desde la subida* o *No está en este ordenador*.
*   **Nueva versión** sustituye el contenido que todos descargan; las versiones anteriores quedan en el historial, en el ordenador que las recibió.
*   Los archivos se quedan en este ordenador y en la base de datos del proyecto.

---

## Escribir con estilo (Markdown)

LibrePM admite el formato **Markdown**.

En lugar de hacer clic en botones para la negrita o las listas, usas símbolos del teclado.

Estos son los trucos principales:

*   **Encabezados**: pon un `#` delante del texto.
    *   `# Big Title` -> **Big Title**
    *   `## Medium Title` -> **Medium Title**
*   **Negrita**: pon dos asteriscos `**` alrededor de la palabra.
    *   `**Important**` -> **Important**
*   **Cursiva**: pon un asterisco `*` alrededor.
    *   `*Italic*` -> *Italic*
*   **Listas con viñetas**: pon un guion `-` y un espacio.
    *   `- Bread`
    *   `- Milk`
*   **Listas numeradas**: pon un número y un punto.
    *   `1. First`
    *   `2. Second`
*   **Enlaces**: pon el texto entre corchetes `[]` y la dirección entre paréntesis `()`.
    *   `[Google](https://google.com)`

Usa la **Vista previa** para comprobar cómo se muestra la nota.

---

## Indicadores del Panel

El **Panel** es el resumen de todo tu trabajo. La primera vez que abres LibrePM empieza aquí; después vuelve a abrir la última página que usabas. Sus cifras las calcula LibrePM con las mismas reglas en todas partes, así que el panel, los informes de Analytics y las notificaciones siempre coinciden.

*   **Proyecto destacado**: el menú superior elige el proyecto de los indicadores y de los paneles de presupuesto, cobertura de la financiación, obligaciones, desviación del esfuerzo y notas.
*   **Indicadores**: avance, tareas atrasadas, hitos atrasados y su desfase en días, riesgos altos, presupuesto usado, cobertura de la financiación, horas registradas, obligaciones próximas y vencidas, informes atrasados. Cada indicador muestra su valor y un estado (**En orden**, **Requiere atención**, **Crítico**) con palabras y un icono, nunca solo con el color. Las cifras de presupuesto y convocatorias aparecen solo si tu rol puede leerlas y los módulos están activos; un indicador sin datos explica por qué.
*   **Salud de los proyectos**: cada proyecto activo que puedes leer, por nombre, con su peor estado entre tareas atrasadas, hitos atrasados y riesgos altos. No hay clasificación. Elige un nombre para destacarlo.
*   **Tareas atrasadas** e **Hitos atrasados**: los diez más antiguos de cada lista, con el total.
*   **Presupuesto**, **Cobertura de la financiación**, **Obligaciones de las convocatorias**: las cifras del proyecto destacado, con el motivo cuando no se pueden mostrar.
*   **Aprobaciones pendientes**, **Notas del proyecto**, **Tiempo de concentración**, **Estimaciones** y **Desviación del esfuerzo**, como antes.
*   **Archivos del proyecto** y **Proyectos completados / archivados** siguen debajo de los paneles.

### Personalizar el panel
**Personalizar el panel**, arriba, abre el panel de edición: **Añadir un widget** ofrece indicadores y paneles, **Restaurar la disposición predeterminada** vuelve a la elección inicial y **Hecho** cierra el panel. Cada widget muestra entonces **Mover antes**, **Mover después** y **Quitar**. Todo funciona con el teclado, cada cambio se anuncia y se guarda al momento en tu perfil, solo para ti. Con una base de datos compartida, la disposición es la misma en cada ordenador que la usa.

El botón **Actualizar** de arriba recarga todos los datos. Si aún no tienes proyectos, una ventana **«Aún no hay proyectos»** te invita a crear uno con **«Ir a proyectos»**.

> **Página relacionada:** para un panel más avanzado con OKR, líneas base, riesgos, entregables y acta del proyecto, ve a la página **Charter** (Capítulo 8).

---

## Guardar y exportar (copia de seguridad)

LibrePM lo guarda todo automáticamente en su base de datos: nunca tienes que pulsar «guardar» en tus proyectos.
Si quieres una copia de seguridad, las herramientas están en dos sitios:

*   **Ajustes → Copia de seguridad y sincronización**: exportación e importación del archivo de base de datos (.db) y **copia de seguridad cifrada** con restauración (capítulo 13).
*   **Integraciones → Importar / exportar datos**: exportación e importación JSON de proyectos, y exportación e importación CSV de las tareas de un proyecto (capítulo 12).

También hay un elemento **«Exportar datos (JSON)»** en el menú del perfil (arriba a la derecha).

> **Consejo:** para una copia de seguridad completa, usa la **copia de seguridad completa** (base de datos y adjuntos, cada archivo se comprueba al restaurar); la exportación de la base de datos (.db) y la copia cifrada guardan solo la base de datos; la exportación JSON es práctica para mover proyectos entre perfiles u ordenadores. En una **base de datos compartida** (MariaDB), las copias de seguridad completas son tarea del administrador del servidor (capítulo 21), pero la exportación e importación JSON sigue disponible.

Para el **feed de calendario (iCal)**, consulta el capítulo 13.

---

## Capítulo siguiente

Consulta el capítulo 6: **Equipo y colaboración**.
