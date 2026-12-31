# Capítulo 13: Ajustes y preferencias

La página **Ajustes** contiene preferencias, controles del perfil, copias de seguridad, feeds de calendario, notificaciones y el envío de informes de problemas. Ábrela desde la barra lateral o desde el menú del perfil.

---

## Guardar las preferencias

Arriba a la derecha de la página hay dos botones:
*   **«Guardar cambios»**: se vuelve **verde** cuando hay cambios sin guardar (tema, idioma, copia de seguridad automática) y está desactivado cuando todo está guardado.
*   **«Restaurar valores predeterminados»**: devuelve los ajustes a sus valores originales (tras confirmar).

Las demás secciones (perfil del espacio de trabajo, contraseña, notificaciones, exportaciones) actúan **de inmediato**, sin pasar por «Guardar cambios».

---

## Apariencia

### Tema
Elige entre dos temas visuales:
*   **Claro**: interfaz limpia y luminosa.
*   **Oscuro**: interfaz más oscura, más cómoda para la vista con poca luz.

El cambio se muestra **de inmediato** como vista previa; haz clic en **«Guardar cambios»** para hacerlo permanente.

### Zoom de interfaz
Agranda o reduce toda la interfaz, del 25% al 200%. Se aplica al momento y se queda en este ordenador. Desde el teclado: **Ctrl +** y **Ctrl −** (**Cmd** en macOS) pasan al nivel siguiente, **Ctrl 0** vuelve al 100%.

### Densidad
**Compacta** (la predeterminada) muestra más filas en las tablas y en el diagrama de Gantt; **Cómoda** deja más espacio entre los elementos. Se aplica al momento y se queda en este ordenador.

### Idioma
Elige uno de los idiomas disponibles, cada uno mostrado con su propio nombre (por ejemplo **Deutsch** o **Français**). La interfaz, las fechas y los importes se actualizan al momento y las Guías se abren en el mismo idioma; guarda para conservar tu elección en el siguiente arranque.

> **Nota:** el idioma de esta **Guía** se elige por separado, con el selector de la parte superior de la página Guías.

---

## Perfil del espacio de trabajo

Un conjunto de tarjetas con los perfiles disponibles (p. ej., **Personal**, **Operaciones de equipo**, **PM / PMO ligero**, **Sin ánimo de lucro y donaciones**, **Convocatorias y subvenciones**, **Agencia / consultoría**, **Consorcio de I+D**). Cada tarjeta muestra una descripción y sus módulos asociados; la activa tiene un borde azul y una marca de verificación. Haz clic en una tarjeta para activarla: la elección se guarda de inmediato.

### Módulos
Debajo de los perfiles, los interruptores **Módulos** activan o desactivan **Planificación** (páginas Gantt y Recursos), **Finanzas**, **Convocatorias** y **Cartera**. Un módulo desactivado sale del menú; Finanzas y Convocatorias además cierran sus datos hasta que los vuelvas a activar. No se borra nada: al reactivar el módulo todo vuelve a estar como antes. Elegir un perfil establece sus módulos; mientras no elijas un perfil ni toques un interruptor, todos los módulos siguen activos. También puedes elegir el perfil al crear tu perfil de usuario (Capítulo 1).

---

## Flujo de trabajo

La ficha **Flujo de trabajo** decide qué cambios de estado admite cada tipo de tarea, para todo el espacio de trabajo.
*   Elige el **Tipo de tarea**: la tabla tiene una fila para el estado de partida y una columna para el estado de llegada.
*   Marca los cambios admitidos y pulsa **Guardar flujo de trabajo**. Por ejemplo, para los errores puedes admitir solo «Por hacer → En curso» y «En curso → Hecho».
*   Un tipo sin ninguna casilla marcada queda **libre**: puede pasar a cualquier estado. **Admitir cualquier cambio** vuelve a esa situación.

Con un flujo definido, Kanban y el editor ofrecen solo los estados admitidos y LibrePM rechaza los demás cambios desde cualquier lugar.

## Seguridad

### Cambiar contraseña
Rellena **Contraseña actual**, **Nueva contraseña** y **Confirmar contraseña** (cada campo tiene un botón de ojo para mostrar u ocultar el texto) y haz clic en **«Cambiar contraseña»**.
*   La nueva contraseña debe tener al menos **4 caracteres** y los dos campos deben coincidir.
*   Si tu perfil todavía no tiene contraseña, deja vacío «Contraseña actual».

### Quitar contraseña
El botón **«Quitar contraseña»** elimina la contraseña de tu perfil; requiere tu **Contraseña actual**. Sin contraseña, cualquiera que use el ordenador puede abrir tu perfil.

> **¿Has olvidado la contraseña?** Puedes restablecerla desde la pantalla de inicio de sesión confirmando tu nombre de usuario (capítulo 1).

---

## Calendario externo (iCal)

LibrePM ofrece un **feed iCal** personal con:
*   las tareas **asignadas a ti**, no archivadas, que tienen fecha límite o inicio previsto;
*   los **hitos** de los proyectos que puedes leer, con el símbolo ◆ delante del título.

En la tarjeta encuentras:
*   **Enlace**: tu dirección personal, de solo lectura, con el botón **Copiar**. Debajo aparece cuándo la leyó un calendario por última vez.
*   **Regenerar token**: crea un enlace nuevo tras confirmar; el anterior deja de funcionar.
*   **Desactivar el feed**: tras confirmar, el enlace deja de funcionar de inmediato y la tarjeta lo indica. **Activar con un enlace nuevo** vuelve a encender el feed con una dirección nueva.

> **Alcance del enlace:** el enlace apunta al backend que se ejecuta en tu ordenador (`localhost`). Funciona con las apps de calendario instaladas en el mismo ordenador mientras LibrePM está abierto; los servicios en línea como Google Calendar no pueden llegar a él.

La página Integraciones muestra la misma tarjeta (Capítulo 12).

---

## Conexión de base de datos

En la app de escritorio, elige **SQLite** local o **MariaDB** compartida. **Base de datos activa** indica el motor que se está usando realmente; el formulario describe la configuración que se va a aplicar.

1. Selecciona **Tipo de base de datos**. Para MariaDB, introduce **Host**, **Puerto**, **Nombre de base de datos**, **Usuario de base de datos** y **Contraseña de base de datos**. Todos los campos siguen siendo editables para corregir errores.
2. Mantén activado **TLS con verificación del certificado y del nombre de host** para una conexión protegida. Desactívalo solo en una red de pruebas controlada.
3. Haz clic en **Probar conexión**: comprueba el acceso y la compatibilidad sin modificar el esquema remoto. Las bases de datos ajenas o incompatibles se rechazan.
4. Una base de datos vacía ofrece **Inicializar esquema vacío**. La confirmación del sistema crea solo el esquema de LibrePM: no se copia ningún dato de SQLite. La inicialización se mantiene aunque después falle el cambio de conexión.
5. Haz clic en **Aplicar y reiniciar** y confirma. La app reinicia su backend local y exige volver a iniciar sesión en la base de datos seleccionada. La configuración se guarda tras la verificación del backend. Si falla, intenta restaurar la conexión anterior; corrige los ajustes y vuelve a intentarlo.

**Recordar la contraseña en el llavero del sistema** solo está disponible con un almacén protegido del sistema operativo. En caso contrario, la contraseña se queda en memoria durante la sesión: vuelve a abrir **Configura database** en la ventana de arranque e introdúcela de nuevo. Las contraseñas nunca se guardan como texto sin cifrar; dejar el campo vacío conserva una contraseña disponible solo para el mismo destino. Si cambias el host, el puerto, la base de datos, el nombre de usuario o TLS, tendrás que volver a introducirla.

**Recuperación:** cuando el servidor no está accesible o los ajustes son incorrectos, **Configura database** sigue disponible antes de iniciar sesión. Corrige los campos o selecciona SQLite y aplica. Al volver a SQLite se abre la base de datos local conservada; los datos remotos se quedan en el servidor. El cambio no fusiona ni transfiere bases de datos.

En el navegador o con un backend gestionado externamente, la configuración sigue siendo responsabilidad del administrador. Consulta el **capítulo 21** para el trabajo compartido y las copias de seguridad.

---

## Copia de seguridad y sincronización

### Copia de seguridad automática
Un interruptor que guarda tu preferencia (activado de forma predeterminada). Se guarda con **«Guardar cambios»**.

> **Estado actual:** en esta versión ningún proceso ejecuta copias de seguridad programadas a partir de este interruptor: no lo consideres una copia de seguridad.

### Copia de seguridad completa (base de datos y adjuntos)
*   **«Guardar una copia de seguridad completa (.zip)»** (borde azul): guarda en un único archivo `LibrePM-backup-….zip` la base de datos local (todos los perfiles), **todos los adjuntos** y una lista con el tamaño y la huella SHA-256 de cada archivo.
*   **«Restaurar una copia de seguridad completa»** (borde rojo): tras la confirmación, LibrePM **comprueba cada archivo** de la copia con su huella antes de tocar ningún dato. Si un archivo cambió, falta o sobra, la restauración se detiene con un mensaje que indica lo que no coincide y **no se restaura nada**. Si la comprobación es correcta, LibrePM reinicia el backend: la base de datos y los adjuntos actuales se guardan aparte en `config/backup` (junto al archivo `.db`, en la carpeta de datos) y se sustituyen por los de la copia, archivo por archivo.
*   El disco necesita al menos tanto espacio libre como ocupa la copia, más un margen: de lo contrario la comprobación no empieza y tus datos quedan como están.

### Archivo de base de datos (.db)
*   **«Exportar base de datos (.db)»** (contorno azul): guarda una copia completa y coherente de la base de datos local (todos los perfiles) en un archivo `LibrePM-db-….db` elegido con el cuadro de diálogo del sistema.
*   **«Importar base de datos (.db)»** (contorno rojo): restaura un archivo `.db` exportado anteriormente, **sustituyendo todos los datos actuales**. Tras tu confirmación, LibrePM:
    1.  comprueba que el archivo sea realmente una base de datos de LibrePM intacta y no creada por una versión más reciente (si no, se rechaza y no cambia nada);
    2.  guarda una **copia de seguridad** de la base de datos actual en `config/backup/librepm-before-import-….db` dentro de la carpeta de datos (la encuentras con **«Abrir carpeta de datos»** en el menú del perfil);
    3.  reinicia el backend, aplica el archivo y recarga la app.

Durante la restauración se muestra un indicador de progreso; no cierres la app hasta que se recargue.

> **Base de datos compartida (MariaDB):** cuando el administrador ha configurado una base de datos compartida, los botones de `.db` y de copia de seguridad cifrada están **desactivados** con un aviso: en un servidor compartido, las copias de seguridad son tarea del administrador (capítulo 21). La exportación e importación **JSON** de Integraciones (capítulo 12) sigue funcionando.

### Copia de seguridad cifrada

La frase de contraseña se queda en su campo cuando cambias la visibilidad o modificas otros ajustes. Después de salir de la página o de recargar la app, vuelve a introducirla.
Introduce una **Frase de contraseña** (al menos 4 caracteres) y haz clic en **«Exportar cifrado»**: LibrePM guarda un archivo `LibrePM-encrypted-….enc.json` que contiene la base de datos cifrada con **AES-256-GCM**. Guarda bien la frase de contraseña: sin ella no se puede descifrar el archivo.

Para restaurarla, introduce **la misma frase de contraseña**, haz clic en **«Importar copia de seguridad cifrada»** y elige el archivo. La restauración funciona como la importación `.db` (validación, copia de seguridad, reinicio). Con una frase de contraseña incorrecta se muestra un error y tus datos actuales no cambian.

---

## Actualizaciones y copia automática

Cuando instalas una versión nueva, puede que LibrePM tenga que actualizar la estructura de tus datos. Antes de hacerlo, guarda por su cuenta una **copia de seguridad** en `backups/pre-migration_v…_….db`, dentro de la carpeta de datos (ábrela con **«Abrir carpeta de datos»** en el menú del perfil). Con una base de datos MariaDB compartida, la copia es un archivo `.zip` con todas las tablas. Conserva las cinco últimas copias y, mientras una actualización no haya terminado bien, conserva también la copia hecha antes del primer intento. Solo tu cuenta de usuario puede leer las copias. Si la copia falla, la actualización no empieza y tus datos se quedan como estaban.

### Si la actualización falla

LibrePM muestra una ventana con hasta cuatro opciones:

*   **«Restore the copy»** (solo para una base de datos local con copia): devuelve tus datos al estado anterior a la actualización. Los datos que no se pudieron actualizar no se eliminan: se quedan en `backups/failed-upgrade_….db`. Después LibrePM se cierra: vuelve a abrirlo con la versión que usabas antes, o espera a una corrección.
*   **«Open the log folder»**: muestra los archivos de registro.
*   **«Export diagnostics»**: guarda un archivo de texto solo con las líneas que ayudan a explicar el problema. LibrePM quita los datos reconocibles que encuentra (direcciones de correo electrónico, códigos fiscales, IBAN, números de teléfono, números largos, texto entre comillas, la dirección de la base de datos compartida, tu nombre de usuario en las rutas de archivo): aun así, revisa el archivo antes de enviarlo.
*   **«Quit»**.

### Completa los datos

Una actualización nunca elimina datos. Cuando LibrePM no está seguro de a dónde pertenecen algunos, los coloca en el sitio más probable y te pide que lo confirmes en la página **«Completa los datos»**. La página aparece en Herramientas solo mientras haya casos pendientes, con su número al lado.

1.  Un aviso muestra cuántos casos te esperan; haz clic en **«Empezar la revisión»**.
2.  Ves un caso cada vez: a la izquierda los datos tal como estaban y a la derecha a dónde van. Mantén la propuesta y haz clic en **«Confirmar»**, o elige otro proyecto y haz clic en **«Mover aquí»**.
3.  **«Más tarde»** pasa al caso siguiente sin decidir.

Los casos resueltos siguen en la lista, con la elección hecha y la fecha. Solo quienes pueden editar un proyecto pueden resolver sus casos; los patrocinadores y donantes también requieren permiso para editar las partes interesadas.

La adopción con AssociaGo también trae propuestas de vínculo: a la izquierda la referencia de AssociaGo, a la derecha el proyecto o la persona de LibrePM, ya elegido cuando el nombre coincide. **Vincular** lo vincula, **Mantener como referencia** lo deja como está. Solo el perfil que hizo la vinculación ve y resuelve estas propuestas.

---

## Preferencias de notificaciones

Una tabla con un tipo de evento por fila (p. ej., *Nueva nota*, *Tarea asignada*, *Mención*, *Solicitud de conexión*, *Fecha límite próxima*, *Umbral de presupuesto*, *Aprobación solicitada*) y dos columnas de canal: **En la app** (la campana) y **Escritorio** (notificación del sistema). Marca o desmarca una casilla: cada cambio se guarda de inmediato.

Tres botones aplican una configuración predefinida a toda la tabla:
*   **Todas**: todos los eventos activados.
*   **Esenciales**: asignaciones de tareas, menciones, fechas límite próximas y solicitudes de aprobación.
*   **Solo críticas**: solo fechas límite próximas y umbrales de presupuesto.

---

## Diagnóstico

El botón **«Generar paquete de diagnóstico»** descarga un archivo ZIP útil para resolver problemas. El paquete **no** contiene datos personales ni contenidos de los proyectos.

---

## Informe de error

Para enviar un informe de problema:
*   Haz clic en **«Informar de un error»** (botón amarillo con un icono de sobre).
*   En la app de escritorio se abre tu cliente de correo con un mensaje ya rellenado dirigido al desarrollador.
*   Describe el problema y envía el correo.

---

## Información

Una tarjeta que muestra:
*   **Versión**: la versión actual de LibrePM.
*   **Copyright**: © Lorenzo DM 2026.
*   **Licencia**: AGPLv3.
*   **Sitio web**: enlace a https://www.lorenzodm.it
*   **Apoyo**: una invitación a apoyar el desarrollo, con un botón **«Donaciones»**.
*   **Plataforma**: Escritorio (Electron) o Web.

La misma información está disponible en el menú del perfil → **Información de LibrePM**.

---

## Tus datos

En la parte inferior de la página, la tarjeta **«Tus datos»** ofrece **«Exportar mis datos»** y **«Solicitar la eliminación de datos»**. Se describen en el **capítulo 18** (Privacidad y control de datos).

---

## Almacenamiento remoto de documentos

En **Ajustes → Almacenamiento remoto** puedes enviar una copia de los documentos aprobados a un servidor o una nube propios. Los documentos se quedan también en este ordenador.
*   **Servidor WebDAV** (Nextcloud, ownCloud, pCloud, Koofr, kDrive, NAS…): dirección, usuario y una **contraseña de aplicación**, creada en los ajustes de seguridad del servidor. Para un Nextcloud, LibrePM sugiere la dirección correcta.
*   **Carpeta de nube sincronizada**: una carpeta de la aplicación de escritorio de tu nube. LibrePM solo escribe en la carpeta; el envío lo hace la aplicación de la nube.

**Probar la conexión** comprueba que el almacenamiento responde y acepta escritura. Sin https solo se admiten servidores de tu red. Un servidor con certificado propio se confirma con **Confiar en este certificado**, tras comprobar su huella; si el certificado cambia, la copia se detiene y te avisa.
La contraseña queda en el llavero del sistema y nunca llega al resto de la aplicación. Las copias van a `Suite/LibrePM/<proyecto>/documents/<año>/`, cada una con un archivo `.sha256` para comprobarla. Con **Copiar cada documento cuando se aprueba** la copia empieza sola; si no, usa el botón de la nube en el registro de documentos. Una copia fallida nunca detiene el trabajo: el último resultado queda visible aquí.

## Suite con AssociaGo

En **Ajustes → Suite con AssociaGo** vinculas LibrePM con AssociaGo instalado en este ordenador. Tras la vinculación, cada app puede buscar y enlazar los registros de la otra: proyectos, tareas, hitos y entregables viajan solo como referencia, es decir, código de registro, nombre y estado. Las personas, los importes, las descripciones y los datos personales nunca pasan.
*   **Vincular desde AssociaGo**: pulsa **Mostrar un código de vinculación** y escribe el código de ocho caracteres en AssociaGo, en Ajustes › Suite. El código vale cinco minutos y una sola vez; tras cinco códigos incorrectos la vinculación se bloquea cinco minutos.
*   **Vincular con el código que muestra AssociaGo**: con AssociaGo abierto, la dirección se rellena sola; si no, escribe la que muestra AssociaGo. Solo se admiten direcciones de este ordenador.

AssociaGo ve solo los proyectos que puede leer el perfil que vinculó. Cuando creas un proyecto, completas un entregable o envías un informe de la subvención, LibrePM se lo comunica a AssociaGo; si AssociaGo está cerrado, el aviso espera y se reintenta solo, y en **Eventos para AssociaGo** ves su estado y puedes pulsar **Reintentar ahora**. Solo el perfil que vinculó puede deshacer la vinculación; las referencias ya recibidas siguen siendo legibles.

**Adopción**: si usaste AssociaGo antes que LibrePM, o al revés, el perfil que hizo la vinculación encuentra la sección **Adopción**. **Leer las referencias de AssociaGo** muestra cuántas referencias hay de cada tipo; para cada tipo elige si proponerlas como proyectos, como personas o mantenerlas como referencias, y pulsa **Crear las propuestas**. LibrePM busca el proyecto o la persona con el mismo nombre, sin tener en cuenta acentos, mayúsculas ni puntuación, y propone el vínculo solo si encuentra uno solo. Nada se vincula solo: cada propuesta espera en **Completa los datos**. Un proyecto vinculado muestra la referencia de AssociaGo en **Detalle del proyecto → Información**.

**Red local**: si AssociaGo funciona en otro ordenador de la misma red, activa **Red local** al final de la pestaña: elige la dirección de este ordenador y el puerto (47812 si no lo cambias), lee el aviso y márcalo. LibrePM responde entonces solo a la suite, con una conexión cifrada y su propio certificado, y solo a direcciones de la red local, nunca a direcciones públicas. Para vincular, la aplicación que muestra el código muestra también la **huella de su certificado**; en la aplicación donde escribes el código pulsa **Leer la huella**, comprueba grupo por grupo que es la misma y confírmala. Desde entonces cada aplicación acepta solo ese certificado: si cambia, las llamadas se rechazan y hay que volver a vincular. El certificado dura cinco años; un mes antes de que caduque aparece un aviso. **Regenerar** crea un certificado nuevo y anula las vinculaciones en la red local. **Desactivar la red local** cierra el puerto al instante.

## API local

En **Ajustes → API local** permites que otros programas de este equipo, como un script o un asistente, lean y modifiquen tus datos con un token personal. La API local sigue desactivada hasta que un perfil la activa: antes aparece un aviso que hay que leer y confirmar con **Lo entiendo**. LibrePM solo responde a los programas de este equipo; los de otros equipos se rechazan siempre.
*   **Tokens personales**: en **Nuevo token** eliges un nombre, los permisos, área por área (proyectos, tareas, métricas e informes, reuniones, wiki, registro de documentos, iteraciones y versiones, tiempo registrado, plazos de las convocatorias) y la caducidad, de 7 a 365 días. El token se muestra una sola vez: cópialo enseguida, porque LibrePM solo guarda una huella de él.
*   **Permisos**: un token actúa como tu perfil, en los proyectos que puedes abrir y con los permisos que tienes en ellos. Un token de solo lectura no modifica nada y ningún token va más allá de los permisos del perfil.
*   **Límites**: cada token hace como máximo 120 peticiones por minuto; después, el programa tiene que esperar. Cada perfil puede tener hasta 20 tokens.
*   **Dirección**: el puerto cambia cada vez que se inicia LibrePM. Un programa lee el actual en el archivo `config/backend.port` de la carpeta de datos de LibrePM (`.librepm` en tu carpeta personal); la configuración para asistentes de IA lo hace sola.
*   **Revocar**: **Revocar** pide confirmación y detiene el token al instante; un token caducado deja de funcionar por sí solo. Al eliminar un perfil se eliminan también sus tokens.

Mientras la API está activada, la tarjeta muestra su dirección y la de la descripción de las rutas en formato OpenAPI (`openapi.json`, y `openapi-areas.json` para reuniones, wiki, documentos, iteraciones, tiempo y subvenciones), que un programa lee con su token. Si la desactivas, no se acepta ningún token hasta que la vuelvas a activar.

**Asistentes de IA (MCP)**: con la API activada, la tarjeta muestra la configuración que copias en un asistente de IA de este equipo compatible con MCP. El asistente inicia LibrePM como servidor MCP con uno de tus tokens y solo ve las herramientas que permiten los permisos del token: por ejemplo, con un token de solo lectura no puede crear ni modificar tareas. LibrePM nunca inicia el asistente ni el servidor por su cuenta; al revocar el token, el asistente pierde el acceso al momento. Lo que lee un asistente se envía a la empresa que lo gestiona. Dale solo los permisos que necesita.

Para conectar un asistente, crea un token, elige el asistente en la tarjeta, pulsa **Copiar** y pega donde indica la tarjeta. Abre LibrePM antes que el asistente y déjalo abierto mientras lo usas: si el asistente se inició antes, reinícialo. Con la AppImage, la configuración contiene la ruta del archivo: después de una actualización, da al archivo nuevo el nombre y la ubicación del anterior, o sustituye la ruta en la configuración del asistente. Para cambiar una configuración ya añadida, por ejemplo con un token nuevo, sustituye la anterior en lugar de añadir otra; con Claude Code, ejecuta antes `claude mcp remove --scope user librepm`. Para encontrar un proyecto el asistente necesita también el permiso **Leer proyectos**. Un ejemplo para cada uno:

*   **Claude Desktop**: pega la configuración en el archivo que se abre desde **Settings → Developer → Edit Config**, reinicia Claude Desktop y pregunta «¿Qué plazos de las convocatorias caen en los próximos dos meses?». Permiso: **Leer los plazos de las convocatorias**.
*   **Claude Code**: ejecuta el comando en un terminal y luego pide «Lee la página de la wiki con los pasos de instalación y añade lo que ha cambiado hoy». Permisos: **Leer la wiki** y **Escribir nuevas versiones de las páginas de la wiki**; las versiones anteriores de la página se conservan.
*   **Codex**: añade las líneas al final de `~/.codex/config.toml` y luego pregunta «¿Cómo va la iteración activa y cuántas horas he registrado esta semana?». Permisos: **Leer iteraciones y versiones** y **Leer el tiempo registrado**.
*   **Gemini CLI**: añade la configuración a `~/.gemini/settings.json` y luego pide «Resume el acta de la última reunión y añade una acción por cada punto abierto». Permisos: **Leer reuniones** y **Añadir acciones a las reuniones**; cada acción se convierte en una tarea del proyecto, sin asignar a nadie.
*   **Otros asistentes**: añade la configuración a su archivo MCP y luego pregunta «¿Qué documentos siguen en revisión?». Permiso: **Leer el registro de documentos**.

LibrePM no le dice al asistente quién participa en una reunión, quién es responsable de un documento ni quién ha registrado tiempo: del tiempo, el asistente ve los totales y tus propios registros. Sí lee los nombres escritos en los textos, por ejemplo en un acta.

## Plugins

En **Ajustes → Plugins** instalas un plugin: un archivo JSON, el *manifiesto*, que añade campos propios a las tareas, tipos de tarea basados en los existentes (por ejemplo un «turno de voluntariado» construido sobre una reunión) y listas guardadas de tareas. Un plugin es solo una descripción: no ejecuta código y no puede leer ni enviar tus datos.

*   **Antes de instalar**: elige el archivo en **Manifiesto del plugin (JSON)**. Si algo falla, la tarjeta enumera cada problema con su lugar en el archivo. Si no, muestra nombre, versión, autor y lo que podrá hacer el plugin, con sus campos, tipos y listas; **Instalar plugin** solo se activa después de marcar **He leído lo que añade el plugin**.
*   **En los proyectos**: un plugin instalado no cambia nada hasta que un proyecto lo activa. Quien gestiona el proyecto lo activa en **Detalle del proyecto → Módulos → Plugins**; al desactivarlo, los valores se conservan para cuando vuelva.
*   **En las tareas**: con un plugin activo, el editor de la tarea tiene la pestaña **Plugins** con los campos que añade el plugin. Si la tarea es del tipo sobre el que el plugin construye un tipo propio (por ejemplo, una reunión), **Tipo del plugin** la convierte en ese tipo y muestra sus campos. Cada valor se comprueba con los límites del plugin antes de guardar, lo que hace **Guardar los valores del plugin**, aparte de los campos de la tarea.
*   **Listas**: las listas guardadas de los plugins activos en el proyecto aparecen en **Detalle del proyecto → Listas**, como tabla de las tareas que coinciden, con las columnas y el orden que eligió el plugin.
*   **Actualizar**: un manifiesto con el mismo identificador y una versión más reciente sustituye al instalado; se eliminan los valores de los campos quitados o que ya no cumplen los nuevos límites, y la tarjeta lo avisa antes.
*   **Eliminar**: **Eliminar** quita el plugin de todos los proyectos y borra todos los valores que guardaba.

## Apoyo al proyecto

**Apoya LibrePM** abre una ventana interna con los importes siguientes. La invitación aparece tras iniciar sesión una vez por mes natural local para cada perfil de este dispositivo; cerrarla no desactiva las futuras invitaciones mensuales. No se muestra encima de otro cuadro de diálogo de la aplicación.

| Importe | Apoyo sugerido |
| --- | --- |
| 5 € | una tarde de correcciones |
| 10 € (Sugerido) | un paso más hacia una nueva función |
| 25 € | un mes de mantenimiento en tres sistemas |
| 50 € | una semana entera de desarrollo |
| Otro importe | un importe libre en PayPal |

Cada importe fijo abre el destinatario de PayPal ya existente de LibrePM con el importe y la moneda EUR ya rellenados. **Otro importe** abre la misma página sin importe. Elige y confirma en PayPal; la invitación no confirma que se haya realizado un pago. PayPal requiere acceso a Internet; la ventana de apoyo y las funciones locales siguen disponibles sin conexión.

El botón **Apoya LibrePM** permanece en la parte superior del panel derecho, por encima de la información de contexto, que se desplaza por separado. Si cierras el panel, el botón aparece en la parte inferior de la barra lateral izquierda. Vuelve al trabajo con **Seguir trabajando**, el botón de cierre, **Esc** o un clic fuera de la ventana. Al cerrar una invitación abierta desde cualquiera de los dos paneles, el foco vuelve a su botón.

## Capítulo siguiente

Consulta el capítulo 14: **Finanzas del proyecto**.


## Aviso de privacidad

Cada vez que guardas una conexión MariaDB se abre primero un aviso de privacidad: lee las responsabilidades del titular de los registros, descarga la plantilla ODT y marca la casilla de confirmación para continuar. Esto se repite en cada guardado remoto, incluida la recuperación antes de iniciar sesión. El aviso trata el proveedor del servidor, su ubicación y las responsabilidades del tratamiento de datos.

La confirmación no demuestra que las personas registradas hayan recibido o firmado su aviso. Entregar el documento adaptado y conservar las copias firmadas sigue siendo responsabilidad del titular de los registros. La plantilla compartida de la suite es un punto de partida en italiano que hay que completar y revisar antes de usarla.
