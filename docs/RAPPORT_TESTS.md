# OFFLINE CONNECT — Rapport de tests (à compléter)

Légende : ✅ réussi · ❌ échec · — non testé. Renseigner modèle, version Android, version de l'application.

| # | Test (cahier des charges §9) | Appareils | Résultat | Remarques |
|---|---|---|---|---|
| 1 | Deux smartphones se détectent sans Internet (mode avion + Wi-Fi/BT) | | | Observé : détection et connexion OK |
| 2 | INVISIBLE n'annonce pas sa présence mais peut rechercher | | | |
| 3 | Accepter / refuser une connexion | | | |
| 4 | Deux appareils Relay ON établissent une connexion de relais | | | |
| 5 | Message envoyé directement | | | |
| 6 | Message transmis via au moins deux relais | | | À tester avec 4 téléphones |
| 7 | Message conservé en attente puis livré | | | |
| 8 | Appel audio sur liaison stable | | | Observé : fonctionne, léger retard |
| 9 | Appel vidéo (adaptation de qualité) | | | |
| 10 | Appel de groupe audio (3+ téléphones) | | | |
| 11 | Chat de groupe (3+ téléphones) | | | |
| 12 | Communications privées chiffrées (messages et appels) | | | |
| 13 | Batterie < 15 % : vidéo limitée | | | |
| 14 | Mise à jour APK par-dessus l'ancien (même clé) | | | |
| 15 | Notification de message app en arrière-plan | | | |
| 16 | Découverte/relais maintenus écran éteint (5 min) | | | |
| 17 | Ajout/retrait de membres par le propriétaire du groupe | | | |
| 18 | Un non-propriétaire ne peut pas modifier le groupe | | | |
| 15 | Diagnostic : liens, RTT, octets, journal des coupures | | | Couper un téléphone → « Tapaka » dans le journal |
| 16 | Diagnostic : messages en attente puis livrés (compteur) | | | |

## Mesures à relever
- Latence audio perçue (ms), débit KB/s affiché, durée avant coupure, consommation batterie par heure d'appel.
- Test de charge : nombre de téléphones connectés simultanément et nombre de messages/min.
