# Plan — 065

| Capa | Cambio |
|---|---|
| Dominio y red | Sin cambios: `ReviewsRepository.venueReviews` y `GET /venues/{venueId}/reviews` ya existen. |
| ViewModel | `VenueDetailViewModel` recibe `ReviewsRepository` y, después de cargar el salón, pide sus reseñas; el estado guarda `reviews` y `reviewsFailed`. |
| UI | `VenueDetailLoaded` muestra `ReviewsSection` después de `VenueDetailBody`. `ReviewsSection` agrega la respuesta del dueño y un aviso de error. |
| Pruebas | `VenueDetailViewModelTest` (carga y falla) y `VenueDetailScreenTest` (sección con respuesta y vacía). |
