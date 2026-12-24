# PawBrowser v0.3 — Next-Gen Furry Browser (Firefox / GeckoView)

Navigateur mobile Android (Kotlin + Jetpack Compose + **Mozilla GeckoView**) conçu pour les furrys.

## Nouveautés v0.3
- **Fourrure GPU « Next-Gen » (`FurCanvas.kt`)** : shader AGSL multi-couches avec reflets peluche (Android 13+) + physique de caresse persistante (tu peux lisser ou ébouriffer les poils) et fallback fluide pour Android 8–12.
- **Studio Fursona V2 (`CustomizerSheet.kt`, `PawComponents.kt`)** : roue chromatique HSV interactive, **multi-profils de fursonas**, nouveaux motifs **Galaxie** et **Léopard**, boutons coussinets, et partage par **QR Code** + JSON.
- **Navigateur quotidien + Fonctions Furry (`BrowserStorage.kt`, `LibrarySheet.kt`, `ShakeDetector.kt`, `SmartArtDownloader.kt`)** :
  - **Favoris & Historique** persistants (respectant le mode privé).
  - **Safe Switch au secouement** du téléphone pour basculer instantanément en mode discret.
  - **Téléchargement d'art intelligent** : classe automatiquement les fichiers par plateforme (FurAffinity, Bluesky, Toyhouse, e621…) dans `Downloads/PawBrowser/<Site>/` en conservant l'URL source.
