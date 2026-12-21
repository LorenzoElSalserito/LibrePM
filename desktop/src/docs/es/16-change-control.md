# Capítulo 16: Control de cambios y ramas

La página **Control de cambios** contiene las solicitudes de cambio, las ramas de escenario y el registro de decisiones.

Trabaja sobre el **proyecto activo** (elegido con el selector de proyecto del Planificador, Kanban, Gantt o Acta de constitución, o abriendo un proyecto desde **Proyectos**). Sin proyectos muestra *«Selecciona un proyecto»*.

En la parte superior encontrarás tres pestañas: **Solicitudes de cambio**, **Ramas** y **Registro de decisiones**.

> **Atención:** la eliminación de solicitudes y decisiones editables es inmediata. Quitar propuestas y eliminar ramas requiere confirmación. Los registros de fusión están protegidos.

---

## Solicitudes de cambio

A la izquierda está la lista de solicitudes; a la derecha, el formulario de la solicitud seleccionada.

### Crear una solicitud
1. Haz clic en **"Nuevo"**.
2. LibrePM crea una "Nueva solicitud de cambio" en **Borrador**, a tu nombre, y la abre a la derecha.
3. Rellena título, prioridad, alcance, descripción, motivación e impacto previsto. Los campos de texto se guardan al salir de ellos; prioridad y alcance en cuanto los eliges.

### El recorrido de una solicitud

El menú **Estado** solo muestra los pasos que puedes dar desde ahí:

*   **Borrador** → **Enviada**: quien escribe la solicitud la envía. Desde **Enviada** puede devolverla a **Borrador** para retirarla.
*   **En revisión**, **Aprobada** y **Rechazada** los decide quien gestiona el proyecto, es decir, el propietario o un administrador. Una aprobación se reabre devolviéndola a **En revisión**. Sacar una solicitud de **En revisión** o de **Aprobada** también corresponde solo a quien gestiona el proyecto.
*   **Implementada** nunca se elige a mano: llega cuando se fusiona una rama vinculada a la solicitud.

Una solicitud aprobada, rechazada o implementada es un registro: su contenido es de solo lectura. Solo se pueden eliminar los borradores y las solicitudes rechazadas sin ramas ni decisiones vinculadas.

Debajo del formulario están **Ramas vinculadas** y **Decisiones vinculadas**: haz clic en una rama para abrir su vista previa.

---

## Ramas

Una rama reúne propuestas sin copiar las tareas. **Nueva rama** crea un escenario activo. Los estados seleccionables son Activa, Aprobada, Rechazada y Archivada: **Fusionada** solo la asigna una fusión correcta. La tarjeta de la rama muestra la solicitud vinculada y su estado.

### Proponer cambios

1. Abre **Vista previa y fusión** en la rama.
2. Para una tarea: elígela y cambia título, descripción, inicio y fin previstos, fecha límite o estimación en horas; luego pulsa **Guardar propuesta**. Una descripción vacía propone eliminarla. La tarea original no cambia.
3. Para el presupuesto, si puedes verlo: en **Proponer cambios en el presupuesto** elige una partida y escribe el nuevo importe previsto. Las partidas calculadas con cantidad y coste unitario se cambian en una revisión del presupuesto, no aquí.
4. Revisa la tabla **Valor inicial**, **Valor propuesto**, **Valor actual**. **Actualizar vista previa** vuelve a leer los datos actuales.
5. Si aparece un conflicto, elimina la propuesta con confirmación y vuelve a crearla sobre los valores actualizados. No se sobrescribe ningún dato para resolver un conflicto.
6. En las partidas de un presupuesto en vigor con una revisión en curso, el valor de partida es el de la revisión, donde irá el importe. Si el presupuesto se sustituye, o en la revisión la partida desaparece o pasa a calcularse, la propuesta se señala y la rama no se puede fusionar mientras siga ahí.

### Impacto y línea base

La sección **Impacto** indica qué cambiaría: el fin del proyecto (el fin previsto o la fecha límite más tardíos), las horas estimadas y, para quien ve el presupuesto, el total previsto de cada presupuesto afectado. Con **Comparar con una línea base** ves, para cada tarea propuesta, su fin en la línea base, el fin propuesto y la desviación en días. La comparación no escribe nada.

### Proponer la fusión

**Proponer la fusión** crea la solicitud vinculada, si la rama no tiene ninguna, con el impacto en la planificación ya escrito, y la envía. Cada solicitud cubre una sola rama. Los totales del presupuesto quedan fuera de ese texto, porque todos los miembros del proyecto pueden leer la solicitud. A partir de ese momento las propuestas quedan bloqueadas: para cambiarlas, la solicitud debe volver a **Borrador**. Así quien aprueba ve exactamente lo que se aplicará.

### Fusionar los cambios

Como propietario o administrador, pulsa **Fusionar cambios** en una rama activa o aprobada y confirma. Antes guarda o descarta los borradores pendientes.

*   Si la rama tiene una solicitud vinculada, debe estar **Aprobada**; tras la fusión pasa a **Implementada**.
*   Para las partidas también hace falta permiso para modificar el presupuesto. Un presupuesto en borrador recibe el nuevo importe al momento. Un presupuesto vigente no cambia: el importe va a su revisión en borrador, que LibrePM crea si falta y que luego se aprueba desde el módulo Finanzas. Un presupuesto sustituido no acepta propuestas.
*   Si cambian fechas o estimaciones, LibrePM recalcula el plan del proyecto.

El servidor vuelve a comprobar todas las propuestas: si una falla, no se aplica ninguna. Crear o eliminar tareas, los adjuntos y los demás campos quedan fuera de la fusión.

Tras el éxito, la rama y sus decisiones pasan a ser de solo lectura. **Fusión verificada** identifica la fusión registrada por el servidor; **Historial no verificado** indica un estado antiguo que no prueba que los cambios se aplicaran. Las propuestas no admitidas siguen visibles. Una rama con propuestas o decisiones no se puede eliminar.

---

## Registro de decisiones

Guarda las decisiones tomadas en el proyecto, con su fecha.

1. Haz clic en **"Añadir"**: LibrePM crea una "Nueva decisión" a tu nombre, con la fecha de hoy.
2. En cada entrada puedes escribir el **título** (primera línea), la **Decisión** y la **Justificación**.
3. Los textos se guardan al salir del campo.

A la derecha de cada entrada ves la solicitud y la rama a las que está vinculada la decisión, la fecha y el **icono de papelera** para eliminarla.

Las decisiones vinculadas a una rama fusionada y el registro de fusión del servidor son de solo lectura, con los valores iniciales y finales conservados.

---

## Capítulo siguiente

Consulta el capítulo 17: **Cartera y programas**.
