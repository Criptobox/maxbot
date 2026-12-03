# MaxBot Ads

App Android (Kotlin + Jetpack Compose) para vender los productos de
**TiendaMax.org** en La Habana con textos de venta que venden una
solución, no el producto: primero el problema o beneficio que resuelve
(luz en los apagones, electricidad propia, conservar la comida…),
las especificaciones después como apoyo.

## Qué hace

- Baja el **catálogo vivo** de `tiendamax.org/productos-lite.json`
  (solo productos con stock real) y lo guarda en caché para usarlo
  sin conexión. La tasa CUP se sincroniza sola desde
  `tiendamax.org/config.json`.
- Genera el paquete completo de venta para cada producto con Gemini
  (Firebase AI): **Feed / Grupos de Facebook, Marketplace, Estado de
  WhatsApp, Exterior / Regalos, Guion Reels 15 s y Revolico**
  (título + descripción de menos de 1.000 caracteres, lista para
  pegar en revolico.com), más respuestas rápidas para Messenger.
- Si la IA no está disponible (Firebase sin configurar), el botón
  **Vender** sigue funcionando: el texto se arma en el teléfono con
  plantillas y avisa «Sin conexión a la IA: texto armado en el
  teléfono».
- Campañas con llamada del agente, clientes (leads) guardados en el
  teléfono (Room) y collage de hasta 4 productos para Facebook.

Reglas fijas de la app:

- **Precios solo en USD** en toda la app. Para pagar en MN, el
  cliente escribe por WhatsApp (`https://wa.me/5354320170`).
- **Nunca se muestran comisiones** en pantalla.

## Compilar

Requisitos: Android Studio y JDK 17.

```bash
./gradlew assembleDebug          # debug, sin firma release
./gradlew testDebugUnitTest      # tests unitarios
```

La versión release usa la keystore fija del repo con estas variables
de entorno (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`):

```bash
APP_VERSION_CODE=10 APP_VERSION_NAME=1.9 ./gradlew assembleRelease
```

## Publicación automática (CI)

Al hacer push a `main`, el workflow `.github/workflows/build-apk.yml`
compila el APK release, lo firma siempre con la misma keystore
(secreto `KEYSTORE_PASSPHRASE`) y publica el release en GitHub.
La versión sale del número de corrida: `versionCode = 1 + nº de
corrida`, `versionName = 1.<nº de corrida>`, tag `v1.<nº de corrida>`
(la v1.9 es la corrida 9).

## Firebase (opcional)

`app/google-services.json` **no** está en el repo y no debe
commitearse (está en `.gitignore`). En CI se restaura desde el
secreto `GOOGLE_SERVICES_JSON_BASE64`; sin él la app compila igual
y funciona con el generador local. La clave de ese archivo debe
estar restringida a la app en Google Cloud / Firebase.

## Estructura

- `app/src/main/java/com/example/ui/` — ViewModel y pantallas
  (Compose). `MarketingViewModel` genera los textos; el generador
  local sin IA es `buildLocalPostDraft`.
- `app/src/main/java/com/example/data/` — catálogo remoto
  (`TiendaMaxCatalogService`), IA (`MarketingAiService`), modelos
  (`CampaignModels`: `ScheduledPost.formattedCopyFor` arma el texto
  de cada canal, incluido Revolico) y base local (Room).
- `app/src/main/java/com/example/automation/` — compartir en
  Facebook/WhatsApp, campañas programadas y actualización de la app.
- `app/src/main/java/com/example/data/model/CampaignModels.kt` —
  `PostFormat` define los canales; añadir uno nuevo es añadir la
  variante, su rama en `formattedCopyFor` y su etiqueta en las
  pantallas de vista previa y llamada.

> Nota: el paquete de código sigue siendo `com.example` por historia
> del proyecto (nació en AI Studio). El `applicationId` instalado es
> `com.aistudio.maxbotads.rtvxkp` y no debe cambiarse: cambiarlo
> rompería las actualizaciones en los teléfonos que ya tienen la app.
