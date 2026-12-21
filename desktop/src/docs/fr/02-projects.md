# Chapitre 2 : Projets

Un **projet** regroupe des tâches, des notes et des données associées autour d’un objectif, par exemple une rénovation ou une campagne marketing.

Les tâches et les notes sont liées à leur projet.

---

## Créons le premier projet !

### 1. Où aller ?
Cliquez sur **« Projets »** dans le menu de gauche.

### 2. Comment faire ?
1. En haut à droite se trouve un bouton bleu : **« + Nouveau projet »**. Cliquez sur ce bouton.
   *   Si vous n’avez encore aucun projet, vous trouverez aussi un bouton **« Créer le projet »** au milieu de la page.
2. Une petite fenêtre (une « popup ») s’affiche et vous demande deux informations :
    *   **Titre** : saisissez un nom clair (par exemple « Site web de l’entreprise »). Il est obligatoire : tant qu’il est vide, le bouton « Créer » reste désactivé.
    *   **Description** : expliquez ce qu’il faut faire (par exemple « Refaire le site web de l’entreprise »). Elle est facultative, mais aide à s’en souvenir.
    *   **Projet parent** : conservez **« Aucun (premier niveau) »** pour un projet autonome, ou choisissez un projet actif pour créer un sous-projet.
3. Cliquez sur **« Créer »** (ou appuyez sur Enter ; **« Annuler »** pour renoncer).

Le nouveau projet devient automatiquement le **projet actuel** (celui qu’affichent le Planificateur, le Kanban, le Gantt et le Calendrier).

> **Astuce :** vous pouvez aussi créer un projet depuis la **palette de commandes** : appuyez sur **Ctrl+K** et, sans rien saisir dans la zone de recherche, choisissez **« Nouveau projet »** dans la liste initiale.

> **Qui peut faire quoi :** la personne qui crée le projet en est le **Propriétaire**. Les autres membres peuvent être **Éditeur** (ils peuvent apporter des modifications) ou **Lecteur** (lecture seule). Voir le chapitre 6.

---

## Sous-projets, statut et étape

Un projet peut contenir des **sous-projets**, à n’importe quelle profondeur : par exemple un programme avec ses lots de travaux.

*   **Créer un sous-projet** : dans le menu à trois points (⋮) de la carte du projet, choisissez **« Nouveau sous-projet »** : le parent est déjà sélectionné. Vous pouvez aussi choisir le **Projet parent** dans la fenêtre « Nouveau projet ».
*   **Déplacer un projet** : dans l’onglet **Info** du Détail du projet, modifiez le **Projet parent** ou choisissez **« Aucun (premier niveau) »**. La liste ne propose jamais le projet lui-même ni ses propres sous-projets : aucun cycle ne peut donc être créé.
*   **Dans la liste**, chaque sous-projet suit son parent, présente une bordure gauche bleue et la ligne **« Sous-projet de … »** ; le parent indique combien de sous-projets il contient.
*   **Qui peut le faire** : la création ou le déplacement nécessite le rôle Propriétaire, Administrateur ou Éditeur sur le nouveau parent. Une personne qui modifie uniquement le sous-projet l’enregistre sans droits sur le parent ; si elle ne peut pas voir le parent, le champ affiche « Parent actuel (non partagé avec vous) ».

Dans l’onglet **Info**, vous pouvez aussi définir :

*   **Statut** : Dans les temps, À risque, Hors trajectoire, En pause, Clôturé. Il s’agit de votre propre évaluation, distincte de la couleur de santé calculée à partir des tâches en retard.
*   **Étape du cycle de vie** : Concept, Initialisation, Planification, Exécution, Suivi, Clôture.

Les deux apparaissent sur la carte sous forme d’étiquettes avec texte et icône. **« Non défini »** les retire. L’archivage reste une action distincte (voir plus bas).

---

## La couleur de la santé

La bordure de la carte et la barre de progression indiquent la santé du projet, calculée à partir des tâches en retard selon les seuils ci-dessous. Elle est distincte du **Statut** que vous choisissez.

*   **Aucune bordure colorée (OK)** : il n’y a aucune tâche en retard.
*   **Bordure jaune (WARNING)** : il y a de 1 à 3 tâches en retard.
*   **Bordure rouge (CRITICAL)** : il y a plus de 3 tâches en retard. La barre de progression devient aussi rouge.

Une tâche est « en retard » lorsque son échéance est dépassée et qu’elle n’est pas au statut Terminé.

### Que montre la carte du projet ?
Chaque carte de projet présente des informations utiles en un coup d’œil :
*   **Description** : le texte saisi lors de la création.
*   **Avancement des tâches** : un compteur des tâches terminées par rapport au total (par exemple « 3/10 Tâche »).
*   **Nombre de retards** : s’il y a des tâches en retard, un avertissement rouge apparaît (par exemple « 2 En retard »).
*   **Barre de progression** : une fine barre qui indique la part des tâches terminées.
*   **Icône d’archive** : si le projet est archivé, le titre apparaît barré avec une icône d’archive et la carte est grise.

---

## Ouvrir, fermer et archiver

### 1. Ouvrir le projet
Pour afficher les détails d’un projet, cliquez sur le bouton **« Ouvrir le projet »** en bas de la carte (le bouton est désactivé pour les projets archivés). La fenêtre **Détail du projet** s’ouvre.

#### La fenêtre Détail du projet
La fenêtre comporte **quatre onglets** :

*   **Info** : vous pouvez y modifier **Nom du projet**, **Description**, **Projet parent**, **Statut** et **Étape du cycle de vie**. Cliquez sur **« Enregistrer les modifications »** une fois terminé.
*   **Notes** : affiche les dernières notes rattachées au projet. Le bouton **+** crée à la volée une nouvelle note de projet (elle s’ouvre dans la page Notes) ; un clic sur une note l’ouvre dans la page Notes. S’il y a plus de cinq notes, un lien **« Tout voir »** apparaît.
*   **Équipe** : le bouton **« Ouvrir la gestion de l’équipe »** ouvre une fenêtre où vous voyez les **Membres** du projet avec leur rôle (et pouvez retirer, avec l’icône de corbeille, toute personne qui n’est pas Propriétaire) et, dans l’onglet **Ajouter**, ajouter un utilisateur LibrePM (**« Connecter un utilisateur LibrePM »**) ou créer un utilisateur local (**« Créer un utilisateur local »**) en choisissant le **Rôle** (Éditeur ou Lecteur). Seul le Propriétaire peut ajouter des membres.
*   **Modules** : des interrupteurs pour activer ou désactiver les modules fonctionnels du projet : **Suivi du temps**, **Planification**, **Finances** et **Subventions et parties prenantes**. Cliquez sur **« Enregistrer les modifications »** pour conserver votre choix.
*   **Types de tâche proposés** : Dans le même onglet, choisissez les types de tâche que le projet propose. Les tâches et les tâches récapitulatives sont toujours disponibles ; les tâches existantes gardent leur type même si vous le désactivez.
*   **Plugins** : En bas de l’onglet, les personnes qui gèrent le projet activent les plugins installés dans **Paramètres → Plugins**. L’interrupteur s’applique aussitôt, sans **« Enregistrer les modifications »** (Chapitre 13).

> **Remarque :** dans la version actuelle, les paramètres des modules sont enregistrés sur le projet, mais toutes les pages restent de toute façon accessibles depuis la barre latérale.

En bas de la fenêtre se trouvent :
*   **Supprimer** (bouton rouge, à gauche) : supprime définitivement le projet (avec confirmation).
*   **Archiver / Rouvrir** (bouton gris, à gauche) : archive un projet terminé ou rouvre un projet archivé.
*   **Aller au planificateur** (bouton vert, à droite) : fait du projet le projet actuel et passe directement à la vue Planificateur pour commencer à travailler sur les tâches.

### 2. Modifier le projet
Le nom est erroné ? Cliquez sur **« Ouvrir le projet »**, restez dans l’onglet **Info**, modifiez le nom ou la description et cliquez sur **« Enregistrer les modifications »**.

Les Lecteurs ne peuvent ni modifier, ni archiver, ni rouvrir le projet.

### 3. Actions rapides depuis la carte
Chaque carte de projet comporte un **menu à trois points** (⋮) dans le coin supérieur droit, avec des actions rapides :
*   **Archiver** (ou **Rouvrir** s’il est déjà archivé) : range le projet au grenier sans le supprimer.
*   **Supprimer** : supprime définitivement le projet (avec confirmation).

### 4. Archiver le projet
Le travail est terminé ? Ne le jetez pas ! Vous pouvez le ranger au grenier (**Archiver**).
1. Cliquez sur les trois points (⋮).
2. Choisissez **« Archiver »**.
Le projet disparaît de la liste principale, mais il n’est pas perdu ! Ses sous-projets restent où ils sont et continuent d’indiquer leur parent archivé.

### 5. Revoir d’anciens travaux
Vous voulez voir les projets terminés ?
1. En haut de la page Projets, activez l’interrupteur **« Afficher les archivés »**.
2. La liste affiche alors **uniquement** les projets archivés : ils sont gris avec un titre barré pour indiquer qu’ils sont clos. Désactivez l’interrupteur pour revenir aux projets actifs.
3. Pour en rouvrir un, cliquez sur les trois points et choisissez **« Rouvrir »**.

---

## Supprimer définitivement (attention !)
Si vous avez créé un projet par erreur et souhaitez le supprimer définitivement :
1. Cliquez sur les trois points (⋮).
2. Choisissez **« Supprimer »**.
3. Une confirmation vous est demandée (**« Supprimer le projet ? »**) avec le bouton **« Supprimer le projet »**. Si vous confirmez, le projet **disparaît** avec toutes ses tâches et notes. Ses **sous-projets restent** et passent au premier niveau. À utiliser avec prudence !

Vous pouvez aussi supprimer depuis la fenêtre **Détail du projet** avec le bouton rouge **« Supprimer »** en bas à gauche.

> **Remarque :** seul le **Propriétaire** du projet peut le supprimer. Si vous êtes Éditeur ou Lecteur, la suppression est refusée.

---

## Partir d’un modèle
Vous ne voulez pas partir de zéro ? LibrePM propose une **Galerie** de modèles de projet préconfigurés ! Ouvrez la page **Galerie** dans la barre latérale pour parcourir et utiliser les modèles. Plus de détails au chapitre 10.

---

## Chapitre suivant

Voir le chapitre 3 : **Tâches, planificateur et Kanban**.
