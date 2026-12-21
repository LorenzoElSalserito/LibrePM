# Capítulo 19: Mensajes del proyecto

La página **Mensajes** ofrece una conversación de texto para cada proyecto, disponible para sus miembros. Las **notas** siguen siendo documentos Markdown separados.

> **Los mensajes y las notas son cosas distintas.** Un mensaje es texto sin formato en el chat de un proyecto; una nota es un documento Markdown vinculado a un proyecto o a una tarea, con título y vista previa. Los mensajes no generan notificaciones en la campana; las notas sí.

---

## Abrir Mensajes

En la barra lateral, abre el grupo **Colaboración** y selecciona **Mensajes**.

En la parte superior encontrarás el título **«Mensajes»** con la línea *«Conversaciones compartidas dentro del proyecto.»* y, a la derecha, un **selector de proyecto**.
*   Elige el proyecto cuya conversación quieres ver.
*   Cuidado: el selector cambia el **proyecto activo** de toda la app, así que el Planificador, Kanban y las demás páginas también pasarán a ese proyecto.
*   Si todavía no tienes ningún proyecto, verás *«Selecciona o crea un proyecto para empezar.»*

---

## Leer la conversación

La tarjeta central muestra los mensajes del proyecto, del **más antiguo arriba al más reciente abajo**. Cada mensaje muestra:
*   **Quién lo escribió**: **«Tú»** en tus propios mensajes; en los de otras personas, el nombre visible del autor (o «Antiguo miembro» si ese usuario ya no existe).
*   La **fecha y hora** de envío.
*   El **texto**, con los saltos de línea que escribiste.

Si la conversación está vacía, leerás *«Aún no hay mensajes. Inicia la conversación.»*

### Actualización automática
La página busca mensajes nuevos por sí sola **cada 10 segundos**. Si no quieres esperar, haz clic en **«Actualizar»**.

### Mensajes anteriores
La conversación se muestra en páginas de **50 mensajes** cada vez:
*   **«Anteriores»**: carga los 50 mensajes anteriores (solo está activo cuando la página actual está llena).
*   **«Más recientes»**: vuelve hacia los mensajes más nuevos.

---

## Escribir un mensaje

En la parte inferior de la página está el cuadro **«Nuevo mensaje»**:
1. Escribe el texto (hasta **4000 caracteres**; el contador de abajo a la izquierda muestra cuántos has usado, p. ej., «120/4000»).
2. Haz clic en **«Enviar mensaje»**. Durante el envío, el cuadro de redacción se vacía, su campo de texto y el selector de proyecto se desactivan y el botón muestra «Enviando…».
3. Cuando el backend confirma la solicitud, el mensaje aparece en la conversación y la vista vuelve a los mensajes más recientes.
4. Si el envío falla y sigues en el mismo proyecto, se restaura el borrador original y aparece un error. Resuelve el problema y vuelve a hacer clic en **«Enviar mensaje»**.

El botón permanece desactivado mientras el texto esté vacío. Los mensajes son **texto sin formato**: sin Markdown, adjuntos ni reacciones, y una vez enviados **no se pueden editar ni eliminar**.

---

## Quién puede leer y escribir

Los mensajes siguen tu rol en el proyecto (capítulo 6):

| Rol | Leer | Escribir |
|------|------|-------|
| **Propietario** | Sí | Sí |
| **Administrador** | Sí | Sí |
| **Editor** | Sí | Sí |
| **Lector** | Sí | No |
| No miembro | No | No |

Si intentas algo que tu rol no permite, aparece un aviso rojo en la parte superior de la página con un botón **«Reintentar»**.

Con la **misma base de datos compartida** (capítulo 21), los miembros del proyecto ven la misma conversación desde sus propios ordenadores.

---

## Capítulo siguiente

Consulta el capítulo 20: **Registro de tiempo**.
