# Chapitre 20 : Suivi du temps

La page **Suivi du temps** recueille le temps passé sur les tâches du projet : avec un minuteur pendant le travail, ou à la main après coup.

Chaque saisie est liée à une **tâche**. La somme des saisies d’une tâche est son temps passé : elle remplit les **Heures réelles** de la tâche, que l’on ne peut plus saisir à la main dès que du temps a été enregistré (chapitre 3), et alimente la comparaison avec l’estimation dans les Analyses (chapitre 11).

---

## Ouvrir la page

Cliquez sur **« Suivi du temps »** dans la barre latérale.

La page travaille sur le **projet actif**. Si aucun projet n’est sélectionné, vous verrez le message *« Sélectionnez un projet pour suivre le temps »*.

En haut se trouvent deux panneaux, **Minuteur** et **Saisie manuelle** ; en dessous, les totaux et la liste des saisies.

---

## Le minuteur

Chaque personne dispose d’**un seul minuteur à la fois**. Il continue de tourner quand vous changez de page et quand vous fermez puis rouvrez l’application, car il est conservé sur le serveur.

1. Dans le panneau **Minuteur**, choisissez la **Tâche** sur laquelle vous travaillez.
2. Cliquez sur **« Démarrer le minuteur »**.

Pendant qu’il tourne, le panneau affiche la tâche et le temps écoulé, et la **barre du haut** affiche un bouton avec l’horloge et le nom de la tâche, visible depuis chaque page.

Vous pouvez aussi le démarrer depuis le tableau **Kanban** : le bouton **Démarrer le minuteur** d’une carte lance le minuteur sur cette tâche et la passe *En cours* (chapitre 3). Si un minuteur tourne déjà sur une autre tâche, LibrePM vous demande de l’arrêter d’abord.

Pour démarrer le minuteur, il faut l’autorisation de saisir du temps sur le projet. Les personnes qui peuvent seulement lire le projet voient le minuteur désactivé.

---

## Arrêter le minuteur

Cliquez sur **« Arrêter le minuteur »** dans le panneau, sur le bouton de la barre du haut ou sur le bouton de la carte dans le tableau. Une fenêtre s’ouvre et **rien n’est enregistré tant que vous n’avez pas choisi** :

*   **Minutes** : le temps mesuré, arrondi à la minute (au moins 1). Vous pouvez le corriger, de 1 minute à 24 heures.
*   **Jour** : le jour sur lequel le temps compte, aujourd’hui par défaut.
*   **Type de travail** : Travail, Réunion, Relecture, Déplacement, Formation, Assistance ou Autre.
*   **Description (facultative)**.

Choisissez ensuite :

*   **« Enregistrer le temps »** crée la saisie et le confirme avec *« Temps enregistré »*.
*   **« Abandonner le temps »** arrête le minuteur sans rien enregistrer.
*   **« Laisser tourner »** ferme la fenêtre et le minuteur continue.

Si le minuteur tourne depuis **plus de 12 heures**, la fenêtre le signale : c’est souvent un minuteur oublié. Vérifiez les minutes avant d’enregistrer.

---

## Saisie manuelle

Minuteur oublié ? Remplissez le panneau **Saisie manuelle** :

1. Choisissez la **Tâche**.
2. Indiquez le **Jour** (aujourd’hui par défaut).
3. Saisissez les **Minutes** (de 1 à 1 440, soit 24 heures).
4. Choisissez le **Type de travail**.
5. Ajoutez si vous le souhaitez une **Description (facultative)**.
6. Cliquez sur **« Ajouter une saisie »**.

S’il manque la tâche ou si la durée n’est pas valide, un message vous le signale.

---

## Totaux et liste

*   **Total** : le temps saisi sur le projet, en heures et minutes, suivi du total par type de travail.
*   Filtre **Type de travail** : n’affiche que les saisies d’un type ; le total suit le filtre. **Tout** affiche de nouveau toutes les saisies.

La liste regroupe les saisies **par jour**, des plus récentes aux plus anciennes, avec le total du jour. Chaque ligne indique la tâche, le type de travail, qui l’a saisie, la description et la durée ; une icône distingue les saisies du minuteur des saisies manuelles.

### Modifier et supprimer

*   Le **crayon** ouvre la saisie sur place : changez le jour, les minutes, le type ou la description et cliquez sur **« Enregistrer les modifications »** (ou **« Annuler »**).
*   La **corbeille** demande confirmation (*« Supprimer cette saisie de temps ? »*) avant de supprimer : le temps ne compte plus dans le temps passé de la tâche.

Vous pouvez modifier ou supprimer **vos propres saisies**. La personne **propriétaire** du projet, ou qui l’administre avec le rôle Administrateur, peut aussi corriger celles des autres. Pour tous les autres, les boutons n’apparaissent pas.

---

## Chapitre suivant

Voir le chapitre 21 : **Base de données partagée et collaboration**.
