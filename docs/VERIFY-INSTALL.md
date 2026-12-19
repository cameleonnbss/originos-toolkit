# Verify an install over the previous release

This check runs on Florian's computer, with a phone connected over USB. It does
not need Shizuku. It proves that Android accepts the new signed APK as an
**update**, not as a fresh install.

The script:

1. installs the previous release with `adb install -r -d`;
2. reads `versionCode` and `versionName` from `dumpsys package`;
3. installs the new release over it with `adb install -r`;
4. reads the same two values again and fails if they are not the expected ones,
   or if the version code did not increase.

`-r` keeps the app data. `-d` is used only for the first install, so an already
newer build on the phone can be replaced by the older baseline. The script never
uninstalls the app.

## One command

From the repository root, with one authorised phone connected:

```console
$ ./scripts/verify-install.sh --apk ~/Downloads/originos-toolkit-1.34.0-release.apk
```

The script downloads `1.33.0` as the baseline if `--previous` is not given.
CI runs the same script on the x86_64 API 34 `google_apis` emulator after the
instrumented journey: the signed 1.33.0 APK is installed first, then the new
signed APK with `adb install -r`.

Expected end of output:

```text
PASS
  baseline: 55 / 1.33.0
  after:    56 / 1.34.0
  package:  /data/app/.../base.apk

The app was updated with `adb install -r`; it was not uninstalled.
```

## Test 1.21.0 directly

```console
$ ./scripts/verify-install.sh \
    --apk ~/Downloads/originos-toolkit-1.34.0-release.apk \
    --previous ~/Downloads/originos-toolkit-1.21.0-release.apk
```

The baseline line then shows `34 / 1.21.0`. The expected new values stay
`56 / 1.34.0`.

## Vérifier la migration 1.30.4 → 1.30.5 (les données restent)

`verify-install.sh` vérifie seulement les versions. La commande suivante
vérifie que les **données** écrites par 1.30.4 sont toujours là après
l'installation de 1.30.5 : réglages, fréquences par appli, favoris, journal,
instantanés, historique des modifications et échecs.

```console
$ ./scripts/verify-migration.sh
```

Ce que fait la commande :

1. elle construit un APK **debug** depuis les tags `v1.30.4` et `v1.30.5`
   (ou utilise `--old-apk` / `--new-apk`). Le stockage est le même que dans
   les APK release ; le drapeau debug permet seulement à `adb run-as` de lire
   les `SharedPreferences` sans root ;
2. elle installe 1.30.4, efface ses données, puis écrit les fichiers réels de
   `app/src/test/resources/migration/v1304/shared_prefs/` (les mêmes que
   ceux du test JVM `Migration1305Test`) ;
3. elle lance 1.30.4 sur ces données et vérifie qu'il démarre sans crash ;
4. elle installe 1.30.5 par-dessus avec `adb install -r` (sans désinstaller ni
   effacer) ;
5. elle relance l'appli, relit les fichiers avec `adb run-as`, compare chaque
   valeur avant/après, puis ouvre l'écran **Journal** et vérifie que la ligne
   migrée « Afficher les appuis tactiles » s'affiche (sautée avec `--skip-ui`
   si le téléphone bloque `uiautomator`).

Sortie attendue :

```text
Data kept: 28 settings, 2 journal rows, 1 snapshot, 2 history rows, 1 failure row
History screen shows the migrated row.

PASS
  baseline: 47 / 1.30.4, seeded with the real 1.30.4 data formats
  after:    48 / 1.30.5, installed with `adb install -r` (data kept)
  checked:  settings, journal, snapshots, modification history, failures
```

Options utiles : `--serial SERIAL`, `--old-ref` / `--new-ref` pour un autre
couple de tags, `--expect-code` / `--expect-name` pour vérifier 1.34.0
(`--new-ref v1.34.0 --expect-code 56 --expect-name 1.34.0`), `--skip-ui`. Il
faut un téléphone de test : la commande efface les données de ce paquet et
remplace l'appli installée. Si une version release signée est déjà installée,
désinstallez-la une fois (la clé de signature diffère de la clé debug). Si
les tags manquent : `git fetch --tags origin`. Le test JVM équivalent tourne
sans téléphone :

```console
$ ./gradlew :app:testDebugUnitTest --tests "dev.cameleonnbss.originostoolkit.Migration1305Test"
```

## Reprise après redémarrage, force-stop ou révocation

Cette procédure se fait sur un téléphone réel, avec `adb` et l'APK release
installé. Elle vérifie les trois cas que `StartupRecoveryTest` simule sans
appareil : redémarrage, force-stop et révocation de permission. Le test JVM
couvre la décision de redémarrer, la conservation des réglages et la
restauration des fréquences d'origine ; les étapes ci-dessous vérifient le
comportement réel d'Android.

Dans tout ce qui suit :

```sh
PKG=dev.cameleonnbss.originostoolkit
APP=com.android.settings   # remplacez par l'appli dont vous réglez la fréquence
```

### Préparation (une seule fois)

1. Installez l'APK release, puis ouvrez l'application une fois.
2. Accordez les droits par `adb` (ou par les écrans de l'application) :

   ```sh
   adb shell appops set $PKG WRITE_SETTINGS allow
   adb shell appops set $PKG GET_USAGE_STATS allow
   adb shell appops set $PKG SYSTEM_ALERT_WINDOW allow
   adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS
   ```

3. Fixez deux valeurs d'origine connues, puis lisez-les pour confirmer :

   ```sh
   adb shell settings put system peak_refresh_rate 120.0
   adb shell settings put system min_refresh_rate 60.0
   adb shell settings get system peak_refresh_rate   # attendu : 120.0
   adb shell settings get system min_refresh_rate    # attendu : 60.0
   ```

4. Dans l'application : choisissez le thème **Expressive**, ouvrez **Fréquence**,
   réglez la fréquence par défaut à **144 Hz**, donnez **60 Hz** à une appli
   (par exemple les réglages), activez la **surveillance** et la
   **superposition**.
5. Vérifiez l'état de départ :

   ```sh
   adb shell dumpsys activity services $PKG | grep -E 'PerAppRefreshService|FpsOverlayService'
   ```

   Attendu : les deux services apparaissent, une notification de surveillance est
   visible, et le thème Expressive est affiché.

### Cas 1 — Force-stop

1. Arrêtez l'application de force :

   ```sh
   adb shell am force-stop $PKG
   adb shell dumpsys activity services $PKG | grep -c PerAppRefreshService
   ```

   Attendu : `0` (le service est bien arrêté).
2. Rouvrez l'application depuis son icône.
3. Attendez deux secondes, puis vérifiez :

   ```sh
   adb shell dumpsys activity services $PKG | grep -E 'PerAppRefreshService|FpsOverlayService'
   ```

   Attendu : **PerAppRefreshService** et **FpsOverlayService** réapparaissent.
   Le thème Expressive, la fréquence par défaut 144 Hz et la fréquence par appli
   sont toujours là. La notification de surveillance revient.
4. Revenez sur l'écran d'accueil du téléphone (aucune appli surveillée au premier
   plan), puis vérifiez les valeurs d'origine :

   ```sh
   adb shell settings get system peak_refresh_rate   # attendu : 120.0
   adb shell settings get system min_refresh_rate    # attendu : 60.0
   ```

   Attendu : les originaux sont restaurés, pas 60 Hz resté bloqué.

### Cas 2 — Redémarrage

1. Redémarrez le téléphone :

   ```sh
   adb reboot
   adb wait-for-device
   ```
2. Déverrouillez le téléphone **sans ouvrir l'application**, puis vérifiez :

   ```sh
   adb shell dumpsys activity services $PKG | grep -c PerAppRefreshService
   adb shell settings get system peak_refresh_rate
   adb shell settings get system min_refresh_rate
   ```

   Attendu : `0` service (l'application ne démarre rien toute seule, elle ne
   demande pas `RECEIVE_BOOT_COMPLETED`) et `120.0` / `60.0` comme originaux.
3. Ouvrez l'application. Attendez deux secondes, puis vérifiez :

   ```sh
   adb shell dumpsys activity services $PKG | grep -E 'PerAppRefreshService|FpsOverlayService'
   ```

   Attendu : les deux services redémarrent, le thème Expressive, les 144 Hz par
   défaut et la fréquence par appli sont conservés. Sur l'écran d'accueil, les
   valeurs reviennent à `120.0` / `60.0`.

### Cas 3 — Révocation puis retour de la permission

1. Retirez l'accès à l'usage, puis rouvrez l'application :

   ```sh
   adb shell appops set $PKG GET_USAGE_STATS ignore
   adb shell am force-stop $PKG
   ```
   Ouvrez l'application, allez sur **Fréquence**, puis vérifiez :

   ```sh
   adb shell dumpsys activity services $PKG | grep -c PerAppRefreshService
   ```

   Attendu : `0` service et pas de notification de surveillance, mais
   l'interrupteur de surveillance est **toujours activé** et les réglages
   (Expressive, 144 Hz, fréquence par appli) sont intacts. L'application garde
   le choix au lieu de l'effacer.
2. Rendez l'accès, revenez dans l'application (ou rouvrez-la), attendez deux
   secondes :

   ```sh
   adb shell appops set $PKG GET_USAGE_STATS allow
   ```

   Attendu : **PerAppRefreshService** redémarre, la notification revient, les
   réglages sont toujours là, et les valeurs d'origine `120.0` / `60.0` reviennent
   sur l'écran d'accueil (les originaux en attente sont restaurés).
3. Retirez le droit d'écriture des réglages système, rouvrez l'application, puis
   rendez-le :

   ```sh
   adb shell appops set $PKG WRITE_SETTINGS ignore
   adb shell am force-stop $PKG
   # ouvrir l'application, revenir sur Accueil
   adb shell appops set $PKG WRITE_SETTINGS allow
   # revenir dans l'application, puis retourner sur Accueil
   ```

   Attendu : pendant la révocation, aucune écriture ne réussit et les valeurs
   d'origine restent `120.0` / `60.0` ; après le retour du droit, la surveillance
   repart sans perte de réglage et les originaux sont restaurés.
4. Retirez le droit de superposition, rouvrez l'application, puis rendez-le :

   ```sh
   adb shell appops set $PKG SYSTEM_ALERT_WINDOW ignore
   adb shell am force-stop $PKG
   # ouvrir l'application : la superposition ne doit pas être affichée
   adb shell appops set $PKG SYSTEM_ALERT_WINDOW allow
   # rouvrir l'application : la superposition revient
   ```

   Attendu : le choix de superposition est conservé pendant la révocation et la
   superposition redémarre au retour du droit.

### Résultat attendu, en résumé

| Situation | Au retour dans l'application | Réglages et fréquences |
| --- | --- | --- |
| Force-stop | Les services activés redémarrent | Conservés ; originaux restaurés |
| Redémarrage | Rien avant ouverture ; les services redémarrent à l'ouverture | Conservés ; originaux restaurés |
| Permission révoquée | Le choix reste activé, le service attend | Conservés ; originaux en attente |
| Permission rendue | Le service redémarre | Conservés ; originaux restaurés |

Si une étape échoue, relevez `adb logcat -d | grep -i originostoolkit` et
`adb shell dumpsys package $PKG | grep -A5 'runtime permissions'` avant de
signaler le problème.

## Requirements

- `adb` on `PATH`, with USB debugging enabled.
- One device in the `device` state. If several are connected, add
  `--serial SERIAL` (see `adb devices`).
- A test phone. The script downgrades and reinstalls the app; use a phone where
  losing the current test data would be acceptable, even though `-r` keeps it.
- About 10 MB of free space for the two APKs and the install.

## If it fails

| Message | What to do |
| --- | --- |
| `expected one authorised device, found 0` | Unlock the phone and accept the USB debugging prompt. |
| `expected one authorised device, found 2` | Add `--serial` with the serial from `adb devices`. |
| `INSTALL_FAILED_VERSION_DOWNGRADE` | The first install lacked `-d`; use the script unchanged. |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | The installed app has a different signing key. Uninstall it once, then run the script again. This deletes the app data. |
| `versionCode is ... expected ...` | The APK is not the 1.34.0 release, or the version was not bumped. Check the file name and SHA-256 in the release notes. |

This script checks installation and version metadata. It does **not** check
Shizuku, undo, favorites, filters, the launcher shortcuts, the share sheet, an
`ACTION_VIEW` import or the snackbar; those are covered by the JVM tests in CI,
and the system surfaces that need a phone are listed in the release notes.
