# Capítulo 7: Calendario

La página **Calendario** muestra tareas, hitos y entregas de versión en las vistas de día, semana, mes y agenda. Con el botón **Hoja de ruta** la misma página enumera versiones, hitos e iteraciones mes a mes.

Encima del calendario elige qué proyectos ver:
*   **Este proyecto**: solo el proyecto actual (predeterminado). Para cambiarlo, usa el selector de Planner, Kanban o Gantt, o abre un proyecto desde la página Proyectos.
*   **Todos los proyectos**: todos los proyectos que puedes leer. Cada elemento empieza con el nombre de su proyecto.

---

## Qué aparece en el Calendario

El Calendario lee las tareas donde están y no crea copias (las tareas archivadas se excluyen).
*   Si la tarea tiene **Inicio previsto** y **Fin previsto**, aparece como una barra que cubre todos los días del inicio al fin.
*   Si solo tiene **Fecha límite**, aparece como un elemento de un solo día en esa fecha.
*   Un **hito** (tarea de tipo Hito) aparece en su día con el símbolo **◆** delante del título y borde continuo.
*   Una **versión** aparece el día de entrega previsto, o el día en que se entregó, como **Versión** seguida de su nombre, con borde discontinuo.
*   Las tareas sin fechas previstas ni fecha límite no aparecen.

Cuando un día tiene demasiados elementos, aparece un enlace "+ N más": haz clic para verlos todos.

---

## Vistas del Calendario

El Calendario admite cuatro vistas distintas:
*   **Mes**: ve todo el mes de un vistazo.
*   **Semana**: céntrate en una semana con más detalle por día.
*   **Día**: profundiza en un solo día.
*   **Agenda**: una lista sencilla de los elementos, ordenados cronológicamente.

Cambia de vista con los botones de la barra de herramientas del calendario. La misma barra tiene **Atrás**, **Hoy** y **Siguiente** para moverte por el periodo mostrado.

---

## Navegación

La cabecera de la parte superior te da un control preciso de la navegación:

*   **Selector de mes**: un desplegable con todos los meses (en tu idioma). Elige cualquier mes para saltar directamente a él.
*   **Selector de año**: un desplegable con los años (año actual ± 10). Cambia de año al instante.
*   **Botón Hoy**: haz clic para volver de inmediato a la fecha de hoy.
*   **Botón Actualizar**: vuelve a cargar las tareas desde el servidor.

---

## Cómo distinguir los elementos

Cada elemento tiene fondo claro y una barra de color a la izquierda; la **Leyenda** del panel derecho resume los signos.
*   **Barra roja**: tareas con la fecha límite ya pasada y todavía abiertas. Una tarea que vence hoy aún no está vencida; las tareas **Hecha** o **Cancelada** nunca lo están.
*   **Barra verde**: tareas **Hecha**.
*   **Barra azul**: tareas **En curso**.
*   **Barra gris**: todas las demás tareas.
*   **◆ y borde continuo**: hito. **Borde discontinuo**: entrega de versión.

El color nunca es la única señal: el símbolo, el borde y el texto ya dicen qué es cada elemento. Al hacer clic en una tarea, el panel lateral muestra su **estado** y su **prioridad**.

---

## Crear una tarea desde el Calendario

Haz clic en un día (o selecciona un intervalo) del calendario para crear una tarea nueva:

1. Se abre el **editor de tareas** («Nueva tarea», ver capítulo 3) con las fechas ya rellenadas: **Inicio previsto** en el día en que has hecho clic, **Fin previsto** y **Fecha límite** en el día siguiente.
2. Introduce al menos el **Título**. Si quieres, en el campo **Tipo** elige por ejemplo **Reunión**, **Llamada**, **Cita** o **Bloque de tareas**.
3. Haz clic en **«Crear tarea»**.

La tarea aparecerá en el calendario (y también en el Planificador, Kanban y Gantt).

Con **Todos los proyectos**, el clic en un día no crea tareas: muestra solo el proyecto actual para añadir una.

---

## Ver los detalles

Haz clic en un elemento del calendario para ver su **título** y su **fecha** en el **panel derecho**.

Para editar la tarea, ábrela desde el Planificador o el tablero Kanban.

---

## Estadísticas del Calendario

El panel derecho (**Calendario de tareas**) también muestra un cuadro **Estadísticas**:
*   **Eventos en el calendario**: cuántas tareas del proyecto aparecen en el calendario.
*   **Tareas con fecha límite**: número total de tareas que tienen una fecha límite definida.
*   **Este mes**: cuántas tareas caen en el mes mostrado (según el inicio previsto o, si falta, la fecha límite).
*   **Vencidas**: cuántas tareas han superado su fecha límite.

---

## Hoja de ruta y versiones

El botón **Hoja de ruta**, junto a **Calendario**, enumera mes a mes:
*   las **versiones**, con su fecha de entrega prevista (o de entrega) y cuántas de sus tareas están hechas;
*   los **hitos**, con el estado **Pendiente** o **Alcanzado**;
*   las **iteraciones**, con su periodo (Capítulo 3).

Los elementos sin fecha van al final, bajo **Sin fecha**. Con **Todos los proyectos** la hoja de ruta muestra también el proyecto de cada elemento.

### Las versiones del proyecto
Con **Este proyecto**, a la derecha aparece el panel **Versiones**. Una versión agrupa las tareas que saldrán juntas, por ejemplo la nueva apertura de una ventanilla o una entrega del sitio web.
*   **Nueva versión** pide **Nombre**, **Entrega prevista** y **Descripción**; **Crear versión** la añade como **Planificada**.
*   **Editar** cambia el nombre, la entrega prevista y la descripción, también después de la entrega; un campo que dejes vacío se borra. Una versión archivada ya no se puede cambiar.
*   Las tareas se asignan a una versión con el campo **Versión** del editor de tareas, o en el Kanban con columnas por versión (Capítulo 3).
*   **Entregar** marca la versión como **Entregada** con la fecha de hoy; **Archivar** la quita de las opciones del editor y del Kanban, y la conserva en la hoja de ruta y en las tareas que la nombran.
*   **Eliminar** solo es posible para una versión aún planificada: sus tareas se conservan, sin versión.

Quien solo puede leer el proyecto ve la hoja de ruta y las versiones, sin los controles para cambiarlas.

---

## Reuniones

El botón **Reuniones**, junto a **Hoja de ruta**, reúne las reuniones de trabajo del proyecto actual: a la izquierda las **Próximas** y las **Pasadas**, a la derecha la reunión elegida. Las reuniones también aparecen en el calendario a su hora, con el borde continuo; una reunión cancelada sigue visible, tachada. Al hacer clic en una, el panel derecho muestra cuándo y dónde se celebra y el botón **Abrir reunión**.

### Crear una reunión o una serie
**Nueva reunión** pide **Título**, **Fecha**, **Inicio**, **Fin** y **Lugar o enlace**. En **Repetir** elige **Cada semana**, **Cada dos semanas** o **Cada mes**; en **Termina** indica tras cuántas reuniones (de 2 a 104) o en qué día, dentro de dos años. Cada reunión de la serie es una reunión propia, con su orden del día y sus notas. Una serie mensual iniciada el día 31 vuelve al 31 en los meses que lo tienen.

En los **Detalles** de una reunión de una serie eliges si los cambios y la eliminación se aplican a **Solo esta reunión** o a **Esta y las siguientes de la serie**: título, lugar, objetivo y un cambio de horario llegan también a las reuniones siguientes; el estado y las notas se quedan siempre en esa reunión.

### Orden del día, participantes y notas
*   La **Agenda** se compone de secciones (por ejemplo «Novedades») con sus puntos en orden; las flechas mueven secciones y puntos. **Editar** abre los campos de un punto: **Minutos previstos**, **Presenta**, **Sección**, **Tarea relacionada**, **Notas de preparación** y **Qué se dijo**. Arriba a la derecha ves cuántos minutos prevé el orden del día frente a la duración de la reunión, con un aviso si la supera.
*   **Participantes** enumera a las personas del proyecto (una vez cada una) y a los invitados, con su asistencia: **Invitado**, **Presente**, **Ausente** o **Justificado**. Nadie recibe invitaciones ni mensajes.
*   **Notas generales** recoge lo dicho fuera de los puntos del orden del día; se guarda con **Guardar notas**.

### Decisiones y acciones
*   **Registrar decisión** lleva la decisión al registro de decisiones de **Control de cambios** (capítulo 16), vinculada a la reunión y, si quieres, a un punto del orden del día. **Abrir una solicitud de cambio** abre una solicitud de cambio en borrador con el mismo título, la decisión como descripción y la justificación.
*   Cada **acción** es una tarea del proyecto: **Crear tarea** la crea con responsable y vencimiento, y la sigues en el Planificador como cualquier otra. Quitar una acción de la reunión no elimina la tarea.

Al eliminar una reunión se eliminan su orden del día y sus notas; las decisiones quedan en el registro y las tareas en el proyecto.

### Las notas en PDF
**Notas de la reunión (PDF)** descarga las notas de la reunión en el idioma de la interfaz: cuándo y dónde, participantes, orden del día con lo dicho, decisiones y acciones. Son notas de trabajo del proyecto; para las actas de los órganos de una asociación usa la herramienta pensada para ello.

Quien solo puede leer el proyecto ve reuniones, órdenes del día y notas y descarga el PDF, sin los mandos para modificarlos.

---

## Capítulo siguiente

Consulta el capítulo 8: **Acta de constitución y panel ejecutivo**.
