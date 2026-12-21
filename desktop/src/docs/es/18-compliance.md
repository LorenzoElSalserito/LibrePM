# Capítulo 18: Privacidad y control de datos

LibrePM guarda los datos en una base de datos local o en una base de datos compartida configurada por un administrador. Este capítulo describe los controles de datos personales disponibles y sus límites.

---

## Tus datos (Ajustes)

Ve a **Ajustes** y desplázate hasta la tarjeta **«Tus datos»** al final de la página. Encontrarás dos botones:

*   **«Exportar mis datos»**: registra una solicitud de exportación de tus datos personales. Verás el mensaje *«Exportación de datos solicitada»*.
*   **«Solicitar la eliminación de datos»**: tras una confirmación (*«¿Seguro que quieres solicitar la eliminación de tus datos? Esta acción no se puede deshacer.»*) registra una solicitud de eliminación. Verás el mensaje *«Solicitud de eliminación enviada»*.

> **Importante:** estos botones **registran una solicitud** (en estado «pendiente») que después debe atender quien administra la instalación: no generan ningún archivo ni eliminan nada de inmediato. Para obtener enseguida una copia de tus datos, usa en su lugar la exportación de la base de datos descrita en los capítulos 5, 12 y 13.

---

## Categorías de datos y conservación

La base de datos de LibrePM ya contiene cinco categorías de datos predefinidas, cada una con un nivel de sensibilidad y un periodo de conservación sugerido:

| Categoría | Sensibilidad | Conservación sugerida |
|----------|-------------|---------------------|
| Datos personales | Sensible | 3 años |
| Datos financieros | Restringida | 10 años |
| Datos del proyecto | Normal | sin caducidad |
| Evidencias | Sensible | 10 años |
| Registros de auditoría | Normal | 2 años |

> **Nota:** las categorías y las políticas de conservación son configuración del backend: por ahora no se ven ni se pueden editar en la interfaz, y LibrePM no elimina datos automáticamente cuando vencen estos periodos.

---

## Accesibilidad

Algunas medidas ya presentes en la interfaz:
*   **Movimiento reducido**: si has activado el movimiento reducido en tu sistema operativo (`prefers-reduced-motion`), LibrePM reduce al mínimo las animaciones y transiciones.
*   **Navegación lateral accesible**: los elementos de la barra lateral son botones etiquetados a los que se llega con la tecla Tab; la página activa también se anuncia a los lectores de pantalla. Cuando la barra lateral está contraída, el nombre de la página aparece como información emergente al pasar el ratón.
*   **Atajos de teclado**: la paleta de comandos (**Ctrl+K**) y los demás atajos descritos en el capítulo 1 te permiten moverte sin ratón.
*   **Tema claro y oscuro**: elige el que te resulte más legible en **Ajustes** (capítulo 13).

---

## Capítulo siguiente

Consulta el capítulo 19: **Mensajes del proyecto**.
