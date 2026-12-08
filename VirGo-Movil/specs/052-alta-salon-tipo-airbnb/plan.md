# Plan — 052 Alta y edición de salón tipo Airbnb

| Decisión | Detalle |
|---|---|
| D-01 Pasos | `VenueStep` pasa a 9 pasos (`TYPE, LOCATION, ADDRESS, PHOTOS, BASICS, AMENITIES, TEXT, PRICE, REVIEW`) con validación por paso usando `VenueDraftValidator`. |
| D-02 Guardado | El salón se crea con `POST` al salir de «Precio» (el backend exige capacidad y precio); las fotos subidas antes se ligan con `PATCH photos` y el punto con `PATCH location` en el mismo guardado. |
| D-03 Zona | Centros fijos de las 8 zonas en el dominio; `nearestZone(point)` con Haversine. «Cambiar» abre la lista. |
| D-04 Dirección del punto | `AddressLookup.reverse(point)` con `Geocoder.getFromLocation`; mismo tiempo límite y manejo de fallas que la búsqueda. |
| D-05 Fotos | `VenueWizardViewModel` sube con `VenueMediaRepository.upload` y guarda las URLs en el estado (sobreviven a rotación). |
| D-06 Edición | Modo `EDIT` en el mismo ViewModel: lista de secciones; cada sección guarda con `PATCH` y regresa. |
| D-07 UI | Componentes nuevos: barra inferior del asistente, barra de progreso, tarjeta seleccionable con ícono y contador `− N +`. |
