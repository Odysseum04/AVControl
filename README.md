# AVControl — The Raes Home Music

Télécommande Android pour amplis Pioneer pilotables en réseau (développée et testée pour le **VSX-922**, compatible en principe avec les modèles Pioneer de la même génération qui acceptent les commandes texte sur le port 8102 ou 23).

> Application non officielle et indépendante : elle n'est ni éditée, ni approuvée, ni sponsorisée par Pioneer.

## Fonctions

- **Moments** : un geste pour lancer une scène (source, mode d'écoute, volume, zone 2). Chaque moment a sa forme, sa couleur et son icône, et l'interface prend la couleur du moment en cours. Création et modification depuis l'accueil (appui long sur une tuile). La tuile indique le lancement jusqu'à la confirmation de l'ampli, et l'app dit quelle entrée il refuse.
- **Découverte automatique** de l'ampli sur le Wi-Fi (SSDP/UPnP, puis vérification par une commande `?P`), ou saisie manuelle de l'adresse.
- **Pièce principale et zone 2** : marche/veille, volume (curseur, boutons +/− maintenus, bouton muet), choix de la source.
- **Limite de volume** par ampli : l'app n'envoie jamais de valeur au-dessus.
- **Radio** : FM/AM, fréquence, stations mémorisées (banques A à G, 1 à 9), nom de station.
- **Radio Internet, serveur média, favoris, USB, Bluetooth** : titre, artiste, album, format, et commandes de lecture adaptées à la source.
- **Son** : modes d'écoute, graves et aigus, mémoires MCACC, Phase Control, amélioration des dialogues, Sound Retriever, EQ MCACC, gestion du volume sonore.
- **Menu de l'ampli** : pavé directionnel pour le menu affiché à l'écran.
- **Mode simple** : uniquement marche/arrêt, télé ou téléphone, et volume.
- **Plusieurs amplis**, sources renommables et masquables, réveil Wake-on-LAN, boutons de volume du téléphone, console de commandes brutes.
- Interface en français et en anglais.

## Compiler

L'app s'installe à partir d'Android 8 (API 26).

Prérequis : Android Studio récent (AGP 9.5), JDK 25 pour le daemon Gradle, SDK Android 37.1.

```bash
./gradlew :app:testDebugUnitTest   # tests unitaires (protocole, parsing, session avec un faux ampli)
./gradlew :app:assembleDebug       # APK de debug
./gradlew :app:assembleRelease     # APK de release minifié (à signer)
```

## Organisation du code

| Fichier | Rôle |
| --- | --- |
| `Catalog.kt` | Connaissance du protocole : sources, modes, conversions dB, parsing des réponses. Pur, testé. |
| `AvrClient.kt` | Session TCP avec l'ampli : envoi des commandes, lecture des réponses, état, reconnexion automatique. |
| `CommandQueue.kt` | Ordre d'envoi : les actions passent avant les requêtes, un nouveau volume remplace celui qui attend. |
| `MomentLauncher.kt` | Lance un moment étape par étape, en attendant la confirmation de l'ampli. |
| `LocalNetwork.kt` | Autorisation d'accès au réseau local demandée par Android 17. |
| `DeviceDiscovery.kt` | Découverte SSDP, test de connexion, Wake-on-LAN. |
| `SettingsStore.kt` | Préférences et amplis enregistrés (compatibles avec la première version de l'app). |
| `Moments.kt` | Moments (scènes) : modèle, moments par défaut, sauvegarde JSON. |
| `AvrViewModel.kt` | Relie l'UI au client et aux réglages. |
| `ui/theme` | Palettes claires et sombres de chaque couleur de moment (contraste vérifié par les tests), typographie Google Sans. |
| `ui/components` | Tuiles et formes des moments, curseur de volume, boutons, sélecteurs, feuilles. |
| `ui/screens` | Écrans : accueil, feuilles Son / Menu ampli / Pièces, éditeur de moments, réglages, mode simple, console, éditeur de sources. |

## Notes sur le protocole

- Les commandes sont envoyées une par une, terminées par `\r`. Chacune attend la réponse à la précédente (300 ms au plus), pour qu'une erreur soit toujours attribuée à la bonne commande.
- En veille, l'ampli n'utilise le premier `\r` que pour se réveiller : l'app envoie un `\r` seul, attend 120 ms, puis envoie la commande.
- `B00` veut dire « occupé » : la commande est renvoyée une seconde plus tard, cinq essais au plus.
- Les boutons + et − envoient le niveau à atteindre (`VL`) et non `VU`/`VD`, pour ne jamais dépasser la limite de volume quand on les maintient.
- `0010SR` (Standard) peut passer au mode Pro Logic suivant à chaque envoi : un moment ne l'envoie que si l'ampli est dans un autre mode.
- D'après son manuel (p. 34), le VSX-922 n'a pas d'entrée HDMI 1, 2 ou 3 : d'origine, les prises IN 1 à IN 3 s'appellent DVD, SAT/CBL et DVR/BDR. L'ampli devrait donc refuser `19FN` à `21FN` (`E04` ou `E06`), ce qui reste à vérifier sur l'appareil.
- Toutes les 20 s, et au retour dans l'app, l'app demande `?P`. Sans réponse à deux demandes, elle considère la liaison perdue et se reconnecte.
- L'app se déconnecte 20 s après être passée en arrière-plan : l'ampli n'accepte que quelques connexions simultanées.
- Les codes d'erreur (`E02`, `E04`, `E06`…) renvoyés après une action s'affichent en bas de l'écran ; ceux renvoyés après une requête `?…` sont ignorés (fonction non disponible pour la source en cours).

## Mentions légales

- **Marques** : Pioneer, MCACC, Dolby, DTS et les autres noms cités appartiennent à leurs propriétaires. Ils servent seulement à indiquer la compatibilité.
- **Confidentialité** : l'app ne collecte aucune donnée, voir [PRIVACY.md](PRIVACY.md).
- **Éléments tiers** : AndroidX, Jetpack Compose, icônes Material, Kotlin, Guava et JSpecify (licence Apache 2.0), police Google Sans Flex (SIL Open Font License 1.1). Les textes complets sont dans [`app/src/main/assets/licenses`](app/src/main/assets/licenses) et dans l'app (Réglages, À propos).
- **Icône** : dessin original, créé pour l'app.
- **Code** : © 2026 Odysseum04, sous [PolyForm Strict License 1.0.0](LICENSE.md). Vous pouvez lire le code et utiliser l'app à des fins non commerciales. Vous ne pouvez ni la redistribuer, ni la modifier, ni créer une œuvre dérivée. Ce n'est donc pas une licence open source au sens strict. Elle ne s'applique pas aux éléments tiers ci-dessus, qui gardent leur propre licence.
- **Autres usages** : pour un usage que la licence ne permet pas (usage commercial, modification, redistribution…), demandez l'autorisation en [ouvrant un ticket](https://github.com/Odysseum04/AVControl/issues/new) qui décrit votre projet. Les tickets sont publics. Chaque demande est étudiée au cas par cas, et seul un accord écrit d'Odysseum04 vaut autorisation, pour l'usage décrit dans cet accord.
