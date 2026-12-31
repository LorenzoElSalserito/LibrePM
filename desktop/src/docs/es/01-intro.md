# Capítulo 1: Introducción e inicio de sesión

LibrePM gestiona proyectos, tareas, documentos y datos de planificación. Este capítulo trata el inicio de sesión, los perfiles y la navegación.

El perfil de escritorio usa SQLite local de forma predeterminada. Las funciones locales no necesitan acceso a Internet; una base de datos compartida requiere acceso a la red configurada.

## Instalación y actualización

Descarga LibrePM solo desde la [página oficial de versiones](https://github.com/LorenzoElSalserito/LibrePM/releases). Los paquetes de Windows y macOS aún no tienen firma digital, así que la primera vez que los abras el sistema avisará de que el editor es desconocido. Este aviso es normal.

**Windows**
1. Abre el archivo `librepm_v<version>.exe`.
2. En **Windows protegió su PC**, selecciona **Más información**.
3. Selecciona **Ejecutar de todas formas** y completa la instalación.

**macOS**
1. Abre el archivo `.dmg`, arrastra LibrePM a **Aplicaciones** y abre la app.
2. Cuando macOS indique que no puede verificar el desarrollador, cierra el mensaje y abre **Ajustes del Sistema › Privacidad y seguridad**.
3. Junto al mensaje sobre LibrePM, selecciona **Abrir igualmente** y confirma con tu contraseña.

Basta con hacerlo una vez; tras una actualización el aviso puede aparecer una vez más. En macOS 15 y posteriores, clic derecho › Abrir ya no funciona: usa **Abrir igualmente**. El archivo `.dmg` es para Mac con Apple silicon (M1 o posterior); los Mac con procesador Intel no son compatibles. Si macOS dice que la app «está dañada y no se puede abrir», abre **Terminal**, ejecuta `xattr -cr /Applications/LibrePM.app` y vuelve a abrir la app.

**Linux**
- AppImage: haz ejecutable el archivo (`chmod +x librepm_v<version>.AppImage`) y ábrelo.
- Debian y Ubuntu: `sudo apt install ./librepm_v<version>.deb`.
- Fedora hasta la 44: `sudo dnf install ./librepm_v<version>.rpm`; openSUSE: `sudo zypper install --allow-unsigned-rpm ./librepm_v<version>.rpm` (el paquete no está firmado, así que sin esa opción zypper se detiene para preguntar). Desde Fedora 45 el sistema rechaza un paquete sin firmar: instala LibrePM desde el [repositorio firmado](https://lorenzoelsalserito.github.io/AppRelease/), que también trae las actualizaciones.

**Actualización.** Instala la nueva versión sobre la existente: tus datos y ajustes se conservan.

## Inicio de la aplicación

Abre LibrePM desde el acceso directo instalado. La aplicación inicia su backend Java y espera a que esté disponible antes de mostrar la interfaz. Para la configuración de escritorio no hace falta iniciar un servidor aparte. Al cerrar la aplicación se detiene el backend que inició.

Si el inicio falla, lee el mensaje de la pantalla de arranque. **Configura database** abre la recuperación antes del inicio de sesión: corrige el host, el puerto y las credenciales de MariaDB, o selecciona SQLite. Prueba la conexión y aplica la elección tras la confirmación para reiniciar el backend. La pantalla de arranque nativa usa etiquetas en italiano; **Riprova** vuelve a intentar el inicio. El capítulo 21 describe la configuración administrativa de una base de datos compartida.

> **¿Trabajas en equipo?** Un administrador puede conectar varios ordenadores a la misma base de datos compartida (MariaDB), para que tú y tus colegas veáis los mismos proyectos, notas y mensajes. Todo se explica en el capítulo 21.

---

## Paso 1: ¿Quién eres? (El perfil)

Cada persona que usa LibrePM tiene un **Perfil**, protegido por una contraseña.
El perfil identifica al usuario en las actividades registradas y guarda sus preferencias.

### Elige tu idioma desde el principio
En la esquina superior derecha de la pantalla de inicio está el botón del idioma, con un globo y el código del idioma actual (por ejemplo **IT**). Haz clic en él para abrir la lista de idiomas, cada uno con su propio nombre, y elige uno incluso antes de iniciar sesión. Con el teclado: Intro abre la lista, las flechas se desplazan, una letra lleva al idioma que empieza por ella y Esc cierra.

### Crear tu perfil
En el primer arranque todavía no hay perfiles, así que LibrePM muestra directamente el formulario **«Crea tu perfil»**. (Si ya existen otros perfiles, haz clic en **«Crear nuevo perfil»** debajo de la lista).

1. **Nombre de usuario** *(obligatorio)*: un identificador único de al menos 3 caracteres (p. ej., «mario.rossi»).
2. **Nombre visible** *(obligatorio)*: cómo quieres que te llamen (p. ej., «Mario Rossi»).
3. **Correo electrónico** *(opcional)*: si introduces uno, debe ser una dirección válida.
4. **Contraseña** *(obligatoria)*: al menos 8 caracteres, con al menos una letra mayúscula, una minúscula, un número y un carácter especial (p. ej., `!@#`). El botón del ojo muestra u oculta lo que escribes.
5. Si quieres, marca **«Iniciar sesión automáticamente en el próximo arranque»**.
6. Haz clic en **«Crear perfil y empezar»**.

Si el nombre de usuario ya está en uso, LibrePM te lo indica debajo del campo.

#### Elige tu espacio de trabajo (opcional)
Justo después de la creación, si hay más de un perfil de espacio de trabajo disponible, aparece la pantalla **«Elige tu espacio de trabajo»**: haz clic en el perfil que mejor se ajuste a tu forma de trabajar, o en **«Omitir por ahora»**. Puedes cambiarlo más adelante en **Ajustes** → **Perfil del espacio de trabajo** (capítulo 13).

 **¡Listo!** Ya estás dentro.

### Iniciar sesión con un perfil existente
Si ya existen perfiles, verás la pantalla **«Selecciona un perfil»**:
1. Haz clic en la tarjeta de tu perfil (el último usado lleva la insignia **«Último usado»**).
2. Escribe tu **Contraseña** y haz clic en **«Iniciar sesión»** (o pulsa Enter). **«Cancelar»** cierra el cuadro.

### ¿Has olvidado la contraseña?
1. Selecciona tu perfil y haz clic en **«¿Has olvidado la contraseña?»**.
2. En **«Confirmar nombre de usuario»** vuelve a escribir el nombre de usuario del perfil (debe coincidir).
3. Introduce **«Nueva contraseña»** y **«Confirmar nueva contraseña»** (con las mismas reglas que al crear un perfil).
4. Haz clic en **«Restablecer contraseña»**: la contraseña se cambia y se inicia sesión directamente.

### Inicio de sesión automático
Debajo de la lista de perfiles está la casilla **«Iniciar sesión automáticamente con el último perfil usado»**. Si está marcada al iniciar sesión, en el siguiente arranque LibrePM inicia sesión con ese perfil por sí solo, **sin pedir la contraseña**: úsala solo en un ordenador personal. El inicio de sesión automático se desactiva cuando usas **Cambiar de perfil** o **Salir**.

### Eliminar un perfil
Cada tarjeta tiene un **icono de papelera** (**«Eliminar perfil»**). Tras tu confirmación, el perfil se elimina: no se puede deshacer.

> **Perfiles separados:** crea varios perfiles en el mismo ordenador para distinguir las actividades laborales de las personales.

---

## Estructura de la interfaz

La interfaz se organiza en cuatro áreas.

### 1. La barra lateral (a la izquierda)
Usa la barra lateral para abrir las páginas de la aplicación, organizadas en los grupos Vista general, Proyectos, Planificación, Colaboración, Gobernanza, Herramientas y Ayuda. Las páginas aparecen en este orden:
*   **Panel**: la vista general de tu trabajo (capítulo 5).
*   **Bandeja de entrada**: captura rápida de tareas para ordenarlas en proyectos más tarde (capítulo 3).
*   **Proyectos**: lista de proyectos y acceso a sus datos (capítulo 2).
*   **Acta de constitución**: panel ejecutivo con acta de constitución del proyecto, OKR, riesgos, entregables y líneas base (capítulo 8).
*   **Galería**: plantillas listas para empezar nuevos proyectos rápidamente (capítulo 10).
*   **Planificador**: lista de tareas del proyecto (capítulo 3).
*   **Gantt**: una línea de tiempo con dependencias e hitos (capítulo 4).
*   **Kanban**: tarjetas que se mueven entre columnas (capítulo 3).
*   **Calendario**: una vista de calendario de tus tareas y eventos (capítulo 7).
*   **Recursos**: cargas de trabajo y asignación de personas (capítulo 9).
*   **Registro de tiempo**: temporizador y registro manual del tiempo trabajado (capítulo 20).
*   **Mensajes**: las conversaciones compartidas del proyecto (capítulo 19).
*   **Notas**: documentos Markdown compartidos con los miembros del proyecto (capítulo 5).
*   **Equipo**: los miembros de tus proyectos y sus roles (capítulo 6).
*   **Contactos**: tu red de otros usuarios de LibrePM (capítulo 6).
*   **Finanzas**: presupuestos, financiación y costes (capítulo 14).
*   **Convocatorias**: convocatorias de financiación y sus obligaciones (capítulo 15).
*   **Partes interesadas**: registro y mapa de partes interesadas (capítulo 15).
*   **Control de cambios**: solicitudes de cambio, ramas y decisiones (capítulo 16).
*   **Cartera**: programas que agrupan varios proyectos (capítulo 17).
*   **Análisis**: gráficos y estadísticas sobre tu productividad (capítulo 11).
*   **Integraciones**: feed de calendario, importación y exportación de datos (capítulo 12).
*   **Conflictos de sincronización**: revisión de posibles conflictos de sincronización (capítulo 21).
*   **Ajustes**: apariencia, seguridad, copias de seguridad y preferencias (capítulo 13).
*   **Guías**: manual de usuario en el idioma de la interfaz.

Todos los elementos están siempre visibles, sea cual sea el perfil de espacio de trabajo elegido. La barra lateral se puede **contraer** haciendo clic en el botón de flecha de la parte inferior: solo quedan los iconos (pasa el ratón por encima de uno para leer su nombre).

> **Última página:** LibrePM recuerda la última página que abriste y la vuelve a mostrar la próxima vez que inicias sesión.

### 2. La barra superior (arriba)
A la izquierda ves el título de la página actual. A la derecha:

*   **Acciones de la página**: botones que cambian según la página (p. ej., «+ Nuevo proyecto», búsquedas, filtros).
*   **Campana de notificaciones**: una insignia roja muestra cuántas notificaciones sin leer tienes (el número se actualiza cada 30 segundos). Haz clic en la campana para ver las notificaciones **sin leer**, cada una con su motivo, una frase que dice quién hizo qué, y la fecha y la hora:
    *   **Mención**: alguien te nombró con **@** y tu nombre de usuario en una nota, un comentario de tarea o una página wiki.
    *   **Asignación**, **Recordatorio**, **Archivo nuevo**, **Comentario nuevo**, **Revisiones y aprobaciones**, **Contactos**: los demás avisos del trabajo en equipo.
    *   **Elemento seguido**: otra persona modificó una tarea, una página wiki, un documento, un presupuesto o una convocatoria que sigues.
    *   **Eres responsable**: el gasto de un proyecto del que eres responsable ha alcanzado el umbral de aviso del presupuesto, o todo lo previsto.
    *   **Abrir** te lleva a aquello de lo que habla la notificación, en su proyecto (para archivos: **Abrir archivos**). **Marcar como leída** y **Marcar todas como leídas** la quitan de la lista; **Todas las notificaciones** abre el centro de notificaciones.
*   **Centro de notificaciones**: reúne todas tus notificaciones, también las leídas, de la más reciente a la más antigua. Puedes filtrarlas por **motivo**, por **proyecto** y **solo sin leer**, volver a marcarlas como no leídas o eliminarlas (con confirmación). No aparecen las notificaciones de proyectos que ya no puedes leer.
*   **Seguir**: el botón con el ojo en tareas, páginas wiki, documentos, presupuestos y convocatorias. Quien sigue un elemento recibe una notificación cuando otras personas lo modifican, mientras pueda leerlo; el número al lado indica cuántas personas lo siguen.
*   **Mencionar**: en los editores de notas y de la wiki abre la lista de personas del proyecto y añade **@nombredeusuario** al texto. Al guardar, solo las personas nombradas por primera vez que pueden leer ese texto reciben la notificación.
*   **Panel ▸ / Panel ◂**: muestra u oculta el panel de información de la derecha.
*   **Menú del perfil**: tus iniciales en un círculo. Haz clic para abrir un menú con:
    *   Tu nombre y nombre de usuario en la parte superior.
    *   **Ajustes**: abre la página Ajustes.
    *   **Información de LibrePM**: una ventana emergente con la versión, el sitio web, el copyright, la licencia y el botón **«Donaciones»**.
    *   **Abrir carpeta de datos**: muestra, en un aviso, la ruta de la carpeta donde LibrePM guarda tus datos.
    *   **Exportar datos (JSON)**: exporta rápidamente todos los proyectos del perfil a un archivo JSON, como **«Exportar JSON»** en Integraciones (capítulo 12). Para una copia de seguridad completa de la base de datos, usa Ajustes (capítulo 13).
    *   **Cambiar de perfil**: vuelve a la pantalla de selección de perfil (con confirmación).
    *   **Salir**: cierra la sesión (con confirmación) y desactiva el inicio de sesión automático.

### 3. El espacio de trabajo (en el centro)
El área principal muestra la página seleccionada, como las tarjetas de proyecto o la lista del Planificador.

### 4. El panel derecho (lado derecho)
**Apoya LibrePM** permanece en la parte superior del panel derecho y abre la ventana interna de apoyo. La información de contexto se desplaza por debajo del botón sin taparlo. Cuando el panel está oculto, el comando sigue disponible en la parte inferior de la barra lateral izquierda.

En el lado derecho de la pantalla hay un **panel de información** que se adapta a la página en la que estás. Puede mostrar detalles del elemento seleccionado, estadísticas y consejos. Abajo indica si la base de datos, el servicio y la red están disponibles. En una ventana estrecha empieza cerrado y se abre sobre la página.

Puedes mostrarlo u ocultarlo en cualquier momento con el botón **«Panel»** de la barra superior, o cerrarlo con **Esc**.

---

## Paleta de comandos

LibrePM tiene una **paleta de comandos**: una barra de búsqueda rápida para moverte y encontrar cosas al instante.

### Cómo abrirla:
Pulsa **Ctrl+K** (o **Cmd+K** en Mac). Pulsa de nuevo **Ctrl+K** o **Esc** para cerrarla.

### Qué puedes hacer:
*   **Con el campo vacío** ves las **Acciones** (**Nuevo proyecto**, **Nueva reunión** en el proyecto activo, **Registrar tiempo**, **Exportar los datos**), los elementos **Recientes** abiertos desde la paleta e **Ir a…** para cada página que tienes, incluida **Notificaciones** (las páginas de los módulos desactivados no aparecen).
*   **Al escribir** filtras acciones y páginas; la primera acción pasa a ser **Crear la tarea «texto»**: con **Intro** la tarea se crea en el proyecto activo y se abre en el Planner. A partir de 2 caracteres LibrePM busca también en **tareas, notas, páginas wiki, documentos, reuniones, convocatorias y partes interesadas**, solo donde tu rol puede leerlos; elige un resultado para abrirlo en su proyecto.
*   Cuando la búsqueda encuentra tareas, las tres primeras aparecen también entre las acciones como **Asignarme: …**: elígela para tomar la tarea (si tu rol puede modificarla).
*   Usa las **flechas** para moverte por la lista e **Intro** para elegir; **Tab** pasa del campo a la lista de resultados y vuelta, **Esc** cierra y devuelve el foco adonde estaba.

---

## Atajos de teclado

| Atajo | Qué hace |
|----------|--------------|
| **Ctrl+K** | Abre o cierra la paleta de comandos |
| **Ctrl+N** | Va al **Planificador** |
| **Ctrl+Shift+N** | Va a **Notas** |
| **Ctrl+L** | Bloquea la sesión: vuelve directamente a la selección de perfil (sin confirmación) y desactiva el inicio de sesión automático |
| **Esc** | Cierra el panel derecho, la paleta de comandos o el cuadro de diálogo abierto |

En Mac usa **Cmd** en lugar de **Ctrl**.

---

## Paso 4: Claro y oscuro (temas)

LibrePM admite dos temas visuales:
*   **Claro**: limpio y luminoso, ideal para trabajar de día.
*   **Oscuro**: descansa la vista, perfecto para sesiones nocturnas (es el tema predeterminado).

Puedes cambiar de tema en **Ajustes** → **Apariencia** → **Tema**. La vista previa es inmediata; recuerda guardar (capítulo 13).

---

## Paso 5: Tu idioma

LibrePM está disponible en italiano, inglés, alemán, español, francés, neerlandés, polaco y portugués. Elige el idioma en **Ajustes** → **Apariencia** → **Idioma**; en la pantalla de inicio, usa el botón del idioma de la esquina superior derecha.

> **Nota:** en la página **Guías** puedes elegir el idioma del manual con un selector propio, independientemente del idioma de la interfaz.

---

## Apoyar LibrePM

La primera vez que abres la app tras iniciar sesión en cada mes natural, se muestra una invitación a apoyar el proyecto. Esto también se aplica al inicio de sesión automático y es independiente para cada perfil de este dispositivo. Cierra la invitación con **Seguir trabajando**, el botón de cierre, **Esc** o un clic fuera de la ventana. No hay ningún ajuste para desactivar las futuras invitaciones mensuales.

El botón **Apoya LibrePM** de la barra lateral abre la ventana en cualquier momento, también con la navegación contraída. El capítulo 13 describe los importes y el método de pago. Las aportaciones son voluntarias y se confirman en PayPal; la app no inicia pagos automáticos.

## Capítulo siguiente

Consulta el capítulo 2: **Proyectos**.
