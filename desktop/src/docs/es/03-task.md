# Capítulo 3: Tareas, planificador y Kanban

Las **tareas** describen el trabajo que hay que hacer. El Planificador y Kanban ofrecen distintas formas de verlas y actualizarlas.

Cada tarea puede incluir:
*   **Estado**: ¿en qué punto estamos? (Por hacer, En curso, Revisión, Hecho, Bloqueado, Cancelado)
*   **Prioridad**: ¿cuán urgente es? (Visible de un vistazo).
*   **Tiempo**: fechas límite, planificación y registro en tiempo real (temporizador de concentración).
*   **Subtareas**: listas de comprobación detalladas.
*   **Contexto**: notas, adjuntos y conversaciones.

LibrePM te ofrece tres puntos de acceso principales a tus tareas:
1.  **Bandeja de entrada**: para capturar una idea al vuelo sin decidir todavía a qué proyecto pertenece.
2.  **Planificador (lista)**: para una vista general estructurada y ordenable.
3.  **Kanban (tablero)**: para un flujo de trabajo visual y dinámico.

El Planificador, Kanban, Gantt y Calendario trabajan siempre sobre el **proyecto actual**, que puedes cambiar con el selector de la parte superior de cada página.

---

## Bandeja de entrada: captura rápida

La página **«Bandeja de entrada»** de la barra lateral registra tareas antes de asignarlas a un proyecto: *«Captura rápida de tareas: muévelas a un proyecto cuando estés listo.»*

### Añadir una tarea
1. Escribe el título en el campo **«Añadir tarea rápida...»** de la parte superior.
2. Pulsa Enter o haz clic en **«Añadir»**.

La tarea llega a tu bandeja de entrada personal, sin tener que elegir un proyecto. Una insignia en la esquina superior derecha muestra cuántas tareas hay en la bandeja de entrada.

### Qué ves de cada tarea
*   El título y la descripción, si la hay.
*   Insignias de color de **estado** y **prioridad**.
*   La **fecha límite**, si está definida.

### Mover una tarea a un proyecto
1. Haz clic en **«Mover»** junto a la tarea.
2. Elige el proyecto en el menú **«Seleccionar proyecto»**.
3. Confirma con el botón verde de marca de verificación, o cancela con el botón **X**.

La tarea sale de la bandeja de entrada y aparece en el proyecto elegido (Planificador, Kanban, etc.).

Si la bandeja de entrada está vacía, verás: *«Tu bandeja de entrada está vacía. Añade una tarea para empezar.»*

---

## Creación avanzada de tareas

Desde el Planificador y el tablero Kanban, el botón **«+ Tarea»** de la parte superior abre el editor completo (el Gantt también tiene **«Añadir tarea»**; en el Calendario basta con hacer clic en un día).

### El editor de tareas
El editor contiene los detalles y las acciones de la tarea. Para una tarea nueva el título es **«Nueva tarea»**; para una tarea existente es **«Editar tarea»** y aparecen **tres pestañas**: **Detalles**, **Notas y conversación** e **Historial**.

#### Pestaña 1: Detalles
1.  **Título** (obligatorio): ¿qué tienes que hacer? (p. ej., «Escribir correo»). Máximo 500 caracteres.
2.  **Descripción breve**: una explicación de la tarea, de hasta 5000 caracteres.
3.  **Estado**: elige en un desplegable con los estados del flujo de trabajo cargados del sistema (Por hacer, En curso, Revisión, Hecho, Bloqueado, Cancelado). El valor predeterminado para las tareas nuevas es Por hacer.
4.  **Prioridad**: ¿cuán urgente es? Elige entre las prioridades del sistema; cada una tiene su propio color para identificarla rápidamente:
    *    **Baja**: puede esperar (gris).
    *    **Media**: normal (azul, predeterminada).
    *    **Alta**: importante (naranja).
    *    **Crítica**: prioridad crítica (rojo).
5.  **Fecha límite**: ¿para cuándo? Elige una fecha con el selector. Puedes borrarla si la tarea no tiene fecha límite.
6.  **Propietario**: ¿quién es responsable? Elige entre los miembros del equipo del proyecto.
7.  **Planificación y Gantt** (cuadro dedicado):
    *   **Tipo**: elige el tipo de tarea: Tarea, Hito, Reunión, Llamada, Cita, Fecha límite, Recordatorio, Bloque de tareas, Tarea resumen, Tarea de entregable, Tarea de revisión, Tarea financiera, Error, Función. Al seleccionar **Hito**, el fin pasa a ser igual al inicio y el esfuerzo queda en «0 min».
    *   **Inicio previsto**: ¿cuándo debe empezar? Elige fecha y hora.
    *   **Fin previsto**: ¿cuándo debe terminar? Si está vacío cuando eliges el inicio, se fija automáticamente en inicio + 1 día. No puede ser anterior al inicio.
    *   **Esfuerzo estimado**: el tiempo necesario, en minutos. Aparece un icono de calculadora cuando el esfuerzo está **calculado automáticamente a partir de las fechas**: LibrePM cuenta los días laborables (lun.–vie.) entre el inicio y el fin (al menos 1), multiplicados por 8 horas (480 min/día). Siempre puedes sustituirlo a mano. A partir de 480 minutos, una etiqueta muestra el equivalente en días (p. ej., «≈ 5.0 días»).
    *   **Iteración** y **Versión**: la iteración (ver Backlog e iteraciones, más adelante) y la versión (Capítulo 7) a la que pertenece la tarea. Las versiones archivadas no se ofrecen.
    *   **Recordatorio**: elige fecha y hora; vacío significa sin recordatorio. A esa hora LibrePM muestra un aviso del sistema y un mensaje en la ventana, una sola vez, y lo guarda entre las notificaciones de la campana; tras la entrega el campo vuelve a quedar vacío. El recordatorio llega a la persona asignada o, si la tarea no tiene asignación, a quien es titular del proyecto; si LibrePM está cerrado a esa hora, llega la próxima vez que lo abras.
8.  **Planificación avanzada** (sección contraíble; haz clic en su título para abrirla): **Inicio real**, **Fin real**, **Horas estimadas**, **Horas reales** y los campos **Entregable** y **Parte interesada**, donde introduces el ID de un entregable o de una parte interesada vinculados. Una vez registrado tiempo en la tarea (capítulo 20), **Horas reales** es su suma y ya no se puede escribir. **Avance (%)** indica cuánto ha avanzado la tarea, de 0 a 100; con una estimación, el campo muestra las horas que quedan. La barra del Gantt lo muestra (capítulo 4); una tarea en un estado completado cuenta como 100 %.
9.  **Contexto financiero** (sección contraíble): el campo **Contexto de financiación** para anotar de dónde procede el dinero (p. ej., «Convocatoria XYZ, partida presupuestaria 42»).
10. **Lista de comprobación**: divide una tarea compleja en pasos más pequeños, de hasta 1000 caracteres por elemento.
    *   *Ejemplo*: tarea «Preparar versión» → lista de comprobación: «Actualizar versión», «Escribir el registro de cambios», «Subir la compilación».
    *   Escribe un elemento y pulsa Enter (o haz clic en el botón **+**) para añadirlo.
    *   Marca los elementos a medida que avanzas. Un indicador de porcentaje muestra el progreso (p. ej., «67% completado»).
    *   Haz clic en el botón **X** para quitar un elemento.
11. **Etiquetas**: añade etiquetas para clasificar tus tareas.
    *   Escribe el nombre de una etiqueta y pulsa Enter (o haz clic en **+**) para añadirla.
    *   Las etiquetas aparecen como insignias. Haz clic en la **X** de una etiqueta para quitarla.
    *   Útiles para agrupar tareas por tema (p. ej., «frontend», «urgente», «diseño»).
En una tarea compartida puedes conservar o quitar las etiquetas existentes; esto no elimina las etiquetas del perfil de su autor. Las etiquetas nuevas pertenecen a tu perfil.

12. **Notas Markdown (personales)**: un editor de texto para notas con formato, con estilos, enlaces y código. Activa el interruptor **Vista previa** para ver cómo queda.
13. **Relaciones** (solo tareas existentes): vincula la tarea con otra tarea del mismo proyecto.
    *   **Relacionada con**: las dos tareas tratan el mismo tema; la relación aparece en ambas.
    *   **Duplica a**: esta tarea repite otra; la otra tarea la muestra como **Duplicada por**.
    *   Elige el tipo y la tarea, y haz clic en **Añadir relación**. La **X** junto a una relación la quita. No se puede añadir dos veces la misma relación.
    *   Las subtareas y los bloqueos tienen sus propios campos: las relaciones no cambian el calendario.
14. **Adjuntos**: arrastra archivos (arrastrar y soltar) directamente a la zona de subida o haz clic para buscarlos.
    *   **Nueva tarea**: los archivos se suben al guardar la tarea.
    *   **Tarea existente**: el cuadro **Adjuntos** muestra los archivos ya presentes con tamaño, autor de la subida y fecha. Haz clic en **Subir archivo** (o suelta archivos en el cuadro) para subirlos de inmediato, sin guardar la tarea.
    *   Haz clic en el icono de **descarga** para abrir o guardar un archivo. También funciona con archivos que un colega subió desde otro PC: el contenido viaja con la base de datos (capítulo 21).
    *   Solo **quien subió el archivo** ve el icono de papelera: tras confirmar **«¿Eliminar para todos?»**, el archivo desaparece para todos los miembros del proyecto.
    *   Máximo **50 MB** por archivo. Formatos admitidos: imágenes (png, jpg, jpeg, webp, gif), pdf, texto (txt, md, json, csv), documentos de Office y OpenDocument (doc, docx, xls, xlsx, ppt, pptx, odt, ods, odp, rtf) y zip.
    *   Los adjuntos del proyecto (no vinculados a una tarea) se gestionan desde el cuadro **Archivos del proyecto** del Panel.

En el panel Adjuntos de una tarea existente, un archivo que falla queda en cola con **Reintentar**. Si el archivo se rechaza de forma definitiva, **Descartar la subida** borra el intento local y te permite guardar los demás cambios de la tarea. No elimina un archivo que el servidor ya haya recibido; la lista se recarga para mostrarlo.

#### Pestaña 2: Notas y conversación (solo tareas existentes)
Una **interfaz de chat** integrada en la tarea para comunicarte con el equipo. Cada mensaje es una **nota vinculada a la tarea**, así que también la encontrarás en la página Notas (capítulo 5):
*   En la parte superior, el cuadro **Notas vinculadas** muestra las notas que hacen referencia a esta tarea; al hacer clic en una, se abre en la página Notas.
*   Tus mensajes aparecen a la derecha (azul) y los de los demás miembros a la izquierda (gris) con sus iniciales.
*   Cada mensaje muestra el autor, la fecha y hora, y el contenido.
*   Escribe en el campo **«Escribe una nota...»** y pulsa Enter o el botón de enviar.
*   En **tus** mensajes encontrarás el lápiz (abre la nota en la página Notas para editarla) y la papelera (eliminar, con confirmación). Los mensajes de otras personas son de solo lectura.
*   Los demás miembros del proyecto reciben una notificación de la nueva nota.

> **Nota:** esta conversación pertenece a una sola tarea. Para un chat general del proyecto, usa la página **Mensajes** (capítulo 19).

#### Pestaña 3: Historial (solo tareas existentes)
Muestra la **actividad** de la tarea, de la más reciente a la más antigua: creación, cambios de título, tipo, estado, prioridad, responsable, fechas, esfuerzo estimado y tarea padre (con el valor anterior y el nuevo), ediciones de la descripción, notas añadidas, y relaciones y bloqueos añadidos o quitados. Cada entrada indica quién la hizo y cuándo. Si todavía no hay actividad, verás *«Aún no hay historial»*.

### Guardar la tarea

Haz clic en **Crear tarea** o **Actualizar**. Los controles permanecen desactivados mientras se guarda. El editor se cierra cuando se confirman la tarea, la lista de comprobación y los archivos solicitados.

Si un paso falla, el editor permanece abierto con el error y tu borrador. Corrige el problema y vuelve a intentarlo en el mismo editor: los resultados confirmados se conservan sin crear tareas, elementos de lista de comprobación ni adjuntos duplicados. Estos pasos son operaciones separadas: puede que una tarea ya exista mientras un archivo aún está pendiente de subir. Cerrar el editor descarta a propósito los cambios no guardados y los archivos pendientes; los elementos confirmados siguen guardados.

Las etiquetas y los elementos de la lista de comprobación se conservan al volver a abrir la tarea. Las fechas mantienen el día y la hora locales seleccionados. Los campos opcionales se pueden borrar; si las restricciones de programación lo impiden, un error te permite corregir los campos relacionados. Al abrir una tarea desde Gantt se carga el registro completo: las fechas deducidas solo para dibujar una barra no se convierten en fechas previstas.

**Cerrar** descarta los cambios no guardados. **Solicitar revisión**, disponible para tareas existentes, notifica al miembro seleccionado.

---

## El Planificador: orden y precisión

Ve a la página **«Planificador»** (o, desde el Detalle del proyecto, haz clic en **«Ir al planificador»**).

La vista **Planificador** es ideal para planificar y organizar.

### Controles de la cabecera
*   **Selector de proyecto**: un desplegable para cambiar entre tus proyectos. Al elegir la entrada **«Seleccionar proyecto...»** vas a la página Proyectos.
*   **Buscar** (**«Buscar...»**): filtra las tareas buscando el texto en el título o la descripción.
*   **+ Tarea**: el botón azul para crear una tarea nueva (desactivado si no hay ningún proyecto seleccionado).

### La lista de tareas
Aquí ves tus tareas una debajo de otra, cada una con:

*   **Asa de arrastre** (⋮⋮): agarra la fila para **reordenar las tareas** arrastrándolas hacia arriba o hacia abajo. LibrePM guarda el nuevo orden automáticamente.
*   **Casilla**: haz clic en la casilla para alternar una tarea entre Hecho y Por hacer. Las tareas completadas aparecen tachadas y en gris.
*   **Título**: haz clic en él para abrir el editor de tareas completo.
*   **Indicadores visuales**:
    *    **Insignia de vencida**: si la fecha límite ha pasado y la tarea no está en Hecho, aparece una insignia roja «VENCIDAS» y la fila recibe un borde rojo.
    *    **Insignia de prioridad**: una insignia de color con el nombre de la prioridad.
    *    **Fecha límite**: la fecha de vencimiento con un icono de calendario.
    *    **Propietario** y  **Responsable**: quién se encarga de la tarea.
    *    **Progreso de la lista de comprobación**: cuántos subelementos están completados (p. ej., «3/5»).

### Acciones rápidas
*   **Botón de notas**: un botón en cada tarea que te lleva directamente a la página Notas filtrada por esa tarea, sin abrir el editor completo.
*   **Menú de tres puntos** (⋮):
    *   **Marcar como completada** / **Reabrir**: cambia el estado de la tarea.
    *   **Eliminar tarea**: quita la tarea (con confirmación).

### Estado vacío
Si no hay tareas, verás el mensaje: *«No se encontraron tareas. Haz clic en «+ Tarea» para crear una.»*

### Vista de tabla
El botón **Tabla**, junto a **Lista** en la parte superior, muestra las tareas del proyecto en una tabla. LibrePM recuerda la elección en este ordenador para tu perfil.

*   **Columnas y orden**: haz clic en el encabezado de una columna para ordenar de forma ascendente y vuelve a hacer clic para el orden descendente. Las prioridades siguen su nivel y los valores vacíos quedan al final. Con **Columnas** eliges cuáles mostrar; el título siempre está visible.
*   **Filtros**: **Texto** busca en el título y la descripción; **Tipo**, **Estado**, **Prioridad** y **Responsable** muestran solo el valor elegido (**Cualquiera** los desactiva); **Solo vencidas** muestra las tareas con el plazo vencido y no completadas. Encima de la tabla ves cuántas tareas se muestran y los filtros activos: haz clic en un filtro para quitarlo o usa **Borrar filtros**.
*   **Agrupar por**: reúne las tareas por estado, tipo, prioridad o responsable, con el número de tareas de cada grupo.
*   **Vistas guardadas**: **Guardar como vista** conserva filtros, orden, agrupación y columnas con un nombre. Las vistas son privadas, pertenecen al proyecto en el que las guardas y se vuelven a abrir desde el menú de vistas; **Eliminar vista** la borra tras una confirmación.
*   **Detalle**: haz clic en el título de una tarea para abrirla a la derecha de la tabla. Desde ahí cambias el estado y la prioridad sin salir de la tabla, o abres el editor completo con **Abrir el editor**.
*   **Ancho**: arrastra la línea entre la tabla y el detalle para cambiar las proporciones. Con el teclado, lleva el foco a la línea y usa las flechas izquierda y derecha, Inicio o Fin. LibrePM recuerda el ancho. En ventanas estrechas el detalle aparece debajo de la tabla.

Ejemplo: para seguir los hitos retrasados, elige **Tipo** → **Hito**, activa **Solo vencidas** y guárdalo como vista con el nombre «Hitos retrasados».

---

## El tablero Kanban: el flujo de trabajo

Abre **Kanban** para ver las tareas agrupadas por estado.

### 1. Columnas dinámicas
Las columnas se cargan a partir de los estados del sistema: **Por hacer**, **En curso**, **Revisión**, **Hecho**, **Bloqueado** y **Cancelado**. La cabecera de cada columna muestra:
*   El **icono del estado** y el **nombre** sobre un fondo de color.
*   Una **insignia de recuento** con el número de tareas de esa columna.

### 2. Arrastrar y soltar inteligente
*   **Agarrar y mover**: haz clic en una tarjeta, mantén pulsado y arrástrala a otra columna.
*   Suelta el ratón. El estado de la tarea cambia **de forma automática e inmediata** (un mensaje confirma «Tarea movida a...»).
*   La tarjeta arrastrada se inclina ligeramente con un efecto de sombra.
*   Un borde azul discontinuo resalta la columna de destino.

El estado cambia directamente desde el tablero, sin abrir el editor.

### 3. La tarjeta mejorada
Cada tarjeta ofrece estas acciones y detalles:
*   **Borde de color**: el lado izquierdo de la tarjeta tiene el color de la **Prioridad** (rojo Crítica, naranja Alta, azul Media, gris Baja).
*   **Título**: el nombre de la tarea, resaltado.
*   **Descripción**: una vista previa recortada (2 líneas) de la descripción de la tarea.
*   **Insignia de prioridad**: una etiqueta de color con el nombre de la prioridad.
*   **Insignia de la lista de comprobación**: ve el progreso de las subtareas de un vistazo (p. ej., `2/4`).
*   **Fecha límite**: día y mes de la fecha límite. Si está vencida, se vuelve **roja** con un icono de aviso.
*   **Temporizador**:
    *   Cada tarjeta tiene un botón **Reproducir (▶)** («Iniciar temporizador»). Haz clic en él para iniciar el temporizador en esa tarea: es el mismo temporizador único de la página **Registro de tiempo** (capítulo 20) y sigue en marcha cuando cambias de página. El botón aparece a quien puede registrar tiempo en el proyecto.
    *   **Automatización**: al iniciar el temporizador, una tarea que aún no está «En curso» pasa ahí sola, si puedes modificar tareas y su flujo de trabajo permite el cambio.
    *   El borde derecho de la tarjeta de la tarea en marcha se vuelve **verde** y su botón pasa a ser **Detener (■)** («Detener temporizador»). La barra superior muestra el temporizador en marcha en todas las páginas. Solo funciona un temporizador a la vez: si está en marcha en otra tarea, LibrePM te pide que lo detengas primero.
    *   Al hacer clic en **Detener (■)** se abre la ventana en la que eliges si guardar el tiempo, con los minutos, el día y el tipo de trabajo, o descartarlo. No se registra nada sin tu elección.
    *   El tiempo guardado se suma a las Horas reales de la tarea y alimenta el mapa de calor del tiempo en Análisis (capítulo 11).
*   **Menú rápido** (⋮): los tres puntos de la parte superior derecha ofrecen **Editar** (abre el editor) y **Eliminar** (con confirmación).

### 4. Filtros y controles
*   **Selector de proyecto**: cambia el proyecto que se muestra en el tablero.
*   **«Buscar tareas...»**: filtra el tablero al instante por título.
*   **+ Tarea**: crea una tarea nueva.
*   **Actualizar**: vuelve a cargar las tareas y los temporizadores en marcha desde el servidor.

### 5. Columnas, filas e iteración
Encima del tablero están las opciones del tablero:
*   **Columnas**: agrupa las tarjetas por **Estado** (predeterminado), **Responsable**, **Prioridad**, **Iteración** o **Tipo**. Arrastrar una tarjeta a otra columna cambia ese campo de la tarea: por ejemplo, con columnas por responsable, la tarjeta pasa a la persona de la columna de destino. También **Versión** está entre las opciones: cada columna es una versión del proyecto, más **Sin versión**; las versiones archivadas ya no se ofrecen. En el Kanban, la columna de una versión archivada sigue mostrando sus tareas, pero no acepta nuevas.
*   **Filas**: divide el tablero en filas por responsable, prioridad o tipo. Soltar una tarjeta en otra fila también cambia ese campo.
*   **Iteración**: muestra todas las tareas, solo las de la iteración activa, solo el backlog o una sola iteración.

El tablero lee las tareas del proyecto y no guarda copias: lo que mueves aquí es la misma tarea que ves en el Planificador y en el Gantt. En lugar de arrastrar, el menú **⋮ → Mover a** enumera las columnas de destino.

Si el tipo de la tarea tiene un flujo de trabajo (Capítulo 13), el tablero ofrece solo los estados admitidos; un arrastre hacia un estado no admitido se rechaza con un aviso.

### 6. Límites WIP
Con las columnas por estado, el botón **Límites WIP** abre los campos para indicar el máximo de tareas que quieres en cada estado a la vez (vacío = sin límite) y **Guardar límites**.
*   La cabecera muestra el recuento y el límite, por ejemplo `3 / 2`.
*   Una columna en su límite tiene el borde amarillo; por encima del límite tiene el borde rojo y el texto **Por encima del límite WIP**.
*   El límite es un aviso: no se bloquea ningún movimiento.

## Backlog e iteraciones

El botón **Backlog e iteraciones**, junto a **Tablero**, abre la planificación por periodos de trabajo cortos.

### El backlog
A la derecha está el **backlog**: las tareas abiertas que no están en ninguna iteración. Con el menú **Añadir a una iteración…** de cada fila la llevas a una iteración abierta.

### Crear una iteración
**Nueva iteración** pide **Nombre**, **Objetivo**, **Inicio**, **Fin** y **Capacidad en horas** (el tiempo que el equipo puede dedicar en total). Después de **Crear iteración** la ficha muestra:
*   las horas estimadas comprometidas frente a la capacidad, con una barra; si el trabajo supera la capacidad aparece **Más trabajo que capacidad**;
*   cuántas tareas están completadas sobre el total;
*   la lista de tareas, cada una con un botón para devolverla al backlog.

El editor de tareas también tiene los campos **Iteración** y **Versión**, en la sección de planificación.

### Iniciar y cerrar
*   **Iniciar iteración** la vuelve activa. Un proyecto tiene una sola iteración activa a la vez.
*   **Cerrar iteración** pide confirmación, devuelve al backlog las tareas sin terminar y guarda un resumen: tareas comprometidas, completadas, devueltas al backlog y horas completadas. El resumen contiene solo totales, nunca datos por persona.
*   Las iteraciones cerradas quedan en **Iteraciones cerradas**, con su resumen; no aceptan tareas nuevas.
*   En el campo **Retrospectiva** anotas qué fue bien y qué cambiar, y luego **Guardar retrospectiva**.

Quien solo puede leer el proyecto ve el backlog, las iteraciones y los límites, sin los controles para cambiarlos.

---

## Lista de comprobación

Usa una lista de comprobación para dividir una tarea, como «Preparar versión», en pasos verificables.

1. Abre la tarea en el Planificador o elige **Editar** en su tarjeta de Kanban.
2. En Lista de comprobación, añade «Actualizar el registro de cambios» y «Verificar los artefactos» con Enter.
3. Elige **Actualizar** para guardar.
4. Cuando vuelvas a editarla, marca los pasos completados y guarda. Mueve la tarea a Hecho cuando todo el trabajo esté terminado.

---

## Secuencia de trabajo

1.  **Registra las tareas entrantes**: durante el día, deja cada idea en la **Bandeja de entrada**; muévela a un proyecto cuando tengas tiempo.
2.  **Empieza el día**: abre Kanban y mira la columna «En curso».
3.  **Concéntrate**: haz clic en «Reproducir» en la tarea más importante. El temporizador se pone en marcha y el estado se actualiza.
4.  **Ejecución**: trabaja. Si necesitas información, abre la tarea y consulta los Adjuntos o la Lista de comprobación.
5.  **Finalización**: cuando termines, arrastra la tarjeta a «Hecho». Detén el temporizador si no lo has hecho ya.
6.  **Revisión**: al final del día, mira la columna «Hecho» para repasar el trabajo completado.

---

## Capítulo siguiente

Consulta el capítulo 4: **Planificación y Gantt**.
