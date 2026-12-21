# Capítulo 8: Acta de constitución y panel ejecutivo

La página **Acta de constitución**, titulada **Panel ejecutivo**, reúne objetivos, riesgos, entregables e indicadores del **proyecto actual**.

---

## Elegir el proyecto

En la barra superior encontrarás:
*   Un **selector de proyecto**: elige el proyecto que quieres analizar. La entrada **«Seleccionar proyecto...»** te lleva a la página Proyectos.
*   Un botón  **Actualizar** para volver a cargar los datos.

Si no hay ningún proyecto seleccionado, la página solo muestra el mensaje **«Selecciona un proyecto»**.

En la parte superior de la página ves el **nombre del proyecto**, el subtítulo «Panel ejecutivo y acta de constitución», la **insignia de estado** y un botón **«Actualizar»**.

---

## La fila de estadísticas

Cuatro tarjetas de resumen ofrecen una vista general inmediata:

| Tarjeta | Qué muestra |
|------|---------------|
| **Finalización** | Porcentaje de tareas completadas del proyecto |
| **Vencidas** | Número de tareas que han superado su fecha límite |
| **Entregables** | Entregables completados (progreso al 100%) sobre el total (p. ej., «3/7») |
| **Riesgos altos** | Número de riesgos con **impacto** Alta o Crítica |

### La insignia de estado
Junto al nombre del proyecto ves el estado general:
*    **Según lo previsto** (verde): todo va según el plan.
*    **En riesgo** (amarillo): la línea base más reciente muestra una pequeña desviación.
*    **Retrasado** (rojo): la línea base más reciente muestra una desviación importante.
*    **Bloqueado**: al menos un riesgo tiene impacto **Crítica**.

Cómo se calcula: si algún riesgo tiene impacto Crítica, el estado es siempre **Bloqueado**; si no, se obtiene de la comparación con la línea base más reciente (ver «Líneas base y desviación»). Sin líneas base, el proyecto está **Según lo previsto**.

---

## Acta de constitución del proyecto

El acta de constitución es el documento fundacional de tu proyecto.

### La tarjeta «Acta de constitución del proyecto»
*   **Patrocinador**: quién patrocina o financia el proyecto (campo de texto).
*   **Director del proyecto**: quién dirige el proyecto (campo de texto).
*   **Objetivos**: lo que el proyecto pretende conseguir (área de texto).
*   Haz clic en **«Editar»** en la cabecera de la tarjeta para modificar los campos y luego en **«Guardar»** para guardarlos.

### Secciones Markdown
Debajo de la tarjeta encontrarás dos secciones con un editor Markdown:
*   **Metas / planteamiento del problema**: ¿qué problema resuelve este proyecto?
*   **Caso de negocio**: ¿por qué merece la pena hacer este proyecto?

Cada sección tiene un botón **«Editar»** / **«Guardar»**. En modo de edición aparece el editor Markdown; después de guardar, se muestra el contenido con formato. Una sección vacía indica «No hay contenido. Haz clic en Editar para añadirlo.»

---

## OKR (objetivos y resultados clave)

Los OKR te ayudan a seguir los objetivos estratégicos y los resultados medibles.

### Crear un OKR
1. Haz clic en el botón **«+»** de la cabecera de la sección **OKR**.
2. Escribe el objetivo en el campo **«Objetivo...»** (p. ej., «Aumentar la participación de los usuarios»).
3. Haz clic en **«Añadir»** (o pulsa Enter).

### Añadir resultados clave
Cada OKR puede tener varios resultados clave:
1. Haz clic en el icono **⊕** («Añadir resultado clave») junto al OKR.
2. Rellena:
    *   **Nombre del resultado clave** (p. ej., «Alcanzar 1000 usuarios activos diarios»).
    *   **Objetivo**: el valor objetivo (p. ej., 1000).
    *   **Unidad** (p. ej., «usuarios», «%», «€»).
3. Haz clic en **«Añadir»**.

### Seguir el progreso
*   Haz clic en un OKR para **desplegar** sus resultados clave.
*   Cada resultado clave muestra un campo con el **valor actual** (edítalo: se guarda al salir del campo), el objetivo con su unidad («/ 1000 usuarios») y una pequeña barra de progreso.
*   El **progreso global** del OKR es la media de sus resultados clave. Su barra es verde (≥100%),  azul (≥50%) o amarilla (<50%).

### Eliminar
*   Haz clic en el **icono de papelera** junto a un OKR para eliminarlo (con confirmación).
*   Haz clic en el icono **ⓧ** junto a un resultado clave para quitarlo (sin confirmación).

---

## Registro de riesgos

Sigue y gestiona los riesgos del proyecto con una valoración de probabilidad e impacto. La insignia roja de la cabecera muestra el número total de riesgos.

### Añadir un riesgo
1. Haz clic en el botón **«+»** de la cabecera de la sección **Riesgos**.
2. Rellena:
    *   **«Descripción del riesgo...»** (p. ej., «Un desarrollador clave podría marcharse a mitad del proyecto»).
    *   **Probabilidad**: Baja, Media, Alta o Crítica (predeterminada: Media).
    *   **Impacto**: Baja, Media, Alta o Crítica (predeterminado: Media).
    *   **«Estrategia de mitigación...»** (p. ej., «Formar al equipo de forma cruzada, documentarlo todo»).
3. Haz clic en **«Añadir»**.

### Ver los riesgos
*   Cada riesgo muestra su descripción y dos insignias: **P:** (probabilidad) e **I:** (impacto).
*   Haz clic en un riesgo para **desplegarlo** y leer la **Mitigación**.
*   Haz clic en el **icono de papelera** para eliminarlo (con confirmación).

> **Recuerda:** un riesgo con impacto **Crítica** pone el estado del proyecto en **Bloqueado**, y los riesgos con impacto Alta o Crítica se cuentan en **Riesgos altos**.

---

## Entregables clave

Sigue lo que tu proyecto debe producir, con el progreso y el estado de riesgo.

### Añadir un entregable
1. Haz clic en el botón **«+»** de la cabecera de la sección **Entregables clave**.
2. Rellena:
    *   **«Nombre del entregable...»** (p. ej., «Maquetas de la interfaz de usuario»).
    *   La **fecha límite** (opcional).
3. Haz clic en **«Añadir»**. El entregable empieza al 0% con el estado OK.

### Seguir los entregables
Cada entregable muestra:
*   **Nombre** (tachado cuando el progreso llega al 100%) y fecha límite.
*   **Desplegable del estado de riesgo**: OK, En riesgo o Bloqueado.
*   **Barra de progreso** y un campo numérico (0–100) para actualizar el porcentaje.
*   **Botón**: elimina el entregable (con confirmación).

---

## Líneas base y desviación

Las líneas base son una «instantánea» del plan del proyecto en un momento concreto: te permiten medir cuánto se aleja la realidad del plan.

### Crear una línea base
1. Haz clic en el botón **«+»** de la cabecera de la sección **Líneas base**.
2. Introduce un nombre en el campo **«Nombre de la línea base...»** (p. ej., «Plan inicial», «Cronograma original»).
3. Haz clic en **«Crear»**.

LibrePM guarda las **fechas de inicio y fin previstas** y el **esfuerzo estimado** de cada tarea.

### Ver la desviación
En la parte superior de la sección, el cuadro **«Última desviación»** compara el plan actual con la línea base más reciente:
*   **Nombre de la línea base** e **insignia de estado** (Según lo previsto, En riesgo, Retrasado).
*   **Desviación del cronograma**: cuántos días se ha desplazado el fin previsto del proyecto respecto a la línea base.  Rojo (positivo) = retraso,  verde (negativo) = adelanto.
*   **Desviación del esfuerzo**: diferencia en horas entre el esfuerzo estimado actual y el de la línea base.

El estado es **Según lo previsto** si ni el plazo ni el esfuerzo han crecido, **En riesgo** si el retraso es de 3 días como máximo o el esfuerzo ha crecido un 10% como máximo, y **Retrasado** en los demás casos.

### La lista de líneas base
*   Cada línea base muestra su nombre, la fecha y el número de tareas registradas.
*   Haz clic en una línea base para ver su desviación (**Plazos** y **Esfuerzo**); vuelve a hacer clic para cerrarla.
*   Haz clic en el **icono de papelera** para eliminarla (con confirmación).

---

## Tarjeta del equipo

Una tarjeta rápida que muestra:
*   El **Patrocinador** y el **Director del proyecto** (del acta de constitución).
*   Si algún miembro está sobrecargado desde hoy hasta final de mes, una insignia **«N sobrecargados»**.
*   Si no están definidos el Patrocinador ni el Director del proyecto: «Consulta la página del equipo para ver la lista completa».
*   Botón **«Gestionar»**: abre la página Equipo.

---

## Enlaces rápidos

En la parte inferior de la columna derecha:
*   **«Ir al diagrama de Gantt»**: abre la vista Gantt.
*   **«Recursos y carga de trabajo»**: abre la página Recursos.

---

## Capítulo siguiente

Consulta el capítulo 9: **Recursos y carga de trabajo**.
