# Stickers con Audio

**Crea stickers que hablan** — Aplicación Android desarrollada en **Kotlin + Jetpack Compose** por **LM Produce** (`com.lmproduce.stickersaudio`, versión `1.0`).

---

## Cómo funciona el sistema «Sticker + Audio Emparejado»

WhatsApp **no permite incrustar sonido dentro de un archivo de sticker**: el formato oficial de stickers de WhatsApp es únicamente una imagen estática **WebP de 512×512 píxeles** con fondo transparente.

Por esa razón, **Stickers con Audio** nunca promete audio interno dentro del WebP, sino un flujo transparente y honesto:

1. **Emparejamiento local:** Cada sticker que creas (`512×512.webp`) queda guardado en la base de datos local junto a su clip de audio asociado (`.m4a`).
2. **Compartir con audio en 2 toques:** Al compartir un sticker con audio desde la app, primero envías el sticker a WhatsApp y enseguida envías su audio como mensaje/nota de voz justo debajo.
3. **Packs oficiales de WhatsApp:** Tus packs (de **3 a 30 stickers**, icono **96×96 PNG** y stickers **WebP 512×512**) se importan directamente a WhatsApp mediante el sistema oficial de `ContentProvider` (`StickerContentProvider`) e `Intent` `com.whatsapp.intent.action.ENABLE_STICKER_PACK`.

Todo se guarda localmente en el teléfono (Room + DataStore + almacenamiento interno), sin servidores externos ni conexión obligatoria a internet.

---

## Las 8 pantallas de la aplicación

1. **Bienvenida:** Presenta el icono de la carita riéndose con las ondas verdes de sonido, el nombre **Stickers con Audio** y el lema *«Crea stickers que hablan»* (~1 s sin bloquear mientras precarga los packs).
2. **Inicio:** Botón principal **+ CREAR STICKER**, galería **Mis stickers** con bocinita verde en los stickers que tienen audio, y barra de navegación fija (*Inicio · Crear · Mis Packs · Ajustes*).
3. **Elige tu foto:** Permite **Tomar foto** (cámara con permiso bajo demanda) o abrir **Galería** (Android Photo Picker sin permisos amplios), muestra fotos **Recientes** y el consejo *«Las fotos con caras salen mejor.»*
4. **Editor de sticker:** Lienzo sobre damero transparente con borde blanco grueso de sticker. Incluye **Recortar** (Libre, Cuadrada, Círculo, Corazón + zoom/arrastre), **Texto** (fuentes y colores de sticker), **Fondo** (recorte manual asistido + goma con el dedo) y **Brillo/Contraste**, generando WebP 512×512.
5. **El audio de tu sticker:** Vista previa del sticker arriba y grabadora `MediaRecorder` abajo con botón rojo grande, onda verde en vivo, contador configurable (por defecto 10 s), botones **Escuchar**, **Borrar** y **Usar un audio de mi teléfono** (selector SAF con recorte automático al máximo configurado).
6. **Mi Pack:** Gestión de packs (crear, renombrar, borrar, añadir/quitar stickers entre 3 y 30). Cada sticker con audio muestra su bocinita verde y se reproduce al tocarlo. Botones **Añadir a WhatsApp** y **Compartir pack**.
7. **Compartir con audio:** Flujo guiado en 2 toques (Toque 1: enviar sticker a WhatsApp; Toque 2: enviar audio como voz) con escucha previa.
8. **Ajustes:** Calidad máxima de sticker, Guardar copia en la galería, Sonido al compartir, Duración máxima del audio (5–30 s), Copia de seguridad de mis packs (exportar/importar `.zip`), Borrar caché y Acerca de.

---

## Compilación y pruebas

Requisitos: **JDK 17** y Android SDK instalado.

```bash
# Generar debug.keystore si aún no existe tras clonar
base64 -d debug.keystore.base64 > debug.keystore

# Compilar APK de depuración
./gradlew assembleDebug

# Ejecutar pruebas unitarias y Robolectric
./gradlew testDebugUnitTest
```

El proyecto incluye el workflow de GitHub Actions en `.github/workflows/android-ci.yml` que prepara `debug.keystore` automáticamente, ejecuta `assembleDebug` y `testDebugUnitTest`, y sube el APK resultante como artefacto.
