# Chapitre 7 : Calendrier

La page **Calendrier** affiche les tâches, les jalons et les livraisons de version dans les vues jour, semaine, mois et agenda. Avec le bouton **Feuille de route**, la même page liste les versions, les jalons et les itérations mois par mois.

Au-dessus du calendrier, choisissez les projets à afficher :
*   **Ce projet** : seulement le projet courant (par défaut). Pour le changer, utilisez le sélecteur de Planner, Kanban ou Gantt, ou ouvrez un projet depuis la page Projets.
*   **Tous les projets** : tous les projets que vous pouvez lire. Chaque élément commence par le nom de son projet.

---

## Ce qui apparaît dans le Calendrier

Le Calendrier lit les tâches là où elles sont et n'en fait aucune copie (les tâches archivées sont exclues).
*   Si la tâche a un **Début prévu** et une **Fin prévue**, elle apparaît comme une barre couvrant tous les jours du début à la fin.
*   Si elle n'a qu'une **Échéance**, elle apparaît comme un élément d'un seul jour à cette date.
*   Un **jalon** (tâche de type Jalon) apparaît à son jour avec le symbole **◆** devant le titre et une bordure pleine.
*   Une **version** apparaît le jour de livraison prévu, ou le jour où elle a été livrée, comme **Version** suivie de son nom, avec une bordure en tirets.
*   Les tâches sans dates prévues ni échéance n'apparaissent pas.

Quand un jour compte trop d'éléments, un lien « + N de plus » apparaît : cliquez dessus pour les voir tous.

---

## Vues du calendrier

Le Calendrier propose quatre vues différentes :
*   **Mois** : tout le mois en un coup d’œil.
*   **Semaine** : une semaine, avec plus de détails par jour.
*   **Jour** : une seule journée en détail.
*   **Agenda** : une simple liste des éléments, triés par ordre chronologique.

Passez d’une vue à l’autre avec les boutons de la barre d’outils du calendrier. La même barre d’outils propose **Retour**, **Aujourd’hui** et **Suivant** pour parcourir la période affichée.

---

## Navigation

L’en-tête en haut vous donne un contrôle précis de la navigation :

*   **Sélecteur de mois** : une liste déroulante de tous les mois (dans votre langue). Choisissez un mois pour y accéder directement.
*   **Sélecteur d’année** : une liste déroulante des années (année en cours ± 10). Passez instantanément d’une année à l’autre.
*   **Bouton Aujourd’hui** : cliquez pour revenir immédiatement à la date du jour.
*   **Bouton Actualiser** : recharge les tâches depuis le serveur.

---

## Distinguer les éléments

Chaque élément a un fond clair et une barre colorée à gauche ; la **Légende** du panneau de droite résume les signes.
*   **Barre rouge** : tâches dont l'échéance est passée et encore ouvertes. Une tâche due aujourd'hui n'est pas encore en retard ; les tâches **Terminée** ou **Annulée** ne le sont jamais.
*   **Barre verte** : tâches **Terminée**.
*   **Barre bleue** : tâches **En cours**.
*   **Barre grise** : toutes les autres tâches.
*   **◆ et bordure pleine** : jalon. **Bordure en tirets** : livraison de version.

La couleur n'est jamais le seul signe : le symbole, la bordure et le texte disent déjà de quel élément il s'agit. Un clic sur une tâche affiche son **statut** et sa **priorité** dans le panneau latéral.

---

## Créer une tâche depuis le Calendrier

Cliquez sur un jour (ou sélectionnez une plage) dans le calendrier pour créer une nouvelle tâche :

1. L’**éditeur de tâche** s’ouvre (« Nouvelle tâche », voir le chapitre 3) avec les dates déjà remplies : **Début prévu** au jour cliqué, **Fin prévue** et **Échéance** au jour suivant.
2. Saisissez au moins le **Titre**. Si vous le souhaitez, dans le champ **Type**, choisissez par exemple **Réunion**, **Appel**, **Rendez-vous** ou **Bloc de tâches**.
3. Cliquez sur **« Créer la tâche »**.

La tâche apparaît dans le calendrier (ainsi que dans le Planificateur, le Kanban et le Gantt).

Avec **Tous les projets**, un clic sur un jour ne crée aucune tâche : affichez seulement le projet courant pour en ajouter une.

---

## Afficher les détails

Cliquez sur un élément du calendrier pour voir son **titre** et sa **date** dans le **panneau de droite**.

Pour modifier la tâche, ouvrez-la depuis le Planificateur ou le tableau Kanban.

---

## Statistiques du calendrier

Le panneau de droite (**Calendrier des tâches**) affiche aussi un encadré **Statistiques** :
*   **Événements du calendrier** : le nombre de tâches du projet qui apparaissent dans le calendrier.
*   **Tâches avec échéance** : le nombre total de tâches pour lesquelles une échéance est définie.
*   **Ce mois-ci** : le nombre de tâches qui tombent dans le mois affiché (selon le début prévu ou, à défaut, l’échéance).
*   **En retard** : le nombre de tâches dont l’échéance est dépassée.

---

## Feuille de route et versions

Le bouton **Feuille de route**, à côté de **Calendrier**, liste mois par mois :
*   les **versions**, avec leur date de livraison prévue (ou de livraison) et le nombre de leurs tâches terminées ;
*   les **jalons**, avec l'état **À atteindre** ou **Atteint** ;
*   les **itérations**, avec leur période (Chapitre 3).

Les éléments sans date viennent en dernier, sous **Sans date**. Avec **Tous les projets**, la feuille de route indique aussi le projet de chaque élément.

### Les versions du projet
Avec **Ce projet**, le panneau **Versions** apparaît à droite. Une version regroupe les tâches qui sortiront ensemble, par exemple la réouverture d'un guichet ou une livraison du site web.
*   **Nouvelle version** demande **Nom**, **Livraison prévue** et **Description** ; **Créer la version** l'ajoute comme **Planifiée**.
*   **Modifier** change le nom, la livraison prévue et la description, même après la livraison ; un champ laissé vide est effacé. Une version archivée ne se modifie plus.
*   Vous placez les tâches dans une version avec le champ **Version** de l'éditeur de tâche, ou dans le Kanban avec les colonnes par version (Chapitre 3).
*   **Livrer** marque la version **Livrée** à la date du jour ; **Archiver** la retire des choix de l'éditeur et du Kanban, tout en la gardant dans la feuille de route et dans les tâches qui la nomment.
*   **Supprimer** n'est possible que pour une version encore planifiée : ses tâches restent, sans version.

Les personnes qui peuvent seulement lire le projet voient la feuille de route et les versions, sans les commandes qui les modifient.

---

## Réunions

Le bouton **Réunions**, à côté de **Feuille de route**, regroupe les réunions de travail du projet courant : à gauche celles **À venir** et celles **Passées**, à droite la réunion choisie. Les réunions apparaissent aussi dans le calendrier à leur heure, avec une bordure pleine ; une réunion annulée reste visible, barrée. Un clic sur l'une d'elles affiche dans le panneau de droite quand et où elle a lieu, avec le bouton **Ouvrir la réunion**.

### Créer une réunion ou une série
**Nouvelle réunion** demande **Titre**, **Date**, **Début**, **Fin** et **Lieu ou lien**. Avec **Répéter**, choisissez **Chaque semaine**, **Toutes les deux semaines** ou **Chaque mois** ; sous **Se termine**, indiquez après combien de réunions (de 2 à 104) ou à quelle date, dans les deux ans. Chaque réunion de la série est une réunion à part entière, avec son ordre du jour et ses notes. Une série mensuelle commencée le 31 revient au 31 les mois qui en ont un.

Dans les **Détails** d'une réunion d'une série, choisissez si les modifications et la suppression s'appliquent à **Cette réunion seulement** ou à **Celle-ci et les suivantes de la série** : titre, lieu, objet et un changement d'horaire atteignent aussi les réunions suivantes, tandis que l'état et les notes restent toujours sur cette réunion.

### Ordre du jour, participants et notes
*   L'**Agenda** se compose de sections (par exemple « Actualités ») avec leurs points dans l'ordre ; les flèches déplacent sections et points. **Modifier** ouvre les champs d'un point : **Minutes prévues**, **Présenté par**, **Section**, **Tâche liée**, **Notes de préparation** et **Ce qui a été dit**. En haut à droite, vous voyez les minutes prévues par l'ordre du jour face à la durée de la réunion, avec un avertissement en cas de dépassement.
*   **Participants** liste les personnes du projet (une fois chacune) et les invités, avec leur présence : **Invité**, **Présent**, **Absent** ou **Excusé**. Personne ne reçoit d'invitation ni de message.
*   **Notes générales** garde ce qui a été dit hors des points de l'ordre du jour ; elles s'enregistrent avec **Enregistrer les notes**.

### Décisions et actions
*   **Enregistrer la décision** inscrit la décision dans le journal des décisions de **Maîtrise des modifications** (chapitre 16), liée à la réunion et, si vous le souhaitez, à un point de l'ordre du jour. **Ouvrir une demande de modification** ouvre une demande de modification en brouillon avec le même titre, la décision comme description et la justification.
*   Chaque **action** est une tâche du projet : **Créer la tâche** la crée avec un responsable et une échéance, et vous la suivez dans le Planificateur comme les autres. Retirer une action de la réunion ne supprime pas la tâche.

Supprimer une réunion supprime son ordre du jour et ses notes ; les décisions restent dans le journal et les tâches dans le projet.

### Les notes en PDF
**Notes de réunion (PDF)** télécharge les notes de la réunion dans la langue de l'interface : quand et où, participants, ordre du jour avec ce qui a été dit, décisions et actions. Ce sont des notes de travail du projet ; pour les procès-verbaux des organes d'une association, utilisez l'outil prévu à cet effet.

Les personnes qui ne peuvent que lire le projet voient réunions, ordres du jour et notes et téléchargent le PDF, sans les commandes pour les modifier.

---

## Chapitre suivant

Voir le chapitre 8 : **Charte et tableau de bord de direction**.
