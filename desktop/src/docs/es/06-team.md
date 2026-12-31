# Capítulo 6: Equipo y colaboración

Un **equipo** conecta personas y roles con los proyectos. Los miembros fantasma representan recursos sin cuenta; los permisos determinan las acciones disponibles para cada miembro.

> **Trabajar juntos de verdad:** los otros usuarios de LibrePM que puedes encontrar y añadir son los de la **misma base de datos**: otros perfiles creados en este ordenador o, si tu administrador ha configurado una base de datos MariaDB compartida, los colegas que usan el mismo servidor. Consulta el capítulo 21.

---

## La página Equipo

Haz clic en **«Equipo»** en la barra lateral (el título de la página es **«Gestión del equipo»**). Aquí gestionas quién tiene acceso a tus proyectos y con qué rol.

### La tabla del equipo
La vista principal es una tabla con los miembros de todos tus proyectos activos (una fila por cada par miembro/proyecto):

| Columna | Qué muestra |
|--------|---------------|
| **Miembro** | Avatar (círculo con iniciales), nombre visible y @nombredeusuario |
| **Tipo de cuenta** | Insignia **«LibrePM»** (usuario real) o insignia **«Local»** (usuario virtual) |
| **Proyecto** | A qué proyecto pertenece esta membresía |
| **Rol** | Una insignia **«Propietario»** para el propietario; para los demás, un desplegable con **Administrador**, **Editor**, **Lector** |
| **Rol del sistema** | Un desplegable opcional (**«Ninguno»** o un rol del sistema); no disponible para el propietario |
| **Acciones** |  **«Editar miembro»** (solo usuarios locales) y  **«Quitar del proyecto»** (no disponible para el propietario) |

### Filtrar por proyecto
Usa el **selector de proyecto** de la parte superior izquierda para mostrar solo los miembros de un proyecto, o elige **«Todos los proyectos»** para ver a todos.

---

## Roles y permisos

Cada miembro del proyecto tiene un **rol de proyecto**:

| Rol | Qué puede hacer |
|------|------------------|
| **Propietario** (OWNER) | Todo. Es la persona que creó el proyecto; su rol no se puede cambiar y no se le puede quitar. Solo el propietario puede **añadir** o **quitar** miembros. |
| **Administrador** (ADMIN) | Todos los permisos sobre el contenido del proyecto, y puede **cambiar los roles** de los demás miembros. |
| **Editor** (EDITOR) | Puede leer y modificar el contenido del proyecto (tareas, notas, mensajes...). Es el rol predeterminado de los nuevos miembros. |
| **Lector** (VIEWER) | Acceso de solo lectura: ve el contenido, pero no puede modificarlo ni escribir. |

### Cambiar un rol
En la columna **Rol**, elige el nuevo valor en el desplegable. El cambio es inmediato (aparece el mensaje «Rol actualizado»). Solo el **Propietario** del proyecto o un **Administrador** pueden cambiar roles: para cualquier otra persona la operación se rechaza con un error.

### Rol del sistema (opcional)
La columna **Rol del sistema** asocia al miembro un rol del catálogo (por ejemplo **Responsable financiero** o **Planificador**). Si lo estableces, los miembros que no son Propietario ni Administrador toman sus permisos de ese rol en lugar del rol de proyecto. Deja **"Ninguno"** para usar simplemente el rol de proyecto. Los roles incluidos en LibrePM no se pueden modificar ni eliminar.

### El informe de permisos
Debajo de la tabla del equipo, la sección **Roles y permisos** muestra qué puede hacer un rol de proyecto, un rol del catálogo o un miembro concreto del proyecto seleccionado: para cada área (tareas, notas, presupuestos, Gantt...) indica si se permiten la lectura y la edición. Las tareas, las notas y los registros de tiempo no tienen un permiso de lectura propio: los lee quien puede leer el proyecto. Para un miembro muestra los permisos efectivos, los mismos que LibrePM aplica al guardar. **Exportar CSV** descarga la tabla completa de todos los roles para abrirla en una hoja de cálculo; **Imprimir** imprime solo el informe.

Quien tiene el rol **Lector** ve las tareas, pero no los comandos que las cambian: en el Planner y en el Kanban faltan el botón de nueva tarea, el arrastre y el menú de acciones, y un aviso recuerda que el acceso es de solo lectura.

Si tu rol no incluye un área del proyecto (por ejemplo, Finanzas o Convocatorias), la página te lo dice. Si tu rol no te permite abrir un proyecto, su tarjeta en la página **Proyectos** te lo dice.

---

## Añadir miembros al equipo

Haz clic en el botón **«+ Nuevo miembro»** arriba a la derecha. Se abre el cuadro de diálogo **«Añadir miembro al equipo»**:

### 1. Selecciona un proyecto
Primero, elige en **«Proyecto \*»** a qué proyecto quieres añadir el miembro (obligatorio).

### 2. Elige el tipo de miembro
Un interruptor te permite elegir entre dos modos:

#### Conectar usuario de LibrePM (amigo)
Usa este modo para añadir a alguien que ya existe:
*   El desplegable **«Seleccionar contacto \*»** muestra dos grupos: **«Contactos»** (tus contactos de LibrePM conectados) y **«Miembros virtuales»** (usuarios locales que ya has creado).
*   Las personas que ya son miembros del proyecto seleccionado aparecen desactivadas.
*   Haz clic en **«Añadir al equipo»**. El miembro se añade con el rol **Editor**; puedes cambiarlo enseguida desde la tabla.

> **Nota:** un usuario real de LibrePM debe ser primero uno de tus **Contactos** (ver más abajo). Si todavía no tienes conexiones, el cuadro de diálogo te lo indica.

#### Crear usuario local (virtual)
Usa este modo para un **miembro de marcador de posición**: alguien que no usa LibrePM pero tiene que aparecer en el proyecto:
*   Introduce un **«Nombre visible \*»** (p. ej., «Juan Pérez (externo)»).
*   Introduce un **«Identificador de usuario \*»** (p. ej., «juan.perez.ext»); debe ser único en el sistema.
*   Haz clic en **«Crear local»**. El usuario se crea y se añade al proyecto como **Editor**.

Los usuarios locales no pueden iniciar sesión. Son útiles para:
*   Partes interesadas externas o proveedores que no usan la app.
*   Asignar tareas a personas que todavía no están en LibrePM.
*   Planificar y asignar recursos antes de que el equipo esté completo.

> **Permisos:** solo el **Propietario** del proyecto puede añadir miembros.

### Entender los tipos
El **panel derecho** de la página («Gestión de miembros») explica la diferencia:
*   **LibrePM: usuario real**: uno de tus contactos de LibrePM con su propia cuenta.
*   **Local: usuario virtual**: un marcador de posición sin inicio de sesión, que se usa para asignar tareas a recursos externos.

---

## Editar un usuario local

En los usuarios locales, el botón  **«Editar miembro»** abre un cuadro de diálogo donde puedes:
*   Cambiar el **«Nombre visible \*»** y el **«Identificador de usuario \*»**.
*   Marcar o desmarcar los **Proyectos** a los que pertenece (los proyectos recién marcados lo añaden como Editor; los desmarcados lo quitan).

Haz clic en **«Guardar cambios»** para confirmar.

---

## Quitar miembros
Para quitar un miembro de un proyecto:
1. Búscalo en la tabla.
2. Haz clic en el **icono de papelera** de la columna Acciones.
3. Confirma la eliminación.

> **Nota:** solo el **Propietario** puede quitar miembros, y al propio Propietario no se le puede quitar.

---

## Colaboradores externos

Debajo de la tabla de miembros está la sección **«Colaboradores externos»**: un registro de personas externas (consultores, revisores, socios) que contribuyen al trabajo sin ser miembros del proyecto.

1. Haz clic en **«+ Añadir externo»**.
2. Rellena **«Nombre visible \*»**, **Correo electrónico** y **Organización**.
3. Si quieres, elige un **Rol del sistema**.
4. Elige el **Ámbito**: **Proyecto**, **Entregable** o **Revisión**, y la **Entidad vinculada** (para el ámbito Proyecto, un proyecto o **«Todo»**; para los demás, el ID del elemento).
5. Haz clic en **«Añadir externo»**.

La tabla muestra Nombre, Correo electrónico, Organización, Rol del sistema y Ámbito. El botón **«Revocar acceso»** quita al colaborador del registro (con confirmación).

> **Nota:** los colaboradores externos son un registro informativo: no reciben una cuenta ni acceso a la app.

---

## Contactos: tu red profesional

Ve a la página **«Contactos»** de la barra lateral. Aquí gestionas tu red de usuarios de LibrePM y tus miembros virtuales.

### Columna izquierda: tu red

#### Solicitudes recibidas
Si alguien te ha enviado una solicitud de conexión, verás la tarjeta **«Solicitudes recibidas»** con:
*   El nombre y el nombre de usuario de la persona.
*   Botón **«Aceptar»**: la añade a tu red.
*   Botón **«Rechazar»**: declina la solicitud.

Las nuevas solicitudes y las conexiones aceptadas también llegan como notificaciones a la campana (capítulo 1).

#### Tus contactos
Una lista de tus contactos conectados, cada uno con avatar, nombre visible y nombre de usuario, y un botón **«Quitar»** (icono de persona rojo) para desconectarlo.

#### Miembros virtuales
La tarjeta **«Miembros virtuales»** muestra los usuarios locales que has creado (insignia **«Virtual»**):
*    **Editar**: cambia el nombre visible y el nombre de usuario.
*    **Quitar**: elimina el miembro virtual (con confirmación).
*   En la parte inferior de la tarjeta puedes crear uno nuevo introduciendo **Nombre visible** y **Nombre de usuario** y haciendo clic en **«Crear»**. Si tienes proyectos activos, se abre enseguida el cuadro de diálogo **«Asignar a proyectos»**: marca los proyectos y haz clic en **«Asignar»** (se añadirá como Editor), o haz clic en **«Omitir»**.

### Columna derecha: buscar y conectar

#### Buscar contactos
*   Escribe al menos 2 caracteres de un **nombre de usuario, nombre o correo electrónico** en el campo **«Nombre de usuario o correo electrónico...»**.
*   Haz clic en **«Buscar...»** (o pulsa Enter).
*   En los resultados (sin incluirte a ti, a los contactos existentes ni a las solicitudes pendientes), haz clic en **«Conectar»** para enviar una solicitud.

#### Solicitudes enviadas
Debajo de los resultados ves tus **«Solicitudes enviadas»** pendientes («Para: nombre») con una insignia **«Pendiente»**.

---

## Capítulo siguiente

Consulta el capítulo 7: **Calendario**.


## Aviso de privacidad

Antes de abrir los registros de personas en Equipo, Contactos o Partes interesadas, elige **Abrir el registro de personas**, lee el aviso y marca la casilla de confirmación obligatoria. Antes de eso no se muestra ningún registro. Esc, los clics fuera de la ventana y los atajos de navegación no cierran el aviso; para continuar hace falta la confirmación.

La confirmación se aplica al perfil del titular de los registros en este dispositivo y registra una fecha ISO. Cada perfil confirma por separado. **Aviso de privacidad**, en cada registro, vuelve a abrir el aviso y ofrece la plantilla ODT. La app no entrega avisos a las personas ni recoge sus firmas por ti.
