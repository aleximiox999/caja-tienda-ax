# AMPHX Pendientes 1.7 — NOTAS

- Quinta pestaña NOTAS en el widget, sin alterar las cuatro listas de tareas.
- Botón + para crear, toque sobre una nota para editar, doble toque en NOTAS para dictar.
- Control de vista lista continua / pósits, y acceso a pantalla completa desde el título del widget o la aplicación.
- Título, contenido multilínea, doce colores y color personalizado. Los cambios se escriben primero en almacenamiento local por cuenta; textos y colores se sincronizan con `amp_notas` (tipo nota), conservando la propiedad y políticas de administrador.
- Las notas generales existentes de la web se mantienen; la app no modifica tareas, compras ni los subelementos existentes al editar una nota. La eliminación explícita requiere confirmación.
- La columna `color_argb` es una ampliación aditiva de la tabla existente, documentada en `notes-color-migration.sql`. Las notas antiguas mantienen su contenido y reciben el amarillo claro predeterminado.
- Antes de desinstalar una APK previa, confirmar que todas sus listas y cambios se hayan sincronizado. La instalación como actualización depende de que la firma sea la misma.

Pruebas funcionales en dispositivo: crear nota sin conexión, reconectar, conservar título/cuerpo y color; cambiar a vista pósits y regresar a lista; editar color y verificar en otra instancia con la misma sesión; comprobar que las cuatro pestañas originales conservan sus tareas, alarmas y dictado.
