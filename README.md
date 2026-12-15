# Offline Connect v0.10.0 — V9 (fitantanana vondrona)
Fanelezana voafehy (TTL 6, id tokana), Store and Forward 24 ora, sonia + chiffrement de bout en bout.

## Test 3 finday (A, B, C), mode avion, Relay ON daholo (alohan'ny "Atombohy")
1. A sy C: mifandray mivantana (Ekena) indray mandeha, mba hifanakalo clé.
2. Vonoy C. A sy B mifandray ho azy. A mandefa hafatra ho an'i C (Resaka voatahiry).
3. Vonoy tanteraka A. Sokafy C: mifandray amin'i B → tokony ho tonga ny hafatra.
4. Sokafy A: tokony ho "Voaray".
Ovay ny Relay rehefa mijanona ny fikarohana.

## Mbola tsy vita
Table de routage sy safidy lalana (fanelezana aloha), fitantanana batterie, service ambadika, notification.

## V3.1
Hafatra misy sonia diso, chiffrement diso na JSON simba dia nolavina fa tsy manapaka ny application intsony (NearbyViewModel.route/receive).

## V4 — Antso audio (mivantana, tsy mila Internet)
- Feo PCM 16 kHz mono, stream payload an'ny Nearby. Miasa amin'ny finday efa nifanekena Chat privé (autorisation antso = fanekena ny antso: ekena/lavina).
- Micro ON/OFF, haut-parleur, fanapahana, fanapahana ho azy aorian'ny 30 s raha tsy misy valiny, na rehefa tapaka ny lien.
- Tsy mandeha amin'ny relais (fetra ara-teknika: bandwidth). Ny lien Nearby dia voafantina (chiffré) fa tsy mbola E2E ambaratonga application ny feo.
### Test (finday 2, mode avion, Bluetooth + Wi-Fi ON)
1. Mifandray + Chat privé (code mitovy). 2. A: "Antso audio" → B: "Ekena". 3. Miresaka roa tonta. 4. Micro OFF / Haut-parleur. 5. "Ampitoviny" avy amin'ny iray. 6. B: "Lavina" → A: mijanona. 7. Tapaho ny Bluetooth mandritra ny antso → mijanona ho azy.
### Mbola tsy vita
Fampandrenesana antso rehefa ao ambadika / mikatona ny efijery (mila foreground service), video, group call.

## V4.1
Erreur "Connexion: 8012 STATUS_ENDPOINT_IO_ERROR": manandrana indray ho azy (3 heny) ary tsy aseho raha efa misy lien. Esorina ny erreur rehefa mifandray.

## V4.2 (0.5.2)
- Audio: nesorina ny Payload.fromStream (antony 8012 STATUS_ENDPOINT_IO_ERROR) → Payload.fromBytes 60 ms
- Foreground service (microphone) mandritra ny antso
- Tsy misy race "accept"/stream intsony

## V5 (0.6.0) - Appels vidéo
- Antso vidéo mivantana (MJPEG 320x240 amin'ny Payload.fromBytes) miaraka amin'ny audio
- Fampifanarahana kalitao/fps araka ny ack avy amin'ny mpandray
- Camera ON/OFF (audio ihany), fanovana camera aloha/aoriana

## V6 (0.7.0) - Groupe et optimisation
- Antso audio vondrona: ny host (kintana) no mifangaro ny feo ary mandefa amin'ny mpandray tsirairay ny fangaro tsy misy ny feony manokana
- Diagnostic: KB/s mandefa/mandray mandritra ny antso, batterie ao amin'ny efijery fandraisana
- Batterie < 15 %: voafetra ny fps sy ny kalitao vidéo

## V6.1 (0.7.1) - Antso voasoratra (E2E)
- Clé de session 256 bits isaky ny antso, alefa voasoratra amin'ny fanalahidin'ny mpandray (Tink ECIES)
- Audio sy vidéo: AES-256-GCM isaky ny packet (nonce kisendrasendra, type authentifié)
- Antso vondrona: clé iray ho an'ny vondrona; ny host ihany no mamaky sy manoratra indray ny fangaro
- Tsy mandeha amin'ny version taloha (V6 sy ambany) ny antso: tsy maintsy havaozina ny finday roa

## V7 (0.8.0) - Chat vondrona
- Vondrona: anarana + mpikambana (contacts misy fanalahidy). Isaky ny hafatra dia alefa ho an'ny mpikambana tsirairay,
  voasoratra amin'ny fanalahidiny sy voasonia, ary mandalo ny Relay Mesh / Store and Forward mahazatra
- Ny mpandray dia manaiky ihany raha mpikambana ny mpandefa sy izy; ny vondrona efa hita dia tsy azon'ny hafa ovaina
- Mila nifanakalo fanalahidy (chat privé) ny mpikambana mifanindry mba hifandray

## V7.1 (0.8.1)
- Invite d'appel signée (rejet d'une invitation dont la signature ne correspond pas à la clé enregistrée)
- Livrables dans docs/: GUIDE_INSTALLATION, MANUEL_UTILISATEUR, DOCUMENTATION_TECHNIQUE, RAPPORT_TESTS

## V8 (0.9.0) - Notification sy service ambadika (Cahier §4.2, §7 Énergie/Résilience)
- Notification hafatra vaovao (privé sy vondrona) rehefa tsy eo aloha ny app; tsy aseho amin'ny efijery misokatra ny votoatiny
- Notification "Fitaovana hita" (indray mandeha isaky ny fitaovana) rehefa ao ambadika
- Foreground service (connectedDevice): mitazona ny fikarohana sy ny Relay rehefa ao ambadika / mikatona ny efijery
- Bouton Back: mankany ambadika raha mikaroka (tsy manapaka); "Ajanony" no mampitsahatra ny service
- Android 13+: fangatahana permission notification misaraka (tsy manakana ny app raha lavina)
### Test
1. Atombohy ny fikarohana, ekeo ny notification. 2. Back → mijanona ao ambadika, misy notification maharitra.
3. Avy amin'ny finday hafa: alefaso hafatra → notification miseho. Tsindrio → misokatra ny app.
4. Vonoy ny efijery 5 min → mbola tonga ny hafatra. 5. "Ajanony" → miala ny notification maharitra.
### Fetra
Rehefa voafafa tanteraka ny app (swipe avy amin'ny recents) dia mijanona ny fikarohana. Ny fanamafisana batterie ataon'ny mpanamboatra (Xiaomi, Oppo, Tecno...) dia mety hanapaka ny service: esory ny optimisation batterie ho an'ny app.

## V9 (0.10.0) - Fitantanana vondrona (Cahier §4.8: invitation, gestion et retrait des participants)
- Ny mpamorona no tompon'ny vondrona: izy ihany no afaka manampy ("Ampio") na manala ("Esory") mpikambana, ao amin'ny bokotra "Mpikambana"
- Fiovana dia alefa ho an'ny mpikambana rehetra (sy ny voaesotra) amin'ny hafatra voasonia sy voasoratra "gctl", mandalo ny Relay ary Store and Forward
- Ny mpikambana voaesotra dia very ny vondrona ary mahazo notification; tsy mahazo hafatra intsony
- Ny lisitry ny mpikambana voatahiry eo an-toerana no ampiasaina rehefa mahazo hafatra (tsy ilay ao anatin'ny hafatra); ny "rev" vaovao ihany no ekena
- Vondrona vaovao dia ekena ihany raha avy amin'ny tompony; ny vondrona taloha (V7-V8) dia tsy azo ovaina
- Tsy maintsy havaozina ny finday rehetra ao anaty vondrona (V9)
### Test (3 finday A, B, C + D; A,B,C efa nifanakalo fanalahidy; A sy D koa)
1. A mamorona vondrona A+B+C → B sy C mahita ny vondrona (notification). 2. A: Mpikambana → Ampio D → D mahita ny vondrona.
3. A: Esory C → C mahazo notification, tsy mahita ny vondrona; hafatra taorian'izay tsy tonga any aminy.
4. B (tsy tompony) tsy mahita "Esory"/"Ampio". 5. Vonoy D, A manampy D → ampio D rehefa mifandray indray: miseho ny vondrona.

## V10 (0.11.0) - Diagnostic réseau (Cahier §4.10)
- Efijery "Diagnostic réseau" (bokotra ao amin'ny efijery fandraisana): fitaovana hita/mifandray/relay mandeha, hafatra miandry (Store and Forward),
  isa (nalefa, voaray, nampitaina, nolavina), fanapahana, batterie, KB/s antso
- Fifandraisana tsirairay: kalitao tombanana (ping/pong isaky ny 15 s: RTT), KB ↑/↓, faharetana
- Tranga (60 farany): fifandraisana, fanapahana, hadisoana (kaody Nearby), sonia diso
### Test
1. Mifandray ny finday roa → Diagnostic: miseho ny lien sy ny RTT (aorian'ny ≤15 s). 2. Vonoy ny finday iray → "Tapaka" ao amin'ny tranga ary mitombo ny fanapahana.
3. Alefaso hafatra → mitombo ny "Nalefa"/"Voaray". 4. "Fafana ny log" → averina zero ny isa.

## V11 (0.12.0) - UI vaovao (tahaka ny maketa Messenger)
- Thème mazava + volomparasy (violet), bubble violet (ianao) / gris (ankilany), avatar boribory misy litera
- Bottom navigation: Chat · Antso · Vondrona · Profil; menu ☰ (Chats, Message Request misy badge, Archive, Diagnostic)
- Lisitry ny resaka: hafatra farany, ora, isan'ny tsy novakiana; rindrina avatar ho an'ny fitaovana hita (tsindrio = hetsika)
- Chat: header misy avatar, antso audio/vidéo; input boribory + bokotra alefa
- Tsy novana ny lojika (Relay, chat privé, antso, vondrona, diagnostic)
