# OFFLINE CONNECT — Guide d'installation

## 1. Prérequis
- Smartphones Android 8.0 (API 26) ou plus récent, avec Bluetooth et Wi-Fi.
- Google Play Services présent (Nearby Connections). Sans Play Services, l'application ne peut pas découvrir ni connecter les appareils (voir limites dans la documentation technique).
- Aucun compte, aucune carte SIM et aucun accès Internet ne sont nécessaires pour utiliser l'application.

## 2. Installer l'APK
1. Ouvrir la page **Releases** du dépôt GitHub `Tongitaka/OFFLINE-CONNECT`.
2. Télécharger le fichier `OfflineConnect-vX.Y.Z.apk` de la dernière version.
3. Sur le téléphone : autoriser l'installation depuis « sources inconnues » pour le navigateur ou le gestionnaire de fichiers utilisé.
4. Ouvrir l'APK et installer. Une mise à jour par-dessus l'ancienne version conserve les données (même clé de signature).
5. Au premier lancement, accepter les autorisations demandées : Bluetooth (recherche, annonce, connexion), appareils Wi-Fi à proximité, localisation (Android 12 et moins), microphone. La caméra est demandée au premier appel vidéo.

## 3. Compiler depuis les sources
### Avec GitHub Actions (méthode utilisée par le projet)
1. Pousser le code sur la branche `main`.
2. Le workflow `.github/workflows/build.yml` compile `assembleRelease` (JDK 17, Gradle 8.9) et publie une **Release GitHub** `vX.Y.Z` avec l'APK.
3. Optionnel : pour signer avec sa propre clé, ajouter les secrets `OC_KEYSTORE_B64` (keystore PKCS12 en base64), `OC_STORE_PASS`, `OC_KEY_ALIAS`, `OC_KEY_PASS`. Sans ces secrets, la clé de test `app/test.p12` est utilisée.
   Attention : changer de clé empêche la mise à jour des installations existantes (désinstaller d'abord).

### Avec Android Studio
1. Ouvrir le dossier du projet, laisser Gradle synchroniser (AGP 8.7.3, Kotlin 2.0.21, compileSdk 35).
2. `Build > Build Bundle(s) / APK(s) > Build APK(s)` ou `./gradlew assembleRelease` si le wrapper est présent (sinon Gradle 8.9).

## 4. Déploiement depuis Termux
Script `deploy_offlineconnect_*.sh` : décompresse le zip du dossier Téléchargements, copie les fichiers dans le dépôt, `git commit`, `git push` avec un jeton GitHub (scopes `repo` et `workflow`). Le jeton est saisi à l'exécution et n'est jamais écrit dans le dépôt.

## 5. Dépannage
- *Les appareils ne se voient pas* : activer Bluetooth, Wi-Fi et localisation sur les deux téléphones ; les deux doivent avoir lancé la recherche ; un appareil INVISIBLE ne s'annonce pas.
- *Erreur 8012 STATUS_ENDPOINT_IO_ERROR* : liaison coupée en cours de transfert. Rapprocher les appareils, vérifier que Wi-Fi et Bluetooth restent actifs (le mode avion avec Wi-Fi/BT réactivés fonctionne).
- *Pas de son pendant un appel* : vérifier l'autorisation microphone et le haut-parleur.
