# OFFLINE CONNECT — Dingana 1: Analyse

Loharano: Prompt Master (tsy nalefa ny Cahier des charges v1.0 misaraka).

## Fetra ara-teknika sy vahaolana
| Fetra | Vahaolana |
|---|---|
| Nearby Connections mitaky Google Play Services | V1 amin'ny Nearby; interface `Transport` mba hahafahana manampy Wi-Fi Direct |
| Tsy manao mesh ho azy ny Nearby | Routing manokana (TTL, messageId, store-and-forward) |
| INVISIBLE: tsy manao advertising | Discovery ihany; izy no manomboka ny connexion |
| Bandwidth kely amin'ny multi-hop | Audio/vidéo: connexion mivantana na Wi-Fi iray ihany aloha; tsy antoka amin'ny relais |
| Group vidéo mavesatra | Mesh WebRTC voafetra (3-4 olona), hosedraina |
| Battery sy fetran'ny background | Foreground service (type connectedDevice), scan voafehy |

## Architecture
UI (Compose) → ViewModel → Repository → Room
ViewModel/Service → MeshRouter → Transport (Nearby | Wi-Fi Direct)
Sécurité: clé identité ao amin'ny Android Keystore; E2E amin'ny bibliothèque voamarina (Tink), ampiarahina amin'ny fanamarinana code eo amin'ny roa tonta.
HYBRID: `relayAllowed` sy `privateAllowed` dia saha roa misaraka.

## Structure (mg/offlineconnect/app)
navigation/, ui/{home,discovery,contacts,chat,calls,groups,settings}/,
data/{database,repository,models}/, network/{discovery,connections,mesh,routing}/,
communication/{messaging,audio,video,group}/, security/, services/, utils/
(Foronina rehefa misy code ao anatiny.)

## Dependencies
Ankehitriny: Compose BOM, Material3, Activity Compose.
V1: play-services-nearby, lifecycle-viewmodel-compose, DataStore.
V2: Room + KSP, Tink. V4-V6: WebRTC (build Android voatazona).

## Planning (tombana, mpamorona iray)
Initialisation 1-2 andro · V1 1 herinandro · V2 1-2 · V3 2-3 · V4 1-2 · V5 1-2 · V6 2 · Finalisation 2 herinandro

## Tests (amin'ny finday tena izy, mode avion + Bluetooth/Wi-Fi ON)
1. Finday roa mifankahita. 2. VISIBLE/INVISIBLE. 3. Accept/Reject/Block.
4. Chat mivantana. 5. A→B→C (A sy C tsy mifankahatratra). 6. Store-and-forward.
7. Audio, vidéo, groupe. 8. Chiffrement sy message novaina. 9. Battery. 10. Android 8, 12, 13, 14+.
