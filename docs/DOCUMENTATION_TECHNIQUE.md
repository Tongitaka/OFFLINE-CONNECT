# OFFLINE CONNECT — Documentation technique

## 1. Architecture
Application Android (Kotlin, Jetpack Compose, minSdk 26, target 35). Modules :
| Package | Rôle |
|---|---|
| `network.discovery.NearbyViewModel` | Discovery (VISIBLE/INVISIBLE), connexions (Nearby Connections, `P2P_CLUSTER`), états, routage mesh, appels |
| `security.Crypto` | Identité cryptographique (Tink ECIES P-256 + ECDSA P-256), clés protégées par Android Keystore |
| `security.MediaCipher` | AES-256-GCM pour les paquets audio/vidéo |
| `data.ChatStore` | SQLite (messages, contacts, clés publiques, groupes, file Store and Forward) |
| `communication.audio` | `AudioCall` (PCM 16 kHz), `GroupMixer` (mixage hôte), `CallService` (foreground service micro) |
| `communication.video` | `VideoCall` (CameraX, MJPEG 320x240 adaptatif) |
| `communication.PowerInfo` | État de la batterie |
| `communication.Notifier` / `services.MeshService` | Notifications (messages, appareils trouvés) et service de premier plan `connectedDevice` |
| `ui` | Écrans Compose : Discovery, Chat, Call, dialogues de groupe |

## 2. Protocole (messages JSON via `Payload.fromBytes`)
- `ask`/`ok` : autorisation du chat privé ; `key` : échange des clés publiques (chiffrement + signature).
- `mesh` : `{id, k, from, to, c, ttl, s}` ; `k` ∈ `msg`, `gmsg`, `gctl`, `ack`. Signature ECDSA sur `id|k|from|to|c`. TTL 6, déduplication par `id` (table `pkt`), conservation 24 h (Store and Forward), relais uniquement si les deux appareils ont activé Relay.
- `call` : `invite` (signé, contient la clé de session chiffrée `k`, `v` vidéo, `g` groupe), `accept`, `reject`, `end`, `cam`.
- Médias : octet de type en clair (`0x7F` audio, `0x7E` vidéo, `0x7D` ack vidéo) puis `[nonce 12][AES-GCM]`.

## 3. Sécurité
- Messages privés : ECIES (Tink) avec contexte `from|to|id`, signature de l'enveloppe, rejet des signatures invalides.
- Appels : clé de session 256 bits par appel, envoyée chiffrée avec la clé publique du destinataire et dans une invitation **signée** ; paquets audio/vidéo en AES-256-GCM (type authentifié). Sans clé, aucun média n'est envoyé ni accepté.
- Relais : ne voit que des enveloppes chiffrées.
- Groupes : un message par membre (chiffré pour lui). Le propriétaire diffuse les changements via `gctl` (signé, chiffré par membre, numéro de révision) ; un nouveau groupe n'est accepté que de son propriétaire. Un message de groupe n'est accepté que si l'expéditeur et le destinataire sont membres ; un groupe déjà connu ne peut pas être modifié par un autre membre.
- Appel de groupe : l'hôte déchiffre pour mixer, donc n'est pas E2E vis-à-vis des autres.

## 4. Audio / vidéo
- Audio : paquets de 40 ms (2×20 ms), file d'attente de lecture 3 paquets max, `AudioTrack` faible latence.
- Vidéo : JPEG ≤ 28 Ko, qualité 20-70, 100-600 ms par image ; l'adaptation s'appuie sur les acquittements du récepteur ; limitation si batterie < 15 %.
- Appel de groupe : topologie en étoile, l'hôte envoie à chacun le mélange sans sa propre voix.

## 5. Limites connues
- Dépend de Google Play Services (pas de transport Wi-Fi Direct/BLE alternatif pour l'instant).
- Audio/vidéo uniquement en liaison directe (pas de multi-sauts) ; appel de groupe en audio uniquement.
- Les membres d'un groupe doivent être appairés deux à deux.
- Gestion des membres : seul le propriétaire (créateur) peut ajouter/retirer ; les groupes créés avant V9 ne sont pas modifiables. Notifications et service de premier plan : voir V8 (arrêt si l'application est fermée depuis les récents).
- Débit/latence variables selon Bluetooth ou Wi-Fi.
- Pas de tests de charge multi-appareils automatisés (voir rapport de tests).

## 6. Diagnostic réseau (V10)
- `NetDiag` : compteurs et journal en mémoire (thread-safe), mis à jour par `NearbyViewModel` (connexion/déconnexion, octets par lien, messages envoyés/reçus/relayés/rejetés).
- Protocole : `ping {ts}` toutes les 15 s vers chaque lien connecté ; `pong {ts}` en réponse ; le RTT est calculé avec l'horloge de l'émetteur. Qualité approximative : < 150 ms bonne, < 500 ms moyenne, sinon mauvaise ; « mety ho tapaka » si aucun trafic reçu depuis 45 s.
- L'écran `DiagnosticScreen` relit les valeurs chaque seconde ; la file Store and Forward est comptée toutes les 5 s.
