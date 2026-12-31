# Chapitre 1 : Introduction et connexion

LibrePM gère des projets, des tâches, des documents et des données de planification. Ce chapitre traite de la connexion, des profils et de la navigation.

Le profil de bureau utilise par défaut une base SQLite locale. Les fonctions locales ne nécessitent pas d’accès à Internet ; une base de données partagée nécessite l’accès au réseau configuré.

## Installation et mise à jour

Téléchargez LibrePM uniquement depuis la [page officielle des versions](https://github.com/LorenzoElSalserito/LibrePM/releases). Les paquets Windows et macOS ne sont pas encore signés numériquement : à la première ouverture, le système vous avertit donc que l’éditeur est inconnu. Cet avertissement est normal.

**Windows**
1. Ouvrez le fichier `librepm_v<version>.exe`.
2. Dans **Windows a protégé votre ordinateur**, sélectionnez **Informations complémentaires**.
3. Sélectionnez **Exécuter quand même** et terminez l’installation.

**macOS**
1. Ouvrez le fichier `.dmg`, faites glisser LibrePM dans **Applications**, puis ouvrez l’app.
2. Lorsque macOS indique qu’il ne peut pas vérifier le développeur, fermez le message et ouvrez **Réglages Système › Confidentialité et sécurité**.
3. À côté du message concernant LibrePM, sélectionnez **Ouvrir quand même** et confirmez avec votre mot de passe.

Une seule fois suffit ; après une mise à jour, l’avertissement peut apparaître une fois de plus. À partir de macOS 15, clic droit › Ouvrir ne fonctionne plus : utilisez **Ouvrir quand même**. Le fichier `.dmg` est destiné aux Mac équipés d’une puce Apple silicon (M1 ou ultérieure) ; les Mac à processeur Intel ne sont pas pris en charge. Si macOS indique que l’app « est endommagée et ne peut pas être ouverte », ouvrez le **Terminal**, exécutez `xattr -cr /Applications/LibrePM.app` et rouvrez l’app.

**Linux**
- AppImage : rendez le fichier exécutable (`chmod +x librepm_v<version>.AppImage`) et ouvrez-le.
- Debian et Ubuntu : `sudo apt install ./librepm_v<version>.deb`.
- Fedora jusqu’à la version 44 : `sudo dnf install ./librepm_v<version>.rpm` ; openSUSE : `sudo zypper install --allow-unsigned-rpm ./librepm_v<version>.rpm` (le paquet n’est pas signé : sans cette option, zypper s’arrête pour poser la question). À partir de Fedora 45, le système refuse un paquet non signé : installez LibrePM depuis le [dépôt signé](https://lorenzoelsalserito.github.io/AppRelease/), qui apporte aussi les mises à jour.

**Mise à jour.** Installez la nouvelle version par-dessus l’existante : vos données et vos paramètres sont conservés.

## Démarrage de l’application

Ouvrez LibrePM depuis le raccourci installé. L’application démarre son backend Java et attend qu’il soit disponible avant d’afficher l’interface. La configuration de bureau ne nécessite pas de démarrer un serveur séparé. La fermeture de l’application arrête le backend qu’elle a démarré.

Si le démarrage échoue, lisez le message affiché sur l’écran de démarrage. **Configura database** ouvre la récupération avant la connexion : corrigez l’hôte, le port et les identifiants MariaDB, ou sélectionnez SQLite. Testez la connexion et appliquez le choix après confirmation pour redémarrer le backend. L’écran de démarrage natif utilise des libellés en italien ; **Riprova** relance le démarrage. Le chapitre 21 décrit la configuration administrative d’une base de données partagée.

> **Vous travaillez en équipe ?** Un administrateur peut connecter plusieurs ordinateurs à la même base de données partagée (MariaDB) : vous et vos collègues voyez alors les mêmes projets, notes et messages. Tout est expliqué au chapitre 21.

---

## Étape 1 : qui êtes-vous ? (le profil)

Chaque personne qui utilise LibrePM dispose d’un **Profil**, protégé par un mot de passe.
Le profil identifie l’utilisateur dans les activités enregistrées et conserve ses préférences.

### Choisissez votre langue dès le départ
Dans le coin supérieur droit de l’écran d’accueil se trouve le bouton de la langue, avec un globe et le code de la langue actuelle (par exemple **IT**). Cliquez dessus pour ouvrir la liste des langues, chacune sous son propre nom, et choisissez-en une avant même de vous connecter. Au clavier : Entrée ouvre la liste, les flèches déplacent la sélection, une lettre mène à la langue qui commence par cette lettre, Échap ferme.

### Créer votre profil
Au premier lancement, il n’existe encore aucun profil : LibrePM affiche donc directement le formulaire **« Créez votre profil »**. (Si d’autres profils existent déjà, cliquez sur **« Créer un nouveau profil »** sous la liste.)

1. **Nom d’utilisateur** *(obligatoire)* : un identifiant unique d’au moins 3 caractères (par exemple « mario.rossi »).
2. **Nom affiché** *(obligatoire)* : la façon dont vous souhaitez être appelé (par exemple « Mario Rossi »).
3. **E-mail** *(facultatif)* : si vous en saisissez une, l’adresse doit être valide.
4. **Mot de passe** *(obligatoire)* : au moins 8 caractères, dont au moins une majuscule, une minuscule, un chiffre et un caractère spécial (par exemple `!@#`). Le bouton en forme d’œil affiche ou masque ce que vous saisissez.
5. Cochez si vous le souhaitez **« Se connecter automatiquement au prochain démarrage »**.
6. Cliquez sur **« Créer le profil et commencer »**.

Si le nom d’utilisateur est déjà pris, LibrePM vous l’indique sous le champ.

#### Choisissez votre espace de travail (facultatif)
Juste après la création, si plusieurs profils d’espace de travail sont disponibles, l’écran **« Choisissez votre espace de travail »** s’affiche : cliquez sur le profil qui correspond le mieux à votre façon de travailler, ou sur **« Passer pour l’instant »**. Vous pourrez le modifier plus tard dans **Paramètres** → **Profil d’espace de travail** (chapitre 13).

 **C’est fait !** Vous êtes connecté.

### Se connecter avec un profil existant
Si des profils existent déjà, vous voyez l’écran **« Sélectionnez un profil »** :
1. Cliquez sur la carte de votre profil (le dernier utilisé porte le badge **« Dernière utilisation »**).
2. Saisissez votre **Mot de passe** et cliquez sur **« Connexion »** (ou appuyez sur Enter). **« Annuler »** ferme la boîte.

### Mot de passe oublié ?
1. Sélectionnez votre profil et cliquez sur **« Mot de passe oublié ? »**.
2. Dans **« Confirmer le nom d’utilisateur »**, saisissez à nouveau le nom d’utilisateur du profil (il doit correspondre).
3. Saisissez **« Nouveau mot de passe »** et **« Confirmer le nouveau mot de passe »** (mêmes règles que lors de la création d’un profil).
4. Cliquez sur **« Réinitialiser le mot de passe »** : le mot de passe est modifié et vous êtes connecté directement.

### Connexion automatique
Sous la liste des profils se trouve la case **« Se connecter automatiquement avec le dernier profil utilisé »**. Si elle est cochée au moment de la connexion, au démarrage suivant LibrePM se connecte tout seul avec ce profil, **sans demander le mot de passe** : ne l’utilisez que sur un ordinateur personnel. La connexion automatique est désactivée lorsque vous utilisez **Changer de profil** ou **Quitter**.

### Supprimer un profil
Chaque carte comporte une **icône de corbeille** (**« Supprimer le profil »**). Après votre confirmation, le profil est supprimé : cette opération est irréversible.

> **Profils séparés :** créez plusieurs profils sur le même ordinateur pour distinguer vos activités professionnelles et personnelles.

---

## Organisation de l’interface

L’interface est organisée en quatre zones.

### 1. La barre latérale (à gauche)
La barre latérale permet d’ouvrir les pages de l’application, regroupées en Vue d’ensemble, Projets, Planification, Collaboration, Gouvernance, Outils et Aide. Les pages apparaissent dans cet ordre :
*   **Tableau de bord** : la vue d’ensemble de votre travail (chapitre 5).
*   **Boîte de réception** : saisie rapide de tâches à classer plus tard dans des projets (chapitre 3).
*   **Projets** : liste des projets et accès aux données associées (chapitre 2).
*   **Charte** : tableau de bord de direction avec charte de projet, OKR, risques, livrables et références (chapitre 8).
*   **Galerie** : modèles prêts à l’emploi pour démarrer rapidement de nouveaux projets (chapitre 10).
*   **Planificateur** : liste des tâches du projet (chapitre 3).
*   **Gantt** : une chronologie avec dépendances et jalons (chapitre 4).
*   **Kanban** : des cartes à déplacer entre les colonnes (chapitre 3).
*   **Calendrier** : une vue calendrier de vos tâches et événements (chapitre 7).
*   **Ressources** : charges de travail et affectation des personnes (chapitre 9).
*   **Suivi du temps** : minuteur et saisie manuelle du temps travaillé (chapitre 20).
*   **Messages** : les conversations partagées du projet (chapitre 19).
*   **Notes** : documents Markdown partagés avec les membres du projet (chapitre 5).
*   **Équipe** : les membres de vos projets et leurs rôles (chapitre 6).
*   **Contacts** : votre réseau d’autres utilisateurs de LibrePM (chapitre 6).
*   **Finances** : budgets, financements et coûts (chapitre 14).
*   **Subventions** : appels à financement et leurs obligations (chapitre 15).
*   **Parties prenantes** : registre et carte des parties prenantes (chapitre 15).
*   **Maîtrise des modifications** : demandes de modification, branches et décisions (chapitre 16).
*   **Portefeuille** : programmes regroupant plusieurs projets (chapitre 17).
*   **Analyses** : graphiques et statistiques sur votre productivité (chapitre 11).
*   **Intégrations** : flux de calendrier, import et export de données (chapitre 12).
*   **Conflits de synchronisation** : examen des éventuels conflits de synchronisation (chapitre 21).
*   **Paramètres** : apparence, sécurité, sauvegarde et préférences (chapitre 13).
*   **Guides** : manuel d’utilisation dans la langue de l’interface.

Tous les éléments sont toujours visibles, quel que soit le profil d’espace de travail choisi. La barre latérale peut être **réduite** en cliquant sur le bouton fléché en bas : seules les icônes restent (survolez-en une pour lire son nom).

> **Dernière page :** LibrePM mémorise la dernière page ouverte et l’affiche à nouveau lors de votre prochaine connexion.

### 2. La barre supérieure (en haut)
À gauche s’affiche le titre de la page en cours. À droite :

*   **Actions de la page** : des boutons qui changent selon la page (par exemple « + Nouveau projet », recherches, filtres).
*   **Cloche des notifications** : un badge rouge indique le nombre de notifications non lues (le compteur se met à jour toutes les 30 secondes). Cliquez sur la cloche pour voir les notifications **non lues**, chacune avec son motif, une phrase qui dit qui a fait quoi, la date et l’heure :
    *   **Mention** : quelqu’un vous a nommé avec **@** et votre nom d’utilisateur dans une note, un commentaire de tâche ou une page wiki.
    *   **Attribution**, **Rappel**, **Nouveau fichier**, **Nouveau commentaire**, **Revues et approbations**, **Contacts** : les autres avis du travail d’équipe.
    *   **Élément suivi** : une autre personne a modifié une tâche, une page wiki, un document, un budget ou un appel que vous suivez.
    *   **Vous êtes responsable** : les dépenses d'un projet dont vous êtes responsable ont atteint le seuil d'alerte du budget, ou la totalité du prévu.
    *   **Ouvrir** mène à ce dont parle la notification, dans son projet (pour les fichiers : **Ouvrir les fichiers**). **Marquer comme lu** et **Tout marquer comme lu** la retirent de la liste ; **Toutes les notifications** ouvre le centre de notifications.
*   **Centre de notifications** : rassemble toutes vos notifications, y compris celles déjà lues, de la plus récente à la plus ancienne. Vous pouvez les filtrer par **motif**, par **projet** et sur les **non lues uniquement**, les marquer de nouveau comme non lues ou les supprimer (après confirmation). Les notifications des projets que vous ne pouvez plus lire n’apparaissent pas.
*   **Suivre** : le bouton à l’œil sur les tâches, pages wiki, documents, budgets et appels. Qui suit un élément reçoit une notification lorsque d’autres personnes le modifient, tant qu’il peut le lire ; le nombre à côté indique combien de personnes le suivent.
*   **Mentionner** : dans les éditeurs de notes et du wiki, ouvre la liste des personnes du projet et ajoute **@nomutilisateur** au texte. À l’enregistrement, seules les personnes nommées pour la première fois et qui peuvent lire ce texte reçoivent la notification.
*   **Panneau ▸ / Panneau ◂** : affiche ou masque le panneau d’informations à droite.
*   **Menu du profil** : vos initiales dans un cercle. Cliquez dessus pour ouvrir un menu contenant :
    *   Votre nom et votre nom d’utilisateur en haut.
    *   **Paramètres** : ouvre la page Paramètres.
    *   **À propos de LibrePM** : une fenêtre avec la version, le site web, le copyright, la licence et le bouton **« Dons »**.
    *   **Ouvrir le dossier des données** : affiche, dans un avis, le chemin du dossier où LibrePM conserve vos données.
    *   **Exporter les données (JSON)** : exporte rapidement tous les projets du profil dans un fichier JSON, comme **« Exporter en JSON »** dans Intégrations (chapitre 12). Pour une sauvegarde complète de la base de données, utilisez Paramètres (chapitre 13).
    *   **Changer de profil** : revient à l’écran de sélection du profil (avec confirmation).
    *   **Quitter** : termine la session (avec confirmation) et désactive la connexion automatique.

### 3. L’espace de travail (au centre)
La zone principale affiche la page sélectionnée, par exemple les cartes de projet ou la liste du Planificateur.

### 4. Le panneau de droite (côté droit)
**Soutenir LibrePM** reste en haut du panneau de droite et ouvre la fenêtre de soutien interne. Les informations contextuelles défilent sous le bouton sans le recouvrir. Lorsque le panneau est masqué, la commande reste disponible en bas de la barre latérale gauche.

Sur le côté droit de l’écran se trouve un **panneau d’informations** qui s’adapte à la page affichée. Il peut présenter les détails de l’élément sélectionné, des statistiques et des conseils. En bas, il indique si la base de données, le service et le réseau sont disponibles. Dans une fenêtre étroite, il est d’abord fermé et s’ouvre par-dessus la page.

Vous pouvez l’afficher ou le masquer à tout moment avec le bouton **« Panneau »** de la barre supérieure, ou le fermer avec **Esc**.

---

## Palette de commandes

LibrePM dispose d’une **palette de commandes**, une barre de recherche rapide pour vous déplacer et trouver des éléments instantanément.

### Comment l’ouvrir :
Appuyez sur **Ctrl+K** (ou **Cmd+K** sur Mac). Appuyez de nouveau sur **Ctrl+K** ou sur **Esc** pour la fermer.

### Ce que vous pouvez faire :
*   **Avec le champ vide**, vous voyez les **Actions** (**Nouveau projet**, **Nouvelle réunion** dans le projet actif, **Saisir du temps**, **Exporter les données**), les éléments **Récents** ouverts depuis la palette et **Aller à…** pour chaque page dont vous disposez, **Notifications** comprise (les pages des modules désactivés n’apparaissent pas).
*   **En tapant**, vous filtrez actions et pages ; la première action devient **Créer la tâche « texte »** : avec **Entrée**, la tâche est créée dans le projet actif et s’ouvre dans le Planner. À partir de 2 caractères, LibrePM cherche aussi dans les **tâches, notes, pages wiki, documents, réunions, appels et parties prenantes**, uniquement là où votre rôle peut les lire ; choisissez un résultat pour l’ouvrir dans son projet.
*   Quand la recherche trouve des tâches, les trois premières apparaissent aussi parmi les actions comme **M'attribuer : …** : choisissez-la pour prendre la tâche (si votre rôle peut la modifier).
*   Utilisez les **flèches** pour parcourir la liste et **Entrée** pour choisir ; **Tab** passe du champ à la liste des résultats et inversement, **Échap** ferme et remet le focus là où il était.

---

## Raccourcis clavier

| Raccourci | Action |
|----------|--------------|
| **Ctrl+K** | Ouvre ou ferme la palette de commandes |
| **Ctrl+N** | Ouvre le **Planificateur** |
| **Ctrl+Shift+N** | Ouvre les **Notes** |
| **Ctrl+L** | Verrouille la session : revient directement à la sélection du profil (sans confirmation) et désactive la connexion automatique |
| **Esc** | Ferme le panneau de droite, la palette de commandes ou la boîte de dialogue ouverte |

Sur Mac, utilisez **Cmd** à la place de **Ctrl**.

---

## Étape 4 : clair et sombre (thèmes)

LibrePM propose deux thèmes visuels :
*   **Clair** : net et lumineux, idéal pour travailler de jour.
*   **Sombre** : reposant pour les yeux, parfait pour les sessions tardives (c’est le thème par défaut).

Vous pouvez changer de thème dans **Paramètres** → **Apparence** → **Thème**. L’aperçu est immédiat ; pensez à enregistrer (chapitre 13).

---

## Étape 5 : votre langue

LibrePM est disponible en italien, anglais, allemand, espagnol, français, néerlandais, polonais et portugais. Choisissez la langue dans **Paramètres** → **Apparence** → **Langue** ; sur l’écran d’accueil, utilisez le bouton de la langue en haut à droite.

> **Remarque :** dans la page **Guides**, vous pouvez choisir la langue du manuel avec un sélecteur dédié, indépendamment de la langue de l’interface.

---

## Soutenir LibrePM

Chaque mois civil, à la première ouverture après la connexion, l’app affiche une invitation à soutenir le projet. Cela vaut aussi pour la connexion automatique, et séparément pour chaque profil de cet appareil. Fermez l’invitation avec **Continuer à travailler**, le bouton de fermeture, **Esc** ou un clic en dehors de la fenêtre. Aucun paramètre ne permet de désactiver les prochaines invitations mensuelles.

Le bouton **Soutenir LibrePM** de la barre latérale ouvre la fenêtre à tout moment, y compris lorsque la navigation est réduite. Le chapitre 13 décrit les montants et le mode de paiement. Les contributions sont volontaires et confirmées sur PayPal ; l’app ne déclenche aucun paiement automatique.

## Chapitre suivant

Voir le chapitre 2 : **Projets**.
