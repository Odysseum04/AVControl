# AVControl — The Raes Home Music

Télécommande Android pour amplis Pioneer pilotables en réseau (développée et testée pour le **VSX-922**, compatible en principe avec les modèles Pioneer de la même génération qui acceptent les commandes texte sur le port 8102 ou 23).

## Fonctions

- **Moments** : un geste pour lancer une scène (source, mode d'écoute, volume, zone 2). Chaque moment a sa forme, sa couleur et son icône, et l'interface prend la couleur du moment en cours. Création et modification depuis l'accueil (appui long sur une tuile).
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

Prérequis : Android Studio récent (AGP 9.5), JDK 25 pour le daemon Gradle, SDK Android 37.1.

```bash
./gradlew :app:testDebugUnitTest   # tests unitaires (protocole, parsing)
./gradlew :app:assembleDebug       # APK de debug
./gradlew :app:assembleRelease     # APK de release minifié (à signer)
```

## Organisation du code

| Fichier | Rôle |
| --- | --- |
| `Catalog.kt` | Connaissance du protocole : sources, modes, conversions dB, parsing des réponses. Pur, testé. |
| `AvrClient.kt` | Session TCP avec l'ampli : file de commandes, lecture des réponses, état, reconnexion automatique. |
| `DeviceDiscovery.kt` | Découverte SSDP, test de connexion, Wake-on-LAN. |
| `SettingsStore.kt` | Préférences et amplis enregistrés (compatibles avec la première version de l'app). |
| `Moments.kt` | Moments (scènes) : modèle, moments par défaut, sauvegarde JSON. |
| `AvrViewModel.kt` | Relie l'UI au client et aux réglages, lance les moments. |
| `ui/theme` | Palettes claires et sombres de chaque couleur de moment (contraste vérifié par les tests), typographie Google Sans. |
| `ui/components` | Tuiles et formes des moments, curseur de volume, boutons, sélecteurs, feuilles. |
| `ui/screens` | Écrans : accueil, feuilles Son / Menu ampli / Pièces, éditeur de moments, réglages, mode simple, console, éditeur de sources. |

## Notes sur le protocole

- Les commandes sont envoyées une par une, séparées d'environ 80 ms, terminées par `\r`. Un `\r` seul est envoyé à la connexion pour réveiller le module réseau.
- L'app se déconnecte 20 s après être passée en arrière-plan : l'ampli n'accepte que quelques connexions simultanées.
- Les codes `E02`/`E04`/`E06` renvoyés après une action s'affichent en bas de l'écran ; ceux renvoyés après une requête `?…` sont ignorés (fonction non disponible pour la source en cours).
