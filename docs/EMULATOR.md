# Parcours réel sur émulateur Android

La CI ne se contente plus de Robolectric : le job **Real journey on Android
emulator** construit l'APK debug et l'APK de test instrumenté, démarre un
émulateur Android headless avec `reactivecircus/android-emulator-runner@v2`,
installe les deux APK, puis exécute
`app/src/androidTest/kotlin/.../EmulatorJourneyTest.kt` via
`scripts/emulator-journey.sh`, et termine par `scripts/verify-install.sh` sur
l'APK release signé (1.32.0 puis 1.33.0 avec `adb install -r`). Les APK debug
sont construits avec `-PemulatorAbi=true` : l'APK release ne garde que les
bibliothèques ARM pour tenir dans le budget de 2 Mo, et cette option ajoute
x86_64 à l'APK debug pour que l'émulateur x86_64 puisse l'installer. Pour
l'APK release ARM, l'image x86_64 `default` échoue avec
`INSTALL_FAILED_NO_MATCHING_ABIS` ; l'image `google_apis` expose arm64-v8a via
`libndk_translation` et accepte les deux APK signés.

## Ce que le parcours fait réellement

1. **Démarrage** : lance `MainActivity` et attend le premier écran réel
   (`firststeps.root` sur une installation neuve, ou le tableau de bord),
   ferme les premiers pas avec « Plus tard », puis attend les trois tuiles
   d'état en direct du tableau de bord (`dash.status.battery`,
   `dash.status.storage`, `dash.status.ram`).
2. **Widget posé** : crée un vrai `AppWidgetHost`, réserve un id avec
   `allocateAppWidgetId`, lie `ToolkitWidgetProvider` avec
   `AppWidgetManager.bindAppWidgetIdIfAllowed` (ou en adoptant la permission
   shell `BIND_APPWIDGET`), vérifie que le provider est lié, gonfle la vue avec
   `AppWidgetHost.createView` et attend que le widget ait réellement des vues
   enfants.
3. **Écran et réglage réel** : ouvre l'onglet `Tweaks` (Réglages), fait défiler
   la liste jusqu'au champ de recherche, tape `clock-24-hour`, fait défiler
   jusqu'au réglage, l'applique (confirme le dialogue « non pris en charge »
   s'il apparaît sur l'émulateur non Vivo), attend le bouton d'annulation et
   vérifie que `Settings.System time_12_24` vaut bien `24` dans le vrai
   `Settings` provider Android. C'est une clé système publique : Android
   refuse les clés privées comme `show_touches` à une application non
   privilégiée, même avec « modifier les paramètres système » (elles
   demandent Shizuku ou adb).
4. **Export du journal** : ouvre Paramètres puis le journal, vérifie la
   présence du bouton d'export, clique, valide le sélecteur de documents système
   (DocumentsUI), retrouve le fichier `originos-journal-*.txt` créé dans
   `Download` via MediaStore (`ContentResolver` et commande `content`), avec
   repli sur `ls`/`cat` sous `/data/media/0` et `/storage/emulated/0`, lit son
   contenu et vérifie l'en-tête ainsi que le nom du réglage appliqué.

Le deuxième test instrumenté, `issue19DebloatInstalledRowsKeepTheirOwnBands`,
ouvre l'onglet Débloat, filtre « installés », vérifie que chaque ligne
`debloat.pkg.*` garde sa bande verticale sans chevauchement et que le bouton
`debloat.show_more` charge la page suivante (#19). Le script accorde avant le
test la permission de notification (sinon la boîte
de dialogue système recouvre le premier écran), puis accorde et vérifie
`android:write_settings` (sinon le chemin Settings échoue avant le test), et
enfin tente `appwidget grantbind`. Il lit le rapport JUnit de `am instrument`
et échoue si le rapport ne contient pas `OK (n tests)` : un `FAILURES!!!` ne
peut plus laisser le job vert.

L'artefact **emulator-journey** contient `/tmp/emulator-journey.log` (sortie
d'instrumentation, activité, logcat), `/tmp/verify-install.log` (installation
1.32.0 → 1.33.0) et une capture d'écran `/tmp/emulator-journey.png`. Le script prend la capture en cas d'échec pour
montrer la boîte de dialogue qui a intercepté le parcours, et aussi en cas de
succès : il relance l'activité du lanceur, attend le tableau de bord, puis
enregistre l'image. La dernière capture d'un parcours vert est publiée dans
[`screenshots/emulator/emulator-journey.png`](screenshots/emulator/emulator-journey.png)
et reprise ci-dessous.

![Parcours émulateur vert, tableau de bord](screenshots/emulator/emulator-journey.png)

Capture du parcours vert 1.32.0 (run CI `50406892260`, `OK (2 tests)` en 46,7 s) :
le tableau de bord affiche les trois tuiles d'état lues sur l'émulateur —
**Battery 100 % · Charging**, **Storage 5.4 GB of 5.8 GB** et
**Memory 2.6 GB of 3.8 GB**. Le script attend la fermeture de la fenêtre
d'écran de lancement et deux secondes de plus avant `screencap` (le bug de
capture du splash corrigé en 1.30.9 reste corrigé).

## KVM dans la CI

Les runners GitHub-hosted `ubuntu-latest` (x86_64) exposent `/dev/kvm` mais
l'utilisateur du runner n'a pas le droit de l'ouvrir. Le job ajoute la règle
udev documentée par `android-emulator-runner` :

```
KERNEL=="kvm", GROUP="kvm", MODE="0666", OPTIONS+="static_node=kvm"
```

puis recharge udev et vérifie que `/dev/kvm` est lisible et inscriptible.

- **KVM disponible** : l'émulateur est `x86_64`, API 34, image `google_apis`
  (son pont natif ARM64 permet d'installer l'APK release ARM pour
  `verify-install.sh`), profil `pixel_5`, 4 cœurs et 4 Go de RAM, avec
  accélération matérielle.
- **KVM absent** : le job émet un avertissement et bascule sur l'étape
  `arm64-v8a`, API 29, image `google_apis`, profil `pixel_2`, avec un délai de
  démarrage de 30 minutes. C'est un appareil émulé logiciellement, beaucoup
  plus lent ; si le runner ne sait pas exécuter cette image, le job échoue et
  l'artefact ci-dessus montre pourquoi. Pour un résultat fiable sur une machine
  sans KVM, utilisez l'image Docker ci-dessous sur un hôte Linux avec KVM.

`/dev/kvm` n'existe pas dans la VM de développement de ce dépôt (pas de
virtualisation imbriquée, pas de Docker installé) : le parcours ne peut donc
pas y être exécuté. Il tourne dans GitHub Actions ou via l'image Docker.

## Image Docker reproductible

Le fichier `docker/emulator/Dockerfile` construit une image Ubuntu 24.04 avec
JDK 17, les command-line tools Android épinglés, `platform-tools`, `emulator`,
la plateforme 35, les build-tools 35.0.0 et l'image système
`android-34;google_apis;x86_64`, puis crée un AVD `journey`. Le point d'entrée
construit les APK depuis le dépôt monté, démarre l'émulateur en headless
(4 cœurs, 4 Go) et appelle `scripts/emulator-journey.sh`.

Prérequis : un hôte Linux avec KVM accessible (`ls -l /dev/kvm`) et Docker.

```bash
docker build -f docker/emulator/Dockerfile -t originos-emulator .
docker run --rm --device /dev/kvm -v "$PWD":/workspace originos-emulator
```

Sous Docker Desktop (macOS/Windows), `/dev/kvm` n'est pas transmis : lancez
l'image sur une machine Linux avec KVM, ou sur un runner GitHub Actions avec
KVM. Le conteneur s'arrête avec un message clair si `/dev/kvm` manque.

L'image n'a pas pu être construite dans la VM de développement (Docker n'y est
pas installé) ; le job CI reste la preuve exécutée du parcours.

## Ce qui reste hors de portée

- Un vrai téléphone Vivo / OriginOS (comportement des réglages constructeur,
  Shizuku avec un appareil physique).
- Le lanceur réel : le test lie le widget avec un `AppWidgetHost` de test, pas
  avec le lanceur du système.
- Les gestes manuels, TalkBack et le rendu exact des écrans : ils restent
  couverts par Robolectric/Paparazzi et les vérifications sans téléphone de
  `docs/PROVEN-WITHOUT-A-PHONE.md`.
