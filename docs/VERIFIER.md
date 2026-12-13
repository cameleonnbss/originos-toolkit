# Vérifier l'appli en 2 minutes

Ce guide sert à trouver ce qui casse sur un vrai téléphone. Il ne demande pas de compte.
Il ne demande pas d'ordinateur.

**À préparer**

- Un téléphone Android 10 ou plus récent.
- L'APK `originos-toolkit-1.16.1-release.apk`.
- L'ancienne version 1.16.0 ou 1.15.0 si tu veux tester la mise à jour.
- Note chaque échec : numéro d'étape, écran, texte lu, capture.

Les étapes 1 à 6 ne demandent pas Shizuku. Les étapes 7 et 8 sont optionnelles.

## 1. Installer par-dessus l'ancienne version

Installe `originos-toolkit-1.16.1-release.apk` sans désinstaller 1.16.0 (ou 1.15.0).

**Attendu :** Android accepte la mise à jour. L'appli s'ouvre. Réglages → À propos affiche
`1.16.1`. Tes réglages et ton journal sont encore là.

## 2. Lire l'en-tête des Réglages

Ouvre **Réglages**. Regarde la carte en haut, **CE TÉLÉPHONE**.

**Attendu :** quatre lignes lisibles : Shizuku (`Arrêté`), Root (`Non détecté`), Android
(version et SDK), constructeur et modèle. Aucun texte n'est coupé ni superposé.

## 3. Ouvrir l'aide

Dans la carte **CE TÉLÉPHONE**, appuie sur **Aide**.

**Attendu :** la page d'aide s'ouvre. Elle montre « CE QUI MARCHE SANS SHIZUKU », les quatre
étapes pour activer Shizuku, l'autorisation des réglages et la section Root. Le bouton
**Retour aux Réglages** revient en arrière.

## 4. Voir une carte bloquée

Ouvre **Tweaks**, puis choisis la catégorie **Debloat**.

**Attendu :** chaque carte montre `REQUIRES SHIZUKU` et `UNAVAILABLE`. Une phrase dit
« Nécessite Shizuku… ». Le lien **Comment activer Shizuku** est visible. Ouvre une carte :
les boutons **Appliquer**, **Désactiver** et **Reapply** sont grisés.

## 5. Essayer une action sans Shizuku

Appuie sur un bouton grisé, puis sur le lien de la carte.

**Attendu :** le bouton ne fait rien. Aucun message de succès. Aucun plantage. Le lien ouvre
la page d'aide. Si un message apparaît, il dit pourquoi l'action n'a pas marché.

## 6. Vérifier Refresh et Maintenance

Ouvre **Refresh**. Regarde les pilules de taux et l'interrupteur du veilleur. Puis ouvre
**Réglages → Maintenance**.

**Attendu :** sans accès, les pilules et l'interrupteur sont grisés, avec une explication.
Dans Maintenance, **Tout annuler** et **Réinitialiser** sont grisés, avec un lien vers l'aide.
Aucun faux succès.

## 7. Démarrer Shizuku

Suis la page d'aide pour installer et démarrer Shizuku. Reviens dans l'appli et accorde
l'accès.

**Attendu :** la carte des Réglages passe à `READY`. Les cartes Debloat perdent
`UNAVAILABLE`. Les boutons grisés s'activent.

## 8. Faire une action réelle

Ouvre **Réglages → Outils → Console** (active le mode avancé si besoin). Lance `id`.
Tu peux aussi désactiver puis réactiver un paquet dans Debloat.

**Attendu :** la console affiche `uid=2000(shell)`. Une bascule de paquet réussit, puis
revient en arrière. Le journal garde une trace.

## Me dire ce qui casse

Pour chaque problème, donne :

- le numéro de l'étape ;
- le texte exact à l'écran ;
- une capture ;
- le modèle du téléphone et la version d'Android.

Si tout passe, dis simplement « les 8 étapes passent ».
