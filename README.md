# APEX FIT v2 – Native Android App (Kotlin + Jetpack Compose + Health Connect)

## APK kostenlos in 3 Minuten bauen (OHNE Android Studio / direkt über GitHub)
1. Kostenlosen Account auf **github.com** anlegen (oder einloggen) und ein neues **privates Repository** erstellen (z. B. `apex-fit`).
2. Alle Dateien aus diesem entpackten Ordner (inkl. des `.github`-Ordners!) in das Repository hochladen (oder per Git pushen).
3. *(Optional für Live-KI-Fotoerkennung)*: Im Repository unter **Settings → Secrets and variables → Actions → New repository secret** den Namen `GEMINI_API_KEY` und deinen Google AI Studio API-Key eintragen.
4. Oben auf den Reiter **Actions** klicken → **Build APEX FIT APK** auswählen → **Run workflow** (läuft beim ersten Push automatisch).
5. Nach ca. 3 Minuten unten unter **Artifacts** die Datei `ApexFit-v2-APK` herunterladen, entpacken und `app-debug.apk` direkt auf deinem Android-Handy installieren.

## Alternativ: Am PC/Mac mit Android Studio
Ordner in **Android Studio** (*File → Open*) öffnen und auf **Build → Build APK(s)** oder **Run (▶)** klicken.
