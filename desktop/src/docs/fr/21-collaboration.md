# Chapitre 21 : Base de données partagée et collaboration

L’application de bureau utilise par défaut une base de données locale. Un administrateur peut configurer MariaDB afin que plusieurs ordinateurs travaillent sur les mêmes projets.

Ce chapitre présente les deux modes de fonctionnement de LibrePM et ce qui change lorsque vous utilisez une **base de données partagée**.

---

## Mode local (par défaut)

Par défaut, LibrePM conserve tout dans une base de données **SQLite** située dans le dossier des données de votre ordinateur (vous en trouvez le chemin via Menu du profil → **Ouvrir le dossier des données**).
*   Il fonctionne sans Internet et sans serveur.
*   Plusieurs profils d’un même ordinateur partagent la même base de données : chacun se connecte avec son propre mot de passe.
*   Les autres ordinateurs ne voient pas vos données : pour les déplacer, utilisez l’export de la base de données ou la sauvegarde chiffrée (chapitre 13), ou l’export et l’import JSON (chapitre 12).

---

## Mode partagé (MariaDB)

Un **administrateur** peut connecter LibrePM à une base de données **MariaDB** partagée. Plusieurs installations de bureau lisent et écrivent alors les mêmes données : projets, tâches, notes, messages, pièces jointes, notifications, membres des équipes.

### Configuration et administration du poste de bureau

Ouvrez **Paramètres → Connexion à la base de données** pour sélectionner MariaDB, corriger tous les champs de connexion, tester l’accès et appliquer la connexion avec un redémarrage du backend local. Si le démarrage échoue, **Configura database** apparaît dans la fenêtre de démarrage pour une récupération avant la connexion. Un démarrage normal n’affiche pas ce bouton. Le **chapitre 13** traite des mots de passe, du TLS, de l’initialisation et du retour à SQLite.

L’administrateur prépare une base de données vide et un utilisateur disposant des autorisations nécessaires. L’initialisation depuis l’interface exige une confirmation et ne crée que le schéma, sans copier les données locales. Chaque installation se connecte à la même base de données avec ses paramètres de connexion. Le TLS du serveur, les règles du pare-feu, les sauvegardes et la restauration restent de la responsabilité de l’administrateur.

Le provisionnement et l’import d’une base SQLite existante restent des opérations d’administration explicites en ligne de commande, qui utilisent `LIBREPM_DB_*` et sont documentées dans le `README.md` du projet et dans `deploy/README.md`. Changer de connexion depuis l’interface n’exécute jamais cet import.

---

## Ce qui change pour vous

Lorsque votre LibrePM est connecté à la base de données partagée :

### Profils
L’écran **« Sélectionnez un profil »** (chapitre 1) affiche les profils de **toutes les personnes** enregistrées dans la base de données partagée. Chacune se connecte avec son propre mot de passe. Évitez la connexion automatique sur les ordinateurs utilisés par plusieurs personnes.

### Projets et rôles
Vous voyez les projets dont vous êtes **membre**. Le propriétaire les partage en ajoutant des collègues depuis la page **Équipe** (chapitre 6), avec l’un de ces rôles :
*   **Propriétaire** et **Administrateur** : peuvent tout faire dans le projet.
*   **Éditeur** : peut lire et modifier.
*   **Lecteur** : peut seulement lire.

### Ce que LibrePM protège, et ce qu’il ne protège pas
LibrePM contrôle chaque requête : qui l’émet, son rôle dans le projet, et si l’élément appartient réellement à ce projet.
*   Les personnes qui ne sont pas membres ne peuvent rien voir ni rien modifier dans le projet : budgets, coûts, subventions, commanditaires, donateurs, phases, revues de statut, dossiers de pièces justificatives, rapports.
*   Un **Lecteur** peut lire mais pas modifier.
*   Un élément d’un autre projet ne peut pas être atteint par l’intermédiaire d’un projet dont vous êtes membre.
*   Les commanditaires et les donateurs appartiennent au projet où vous les enregistrez : ils n’apparaissent pas dans les autres projets.

Ces contrôles évitent les erreurs et les accès involontaires depuis l’interface. **Ils ne constituent pas une barrière contre une personne qui dispose des identifiants de la base de données** : chaque ordinateur connecté à MariaDB les possède, et un client SQL peut lire et modifier les données directement. C’est pourquoi :
*   ne connectez à la base de données partagée que des ordinateurs et des personnes de confiance, comme vous le feriez pour un dossier réseau ;
*   utilisez un utilisateur MariaDB dédié à LibrePM, le TLS et un réseau protégé (chapitre 13) ;
*   si vous avez besoin de cloisonnements plus stricts entre les personnes, l’administrateur peut publier LibrePM comme serveur accessible en HTTPS, avec un accès authentifié (`deploy/README.md`) : les identifiants de la base de données restent alors uniquement sur le serveur.

### Notes partagées
Les notes rattachées à un **projet** ou à une **tâche** (chapitre 5) sont visibles par tous les membres du projet :
*   Tous les membres (Propriétaire, Éditeur, Lecteur…) peuvent **lire** les notes des autres.
*   Chaque membre, **Lecteurs compris**, peut aussi **écrire** des notes sur les tâches et les projets : contrairement aux Messages, les notes ne suivent pas le rôle en lecture seule.
*   Seul **l’auteur** peut modifier ou supprimer sa propre note ; pour tous les autres, elle est en lecture seule.
*   L’encadré **Notes liées** d’une tâche n’affiche que les notes des projets dont vous êtes membre, et seul l’auteur d’une note peut la lier à d’autres éléments.
*   Les notes d’une tâche ou d’un projet sont listées par ordre chronologique, même lorsque deux collègues écrivent au même moment.
*   Lorsque quelqu’un crée une note, les autres membres reçoivent une notification **« Nouveau commentaire »** dans la cloche.
*   Dans la page Notes, les portées **Tout / Boîte de réception / Envoyé** vous aident à distinguer les notes reçues de celles que vous avez écrites.

### Fichiers et pièces jointes partagés
Les pièces jointes des **tâches** (chapitre 3) et les **Fichiers du projet** du tableau de bord sont stockés **dans la base de données**, et pas seulement sur le disque de la personne qui les a téléversés. C’est pourquoi un collègue sur un autre PC les voit dans la liste et les ouvre d’un clic.
*   Tous les membres du projet (Lecteurs compris) peuvent **voir et télécharger** les fichiers.
*   Le **téléversement** de fichiers nécessite l’autorisation de modification (Propriétaire, Administrateur, Éditeur) ; les Lecteurs ne peuvent pas téléverser.
*   Seule **la personne qui a téléversé un fichier** peut le supprimer, et la suppression s’applique à tout le monde.
*   Les personnes qui ne sont pas membres du projet ne voient pas les fichiers et ne peuvent ni les télécharger ni en téléverser.
*   Lorsque quelqu’un ajoute un fichier, les autres membres reçoivent une notification **« Nouveau fichier »** dans la cloche : le bouton **Ouvrir les fichiers** vous amène à la tâche (dans le Planificateur) ou au tableau de bord du projet.
*   **50 Mo** au maximum par fichier. Sur votre PC, LibrePM conserve dans le dossier des données (`assets`) une copie des fichiers que vous avez déjà ouverts : les ouvertures suivantes sont donc instantanées.
*   Les fichiers téléversés avant cette version se trouvaient uniquement sur le PC de la personne qui les avait téléversés : ils sont copiés automatiquement dans la base de données au prochain démarrage de LibrePM **sur ce PC**. D’ici là, les autres voient le fichier dans la liste, mais le téléchargement indique que son contenu n’est pas encore disponible.

> **Remarque :** en mode local aussi, les fichiers sont stockés dans la base de données SQLite : si le dossier `assets` est perdu, LibrePM le recrée à la première ouverture des fichiers.

### Messages
La page **Messages** (chapitre 19) affiche la même conversation de projet sur chaque ordinateur.

### Dans quelle mesure est-ce du « temps réel » ?
LibrePM n’utilise pas de connexion en direct : les pages se mettent à jour en lisant la base de données.
*   Les **messages** s’actualisent d’eux-mêmes toutes les 10 secondes.
*   Le compteur de la **cloche** s’actualise toutes les 30 secondes.
*   Les autres pages affichent les modifications de vos collègues lorsque vous les rouvrez ou utilisez leur bouton d’actualisation.

---
Si un téléversement échoue, le fichier reste dans **Fichiers à téléverser** avec le motif. **Réessayer** reprend la même tentative sans ajouter de copie supplémentaire. **Abandonner le téléversement** retire seulement la tentative de la file d’attente locale : les fichiers déjà reçus restent sur le serveur et dans la liste actualisée. Vous pouvez ainsi enregistrer d’autres modifications même lorsqu’un fichier est définitivement refusé. La file d’attente dure jusqu’à la fermeture de la tâche ou au rechargement de la page. **Recharger les pièces jointes** actualise les fichiers enregistrés.


## Conflits de synchronisation

La page **Conflits de synchronisation** (intitulée **« Examen des conflits »**) sert à résoudre manuellement les cas où une même information existe en deux versions différentes, une **locale** et une **distante**, que LibrePM ne peut pas fusionner seul.

*   Si tout va bien, vous voyez *« Aucun conflit en attente »* : c’est la situation normale.
*   S’il y a des conflits, un badge jaune à côté du titre en indique le nombre. À gauche se trouve la liste : type d’élément, moment où le conflit a été détecté et, pour les tâches, le titre.
*   Cliquez sur un conflit pour voir les deux versions champ par champ, avec **« Version locale »** et **« Version distante »** côte à côte ; les lignes qui diffèrent sont mises en évidence.
*   Choisissez :
    *   **« Conserver la version locale »** : réécrit la version locale. Cela ne vaut que pour les tâches, et seulement pour les champs qu’une branche peut proposer : titre, description, dates prévues, échéance et estimation. Si des dates ou des estimations changent, LibrePM recalcule le planning.
    *   **« Accepter la version distante »** : garde la version actuelle sans rien modifier. Pour les autres types d’élément, c’est le seul choix.
*   Un message confirme la résolution et le conflit disparaît de la liste. Il faut l’autorisation de modifier l’élément.

> **Remarque :** avec la base de données partagée, tout le monde écrit directement dans les mêmes données : cette page reste donc normalement vide.

---
