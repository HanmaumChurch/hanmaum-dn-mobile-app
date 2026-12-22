This is a Kotlin Multiplatform project targeting Android, iOS.

* [/composeApp](./composeApp/src) is for code that will be shared across your Compose Multiplatform applications.
  It contains several subfolders:
  - [commonMain](./composeApp/src/commonMain/kotlin) is for code that’s common for all targets.
  - Other folders are for Kotlin code that will be compiled for only the platform indicated in the folder name.
    For example, if you want to use Apple’s CoreCrypto for the iOS part of your Kotlin app,
    the [iosMain](./composeApp/src/iosMain/kotlin) folder would be the right place for such calls.
    Similarly, if you want to edit the Desktop (JVM) specific part, the [jvmMain](./composeApp/src/jvmMain/kotlin)
    folder is the appropriate location.

* [/iosApp](./iosApp/iosApp) contains iOS applications. Even if you’re sharing your UI with Compose Multiplatform,
  you need this entry point for your iOS app. This is also where you should add SwiftUI code for your project.

### Build and Run Android Application

To build and run the development version of the Android app, use the run configuration from the run widget
in your IDE’s toolbar or build it directly from the terminal:
- on macOS/Linux
  ```shell
  ./gradlew :composeApp:assembleDebug
  ```
- on Windows
  ```shell
  .\gradlew.bat :composeApp:assembleDebug
  ```

### Build and Run iOS Application

To build and run the development version of the iOS app, use the run configuration from the run widget
in your IDE’s toolbar or open the [/iosApp](./iosApp) directory in Xcode and run it from there.

---

Learn more about [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html)…
## Mobile-Umgebungen (HDN-318)

Die zentrale Matrix steht in `config/environments.properties`:
Android `st` und iOS `iosApp-ST` verwenden `dn-api.st.hanmaum.de`; Android `prod` und
`iosApp-PROD` verwenden `dn-api.prod.hanmaum.de` (beide mit `auth.hanmaum.de`, seit #395). `iosApp`/Debug bleibt lokale Entwicklung.
In Xcode Scheme `iosApp-ST` oder `iosApp-PROD` wählen; beide haben getrennte
Debug-/Release-Konfigurationen. Ein Archive mit dem unspezifizierten Scheme
`iosApp`/Release wird abgewiesen. Für lokales `dev` bleiben die `.env`-Overrides
`IOS_BACKEND_URL`/`IOS_KEYCLOAK_URL`/`IOS_KEYCLOAK_REALM` erlaubt (etwa LAN-Hosts);
ohne Overrides gelten localhost und Realm `hanmaum`. Bei explizitem `st`/`prod`
müssen diese Overrides fehlen oder exakt zur ausgewählten Matrix passen.

```sh
./gradlew :composeApp:assembleStDebug
./gradlew :composeApp:assembleProdDebug
./gradlew :composeApp:generateBuildKonfig -PdnEnvironment=st
./gradlew :composeApp:generateBuildKonfig -PdnEnvironment=prod
ENVIRONMENT_BUILD_TESTS=1 python3 -m unittest discover -s tests
```

Ein ST/TestFlight-Binary bleibt ST; PROD benötigt einen eigenen PROD-Build.
Ein Umgebungswechsel oder Upgrade von einer noch nicht umgebungsgebundenen
Sitzung meldet einmal ab und entfernt gespeicherte biometrische Anmeldung.
Nach erneuter Anmeldung bleibt die Sitzung bei unveränderter Umgebung erhalten.
Der Workflow „Distribute“ baut `ios-testflight` mit `iosApp-ST` und `ios-appstore`
mit `iosApp-PROD`; vor dem Upload prüft `scripts/verify-ios-ipa.py` die IPA. Kein
Server-/Store-Deploy wird durch diese Konfiguration ausgeführt. Geräte-/Realm-Abnahme bleibt #268
und Server #238; Merge ist kein Nachweis eines veröffentlichten PROD-Clients.
