# Capítulo 15: Convocatorias y partes interesadas

Las páginas **Convocatorias** y **Partes interesadas** cubren la financiación, los requisitos, las obligaciones y las personas implicadas en un proyecto.

Como la página Finanzas, ambas trabajan sobre el **proyecto activo** (elegido con el selector de proyecto de Planner, Kanban, Gantt o Charter, o abriendo un proyecto desde **Proyectos**). Sin proyectos muestran *"Selecciona un proyecto"*.

Quién puede cambiar qué depende del rol en el proyecto: quien solo consulta lo lee todo, mientras que los campos, los formularios para añadir y los botones de eliminar aparecen solo a quien puede modificar convocatorias o partes interesadas. Cada eliminación pide confirmación antes. Cuando el servidor rechaza un valor (un intervalo de fechas erróneo, una moneda desconocida, un importe negativo), el campo vuelve al valor guardado y un mensaje explica el motivo.

---

## La página de convocatorias

Arriba encontrarás tres pestañas: **Convocatorias**, **Obligaciones** y **Justificación**.

### Convocatorias

A la izquierda está la lista **Convocatorias de financiación**: cada convocatoria muestra título, estado, financiador y plazo. Para añadir una, escribe el título en el campo encima de la lista y pulsa **Añadir**. Elige una convocatoria para abrir sus datos a la derecha.

#### Datos de la convocatoria

El formulario **Datos de la convocatoria** contiene:

*   **Título** (obligatorio) y **Estado**: Identificada, En evaluación, En preparación, Presentada, Concedida, Rechazada, Cerrada.
*   **Financiador** y **Código de la convocatoria del financiador**.
*   **Fecha límite**, y la **Fecha de inicio** y la **Fecha de fin** de la actividad financiada.
*   **Presupuesto disponible**, **Importe concedido** y **Cofinanciación**, con la **Moneda**.
*   **Página de la convocatoria**, **Descripción** y **Notas**.

Cambia los campos que necesites y pulsa **Guardar cambios**; **Deshacer cambios** recupera los valores guardados. Vaciar una fecha o un importe lo elimina. El fin no puede ser anterior al inicio.

**Eliminar**, arriba a la derecha en los datos, quita la convocatoria junto con sus requisitos y solicitudes, tras confirmar.

#### Elegibilidad

La lista **Elegibilidad** enumera lo que pide la convocatoria. Añade un requisito con **Nuevo requisito**; en cada uno puedes:

*   marcarlo cuando se cumple;
*   cambiar su texto y su tipo (Admisibilidad, Documento, Presupuesto, Socio, Técnico);
*   marcarlo como **Obligatorio** u opcional;
*   escribir la **Evidencia** que lo demuestra (un documento, una referencia);
*   eliminarlo.

La etiqueta junto al título da el veredicto: **Elegible** cuando se cumplen todos los requisitos obligatorios; si no, cuántos requisitos obligatorios faltan todavía. Los requisitos opcionales nunca bloquean una solicitud.

#### Solicitudes

Una solicitud empieza como **borrador**: escribe una nota en **Notas para un nuevo borrador** y pulsa **Nuevo borrador**. Un borrador se puede eliminar, o enviar con **Enviar** cuando la convocatoria es elegible. El envío registra quién la envió y cuándo, y pasa la convocatoria a *Presentada* si aún se estaba identificando, evaluando o preparando.

Una solicitud enviada queda registrada: solo se puede **retirar**, tras confirmar, y una solicitud retirada ya no cambia.

#### Proyecto de la convocatoria

Cuando una convocatoria está **Concedida**, aparece el panel **Proyecto de la convocatoria**. Indica el **Nombre del proyecto** y, si quieres, una **Plantilla**, y pulsa **Iniciar proyecto**. El nuevo proyecto recibe:

*   la convocatoria, ya concedida, con sus requisitos;
*   el importe concedido como subvención en su financiación, y la cofinanciación cuando la hay.

Una convocatoria inicia un solo proyecto: después el panel muestra **Abrir proyecto**, que lleva al panel de ese proyecto. Iniciarlo de nuevo, incluso desde otro dispositivo, abre el mismo proyecto en lugar de crear un segundo.

Cuando la convocatoria procede de AssociaGo, una nota bajo el título indica la solicitud de la que viene.

### Obligaciones

Aquí registras lo que el proyecto debe a sus financiadores: informes, publicidad, auditorías. Escribe un título en **Nueva obligación**, elige una **Fecha límite** si la hay y pulsa **Añadir**. En la tabla puedes cambiar:

*   **Título** y **Tipo**: Contractual, Subvención, Normativa, Justificación.
*   **Fecha límite**: vaciarla elimina el plazo.
*   **Días de aviso previo**: con cuántos días de antelación llega el aviso (de 0 a 365).
*   **Responsable**: una persona del proyecto; si no se elige a nadie, responde el **Titular del proyecto**.
*   **Estado**: Pendiente, En curso, Completada.

Una obligación con el plazo vencido y no completada muestra por sí sola la etiqueta **Vencidas**: no se pone a mano.

#### Avisos

Desde el número de días indicado antes del plazo, la persona responsable (o el titular del proyecto) recibe un aviso una vez por cada plazo: un mensaje en la aplicación, una notificación del sistema si está activada en las preferencias de notificación y una entrada bajo la campana. **Abrir** en la campana lleva directamente a las obligaciones del proyecto. Cambiar el plazo o los días de aviso vuelve a activar el aviso.

### Justificación

La tabla **Periodos de justificación** lista los periodos que justificas. Rellena **Nuevo periodo**, **Desde**, **Hasta** y, si la conoces, **Entrega del informe**, y pulsa **Añadir**. Cada campo de un periodo sigue siendo editable en su fila: nombre, fechas, entrega del informe (que se puede vaciar) y **Estado**: Próximo, Abierto, Presentado, Aceptado.

---

## La página de partes interesadas

Arriba encontrarás cuatro pestañas: **Mapa de partes interesadas**, **Patrocinadores**, **Donantes** y **Socios**. Los campos se guardan al salir de ellos; las listas y casillas, en cuanto se cambian.

### Mapa de partes interesadas

#### La matriz

La **Matriz influencia / interés** es una tabla: las filas son los niveles de influencia (Crítico, Alto, Medio, Bajo) y las columnas los niveles de interés (Bajo, Medio, Alto). Cada celda nombra a las partes interesadas que están en ella. Elegir un nombre, con el ratón o con Tab e Intro, lleva a la fila de esa persona en el registro.

Los colores de las celdas siguen los cuatro enfoques habituales, indicados en la leyenda bajo la matriz y en la columna **Enfoque** del registro:

*   **Gestionar de cerca**: influencia alta o crítica, interés alto.
*   **Mantener satisfechos**: influencia alta o crítica, interés menor.
*   **Mantener informados**: influencia menor, interés alto.
*   **Monitorizar**: todos los demás.

#### El registro

Escribe un nombre en **Nueva parte interesada** y pulsa **Añadir**. Columnas: **Nombre**, **Organización**, **Rol**, **Influencia**, **Interés**, **Enfoque** y **Canal** (Correo electrónico, Teléfono, Reunión, Portal). Cambiar la influencia o el interés mueve a la persona en la matriz. La flecha al final de la fila abre la **Estrategia de implicación** y las **Notas**.

### Patrocinadores

Escribe un nombre en **Nuevo patrocinador** y pulsa **Añadir**. Cada patrocinador tiene una ficha con **Nombre**, **Tipo** (Empresa, Particular, Fundación, Administración pública, Otro), **Organización**, **Contacto**, **Correo electrónico** y **Notas**.

En **Compromisos**, **Añadir compromiso** registra lo que el patrocinador prometió: **Descripción**, **Importe**, **Moneda**, **Estado** (Propuesto, Acordado, Activo, Completado, Retirado) y **Fecha del acuerdo**. Eliminar un patrocinador elimina también sus compromisos.

### Donantes

Escribe un nombre en **Nuevo donante** y pulsa **Añadir**. Cada donante tiene una ficha con **Nombre**, **Tipo**, **Organización**, **Teléfono**, **Correo electrónico** y **Notas**.

En **Donaciones**, **Añadir donación** registra un donativo: **Fecha**, **Importe**, **Moneda**, **Restringido** para fondos con destino fijado, la **Restricción** misma y **Notas**. Eliminar un donante elimina también sus donaciones.

#### Colaboradores compartidos con otros proyectos

Un patrocinador o donante registrado por otro proyecto, pero vinculado a este por un compromiso o una donación, aparece con una nota: aquí su ficha solo se lee, mientras que sus compromisos o donaciones a este proyecto siguen siendo editables. Solo se puede eliminar desde el proyecto que lo registró, y solo cuando ya no tiene nada en otros proyectos.

### Socios

La tabla **Organizaciones socias** sirve para los proyectos en consorcio. Escribe un nombre en **Nuevo socio** y pulsa **Añadir**. Columnas: **Nombre**, **País**, **Rol** (Coordinador, Socio, Asociado, Subcontratista), **Contacto**, **Correo electrónico**, **Cuota del presupuesto** y **Notas**.

---

## En el panel

El recuadro **Cobertura de financiación** del panel muestra qué parte del presupuesto cubre la financiación activa, en la moneda del presupuesto, con el déficit que queda. La financiación en otras monedas no se convierte: el recuadro indica cuántas fuentes ha dejado fuera. **Abrir financiación** lleva a la pestaña Financiación de la página Finanzas. El recuadro solo aparece a quien puede leer el presupuesto.

## En las exportaciones

Las convocatorias con sus requisitos y solicitudes, las obligaciones, los periodos de justificación, las partes interesadas, los socios, los patrocinadores con sus compromisos y los donantes con sus donaciones viajan con el proyecto en la exportación del espacio de trabajo y vuelven con la importación. Las obligaciones vuelven sin persona responsable ni vínculos, que pertenecen al espacio de trabajo de origen.

---

## Capítulo siguiente

Consulta el capítulo 16: **Control de cambios y ramas**.
