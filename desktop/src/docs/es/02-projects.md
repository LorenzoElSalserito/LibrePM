# Capítulo 2: Proyectos

Un **proyecto** agrupa tareas, notas y datos relacionados en torno a un objetivo, como una reforma o una campaña de marketing.

Las tareas y las notas están vinculadas a su proyecto.

---

## ¡Creemos el primer proyecto!

### 1. ¿Adónde ir?
Haz clic en **«Proyectos»** en el menú de la izquierda.

### 2. ¿Cómo se hace?
1. Arriba a la derecha hay un botón azul: **«+ Nuevo proyecto»**. Haz clic en él.
   *   Si todavía no tienes ningún proyecto, también encontrarás un botón **«Crear proyecto»** en el centro de la página.
2. Aparece una pequeña ventana (una «ventana emergente») que te pide dos cosas:
    *   **Título**: escribe un nombre claro (p. ej., «Web de la empresa»). Es obligatorio: mientras esté vacío, el botón «Crear» permanece desactivado.
    *   **Descripción**: explica lo que hay que hacer (p. ej., «Rediseñar la web de la empresa»). Es opcional, pero ayuda a recordar.
    *   **Proyecto padre**: deja **«Ninguno (nivel superior)»** para un proyecto independiente, o elige un proyecto activo para crear un subproyecto.
3. Haz clic en **«Crear»** (o pulsa Enter; **«Cancelar»** para desistir).

El nuevo proyecto pasa a ser automáticamente el **proyecto actual** (el que muestran el Planificador, Kanban, Gantt y Calendario).

> **Consejo:** también puedes crear un proyecto desde la **paleta de comandos**: pulsa **Ctrl+K** y, sin escribir nada en el cuadro de búsqueda, elige **«Nuevo proyecto»** en la lista inicial.

> **Quién puede hacer qué:** quien crea el proyecto es su **Propietario**. Los demás miembros pueden ser **Editor** (pueden hacer cambios) o **Lector** (solo lectura). Consulta el capítulo 6.

---

## Subproyectos, estado y etapa

Un proyecto puede contener **subproyectos**, a cualquier profundidad: por ejemplo, un programa con sus paquetes de trabajo.

*   **Crear un subproyecto**: en el menú de tres puntos (⋮) de la tarjeta del proyecto, elige **«Nuevo subproyecto»**: el padre ya está seleccionado. También puedes elegir el **Proyecto padre** en la ventana «Nuevo proyecto».
*   **Mover un proyecto**: en la pestaña **Información** del Detalle del proyecto, cambia el **Proyecto padre** o elige **«Ninguno (nivel superior)»**. La lista nunca ofrece el propio proyecto ni sus subproyectos, así que no se puede crear ningún ciclo.
*   **En la lista** cada subproyecto sigue a su padre, tiene un borde izquierdo azul y la línea **«Subproyecto de …»**; el padre muestra cuántos subproyectos tiene.
*   **Quién puede hacerlo**: crear o mover requiere el rol Propietario, Administrador o Editor en el nuevo padre. Quien edita solo el subproyecto lo guarda sin derechos sobre el padre; si no puede ver el padre, el campo muestra «Padre actual (no compartido contigo)».

En la pestaña **Información** también puedes definir:

*   **Estado**: Según lo previsto, En riesgo, Desviado, En pausa, Cerrado. Es tu propia valoración, independiente del color de salud calculado a partir de las tareas vencidas.
*   **Etapa del ciclo de vida**: Concepto, Inicio, Planificación, Ejecución, Seguimiento, Cierre.

Ambos aparecen en la tarjeta como etiquetas con texto e icono. **«Sin definir»** los quita. Archivar sigue siendo una acción aparte (ver más abajo).

---

## El color de la salud

El borde de la tarjeta y la barra de progreso muestran la salud del proyecto, calculada a partir de las tareas vencidas con los umbrales siguientes. Es independiente del **Estado** que eliges tú.

*   **Sin borde de color (OK)**: no hay tareas vencidas.
*   **Borde amarillo (WARNING)**: hay de 1 a 3 tareas vencidas.
*   **Borde rojo (CRITICAL)**: hay más de 3 tareas vencidas. La barra de progreso también se vuelve roja.

Una tarea está «vencida» cuando su fecha límite ha pasado y no está en el estado Hecho.

### ¿Qué muestra la tarjeta del proyecto?
Cada tarjeta de proyecto muestra información útil de un vistazo:
*   **Descripción**: el texto que escribiste al crearlo.
*   **Progreso de tareas**: un contador de las tareas completadas sobre el total (p. ej., «3/10 Tarea»).
*   **Recuento de vencidas**: si hay tareas vencidas, aparece un aviso rojo (p. ej., «2 Con retraso»).
*   **Barra de progreso**: una barra fina que muestra cuántas tareas se han completado.
*   **Icono de archivo**: si el proyecto está archivado, el título aparece tachado con un icono de archivo y la tarjeta es gris.

---

## Abrir, cerrar y archivar

### 1. Abrir el proyecto
Para ver los detalles del proyecto, haz clic en el botón **«Abrir proyecto»** en la parte inferior de la tarjeta (el botón está desactivado en los proyectos archivados). Se abre la ventana **Detalle del proyecto**.

#### La ventana Detalle del proyecto
La ventana contiene **cuatro pestañas**:

*   **Información**: aquí puedes editar **Nombre del proyecto**, **Descripción**, **Proyecto padre**, **Estado** y **Etapa del ciclo de vida**. Haz clic en **«Guardar cambios»** al terminar.
*   **Notas**: muestra las últimas notas vinculadas al proyecto. El botón **+** crea al momento una nueva nota de proyecto (se abre en la página Notas); al hacer clic en una nota, se abre en la página Notas. Si hay más de cinco notas, aparece un enlace **«Ver todas»**.
*   **Equipo**: el botón **«Abrir gestión del equipo»** abre una ventana en la que ves los **Miembros** del proyecto con su rol (y puedes quitar a cualquiera que no sea el Propietario con el icono de papelera) y, en la pestaña **Añadir**, puedes añadir un usuario de LibrePM (**«Conectar usuario de LibrePM»**) o crear un usuario local (**«Crear usuario local»**), eligiendo el **Rol** (Editor o Lector). Solo el Propietario puede añadir miembros.
*   **Módulos**: interruptores para activar o desactivar los módulos funcionales del proyecto: **Registro de tiempo**, **Planificación**, **Finanzas** y **Convocatorias y partes interesadas**. Haz clic en **«Guardar cambios»** para guardar tu elección.
*   **Tipos de tarea disponibles**: En la misma pestaña eliges qué tipos de tarea ofrece el proyecto. Las tareas y las tareas resumen están siempre disponibles; las tareas existentes conservan su tipo aunque lo desactives.
*   **Plugins**: Al final de la pestaña, quien gestiona el proyecto activa los plugins instalados en **Ajustes → Plugins**. El interruptor surte efecto al momento, sin **«Guardar cambios»** (Capítulo 13).

> **Nota:** en la versión actual, los ajustes de Módulos se guardan en el proyecto, pero todas las páginas siguen siendo accesibles desde la barra lateral.

En la parte inferior de la ventana encontrarás:
*   **Eliminar** (botón rojo, a la izquierda): elimina el proyecto de forma permanente (con confirmación).
*   **Archivar / Reabrir** (botón gris, a la izquierda): archiva un proyecto terminado o reabre uno archivado.
*   **Ir al planificador** (botón verde, a la derecha): convierte el proyecto en el actual y salta directamente a la vista Planificador para empezar a trabajar en las tareas.

### 2. Editar el proyecto
¿Nombre equivocado? Haz clic en **«Abrir proyecto»**, quédate en la pestaña **Información**, cambia el nombre o la descripción y haz clic en **«Guardar cambios»**.

Los Lectores no pueden editar, archivar ni reabrir el proyecto.

### 3. Acciones rápidas desde la tarjeta
Cada tarjeta de proyecto tiene un **menú de tres puntos** (⋮) en la esquina superior derecha con acciones rápidas:
*   **Archivar** (o **Reabrir** si ya está archivado): guarda el proyecto en el desván sin eliminarlo.
*   **Eliminar**: quita el proyecto de forma permanente (con confirmación).

### 4. Archivar el proyecto
¿Has terminado el trabajo? ¡No lo tires! Puedes guardarlo en el desván (**Archivar**).
1. Haz clic en los tres puntos (⋮).
2. Elige **«Archivar»**.
El proyecto desaparecerá de la lista principal, ¡pero no se pierde! Sus subproyectos se quedan donde están y siguen indicando su padre archivado.

### 5. Revisar trabajos antiguos
¿Quieres ver los proyectos terminados?
1. En la parte superior de la página Proyectos, activa el interruptor **«Mostrar archivados»**.
2. Ahora la lista muestra **solo** los proyectos archivados: aparecen en gris con el título tachado para que sepas que están cerrados. Desactiva el interruptor para volver a los proyectos activos.
3. Si quieres reabrir uno, haz clic en los tres puntos y elige **«Reabrir»**.

---

## Eliminar para siempre (¡cuidado!)
Si creaste un proyecto por error y quieres eliminarlo de forma permanente:
1. Haz clic en los tres puntos (⋮).
2. Elige **«Eliminar»**.
3. Se te pedirá confirmación (**«¿Eliminar el proyecto?»**) con el botón **«Eliminar proyecto»**. Si confirmas, el proyecto **desaparece** junto con todas sus tareas y notas. Sus **subproyectos se conservan** y pasan al nivel superior. ¡Úsalo con cuidado!

También puedes eliminarlo desde la ventana **Detalle del proyecto** con el botón rojo **«Eliminar»** abajo a la izquierda.

> **Nota:** solo el **Propietario** del proyecto puede eliminarlo. Si eres Editor o Lector, la eliminación se rechaza.

---

## Empezar desde una plantilla
¿No quieres empezar desde cero? ¡LibrePM ofrece una **Galería** de plantillas de proyecto preconfiguradas! Ve a la página **Galería** de la barra lateral para explorar y usar plantillas. Más detalles en el capítulo 10.

---

## Capítulo siguiente

Consulta el capítulo 3: **Tareas, planificador y Kanban**.
