# APEX FIT 5.0

Native Android-App für Krafttraining, Ernährung und Fortschritt. Die Oberfläche nutzt Kotlin und Jetpack Compose, die lokalen Daten liegen in Room. Mindestversion ist Android 9 (API 28).

## Im Training

- Auf der Startseite stehen die geplante Einheit, die Trainingswoche und die verbleibenden Tagesziele.
- Ein begonnenes Training lässt sich wieder öffnen. Gewicht, Wiederholungen und RIR stehen neben den Werten der letzten Einheit.
- Über die Übungsliste kannst du Übungen umsortieren oder zu Supersätzen verbinden. Die Pause startet nach der Runde. Voreingestellt sind 60 Sekunden.
- Beim Abschließen siehst du die Zusammenfassung. Mit entsprechender Berechtigung schreibt die App eine Trainingseinheit in Health Connect.
- Im Fortschrittsbereich kannst du die Sätze pro Muskelgruppe mit dem Plan und zwei ausgewählte Fotos miteinander vergleichen.

## Daten und Sicherung

Room aktualisiert die Datenbank von Version 2 über 3 auf 4. Für unbekannte Versionen ist kein automatischer Datenbank-Reset eingerichtet. Bei einem APK-Update müssen Paketname und Signatur mit der installierten App übereinstimmen.

Beende das laufende Training vor einer Sicherung. Die passwortgeschützte Datei enthält die Datenbank und den Wochenplan. Ein Import ersetzt diese Daten. Fotos, API-Schlüssel und Geräteeinstellungen bleiben außerhalb der Sicherung. Das Passwort kann nicht zurückgesetzt werden.

Gemini ist optional und benötigt einen persönlichen Schlüssel in der App. Der Build enthält keinen gemeinsamen Gemini-Schlüssel. Prüfe vor dem Senden, welche Daten du für die Anfrage freigibst.

## Bauen und prüfen

Verwende JDK 17, Gradle 8.9 und Android SDK 35. Führe im Projektordner folgenden Befehl aus.

```sh
gradle testDebugUnitTest assembleDebug -PAPEX_BUILD_ID=100
```

Die lokale APK liegt unter `app/build/outputs/apk/debug/app-debug.apk`. Die Zahl im Beispiel bestimmt die Buildnummer. Ohne die vorhandene Signatur lässt sich eine lokal gebaute APK nicht über die GitHub-Version installieren.

Der Workflow `.github/workflows/build-apk.yml` verwendet die laufende Buildnummer und den im GitHub-Secret `APEX_KEYSTORE_B64` hinterlegten Signaturschlüssel. Bei einem Push auf `main` oder `master` sowie bei manuellem Start testet und baut er die App und aktualisiert nach Erfolg `ApexFit-latest.apk` im Release `latest`.
