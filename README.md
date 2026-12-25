<p align="center">
  <img src="logo/dc-elm327.png" alt="HC-ELM327" width="242">
</p>

# DC-ELM327

Aplicación Android para diagnóstico vehicular mediante adaptadores ELM327. Permite conectarse por **Bluetooth, USB o Wi‑Fi**, leer y borrar códigos de falla, consultar datos en vivo, visualizar gráficas y revisar información del vehículo desde el teléfono.

![Build Release APK](https://github.com/dcg0/dc-elm-327/actions/workflows/build-apk.yml/badge.svg)
[![CodeQL](https://github.com/dcg0/dc-elm-327/actions/workflows/codeql.yml/badge.svg)](https://github.com/dcg0/dc-elm-327/actions/workflows/codeql.yml) [![Política de seguridad](https://img.shields.io/badge/Seguridad-SECURITY.md-157a53?logo=github)](SECURITY.md)
[![Última versión](https://img.shields.io/github/v/release/dcg0/dc-elm-327?sort=semver&label=release)](https://github.com/dcg0/dc-elm-327/releases)
[![Issues](https://img.shields.io/github/issues/dcg0/dc-elm-327?color=red)](https://github.com/dcg0/dc-elm-327/issues)
[![Licencia](https://img.shields.io/github/license/dcg0/dc-elm-327?color=lightgrey)](https://github.com/dcg0/dc-elm-327/blob/main/LICENSE)
[![Descargas](https://img.shields.io/github/downloads/dcg0/dc-elm-327/total?color=blue)](https://github.com/dcg0/dc-elm-327/releases)
[![Telegram](https://img.shields.io/badge/chat-Telegram-blue)](https://t.me/AndrOBD_dev)
[![Matrix](https://img.shields.io/badge/chat-Matrix-000000)](https://matrix.to/#/#AndrOBD:matrix.org)

La higiene del repositorio sigue los patrones portables del `.gitignore` universal de `dcg0/DC-LAB`, conservando las excepciones específicas de este proyecto.

## Descarga

[**Descargar DC-ELM327 v3.0.4 — APK firmado**](https://github.com/dcg0/dc-elm-327/releases/download/v3.0.4/DC-ELM327-v3.0.4-release.apk) · [Verificar SHA-256](https://github.com/dcg0/dc-elm-327/releases/download/v3.0.4/DC-ELM327-v3.0.4-release.apk.sha256)

La aplicación requiere un adaptador ELM327 compatible. Después de descargar el APK, habilita la instalación desde esta fuente en Android si el sistema lo solicita.

### Verificación de seguridad

- **SHA-256 de la APK publicada:** `336d7a9adadfd3bc05c1d8a654e7a6c3fb1980a8cd360ea23bfd19e29bbfdb11`
- La APK fue compilada como **Release**, sin minificación R8 para mejorar la compatibilidad de arranque, firmada con la clave de producción y verificada con Android Signature Scheme v1, v2 y v3.
- La APK publicada y la compilada localmente tienen el mismo SHA-256.
- La clave de firma de release se mantiene únicamente en secretos protegidos de GitHub Actions; no forma parte del repositorio. Consulta [`SECURITY.md`](SECURITY.md) para reportar vulnerabilidades.
- La aplicación requiere Android 6.0 (API 23) o posterior y apunta al SDK objetivo configurado para esta release.

## Documentación


#### Connection types
* Bluetooth
* USB
* Wi-Fi

#### Functionality

* Read fault codes
* Clear fault codes
* Read/record live data
* Read freeze frame data
* Read vehicle info data

<details>
  <summary>Expand features list</summary>
  
#### Additional features

* Day/Night view
* Data charts
* Dashboard
* Head up display
* Save recorded data
* Load recorded data (for analysis)

</details>

## Screenshots

| Functions | OBD data |
| :--: | :--: |
| ![Screenshot of functions](/fastlane/metadata/android/en-US/images/phoneScreenshots/Screenshot_02.png) | ![Screenshot of OBD data](/fastlane/metadata/android/en-US/images/phoneScreenshots/Screenshot_06.png) |

## Contribute
  * Report issues in the [issue tracker](https://github.com/dcg0/dc-elm-327/issues)
  * Create a [Pull Request](https://docs.github.com/en/pull-requests)
  * Test the app with different devices; alpha and beta releases are posted in the Telegram [AndrOBD release channel](https://t.me/AndrOBD_dev)
  * Contribute to development of plugin extensions in the project.
  * Discuss the project in the [Telegram](https://t.me/joinchat/G60ltQv5CCEQ94BZ5yWQbg) or [Matrix](https://matrix.to/#/#AndrOBD:matrix.org) chat rooms
  * Translate this app into more languages on [Weblate](https://hosted.weblate.org/projects/androbd/), or see the [language translation section in the wiki](https://github.com/dcg0/dc-elm-327/wiki).

<details>
  <summary>Expand translation status</summary>

#### App dialogs:

[![App strings](https://hosted.weblate.org/widgets/androbd/-/strings/multi-auto.svg)](https://hosted.weblate.org/projects/androbd/strings/)

#### OBD data descriptions:

[![OBD data descriptions](https://hosted.weblate.org/widgets/androbd/-/obd-data-descriptions/multi-auto.svg)](https://hosted.weblate.org/projects/androbd/obd-data-descriptions/)

#### Fault codes:

[![Fault codes](https://hosted.weblate.org/widgets/androbd/-/fault-codes/multi-auto.svg)](https://hosted.weblate.org/projects/androbd/fault-codes/)

#### Plugin framework:

[![Plugin framework](https://hosted.weblate.org/widgets/androbd/-/androbd-plugin-framework/multi-auto.svg)](https://hosted.weblate.org/projects/androbd/androbd-plugin-framework/)

</details>
 
#### ⚠️ Design request ⚠️
* DC Laboratory is looking for help designing and implementing a modern GUI. Java and Kotlin can be used; contributors will be credited in the README.

## Support by donating

Buy us a coffee or donate in the amount that you see valuable for the project,

#### Credits
DC laboratory

*Thanks to the open source community and any supporters who pick this project up, DC lab will be able to get more development, new features, and hopefully even more than that.*
DC laboratorio 

---
DC
## Autoría y descarga

**Autor:** DC Laboratory

[Descargar DC-ELM327 v3.0.4 — APK firmado](https://github.com/dcg0/dc-elm-327/releases/download/v3.0.4/DC-ELM327-v3.0.4-release.apk)
