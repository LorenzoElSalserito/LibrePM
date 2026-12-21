# Capítulo 14: Finanzas del proyecto

La página **Finanzas** planifica lo que gastará un proyecto, registra lo que gasta y muestra cómo va: presupuestos con sus versiones, financiación, costes, tarifas por hora y análisis.

---

## ¿En qué proyecto estás trabajando?

La página **Finanzas** no tiene un selector propio: siempre muestra el **proyecto activo**, es decir, el elegido con el selector de proyecto del Planificador, Kanban, Gantt o Acta de constitución, o abriendo un proyecto desde la página **Proyectos**. Al arrancar, el proyecto activo es el primero de la lista.

Si no hay ningún proyecto, la página muestra el mensaje *«Selecciona un proyecto»*.

Arriba encontrarás cinco pestañas: **Presupuesto**, **Financiación**, **Costes**, **Tarifas** y **Análisis**.

Quien ve el proyecto lee todas las pestañas. Para cambiar presupuestos, financiación y tarifas hace falta el permiso de editar presupuestos; para registrar costes, el de gestionar costes (roles y permisos en el capítulo 6). Sin ellos no se puede cambiar nada y los botones no aparecen.

---

## Pestaña Presupuesto

### Estados de un presupuesto
Un presupuesto pasa por tres estados, que se muestran junto a su nombre y en la lista **Presupuesto**:

| Estado | Qué significa |
|--------|---------------|
| **Borrador** | Todo puede cambiar: nombre, partidas, cantidades e importes. Un borrador se puede eliminar. |
| **Aprobado** | El presupuesto en vigor. Los importes previstos están bloqueados; comprometido y previsión siguen cambiando, y los costes se registran en sus partidas. Un proyecto tiene un solo presupuesto aprobado a la vez. |
| **Sustituido** | Una versión anterior, sustituida por una revisión. Sigue siendo legible y ya no cambia. |

Una nota breve bajo el nombre indica lo que permite el presupuesto seleccionado.

### Crear un presupuesto
1. Haz clic en **«Nuevo presupuesto»**.
2. LibrePM crea un borrador llamado «Presupuesto» y lo selecciona. Haz clic en el nombre para cambiarlo.

La lista **Presupuesto** muestra todos los presupuestos del proyecto como *nombre · versión · estado*. Elige uno para ver sus cifras y partidas.

### El resumen
Encima de las partidas, cuatro cifras resumen el presupuesto seleccionado:

*   **Previsto**: la suma de los importes previstos.
*   **Comprometido**: lo que ya está comprometido (pedidos, contratos).
*   **Gastado**: los costes registrados en sus partidas.
*   **Disponible**: previsto menos gastado menos comprometido. Se vuelve rojo cuando baja de cero.

### Umbral de aviso
Debajo del resumen, **Umbral de aviso (%)** fija cuándo avisar a la persona responsable del proyecto: 80 % salvo que elijas otro número entero del 1 al 100. Cuando los costes registrados en el presupuesto alcanzan esa parte de lo previsto, y de nuevo al 100 %, el propietario del proyecto recibe una notificación con el motivo **Eres responsable**, una vez por cada uno; si el gasto vuelve a bajar, el aviso queda listo otra vez. El umbral se puede cambiar en cualquier presupuesto que no haya sido sustituido, se conserva en las revisiones y viaja con la exportación. Solo los roles que pueden modificar el presupuesto lo guardan; la notificación se puede desactivar en las preferencias de notificaciones.

### Partidas del presupuesto
En un borrador, haz clic en **«Añadir partida»** para insertar una fila «Nueva partida presupuestaria» en la categoría **Varios**. Las celdas se editan directamente:

| Columna | Qué contiene |
|---------|--------------|
| **Nombre** | El nombre de la partida |
| **Categoría** | Personal, Proveedores, Software, Viajes, Eventos, Equipamiento, Costes generales, Varios |
| **Cantidad** y **Coste unitario** | Opcionales: por ejemplo, 12 días a 50,00. Si están los dos, el importe previsto es su producto y no se escribe a mano. |
| **Previsto** | El importe presupuestado |
| **Comprometido** | El importe ya comprometido |
| **Real** | La suma de los costes registrados en la pestaña **Costes**, solo lectura |
| **Previsión** | Tu estimación al finalizar |

Los textos y los importes se guardan al salir de la celda; la categoría, en cuanto la eliges. El **icono de papelera** al final de la fila pide confirmación (*«¿Eliminar esta partida?»*): la partida se elimina con los costes registrados en ella. La fila **Total** suma las columnas de importes.

### Aprobar un presupuesto
En un borrador, haz clic en **«Aprobar»** y confirma. El presupuesto entra en vigor y sus importes previstos se bloquean. Si ya hay otro presupuesto en vigor, LibrePM lo rechaza: en ese caso, cambia el presupuesto en vigor con una revisión.

### Revisar el presupuesto en vigor
Para cambiar el plan de un presupuesto aprobado:

1. Selecciónalo y haz clic en **«Nueva revisión»**. LibrePM crea un borrador con el número de versión siguiente y una copia de cada partida, sin costes.
2. Cambia el plan de la revisión: importes, cantidades, partidas nuevas. Las partidas copiadas del presupuesto en vigor no se pueden eliminar si tienen costes o financiación registrados: pon su importe previsto a cero.
3. Haz clic en **«Aprobar»**. La revisión entra en vigor, la versión anterior pasa a **Sustituido** y los costes registrados en ella pasan a las partidas correspondientes de la revisión.

Cada presupuesto en vigor admite una sola revisión abierta a la vez. Si, con la revisión abierta, se registra un coste en una partida del presupuesto en vigor que la revisión ya no tiene, la aprobación se rechaza: mueve antes ese coste a otra partida.

### Historial
**«Historial»** abre el registro de lo que ha cambiado en el presupuesto seleccionado y en las versiones que revisa, de lo más reciente a lo más antiguo: partidas añadidas y eliminadas, cada valor modificado (de qué a qué), aprobaciones y sustituciones, con fecha, versión y autor.

### Eliminar un presupuesto
**«Eliminar presupuesto»** solo aparece en los borradores. Pide confirmación y elimina el borrador con sus partidas.

---

## Pestaña Financiación

Haz clic en **«Añadir fuente de financiación»** para crear una fila «Nueva fuente de financiación» de tipo **Interno**. Aquí también cada celda se edita en el sitio:

| Columna | Qué contiene |
|--------|---------------|
| **Nombre** | El nombre de la fuente |
| **Tipo** | Interno, Subvención, Patrocinador, Donación, Cofinanciación |
| **Importe total** | El importe puesto a disposición |
| **Moneda** | Código de moneda (EUR de forma predeterminada) |
| **Estado** | Activo, Pendiente, Agotado, Cancelado |
| **Nombre de contacto** / **Correo electrónico de contacto** | Tu contacto en la entidad financiadora |
| **Restringido** | Márcalo si los fondos tienen una restricción de uso |

Al marcar **Restringido**, aparece debajo de la fila un campo *«Descripción de la restricción...»* (con un icono de candado) para describir la restricción.

El **icono de papelera** pide confirmación (*«¿Eliminar esta fuente de financiación?»*). Si no hay fuentes verás *«No hay fuentes de financiación»*. Las fuentes canceladas no cuentan para la cobertura.

---

## Pestaña Costes

La pestaña **Costes** es el registro de los gastos uno a uno.

1. En **Registrar un coste** elige la **Partida presupuestaria**, la **Fecha** (hoy por defecto), el **Importe** y una **Descripción**.
2. Haz clic en **«Registrar»**: el coste aparece en la lista y se suma al importe real de la partida.

Solo se ofrecen las partidas de los borradores y del presupuesto en vigor: las versiones sustituidas no reciben costes nuevos. El coste toma la moneda de su partida.

*   El **lápiz** abre el coste en el sitio: corrige el importe, la fecha, la descripción o muévelo a otra partida; los importes reales de ambas partidas se actualizan. Haz clic en **«Guardar cambios»** (o **«Cancelar»**).
*   La **papelera** pide confirmación (*«¿Eliminar este coste?»*) y resta el importe del real de su partida.

Los costes necesitan una partida: si el proyecto no tiene ninguna, la pestaña invita a añadir una primero en la pestaña **Presupuesto**.

---

## Pestaña Tarifas

Las tarifas por hora convierten en coste el tiempo registrado en el proyecto (capítulo 3 y página **Registro de tiempo**).

1. En **Añadir una tarifa** elige en **Se aplica a**: **Todo el proyecto**, o una persona entre el propietario y los miembros.
2. Indica la **Tarifa por hora**, **Válida desde** y, si la tarifa termina, **Válida hasta**. Deja vacío el último día para una tarifa todavía en uso.
3. Haz clic en **«Añadir»**.

Cada hora registrada se valora a la tarifa de la persona ese día; si no tiene, a la del proyecto. Los periodos de una misma tarifa no pueden solaparse: cierra la antigua (indicando su último día) antes de añadir la siguiente. El **lápiz** cambia una tarifa y la **papelera** la elimina tras una confirmación.

---

## Pestaña Análisis

Si el proyecto todavía no tiene presupuesto, la pestaña muestra *«Crea un presupuesto para ver los análisis»* y solo el informe por periodo.

En caso contrario, los análisis se basan en el presupuesto en vigor; si no lo hay, en el borrador con la versión más alta. Encontrarás:

*   **Las cifras del presupuesto**: previsto, comprometido, gastado, disponible y previsión, con la barra **Ritmo de gasto** (gastado sobre previsto: verde por debajo del umbral de aviso, amarillo desde el umbral, rojo desde el 100 %).
*   **Coste del tiempo registrado**: las horas registradas, su coste a las tarifas del proyecto y lo que el presupuesto prevé para personal. Las horas sin tarifa se cuentan aparte, con el recordatorio de añadir una en **Tarifas**.
*   **Cobertura de financiación**: la financiación del proyecto, qué parte del total previsto cubre y la **Brecha** en rojo cuando falta algo.
*   **Real por categoría**: los costes agrupados por categoría.
*   **Costes por periodo**: elige **Desde** y **Hasta** (por defecto el año en curso; como máximo cinco años) y haz clic en **«Mostrar»**. La tabla recoge, mes a mes, los costes por categoría, el coste del tiempo registrado y el total, con los totales del periodo al final.

---

## Exportación e importación

El archivo de **«Exportar JSON»** (capítulo 12) incluye los presupuestos con sus versiones y partidas, los costes, la financiación y las tarifas por hora del proyecto. Las tarifas de personas concretas no se exportan, porque esas personas podrían no existir donde se importe el archivo.

---

## Primeros pasos

1. Elige el proyecto activo (por ejemplo, con el selector del Planificador).
2. Ve a la página **Finanzas** → pestaña **Presupuesto** → **«Nuevo presupuesto»**.
3. Añade partidas con **«Añadir partida»** y rellena los importes previstos, o la cantidad y el coste unitario.
4. Haz clic en **«Aprobar»** cuando el plan esté acordado.
5. En la pestaña **Financiación**, registra quién financia el proyecto; en la pestaña **Tarifas**, fija la tarifa por hora.
6. A medida que gastas, registra cada gasto en la pestaña **Costes** y actualiza las columnas **Comprometido** y **Previsión**.
7. Cuando el plan tenga que cambiar, crea una **revisión** y apruébala.
8. Consulta la pestaña **Análisis** para ver el ritmo de gasto, el coste del tiempo registrado, la cobertura y los costes de un periodo.

---

## Capítulo siguiente

Consulta el capítulo 15: **Convocatorias y partes interesadas**.
