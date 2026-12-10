# Plan — 064

| Capa | Cambio |
|---|---|
| Dominio | `EventsRepository.delete`, `ProvidersRepository.deleteGig`, `ReviewsRepository.update` y `delete`; `Review.mine`. |
| Red | `DELETE /events/{id}`, `DELETE /providers/me/gigs/{id}`, `PATCH` y `DELETE /reviews/{id}`; `ReviewDto.mine`. |
| Datos | Implementaciones con `toUnit()` compartido; fakes de prueba. |
| UI | `ConfirmDeleteDialog` compartido; botones en `EventFormScreen`, `ProviderAgendaScreen` y `ReviewForm`. |
