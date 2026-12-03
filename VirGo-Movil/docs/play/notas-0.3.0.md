# Notas de la versión 0.3.0 (3)

| Campo | Valor |
|---|---|
| Versión | `0.3.0`, `versionCode` 3 |
| Anterior en Play | `0.2.0` (2). Antes de subir, confirma en Play Console que ningún bundle usó ya el 3; si sí, sube el número aquí y en `app/build.gradle.kts` |
| Incluye | #54, #62, #61, #63, #64 y #68 fusionados en `develop` (#68 reabre #65, que se había fusionado por error en `feat/mvp-tres-roles`) |
| Pista | Prueba cerrada |

## Texto para Play Console (es-419, máximo 500 caracteres)

Copiar tal cual en **Notas de la versión**, dentro de `<es-419>`:

```text
Novedades de VirGo:
• Tres tipos de cuenta: cliente, dueño de salón y proveedor.
• Dueños: registra tu salón con fotos y ubicación, y responde cotizaciones.
• Proveedores: publica tu perfil, tu galería y tus paquetes.
• Mensajes con salones y proveedores.
• Salones cercanos a tu ubicación.
• Verificación de correo y avisos dentro de la app.
• Ayuda y formulario de contacto.
• Puedes eliminar tu cuenta desde Perfil.
Algunas secciones dicen «Próximamente» mientras terminamos su servicio.
```

## Detalle para el equipo

| PR | Qué cambia para quien usa la app |
|---|---|
| #54 | Tres roles (cliente, propietario, proveedor); registro con rol; eliminar cuenta desde Perfil (cierra el bloqueo B5 de `PUBLICAR-PLAY.md`); mensajes; galería del proveedor |
| #62 | El asistente IA muestra un aviso claro cuando el servicio está saturado (503/429) |
| #61 | Los datos visibles se actualizan sin recargar a mano |
| #63 | Salones cercanos con mapa; solo pide ubicación aproximada |
| #64 | Sin cambios visibles: suite de pruebas en dispositivo físico |
| #68 | Verificar correo, avisos, ayuda y contacto, fotos y ubicación del salón, aceptar o rechazar cotización |

## Secciones con «Próximamente»

Esperan su API (ver `docs/contrato-apis-pendientes.md`): presupuesto y pagos del evento, reseñas, favoritos y precios y montajes del salón. Se menciona en la nota para que el revisor de Google no lo tome como función rota.

## Antes de subir

1. Cadena fusionada y `movil-ci` en verde en `develop`.
2. Datos de ejemplo en producción para que el catálogo no salga vacío (responsable: Esaú).
3. Cuenta `revisor.play@virgo.mx` vigente en *Detalles de acceso*.
4. Generar el AAB firmado (sección 5 de `PUBLICAR-PLAY.md`). Lo hace quien custodia la llave; los agentes no firman ni suben.
5. Revisar las declaraciones del panel (sección 8 de `PUBLICAR-PLAY.md`, ya actualizada): la app ahora pide **ubicación aproximada** y sube **fotos**; marcar ambas en *Seguridad de los datos*. La ubicación del cliente solo se usa para buscar cerca y no se guarda; la del salón que registra un dueño sí se guarda como dato del salón.
6. **Prueba real de subida de fotos.** El despliegue `9d92fd8` ya incluye S3 (#77 del backend), pero falta el recorrido completo en un teléfono: un dueño agrega una foto a su salón, la marca como portada y la ve al reabrir; un proveedor hace lo mismo en su galería. Con una cuenta de prueba, no con la del revisor.
7. **Bloqueo: aviso de privacidad desactualizado.** `docs/legal/privacidad/index.md` (23-nov) dice que la app «no solicita permisos de ubicación» y solo lista datos de la cuenta. 0.3.0 pide ubicación aproximada y trata fotos, mensajes, cotizaciones y datos del proveedor. Play compara el aviso con lo declarado, así que hay que actualizarlo antes de subir. Es un texto legal a nombre de KarasuDev: lo redacta o aprueba Karasu. En curso en el PR #67 de móvil.
