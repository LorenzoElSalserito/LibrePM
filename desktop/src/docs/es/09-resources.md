# Capítulo 9: Recursos y carga de trabajo

La página **Recursos**, titulada **Recursos y carga de trabajo**, muestra la carga de trabajo del proyecto y compara las estimaciones con las horas registradas.

---

## La cuadrícula de recursos

La vista principal es una **tabla en cuadrícula** con:
*   **Filas**: una fila por cada miembro del proyecto, con avatar (círculo con iniciales) y nombre, fijada a la izquierda. Si en el periodo hay tareas sin responsable, aparece también una fila **«Non assegnato»** (sin asignar).
*   **Columnas**: una columna por cada día del intervalo seleccionado, con la abreviatura del día de la semana y el número del día.
*   **Celdas**: las horas de trabajo estimadas de ese miembro en ese día (p. ej., «2.5h»). Las celdas sin carga quedan vacías.
*   **Última columna (Est. / Real)**: para cada miembro, el total de horas **estimadas** y, debajo, las horas **reales** de las tareas del periodo. El valor real aparece en rojo si supera la estimación y en verde en caso contrario.

### De dónde salen las horas
La carga se basa en el **esfuerzo estimado** de las tareas asignadas al miembro (capítulo 3):
*   Si la tarea tiene **inicio y fin previstos**, el esfuerzo se reparte por igual entre todos los días de ese intervalo.
*   Si solo tiene **fecha límite**, todo el esfuerzo se cuenta en el día de la fecha límite.
*   Las tareas sin fechas, sin esfuerzo estimado o archivadas no se cuentan.

### Código de colores
Las celdas se colorean para mostrar el nivel de carga de un vistazo:
*    **Óptima (≤ 4h)** (verde): carga saludable.
*    **Completa (4h - 8h)** (amarillo): al límite de la capacidad.
*    **Sobrecarga (> 8h)** (rojo): carga de trabajo por encima de la capacidad disponible.

Una **leyenda** debajo de la tabla recuerda los colores. Al pasar el ratón por una celda aparece una información emergente con las «horas estimadas».

Los colores y la leyenda solo los ven las personas que gestionan el equipo del proyecto. Los demás ven las horas previstas sin ningún juicio sobre la carga.

---

## Controles

*   **Selector de proyecto** (en la barra superior y en la barra de herramientas de la página): elige de qué proyecto quieres ver los recursos. Se muestran los proyectos no archivados; al abrir la página se selecciona el primero.
*    **Actualizar** (barra superior): vuelve a cargar los datos.
*   **Fecha de inicio**: elige el primer día del intervalo que quieres ver.
*   **Duración del intervalo**: elige cuántos días mostrar:
    *   **7 días**: céntrate en la semana.
    *   **14 días**: vista de dos semanas.
    *   **21 días**: perspectiva de tres semanas.
    *   **30 días**: vista general de un mes.

---

## Detalle de tareas por celda

Haz clic en cualquier celda de la cuadrícula para ver qué tareas recaen sobre ese miembro en ese día.

Se abre una ventana **«Tarea: nombre del miembro»** que muestra:
*   El día seleccionado (**«Día:»**).
*   La lista de tareas, cada una con:
    *   El título de la tarea.
    *   El esfuerzo estimado en minutos (o **«Sin definir»**).
    *   Botón **«Quitar asignación»** (icono de persona con una X): quita el responsable de la tarea.
*   Si no hay tareas: «No hay tareas asignadas en esta fecha.»

---

## Gestión de miembros

Haz clic en el **nombre de un miembro** en la columna izquierda para abrir la ventana **«Gestión del miembro: nombre»**:
*   **Detalles**: el ID del miembro.
*   Botón **«Quitar del proyecto»**: quita al miembro del proyecto (con confirmación). Como en la página Equipo, solo el **Propietario** del proyecto puede hacerlo.

> **Consejo:** para añadir miembros al proyecto o cambiar su rol, usa la página **Equipo** (capítulo 6).

---

## Capítulo siguiente

Consulta el capítulo 10: **Plantillas y galería**.
