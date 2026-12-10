# Plan — 062

1. `ChatRequests` (singleton) lleva la petición del detalle a `MessagesViewModel`, que abre un `NewConversation` fijo con el destino.
2. `Conversation` agrega `target` y `otherUserId`; `MessagesUiState` agrega `isProvider`; el proveedor cuenta como anfitrión.
3. `ProvidersRepository.unpublish()` (`PATCH /providers/me {status:"draft"}`) y `ProviderProfileViewModel.pause()`.
4. Arreglos puntuales: `distinct()` en la galería, texto del formulario, alias `providerRequest`, fecha de la agenda.
