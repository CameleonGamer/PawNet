# PawBrowser v0.2 — Moteur Firefox (GeckoView)

Navigateur mobile Android (Kotlin + Jetpack Compose + **Mozilla GeckoView**) conçu pour la communauté furry, avec fourrure interactive au toucher, multi-onglets et mode privé isolé.

## Nouveautés v0.2
- **Moteur Firefox (GeckoView 131+)** : rendu indépendant, anti-tracking et Safe Browsing Mozilla activés par défaut.
- **Multi-onglets + Vrai Mode Privé (`GeckoEngine.kt`, `TabsSheet.kt`)** : sessions Gecko séparées, ouverture automatique des liens en nouvel onglet, fermeture rapide de tous les onglets privés.
- **Studio Fursona enrichi** : ajout d'un champ code HEX libre en plus des palettes rapides, export/import JSON et sauvegarde persistante.
- **Build optimisé `arm64-v8a`** : APK maintenu autour de ~50 Mo et compilé automatiquement sur GitHub Actions (`main`, `master`, `mobile`).
