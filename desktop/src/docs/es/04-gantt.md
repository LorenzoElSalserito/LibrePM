# Capítulo 4: Planificación y Gantt

El **Gantt** muestra las tareas, las fechas y las dependencias del proyecto en una línea de tiempo.

---

## ¿Qué es un diagrama de Gantt?

El diagrama muestra las fechas en la parte superior y las tareas en el eje vertical.
Cada tarea es una barra de color que va desde una fecha de inicio hasta una fecha de fin.

Cuanto más larga es la barra, más tiempo requiere.

Ve a la página **«Gantt»** de la barra lateral: el diagrama muestra las tareas del **proyecto actual**, que puedes cambiar con el selector de la parte superior.

### ¿De dónde salen las fechas?
Las barras usan el **Inicio previsto** y el **Fin previsto** de la tarea (la sección «Planificación y Gantt» del editor de tareas, capítulo 3). Si una tarea no los tiene, LibrePM los estima para poder dibujarla igualmente:
*   **Inicio**: a partir de la fecha límite menos la duración estimada (esfuerzo), o el día anterior a la fecha límite, o la fecha de creación.
*   **Fin**: a partir de la fecha límite, o inicio + esfuerzo, o inicio + 1 día.

Estas estimaciones solo se usan para la visualización: para una planificación precisa, define las fechas en el editor.

---

## Dependencias

En un proyecto complejo no se puede hacer todo a la vez.
Ejemplo: «Primero tengo que comprar la pintura (tarea A), luego puedo pintar la pared (tarea B)».


Una dependencia dice: **«La tarea B depende de la tarea A»**.
En el Gantt aparece como una **flecha** que une A con B.

El motor de planificación admite cuatro tipos de dependencia:
*   **FS (fin a inicio)**: la más habitual. B empieza después de que A termine.
*   **SS (inicio a inicio)**: B empieza cuando empieza A.
*   **FF (fin a fin)**: B termina cuando termina A.
*   **SF (inicio a fin)**: B termina cuando empieza A.

### ¿De dónde vienen?
Las dependencias de una tarea se gestionan en el editor de tareas, en el recuadro **Predecesoras** de la sección «Planificación y Gantt» (visible para las tareas ya guardadas):
1.  Elige la **Predecesora**, la tarea que debe ir antes.
2.  Elige el **Tipo de vínculo**: Fin a inicio, Inicio a inicio, Fin a fin o Inicio a fin.
3.  Si hace falta, indica un **Retraso en días laborables** (un número negativo hace que las dos tareas se solapen).
4.  Pulsa **Añadir predecesora**. La X junto a una predecesora la quita.

Un vínculo con el que dos tareas se esperarían entre sí (A después de B y B después de A, también a través de otras tareas) se rechaza con un mensaje. Las dependencias también se crean al iniciar un proyecto desde una **plantilla de la galería** (capítulo 10) que las incluya.

### ¿Qué pasa si una tarea cambia?
Cada tarea tiene un **Modo de planificación**, en la sección «Planificación y Gantt» del editor de tareas:
*   **Automático** (predeterminado): cuando una predecesora se desplaza más allá del inicio de la tarea, esta se empuja hacia delante al **primer día laborable** permitido, saltando fines de semana y festivos del calendario laboral, y conserva su duración en días laborables. Una tarea nunca se adelanta: si la predecesora se adelanta, se queda donde está.
*   **Manual**: la tarea conserva las fechas que fijes, aunque una predecesora se desplace.

Si una tarea tiene inicio y un esfuerzo estimado pero no fin, el fin planificado se calcula a partir del esfuerzo, contando solo el tiempo laborable. Los hitos se quedan con duración cero (fin = inicio).

---

## Hitos

Los **hitos** representan puntos de control del proyecto.
No son cosas que hacer (duran cero minutos), sino **objetivos importantes**.
Ejemplo: «Entrega del proyecto», «Aprobación del cliente», «Lanzamiento de la web».

En el Gantt, los hitos se resaltan en **naranja** (se muestran como rombos en la leyenda).
Te ayudan a ver de inmediato las fechas cruciales.

### ¿Cómo se crean?
En el editor de tareas, en el campo **«Tipo»**, elige **«Hito»**.
El fin previsto pasa automáticamente a ser igual al inicio y el esfuerzo queda en «0 min».

---

## Moverse en el tiempo

### Modos de vista
Arriba a la derecha encontrarás tres **botones de vista** para cambiar la escala de tiempo:
*   **Día**: ve cada día por separado; ideal para la planificación a corto plazo.
*   **Semana**: ve el proyecto por semanas; es la vista predeterminada.
*   **Mes**: ve el panorama general; ideal para proyectos a largo plazo.

El modo seleccionado se muestra en negrita.

El botón flotante **«Hoy»**, en la esquina del diagrama, devuelve la vista a la fecha de hoy (el Gantt también se centra en hoy al abrirse).

### Funciones interactivas
*   **Arrastrar una barra** mueve la tarea en el tiempo; los tiradores de los extremos de la barra (visibles al pasar el ratón) cambian su inicio o su fin. Al soltar, LibrePM guarda las nuevas fechas, conservando la hora del día que tenía la tarea, y vuelve a leer el diagrama: las tareas automáticas que la siguen se desplazan. Si no se puede guardar, aparece un mensaje y la barra vuelve a su sitio. Las tareas resumen no se arrastran: sus fechas siguen a sus subtareas.
*   **Clic** muestra un resumen (título, distintivo de ruta crítica si lo hay, tipo, inicio, fin, avance, estado y, si eliges una línea base, las fechas aprobadas y la desviación).
*   **Doble clic** abre el editor de tareas para cambiar detalles, fechas, esfuerzo, modo de planificación y predecesoras. Al cerrarlo, el diagrama se actualiza.
*   **Avance**: el porcentaje que indicas en el editor de la tarea (**Avance (%)**, capítulo 3) o arrastrando el pequeño tirador al final de la parte coloreada de la barra; el cambio se guarda en el acto. Mientras una tarea no tiene avance indicado, el gráfico lo estima a partir de la lista de comprobación o, si no la hay, de la relación entre el esfuerzo real y el estimado. Las tareas en un estado completado cuentan siempre como 100 %.

Quien solo puede leer el proyecto ve el diagrama con el aviso de solo lectura: las barras no se mueven y no aparecen los botones para añadir tareas.

### Botones de la barra de herramientas
*   **Selector de proyecto** y **+ Tarea** en la cabecera de la página.
*   **Comparar con la línea base**: elige una línea base del proyecto para mostrarla bajo las barras (ver más abajo).
*   **Día**, **Semana**, **Mes**: la escala temporal.
*   **PNG** y **PDF**: exportan el diagrama (ver más abajo).
*   **Actualizar**: vuelve a cargar todos los datos del Gantt desde el servidor.
*   **+ Añadir tarea**: crea una tarea nueva directamente desde la vista Gantt (abre el editor de tareas).

Si el proyecto no tiene tareas, verás un mensaje que te invita a añadir tareas con fechas de inicio y fin.

---

## La leyenda

Cuando el proyecto tiene tareas, junto al título «| Timeline» aparece una **leyenda**:
*    **Crítica** (rojo): tareas de la ruta crítica.
*    **Hito** (naranja): puntos de control de duración cero.
*    **Tarea** (azul): tareas normales.
*    **Día no laborable** (columnas sombreadas, en las vistas Día y Semana): fines de semana y festivos del calendario laboral.
*    **Línea base** (línea fina bajo la barra): las fechas aprobadas, cuando eliges una línea base.

Las **tareas resumen** (tipo «Tarea resumen») se dibujan en **gris oscuro**.

---

## Comparar con una línea base

Una **línea base** es una foto del plan aprobado, creada en la página **Acta de constitución** (capítulo 8, «Líneas base y desviación»). En el Gantt, el menú **Comparar con la línea base** elige una: bajo cada barra aparece una línea fina con las fechas aprobadas, y el resumen de cada tarea muestra las fechas de la línea base y la **desviación en días** de su fin (positiva si la tarea termina más tarde de lo previsto). Elige **Sin línea base** para quitarla.

---

## Exportar el diagrama

Los botones **PNG** y **PDF** guardan el diagrama tal como lo ves, con la vista y la línea base elegidas: PNG como imagen, PDF como una página A4 apaisada. El nombre del archivo lleva el nombre del proyecto y la fecha de hoy. La exportación se hace en tu equipo: no se envía nada a ningún sitio.

---

## Códigos EDT

Cuando una tarea forma parte de una EDT (estructura de desglose del trabajo, en inglés WBS), su **código EDT** (p. ej., «1.1», «1.2.3») aparece delante del título en la barra y en el resumen. Ayuda a identificar la posición de cada tarea en la estructura del proyecto.

> **Nota:** en la versión actual, la interfaz no tiene un editor de la estructura EDT: los códigos solo aparecen en las tareas que ya tienen asignado un nodo EDT. Si ninguna tarea lo tiene, las barras muestran simplemente el título.

---

## La ruta crítica

Algunas tareas son más importantes que otras para terminar a tiempo.
Si retrasas «Comprar sillas», quizá no pase nada.
¡Pero si retrasas «Construir el tejado», retrasas toda la casa!

Las tareas que no se pueden retrasar sin retrasar todo el proyecto forman la **Ruta crítica**.
LibrePM las colorea de **rojo** en el Gantt y muestra la insignia **Crítica** en el resumen.

La ruta crítica la calcula automáticamente el **motor de planificación** de LibrePM con el algoritmo CPM (método de la ruta crítica), a partir de las fechas previstas y de las dependencias entre tareas.

---

## Capítulo siguiente

Consulta el capítulo 5: **Notas, indicadores y gestión de datos**.
