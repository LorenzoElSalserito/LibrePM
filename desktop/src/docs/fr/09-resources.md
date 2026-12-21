# Chapitre 9 : Ressources et charge de travail

La page **Ressources**, intitulée **Ressources et charge de travail**, présente la charge de travail du projet et compare les estimations aux heures enregistrées.

---

## La grille des ressources

La vue principale est un **tableau en grille** avec :
*   **Lignes** : une ligne par membre du projet, avec avatar (cercle avec les initiales) et nom, épinglée à gauche. S’il existe dans la période des tâches sans responsable, une ligne **« Non assegnato »** (non assigné) apparaît aussi.
*   **Colonnes** : une colonne par jour de la plage sélectionnée, avec l’abréviation du jour de la semaine et le numéro du jour.
*   **Cellules** : les heures de travail estimées pour ce membre ce jour-là (par exemple « 2.5h »). Les cellules sans charge restent vides.
*   **Dernière colonne (Est. / Réel)** : pour chaque membre, le total des heures **estimées** et, en dessous, les heures **réelles** des tâches de la période. La valeur réelle est en rouge si elle dépasse l’estimation,  en vert sinon.

### D’où viennent les heures
La charge repose sur l’**effort estimé** des tâches assignées au membre (chapitre 3) :
*   Si la tâche a un **début et une fin prévus**, l’effort est réparti uniformément sur chaque jour de cette plage.
*   Si elle n’a qu’une **échéance**, tout l’effort est compté le jour de l’échéance.
*   Les tâches sans dates, sans effort estimé ou archivées ne sont pas comptées.

### Code couleur
Les cellules sont colorées pour montrer d’un coup d’œil le niveau de charge :
*    **Optimal (≤ 4h)** (vert) : charge saine.
*    **Complet (4h - 8h)** (jaune) : capacité atteinte.
*    **Surcharge (> 8h)** (rouge) : charge de travail supérieure à la capacité disponible.

Une **légende** sous le tableau rappelle les couleurs. Le survol d’une cellule affiche une info-bulle avec les « heures estimées ».

Les couleurs et la légende ne sont montrées qu'aux personnes qui gèrent l'équipe du projet. Les autres voient les heures prévues sans aucun jugement sur la charge.

---

## Commandes

*   **Sélecteur de projet** (dans la barre supérieure et dans la barre d’outils de la page) : choisissez le projet dont vous voulez voir les ressources. Les projets non archivés sont listés ; le premier est sélectionné à l’ouverture de la page.
*    **Actualiser** (barre supérieure) : recharge les données.
*   **Date de début** : choisissez le premier jour de la plage à afficher.
*   **Durée de la plage** : choisissez le nombre de jours à afficher :
    *   **7 jours** : la semaine en détail.
    *   **14 jours** : vue sur deux semaines.
    *   **21 jours** : perspective sur trois semaines.
    *   **30 jours** : vue d’ensemble sur un mois.

---

## Détail des tâches par cellule

Cliquez sur n’importe quelle cellule de la grille pour voir quelles tâches pèsent sur ce membre ce jour-là.

Une fenêtre **« Tâche: nom du membre »** s’ouvre et affiche :
*   Le jour sélectionné (**« Jour : »**).
*   La liste des tâches, chacune avec :
    *   Le titre de la tâche.
    *   L’effort estimé en minutes (ou **« Non défini »**).
    *   Le bouton **« Retirer l’affectation »** (icône de personne barrée d’un X) : retire le responsable de la tâche.
*   S’il n’y a aucune tâche : « Aucune tâche assignée à cette date. »

---

## Gestion des membres

Cliquez sur le **nom d’un membre** dans la colonne de gauche pour ouvrir la fenêtre **« Gestion des membres : nom »** :
*   **Détails** : l’ID du membre.
*   Bouton **« Retirer du projet »** : retire le membre du projet (avec confirmation). Comme dans la page Équipe, seul le **Propriétaire** du projet peut le faire.

> **Astuce :** pour ajouter des membres au projet ou modifier leur rôle, utilisez la page **Équipe** (chapitre 6).

---

## Chapitre suivant

Voir le chapitre 10 : **Modèles et galerie**.
