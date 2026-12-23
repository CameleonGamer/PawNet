# PawBrowser — Prototype Android

Navigateur mobile Android (Kotlin + Jetpack Compose) conçu pour la communauté furry, avec fourrure interactive au toucher et personnalisation en temps réel.

## Fonctionnalités du prototype
- **Fourrure interactive (`FurCanvas.kt`)** : champ de poils réactif au toucher avec physique de retour élastique et vibrations haptiques légères.
- **Studio Fursona (`CustomizerSheet.kt`)** : 5 thèmes prédéfinis, sélecteur de couleurs (primaire, sous-poil, accent), motifs (uni, rayures, taches, dégradé), oreilles (loup, chat, lapin, dragon), curseurs de longueur/densité/réactivité.
- **Partage en 1 clic** : export et import de thème au format JSON via le presse-papiers.
- **Safe Mode** : bouton bouclier dans la barre d'adresse pour basculer instantanément sur une interface neutre et discrète.
- **Navigateur WebView** : barre d'adresse/recherche (DuckDuckGo), historique retour/avancer, actualisation et accès rapides.

## Obtenir le fichier `.apk` sans installer Android Studio (via GitHub Actions)
1. Crée un dépôt privé sur GitHub (ex. `pawbrowser`).
2. Décompresse cette archive et pousse les fichiers sur la branche `main`.
3. Ouvre l'onglet **Actions** de ton dépôt GitHub : le workflow **Build PawBrowser APK** compile automatiquement le projet.
4. Une fois terminé (~2 min), télécharge l'artefact **`pawbrowser-debug-apk`** contenant `app-debug.apk` et installe-le sur ton téléphone Android.

## Compiler localement avec Android Studio
1. Ouvre ce dossier dans **Android Studio** (JDK 17).
2. Laisse Gradle synchroniser les dépendances.
3. Clique sur **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
