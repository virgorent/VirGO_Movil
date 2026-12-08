# Plan — 053 Teclado, chat de IA, confirmación de pago y zonas

| Spec | [spec.md](spec.md) |
|---|---|

1. **Teclado global.** En `RoleWorkspace`, aplicar `consumeWindowInsets(padding)` + `imePadding()` al contenido y ocultar `DemoBottomNavigation` cuando `WindowInsets.isImeVisible`. Revisar `VirGoTextField` para que use `BringIntoViewRequester` al enfocarse. `keyboardOptions`/`keyboardActions` con `ImeAction.Next`/`Done` y `LocalFocusManager` en los formularios. Cerrar teclado al tocar fuera con `pointerInput` + `focusManager.clearFocus()`.
2. **Chat.** `AssistantContent` pasa a `Column` con `LazyColumn(weight 1f)` + `InputRow` fijo abajo. `LaunchedEffect(messages.size, sending)` hace `animateScrollToItem` al último mensaje.
3. **Pago (app).** `BookingRepository.updateStatus(id, status)` contra `PATCH /bookings/{id}/status`. 404/501 se mapea a `UNAVAILABLE` («llega pronto»). Botones en `CalendarDayDetail` con diálogo de confirmación. Pasos de estado en `BookingReceipt`. `PullToRefreshBox` en «Mis reservaciones» y comprobante.
4. **Pago (backend).** Mandar a Gafas el contrato de §4. Yo puedo abrir el PR en `VirGO_Backend` con rama propia si me lo pides; no lo fusiono ni lo despliego.
5. **Zonas.** Quitar la tarjeta de zona de `AddressStep` y la zona de la lista de edición; `zoneFor` se sigue aplicando al mover el pin. Renombrar textos del filtro y la tarjeta del cliente.
6. **Pruebas.** Unitarias del ViewModel del asistente (scroll al último), del estado de reservación (confirmar, cancelar, no disponible), de zona automática, y pruebas de UI con teclado simulado donde Robolectric lo permita. Al final, prueba en emulador con tu permiso.
