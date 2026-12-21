# Chapitre 8 : Charte et tableau de bord de direction

La page **Charte**, intitulée **Tableau de bord de direction**, rassemble les objectifs, les risques, les livrables et les indicateurs du **projet actuel**.

---

## Choisir le projet

Dans la barre supérieure, vous trouvez :
*   Un **sélecteur de projet** : choisissez le projet à analyser. L’entrée **« Sélectionner un projet... »** vous amène à la page Projets.
*   Un bouton  **Actualiser** pour recharger les données.

Si aucun projet n’est sélectionné, la page affiche uniquement le message **« Sélectionnez un projet »**.

En haut de la page, vous voyez le **nom du projet**, la légende « Tableau de bord de direction et charte », le **badge de statut** et un bouton **« Actualiser »**.

---

## La ligne des statistiques

Quatre cartes de synthèse donnent une vue d’ensemble immédiate :

| Carte | Ce qu’elle affiche |
|------|---------------|
| **Avancement** | Pourcentage de tâches terminées dans le projet |
| **En retard** | Nombre de tâches dont l’échéance est dépassée |
| **Livrables** | Livrables terminés (avancement à 100 %) par rapport au total (par exemple « 3/7 ») |
| **Risques élevés** | Nombre de risques dont l’**impact** est Haute ou Critique |

### Le badge de statut
À côté du nom du projet, vous voyez le statut global :
*    **Dans les temps** (vert) : tout se déroule comme prévu.
*    **À risque** (jaune) : la dernière référence montre un léger écart.
*    **Retardé** (rouge) : la dernière référence montre un écart important.
*    **Bloqué** : au moins un risque a un impact **Critique**.

Mode de calcul : si un risque a un impact Critique, le statut est toujours **Bloqué** ; sinon, il découle de la comparaison avec la référence la plus récente (voir « Références et écarts »). Sans référence, le projet est **Dans les temps**.

---

## Charte de projet

La charte est le document fondateur de votre projet.

### La carte « Charte de projet »
*   **Commanditaire** : qui parraine ou finance le projet (champ texte).
*   **Chef de projet** : qui dirige le projet (champ texte).
*   **Objectifs** : ce que le projet vise à atteindre (zone de texte).
*   Cliquez sur **« Modifier »** dans l’en-tête de la carte pour modifier les champs, puis sur **« Enregistrer »** pour les conserver.

### Sections Markdown
Sous la carte se trouvent deux sections avec un éditeur Markdown :
*   **Objectifs / énoncé du problème** : quel problème ce projet résout-il ?
*   **Analyse de rentabilité** : pourquoi ce projet vaut-il la peine d’être mené ?

Chaque section dispose d’un bouton **« Modifier »** / **« Enregistrer »**. En mode modification, l’éditeur Markdown apparaît ; après l’enregistrement, le contenu mis en forme s’affiche. Une section vide indique « Aucun contenu. Cliquez sur Modifier pour en ajouter. »

---

## OKR (objectifs et résultats clés)

Les OKR vous aident à suivre des objectifs stratégiques et des résultats mesurables.

### Créer un OKR
1. Cliquez sur le bouton **« + »** dans l’en-tête de la section **OKR**.
2. Saisissez l’objectif dans le champ **« Objectif... »** (par exemple « Accroître l’engagement des utilisateurs »).
3. Cliquez sur **« Ajouter »** (ou appuyez sur Enter).

### Ajouter des résultats clés
Chaque OKR peut avoir plusieurs résultats clés :
1. Cliquez sur l’icône **⊕** (« Ajouter un résultat clé ») à côté de l’OKR.
2. Renseignez :
    *   **Nom du résultat clé** (par exemple « Atteindre 1000 utilisateurs actifs par jour »).
    *   **Cible** : la valeur visée (par exemple 1000).
    *   **Unité** (par exemple « utilisateurs », « % », « € »).
3. Cliquez sur **« Ajouter »**.

### Suivre l’avancement
*   Cliquez sur un OKR pour **déplier** ses résultats clés.
*   Chaque résultat clé affiche un champ avec la **valeur actuelle** (modifiez-la : elle est enregistrée lorsque vous quittez le champ), la cible avec son unité (« / 1000 utilisateurs ») et une petite barre de progression.
*   L’**avancement global** de l’OKR est la moyenne de ses résultats clés. Sa barre est verte (≥100 %),  bleue (≥50 %) ou jaune (<50 %).

### Supprimer
*   Cliquez sur l’**icône de corbeille** à côté d’un OKR pour le supprimer (avec confirmation).
*   Cliquez sur l’icône **ⓧ** à côté d’un résultat clé pour le retirer (sans confirmation).

---

## Registre des risques

Suivez et gérez les risques du projet en évaluant leur probabilité et leur impact. Le badge rouge de l’en-tête indique le nombre total de risques.

### Ajouter un risque
1. Cliquez sur le bouton **« + »** dans l’en-tête de la section **Risques**.
2. Renseignez :
    *   **« Description du risque... »** (par exemple « Un développeur clé pourrait partir en cours de projet »).
    *   **Probabilité** : Basse, Moyenne, Haute ou Critique (par défaut : Moyenne).
    *   **Impact** : Basse, Moyenne, Haute ou Critique (par défaut : Moyenne).
    *   **« Stratégie d’atténuation... »** (par exemple « Former l’équipe de manière croisée, tout documenter »).
3. Cliquez sur **« Ajouter »**.

### Consulter les risques
*   Chaque risque affiche sa description et deux badges : **P:** (probabilité) et **I:** (impact).
*   Cliquez sur un risque pour le **déplier** et lire l’**Atténuation**.
*   Cliquez sur l’**icône de corbeille** pour le supprimer (avec confirmation).

> **À retenir :** un risque d’impact **Critique** fait passer le statut du projet à **Bloqué**, et les risques d’impact Haute ou Critique sont comptés dans **Risques élevés**.

---

## Livrables clés

Suivez ce que votre projet doit produire, avec l’avancement et le statut de risque.

### Ajouter un livrable
1. Cliquez sur le bouton **« + »** dans l’en-tête de la section **Livrables clés**.
2. Renseignez :
    *   **« Nom du livrable... »** (par exemple « Maquettes de l’interface utilisateur »).
    *   La **date d’échéance** (facultative).
3. Cliquez sur **« Ajouter »**. Le livrable démarre à 0 % avec le statut OK.

### Suivre les livrables
Chaque livrable affiche :
*   Le **nom** (barré lorsque l’avancement atteint 100 %) et la date d’échéance.
*   **Liste déroulante du statut de risque** : OK, À risque ou Bloqué.
*   **Barre de progression** et un champ numérique (0–100) pour mettre à jour le pourcentage.
*   **Bouton** : supprime le livrable (avec confirmation).

---

## Références et écarts

Les références sont un « instantané » du plan du projet à un moment donné : elles permettent de mesurer à quel point la réalité s’écarte du plan.

### Créer une référence
1. Cliquez sur le bouton **« + »** dans l’en-tête de la section **Références**.
2. Saisissez un nom dans le champ **« Nom de la référence... »** (par exemple « Plan initial », « Calendrier d’origine »).
3. Cliquez sur **« Créer »**.

LibrePM enregistre pour chaque tâche les **dates de début et de fin prévues** et l’**effort estimé**.

### Consulter les écarts
En haut de la section, l’encadré **« Dernier écart »** compare le plan actuel avec la référence la plus récente :
*   **Nom de la référence** et **badge de statut** (Dans les temps, À risque, Retardé).
*   **Écart de planning** : de combien de jours la fin prévue du projet s’est déplacée par rapport à la référence.  Rouge (positif) = retard,  vert (négatif) = avance.
*   **Écart d’effort** : différence en heures entre l’effort estimé actuel et celui de la référence.

Le statut est **Dans les temps** si ni le planning ni l’effort n’ont augmenté, **À risque** si le glissement est d’au plus 3 jours ou si l’effort a augmenté d’au plus 10 %, sinon **Retardé**.

### La liste des références
*   Chaque référence affiche son nom, sa date et le nombre de tâches enregistrées.
*   Cliquez sur une référence pour voir son écart (**Planning** et **Effort**) ; cliquez de nouveau pour la refermer.
*   Cliquez sur l’**icône de corbeille** pour la supprimer (avec confirmation).

---

## Carte de l’équipe

Une carte rapide qui affiche :
*   Le **Commanditaire** et le **Chef de projet** (issus de la charte).
*   Si des membres sont surchargés entre aujourd’hui et la fin du mois, un badge **« N surchargé »**.
*   Si le commanditaire et le chef de projet ne sont pas définis : « Consultez la page Équipe pour la liste complète ».
*   Le bouton **« Gérer »** : ouvre la page Équipe.

---

## Liens rapides

En bas de la colonne de droite :
*   **« Aller au diagramme de Gantt »** : ouvre la vue Gantt.
*   **« Ressources et charge de travail »** : ouvre la page Ressources.

---

## Chapitre suivant

Voir le chapitre 9 : **Ressources et charge de travail**.
