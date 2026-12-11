# Kivo Store Next Generation — plan de evolución

Estado: fase 0 completada; fase 1 en integración y validación; fases 2–4 pendientes. Rama de trabajo: `feature/kivo-nextgen-v2`. La rama `main` no se modifica en esta etapa.

## Decisiones que se conservan

- Repositorio y aplicación existentes: `Salvador9797/kivo-store`, paquete Android `app.kivo.market`.
- Mantener la firma de publicación existente; no generar ni sustituir claves.
- Conservar detección de apps instaladas, comprobación de actualizaciones y compatibilidad ABI/SDK, descargas reanudables de Android DownloadManager, verificación de hash/paquete/certificado, cola de confirmaciones, GitHub OAuth, estrellas, reseñas comunitarias, traducciones y juegos itch.io.
- Mantener Anira y Kivo Store en la sección destacada.
- Mantener Android 8 / API 26 como mínimo salvo decisión técnica justificada y aprobación.
- Catálogo combinado GitHub + F-Droid, manteniendo IzzyOnDroid como fuente adicional existente.
- No añadir Aptoide ni eliminar fuentes actuales sin autorización.

## Auditoría inicial (11 dic 2026)

- `main` existe y es la rama por defecto. El árbol de `feature/kivo-nextgen-store` coincide con el árbol de `main`; no contiene una implementación alternativa que podamos integrar sin más.
- Proyecto Android nativo Java con interfaz WebView (HTML/CSS/JS), Gradle y pruebas Node/JSDOM + pruebas Java.
- Versionado leído en `app/build.gradle`: versionName 0.9.17, versionCode 24, applicationId `app.kivo.market`, minSdk 26 y targetSdk 35.
- Catálogos separados en origen: GitHub, F-Droid e IzzyOnDroid. La interfaz ya los mezcla para presentación, pero `merge()` usa identificadores de repositorio como clave; la agrupación de fuentes alternativas por paquete no equivale todavía a un registro canónico global.
- El flujo nativo actual descarga y verifica un único archivo `.apk`; `ApkInspector`, `Downloads`, `RemoteApk` y la selección `bestAsset()` están diseñados alrededor de APK individuales. No se encontró soporte de instalación multi-APK/XAPK/APKS en el flujo inspeccionado.
- La instalación actual delega al instalador del sistema con un URI de contenido. La cola y validaciones existentes deben preservarse y ampliarse, no reemplazarse.
- La interfaz está en `app/src/main/assets/index.html`, `app.js` y `store-cards.css`; `app.js` es fuente canónica sincronizada por `tools/sync_ui.py`.
- Hay pruebas amplias y CI en `.github/workflows/checks.yml`; el workflow compila debug/release y ejecuta pruebas. La inspección remota no equivale a ejecutar esas pruebas.
- La documentación tiene pequeñas inconsistencias de versión: README contiene referencias a 0.9.16 y 0.9.17, mientras `VALIDATION.md` conserva encabezados históricos 0.9.6/0.9.8. Se corregirán al preparar la siguiente versión, no en la fase de arquitectura.

## Fases de implementación

### Fase 1 — Modelo de catálogo unificado
1. Definir identidad canónica por packageName, conservando IDs de origen y repositorio.
2. Representar una aplicación con una o más fuentes/versiones, sin fusionar paquetes que no estén verificados.
3. Resolver conflictos por versión, versionCode, firma, compatibilidad SDK/ABI, frescura y confianza de índice.
4. Mantener procedencia visible y selector de variantes; GitHub, F-Droid e IzzyOnDroid siguen siendo fuentes distinguibles.
5. Pruebas para duplicados, mismo nombre con paquetes distintos, mismo paquete con firmas diferentes, fallos parciales de fuente y catálogos sin conexión.

### Fase 2 — Instalador avanzado
1. Introducir un modelo de artefacto: APK individual, conjunto split, XAPK y APKS.
2. Inspeccionar archivos ZIP de forma segura: límites de tamaño/entradas, rutas normalizadas, rechazo de traversal, duplicados, symlinks, ZIP bombs y archivos truncados.
3. XAPK: localizar base APK, splits y metadatos; validar paquete, versionCode, SDK, ABI y certificados antes de instalar.
4. APKS: interpretar el manifiesto `toc.pb` con compatibilidad Bundletool y seleccionar el conjunto compatible con el dispositivo. No asumir que un APKS es un APK renombrado.
5. Instalar conjuntos mediante `PackageInstaller.Session` multi-package/multi-APK cuando corresponda, manteniendo confirmación explícita del usuario y cola serializada.
6. Aplicar validación consistente a todos los miembros del conjunto; rechazar mezclas de paquetes, versiones o firmantes.
7. Añadir pruebas unitarias con fixtures sintéticos y casos maliciosos; probar finalmente en dispositivo real.

### Fase 3 — Rediseño visual premium
1. Crear sistema de diseño propio Kivo: color, tipografía, superficies, elevación, iconografía, estados y movimiento.
2. Mantener la inspiración de claridad y jerarquía de Google Play sin copiar marca, composición exacta ni assets.
3. Unificar navegación, búsqueda, filtros, tarjetas, ficha, descargas, biblioteca y cuenta.
4. Diseñar estados de carga, vacío, error, sin conexión, app instalada y actualización disponible.
5. Validar accesibilidad, contraste, tamaños 320/360/412/768 px y modo claro/oscuro.
6. Mantener la identidad actual y el icono oficial de Kivo.

### Fase 4 — Integración, QA y publicación
1. Ejecutar todas las suites existentes y nuevas.
2. Compilar debug y release sin alterar la clave de firma.
3. Verificar metadatos, permisos, compatibilidad y actualización sobre instalación previa.
4. Validar instalación APK, split, XAPK y APKS en dispositivos Android 8+ representativos.
5. Actualizar README, VALIDATION, changelog y metadatos de F-Droid.
6. Preparar PR desde esta rama; no publicar ni desplegar automáticamente.

### Avance de Fase 1 (11 dic 2026)

- Añadido `CatalogIdentity` como modelo común de identidad, compatibilidad, agrupación por packageName y detección de conflictos de certificados.
- F-Droid e IzzyOnDroid comparten ahora la validación sintáctica del packageName con el modelo canónico.
- La capa de interfaz agrupa únicamente identificadores Android válidos; registros con packageName ausente o inválido permanecen separados por repositorio.
- Cada ficha canónica conserva las alternativas de origen (repositorio, fuente, versión y versionCode); la selección sigue abriendo la ficha de origen elegida, sin transferir metadatos ni certificados entre fuentes.
- Añadidas pruebas de regresión para nombres iguales con paquetes distintos, alternativas GitHub/F-Droid, paquetes inválidos y conflictos de firma.
- CI de la primera versión del modelo y su test Java: aprobado. Los runs de los commits posteriores de integración están en curso; no se declara Fase 1 completa hasta verlos verdes.

## Criterios de aceptación

- Una sola ficha canónica por packageName verificado, con todas las fuentes alternativas disponibles.
- Nunca proponer una actualización que tenga packageName o certificado incompatible.
- Instalar correctamente APK, split APK, XAPK y APKS compatibles; fallar con mensajes útiles y sin dejar sesiones/archivos temporales huérfanos.
- La caída de una fuente no oculta las otras ni destruye el catálogo guardado.
- No se pierden historial, apps instaladas, preferencias, reseñas ni colección al actualizar.
- UI responsive, accesible y consistente; las pruebas existentes siguen pasando.

## Riesgos y límites

- GitHub Releases normalmente distribuye assets sueltos; no todos los repositorios publican XAPK/APKS.
- APKS requiere respetar la selección de variantes descrita por Bundletool; no se debe extraer e instalar todo el ZIP indiscriminadamente.
- Android siempre conserva la confirmación del usuario para instalaciones normales; no se implementará instalación silenciosa.
- F-Droid verifica índices y firmas; los controles de firma existentes se deben mantener.
- La compatibilidad real de PackageInstaller y los formatos empaquetados exige pruebas en dispositivos/emuladores, además de pruebas unitarias.

## Orden inmediato

Comenzar por Fase 1 con un modelo de catálogo canónico y pruebas de regresión. Después desarrollar el analizador de artefactos y el instalador multi-APK de forma aislada, antes de tocar la navegación visual completa.
