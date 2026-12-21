# Capítulo 21: Base de datos compartida y colaboración

El escritorio usa una base de datos local de forma predeterminada. Un administrador puede configurar MariaDB para que varios ordenadores trabajen en los mismos proyectos.

En este capítulo vemos las dos formas de trabajar de LibrePM y qué cambia cuando usas una **base de datos compartida**.

---

## Modo local (predeterminado)

De forma predeterminada, LibrePM lo guarda todo en una base de datos **SQLite** dentro de la carpeta de datos de tu ordenador (puedes encontrar la ruta en el menú del perfil → **Abrir carpeta de datos**).
*   Funciona sin Internet y sin servidor.
*   Varios perfiles del mismo ordenador comparten la misma base de datos: cada uno inicia sesión con su propia contraseña.
*   Los demás ordenadores no ven tus datos: para trasladarlos, usa la exportación de la base de datos o la copia de seguridad cifrada (capítulo 13), o la exportación e importación JSON (capítulo 12).

---

## Modo compartido (MariaDB)

Un **administrador** puede conectar LibrePM a una base de datos **MariaDB** compartida. Así, varias instalaciones de escritorio leen y escriben los mismos datos: proyectos, tareas, notas, mensajes, archivos adjuntos, notificaciones y miembros del equipo.

### Configuración y administración del escritorio

Abre **Ajustes → Conexión de base de datos** para seleccionar MariaDB, corregir todos los campos de la conexión, probar el acceso y aplicar la conexión con un reinicio del backend local. Si el inicio falla, **Configura database** aparece en la ventana de arranque para la recuperación antes del inicio de sesión. En un arranque normal este botón no se muestra. El **capítulo 13** trata las contraseñas, TLS, la inicialización y la vuelta a SQLite.

El administrador prepara una base de datos vacía y un usuario con los permisos necesarios. La inicialización desde la interfaz requiere confirmación y crea solo el esquema, sin copiar datos locales. Cada instalación se conecta a la misma base de datos con sus ajustes de conexión. El TLS del servidor, las reglas del cortafuegos, las copias de seguridad y la recuperación siguen siendo responsabilidad del administrador.

El aprovisionamiento y la importación de una base de datos SQLite existente siguen siendo operaciones administrativas explícitas por línea de comandos que usan `LIBREPM_DB_*`, documentadas en el `README.md` del proyecto y en `deploy/README.md`. Cambiar de conexión desde la interfaz nunca ejecuta esa importación.

---

## Qué cambia para ti

Cuando tu LibrePM está conectado a la base de datos compartida:

### Perfiles
La pantalla **«Selecciona un perfil»** (capítulo 1) muestra los perfiles de **todas las personas** registradas en la base de datos compartida. Cada persona inicia sesión con su propia contraseña. Evita el inicio de sesión automático en ordenadores que usan varias personas.

### Proyectos y roles
Ves los proyectos de los que eres **miembro**. El propietario los comparte añadiendo colegas desde la página **Equipo** (capítulo 6), con uno de estos roles:
*   **Propietario** y **Administrador**: pueden hacerlo todo en el proyecto.
*   **Editor**: puede leer y editar.
*   **Lector**: solo puede leer.

### Qué protege LibrePM y qué no
LibrePM comprueba cada solicitud: quién la hace, qué rol tiene en el proyecto y si el elemento pertenece realmente a ese proyecto.
*   Quien no es miembro no puede ver ni cambiar nada del proyecto: presupuestos, costes, convocatorias, patrocinadores, donantes, fases, revisiones de estado, paquetes de evidencias, informes.
*   Un **Lector** puede leer, pero no cambiar.
*   No se puede llegar a un elemento de otro proyecto a través de un proyecto del que eres miembro.
*   Los patrocinadores y los donantes pertenecen al proyecto en el que los registras: no aparecen en otros proyectos.

Estas comprobaciones evitan errores y accesos no deseados desde la interfaz. **No son una barrera frente a quien tenga las credenciales de la base de datos**: todos los ordenadores conectados a MariaDB las tienen, y un cliente SQL puede leer y cambiar los datos directamente. Por eso:
*   conecta a la base de datos compartida solo ordenadores y personas de confianza, como harías con una carpeta de red;
*   usa un usuario de MariaDB dedicado a LibrePM, TLS y una red protegida (capítulo 13);
*   si necesitas límites más estrictos entre personas, el administrador puede publicar LibrePM como un servidor accesible por HTTPS, con acceso autenticado (`deploy/README.md`): las credenciales de la base de datos se quedan solo en el servidor.

### Notas compartidas
Las notas vinculadas a un **proyecto** o a una **tarea** (capítulo 5) son visibles para todos los miembros del proyecto:
*   Todos los miembros (Propietario, Editor, Lector…) pueden **leer** las notas de los demás.
*   Todos los miembros, **Lectores incluidos**, también pueden **escribir** notas en tareas y proyectos: a diferencia de Mensajes, las notas no siguen el rol de solo lectura.
*   Solo **el autor** puede editar o eliminar su propia nota; para los demás es de solo lectura.
*   El cuadro **Notas vinculadas** de una tarea solo muestra notas de proyectos de los que eres miembro, y solo el autor de una nota puede vincularla a otros elementos.
*   Las notas de una tarea o de un proyecto se muestran en orden cronológico, incluso cuando dos colegas escriben en el mismo momento.
*   Cuando alguien crea una nota, los demás miembros reciben una notificación **«Nuevo comentario»** en la campana.
*   En la página Notas, los ámbitos **Todas / Bandeja de entrada / Enviadas** te ayudan a separar las notas que has recibido de las que has escrito.

### Archivos y adjuntos compartidos
Los adjuntos de las **tareas** (capítulo 3) y los **Archivos del proyecto** del Panel se guardan **en la base de datos**, no solo en el disco de quien los subió. Por eso un colega en otro PC los ve en la lista y los abre con un clic.
*   Todos los miembros del proyecto (Lectores incluidos) pueden **ver y descargar** los archivos.
*   **Subir** archivos requiere permiso de edición (Propietario, Administrador, Editor); los Lectores no pueden subir archivos.
*   Solo **quien subió el archivo** puede eliminarlo, y la eliminación se aplica a todos.
*   Quien no es miembro del proyecto no ve los archivos y no puede descargarlos ni subirlos.
*   Cuando alguien añade un archivo, los demás miembros reciben una notificación **«Nuevo archivo»** en la campana: el botón **Abrir archivos** te lleva a la tarea (en el Planificador) o al Panel del proyecto.
*   Máximo **50 MB** por archivo. En tu PC, LibrePM guarda una copia de los archivos que ya has abierto en la carpeta de datos (`assets`), así que las siguientes aperturas son instantáneas.
*   Los archivos subidos antes de esta versión solo estaban en el PC de quien los subió: se copian automáticamente en la base de datos la próxima vez que LibrePM se inicia **en ese PC**. Hasta entonces, los demás ven el archivo en la lista, pero la descarga indica que su contenido todavía no está disponible.

> **Nota:** también en modo local los archivos se guardan en la base de datos SQLite: si se pierde la carpeta `assets`, LibrePM la vuelve a crear la primera vez que los abres.

### Mensajes
La página **Mensajes** (capítulo 19) muestra la misma conversación del proyecto en todos los ordenadores.

### ¿Hasta qué punto es «en tiempo real»?
LibrePM no usa una conexión en directo: las páginas se actualizan leyendo la base de datos.
*   **Mensajes** se actualiza por sí sola cada 10 segundos.
*   El contador de la **campana** se actualiza cada 30 segundos.
*   Las demás páginas muestran los cambios de tus colegas cuando las vuelves a abrir o usas su botón de actualizar.

---
Si una subida falla, el archivo se queda en **Archivos que se van a subir** con el motivo. **Reintentar** recupera el mismo intento sin añadir otra copia. **Descartar la subida** solo quita el intento de la cola local: los archivos que ya se hayan recibido se quedan en el servidor y en la lista actualizada. Así puedes guardar otros cambios aunque un archivo se rechace de forma definitiva. La cola dura hasta que se cierra la tarea o se recarga la página. **Volver a cargar los adjuntos** actualiza los archivos guardados.


## Conflictos de sincronización

La página **Conflictos de sincronización** (titulada **«Revisión de conflictos»**) sirve para resolver a mano los casos en los que la misma información existe en dos versiones distintas, una **local** y otra **remota**, que LibrePM no puede fusionar por sí solo.

*   Si todo va bien, verás *«No hay conflictos pendientes»*: es la situación normal.
*   Si hay conflictos, una insignia amarilla junto al título muestra cuántos. A la izquierda está la lista: tipo de elemento, momento en que se detectó el conflicto y, para las tareas, el título.
*   Haz clic en un conflicto para ver las dos versiones campo por campo, con **"Versión local"** y **"Versión remota"** una junto a otra; las filas distintas aparecen resaltadas.
*   Elige:
    *   **"Mantener local"**: vuelve a escribir la versión local. Solo vale para las tareas y solo para los campos que una rama puede proponer: título, descripción, fechas previstas, fecha límite y estimación. Si cambian fechas o estimaciones, LibrePM recalcula el plan.
    *   **"Aceptar remota"**: mantiene la versión actual sin cambiar nada. Para otros tipos de elemento es la única opción.
*   Un aviso confirma la resolución y el conflicto desaparece de la lista. Necesitas permiso para modificar el elemento.

> **Nota:** con la base de datos compartida todos escriben directamente en los mismos datos, así que esta página normalmente se queda vacía.

---
