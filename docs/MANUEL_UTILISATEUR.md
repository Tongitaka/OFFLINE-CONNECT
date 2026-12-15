# OFFLINE CONNECT — Manuel utilisateur

## 0. Nouvelle interface (V11)
Navigation par **4 onglets** en bas : **Chat** (conversations, recherche, appareils à proximité), **Antso** (appels rapides audio/vidéo et appel de groupe), **Vondrona** (groupes) et **Profil** (nom, VISIBLE/INVISIBLE, Relay, démarrer/arrêter la recherche, diagnostic). Le **menu ☰** ouvre : *Chats*, *Message Request* (demandes de connexion et de chat privé en attente, avec pastille), *Archive* (appareils bloqués) et *Diagnostic réseau*. Dans l'onglet Chat, la rangée d'avatars en haut montre les appareils détectés : toucher un avatar ouvre ses actions (Hifandray, Ekena, Chat privé, Tapaho, Sakano). Chaque conversation affiche le dernier message, l'heure et le nombre de messages non lus. Dans un chat : bulles violettes (vos messages) et grises (reçus), boutons d'appel audio et vidéo dans l'en-tête.

## 1. Écran d'accueil (ancienne présentation, mêmes fonctions)
- **Node ID** : identifiant unique de votre téléphone (aucun compte nécessaire).
- **Anaranao** : votre nom affiché (modifiable avant de démarrer la recherche).
- **VISIBLE / INVISIBLE** : VISIBLE annonce votre présence ; INVISIBLE n'annonce rien mais vous pouvez rechercher les autres.
- **Relay** : si activé, votre téléphone peut transmettre des messages pour d'autres utilisateurs (sans pouvoir les lire).
- **Atombohy ny fikarohana / Ajanony** : démarre ou arrête la recherche.
- **Hita / Mifandray** : nombre d'appareils trouvés / connectés. En dessous, l'état de la batterie.

## 2. Se connecter à un appareil
1. Les deux téléphones démarrent la recherche.
2. Appuyer sur **Hifandray** ; l'autre accepte (**Ekena**). Un code identique doit s'afficher sur les deux écrans.
3. Pour discuter ou appeler, une autorisation personnelle est nécessaire : **Chat privé** puis l'autre accepte (**Ekeo chat**).
4. Boutons : **Tapaho** (déconnecter), **Sakano** (bloquer ; **Esory ny blocage** pour annuler).

## 3. Messages
- **Chat** : messages texte chiffrés de bout en bout, historique local.
- Statuts : *Miandry* (en attente), *Lasa* (envoyé), *Voaray* (reçu).
- Si le destinataire est hors de portée, le message reste en attente et part dès qu'un chemin existe (relais compris).

## 4. Groupes de discussion
- **Vondrona chat vaovao** : donner un nom et cocher au moins 2 contacts. Les contacts doivent avoir déjà fait le chat privé avec vous.
- Pour recevoir les messages de tous, les membres doivent aussi s'être appairés entre eux.
- **Fafao ity vondrona** supprime le groupe sur votre téléphone uniquement.

## 5. Appels
- **Antso audio** / **Antso vidéo** depuis la liste ou le chat. Le correspondant accepte ou refuse.
- Pendant l'appel : micro, haut-parleur, caméra ON/OFF, caméra avant/arrière (vidéo), indicateur 🔒 de chiffrement et débit (KB/s).
- **Antso vondrona** (audio) : choisir au moins 2 correspondants connectés ; l'hôte mixe les voix.
- La qualité vidéo s'adapte automatiquement ; batterie < 15 % : la vidéo est limitée.

## 6. Conseils
- Rester à quelques mètres l'un de l'autre pour les appels ; Wi-Fi activé améliore le débit.
- Garder l'écran allumé pendant un appel.
- Les deux téléphones doivent avoir la même version pour les appels (V6.1 ou plus).

## 7. Diagnostic réseau
Bouton **Diagnostic réseau** sur l'écran d'accueil. Il affiche : état de la recherche (VISIBLE/INVISIBLE, Relay), batterie, nombre d'appareils détectés / connectés / relais actifs, messages en attente (Store and Forward), compteurs (envoyés, reçus, relayés, rejetés), nombre d'interruptions, débit d'appel en cours, et pour chaque lien : qualité approximative (mesurée par un ping toutes les 15 s : < 150 ms bonne, < 500 ms moyenne, sinon mauvaise), octets échangés et durée. Le journal en bas liste les connexions, coupures et erreurs récentes (60 maximum) ; **Fafana ny log** remet les compteurs à zéro.
