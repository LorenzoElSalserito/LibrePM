# Capítulo 20: Registro de tiempo

La página **Registro de tiempo** recoge el tiempo dedicado a las tareas del proyecto: con un temporizador mientras trabajas, o a mano después.

Cada registro está vinculado a una **tarea**. La suma de los registros de una tarea es su tiempo dedicado: rellena las **Horas reales** de la tarea, que ya no se pueden escribir a mano una vez registrado tiempo (capítulo 3), y alimenta la comparación con la estimación en Análisis (capítulo 11).

---

## Abrir la página

Haz clic en **«Registro de tiempo»** en la barra lateral.

La página trabaja sobre el **proyecto activo**. Si no hay ningún proyecto seleccionado verás el mensaje *«Selecciona un proyecto para registrar el tiempo»*.

Arriba encontrarás dos paneles, **Temporizador** y **Entrada manual**; debajo, los totales y la lista de registros.

---

## El temporizador

Cada persona tiene **un solo temporizador a la vez**. Sigue en marcha cuando cambias de página y cuando cierras y vuelves a abrir la app, porque se guarda en el servidor.

1. En el panel **Temporizador** elige la **Tarea** en la que trabajas.
2. Haz clic en **«Iniciar temporizador»**.

Mientras está en marcha, el panel muestra la tarea y el tiempo transcurrido, y la **barra superior** muestra un botón con el reloj y el nombre de la tarea, visible desde cualquier página.

También puedes iniciarlo desde el tablero **Kanban**: el botón **Iniciar temporizador** de una tarjeta inicia el temporizador en esa tarea y la pasa a *En curso* (capítulo 3). Si ya hay un temporizador en marcha en otra tarea, LibrePM te pide que lo detengas primero.

Para iniciar el temporizador necesitas permiso para registrar tiempo en el proyecto. Quien solo puede leer el proyecto ve el temporizador desactivado.

---

## Detener el temporizador

Haz clic en **«Detener el temporizador»** en el panel, en el botón de la barra superior o en el botón de la tarjeta en el tablero. Se abre una ventana y **no se registra nada hasta que elijas**:

*   **Minutos**: el tiempo medido, redondeado al minuto (al menos 1). Puedes corregirlo, de 1 minuto a 24 horas.
*   **Día**: el día en que cuenta el tiempo, hoy por defecto.
*   **Tipo de trabajo**: Trabajo, Reunión, Revisión, Desplazamiento, Formación, Soporte u Otro.
*   **Descripción (opcional)**.

Después elige:

*   **«Guardar el tiempo»** registra la entrada y lo confirma con *«Tiempo guardado»*.
*   **«Descartar el tiempo»** detiene el temporizador sin registrar nada.
*   **«Dejar en marcha»** cierra la ventana y el temporizador continúa.

Si el temporizador lleva **más de 12 horas** en marcha, la ventana lo indica: a menudo es un temporizador olvidado. Revisa los minutos antes de guardar.

---

## Entrada manual

¿Olvidaste el temporizador? Rellena el panel **Entrada manual**:

1. Elige la **Tarea**.
2. Indica el **Día** (hoy por defecto).
3. Escribe los **Minutos** (de 1 a 1.440, es decir, 24 horas).
4. Elige el **Tipo de trabajo**.
5. Si quieres, añade una **Descripción (opcional)**.
6. Haz clic en **«Añadir registro»**.

Si falta la tarea o la duración no es válida, un aviso te lo indica.

---

## Totales y lista

*   **Total**: el tiempo registrado en el proyecto, en horas y minutos, seguido del total por tipo de trabajo.
*   Filtro **Tipo de trabajo**: muestra solo los registros de un tipo; el total sigue el filtro. **Todas** vuelve a mostrar todos los registros.

La lista agrupa los registros **por día**, del más reciente al más antiguo, con el total del día. Cada fila muestra la tarea, el tipo de trabajo, quién lo registró, la descripción y la duración; un icono distingue los registros del temporizador de los manuales.

### Modificar y eliminar

*   El **lápiz** abre el registro en su sitio: cambia el día, los minutos, el tipo o la descripción y haz clic en **«Guardar cambios»** (o **«Cancelar»**).
*   La **papelera** pide confirmación (*«¿Eliminar este registro de tiempo?»*) antes de eliminar: el tiempo deja de contar en el tiempo dedicado de la tarea.

Puedes modificar o eliminar **tus propios registros**. La persona **propietaria** del proyecto, o quien lo administra con el rol Administrador, también puede corregir los de los demás. Para el resto, los botones no aparecen.

---

## Capítulo siguiente

Consulta el capítulo 21: **Base de datos compartida y colaboración**.
