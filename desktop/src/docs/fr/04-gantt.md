# Chapitre 4 : Planification et Gantt

Le **Gantt** présente les tâches, les dates et les dépendances du projet sur une chronologie.

---

## Qu’est-ce qu’un Gantt ?

Le diagramme affiche les dates en haut et les tâches sur l’axe vertical.
Chaque tâche est une barre colorée qui va d’une date de début à une date de fin.

Plus la barre est longue, plus la tâche prend de temps.

Ouvrez la page **« Gantt »** dans la barre latérale : le diagramme affiche les tâches du **projet actuel**, que vous pouvez changer avec le sélecteur en haut.

### D’où viennent les dates ?
Les barres utilisent le **Début prévu** et la **Fin prévue** de la tâche (la section « Planification et Gantt » de l’éditeur de tâche, chapitre 3). Si une tâche n’en a pas, LibrePM les estime pour pouvoir quand même la dessiner :
*   **Début** : à partir de l’échéance moins la durée estimée (effort), ou de la veille de l’échéance, ou de la date de création.
*   **Fin** : à partir de l’échéance, ou du début + l’effort, ou du début + 1 jour.

Ces estimations ne servent qu’à l’affichage : pour une planification précise, définissez les dates dans l’éditeur.

---

## Dépendances

Dans un projet complexe, on ne peut pas tout faire en même temps.
Exemple : « Je dois d’abord acheter la peinture (tâche A), ensuite je peux peindre le mur (tâche B) ».


Une dépendance indique : **« La tâche B dépend de la tâche A »**.
Dans le Gantt, elle apparaît sous forme de **flèche** reliant A à B.

Le moteur de planification prend en charge quatre types de dépendances :
*   **FS (fin à début)** : la plus courante. B commence après la fin de A.
*   **SS (début à début)** : B commence quand A commence.
*   **FF (fin à fin)** : B se termine quand A se termine.
*   **SF (début à fin)** : B se termine quand A commence.

### D’où viennent-elles ?
Les dépendances d’une tâche se gèrent dans l’éditeur de tâche, dans le cadre **Prédécesseurs** de la section « Planification et Gantt » (visible pour les tâches déjà enregistrées) :
1.  Choisissez le **Prédécesseur**, la tâche qui doit venir avant.
2.  Choisissez le **Type de lien** : Fin à début, Début à début, Fin à fin ou Début à fin.
3.  Si besoin, indiquez un **Décalage en jours ouvrés** (un nombre négatif fait se chevaucher les deux tâches).
4.  Cliquez sur **Ajouter un prédécesseur**. Le X à côté d’un prédécesseur le retire.

Un lien avec lequel deux tâches s’attendraient mutuellement (A après B et B après A, même en passant par d’autres tâches) est refusé avec un message. Des dépendances sont aussi créées quand vous démarrez un projet depuis un **modèle de la galerie** (chapitre 10) qui en contient.

### Que se passe-t-il quand une tâche change ?
Chaque tâche a un **Mode de planification**, dans la section « Planification et Gantt » de l’éditeur de tâche :
*   **Automatique** (par défaut) : quand un prédécesseur dépasse le début de la tâche, celle-ci est repoussée au **premier jour ouvré** autorisé, en sautant les week-ends et les jours fériés du calendrier de travail, et garde sa durée en jours ouvrés. Une tâche n’est jamais avancée : si le prédécesseur avance, elle reste où elle est.
*   **Manuel** : la tâche garde les dates que vous fixez, même si un prédécesseur se déplace.

Si une tâche a un début et un effort estimé mais pas de fin, la fin planifiée est calculée à partir de l’effort, en ne comptant que le temps de travail. Les jalons restent de durée nulle (fin = début).

---

## Jalons

Les **jalons** représentent les points de contrôle du projet.
Ce ne sont pas des choses à faire (ils durent zéro minute), mais des **objectifs importants**.
Exemple : « Livraison du projet », « Validation du client », « Lancement du site web ».

Dans le Gantt, les jalons sont mis en évidence en **orange** (représentés par des losanges dans la légende).
Ils vous permettent de repérer immédiatement les dates cruciales.

### Comment les créer ?
Dans l’éditeur de tâche, dans le champ **« Type »**, choisissez **« Jalon »**.
La fin prévue devient automatiquement égale au début et l’effort passe à « 0 min ».

---

## Se déplacer dans le temps

### Modes d’affichage
En haut à droite se trouvent trois **boutons d’affichage** pour changer l’échelle de temps :
*   **Jour** : chaque jour est visible, idéal pour la planification à court terme.
*   **Semaine** : le projet est présenté par semaines ; c’est l’affichage par défaut.
*   **Mois** : la vue d’ensemble, idéale pour les projets à long terme.

Le mode sélectionné apparaît en gras.

Le bouton flottant **« Aujourd’hui »** dans le coin du diagramme ramène l’affichage à la date du jour (le Gantt se centre aussi sur aujourd’hui à l’ouverture).

### Fonctions interactives
*   **Faire glisser une barre** déplace la tâche dans le temps ; les poignées aux extrémités de la barre (visibles au survol) changent son début ou sa fin. Au relâchement, LibrePM enregistre les nouvelles dates, en gardant l’heure qu’avait la tâche, et relit le diagramme : les tâches automatiques qui la suivent se déplacent. Si l’enregistrement échoue, un message apparaît et la barre revient à sa place. Les tâches récapitulatives ne se déplacent pas : leurs dates suivent leurs sous-tâches.
*   **Clic** : affiche un résumé (titre, badge du chemin critique le cas échéant, type, début, fin, avancement, statut et, si vous choisissez une référence, les dates approuvées et l’écart).
*   **Double clic** : ouvre l’éditeur de tâche pour modifier détails, dates, effort, mode de planification et prédécesseurs. Le diagramme se met à jour à la fermeture.
*   **Avancement** : le pourcentage que vous indiquez dans l’éditeur de la tâche (**Avancement (%)**, chapitre 3) ou en faisant glisser la petite poignée à la fin de la partie colorée de la barre ; la modification est enregistrée aussitôt. Tant qu’une tâche n’a pas d’avancement indiqué, le diagramme l’estime à partir de la liste de contrôle, sinon du rapport entre effort réel et effort estimé. Les tâches dans un statut terminé comptent toujours pour 100 %.

Les personnes qui peuvent seulement lire le projet voient le diagramme avec l’avis de lecture seule : les barres ne bougent pas et les boutons pour ajouter des tâches n’apparaissent pas.

### Boutons de la barre d’outils
*   **Sélecteur de projet** et **+ Tâche** dans l’en-tête de la page.
*   **Comparer avec la référence** : choisit une référence du projet à afficher sous les barres (voir plus bas).
*   **Jour**, **Semaine**, **Mois** : l’échelle de temps.
*   **PNG** et **PDF** : exportent le diagramme (voir plus bas).
*   **Actualiser** : recharge depuis le serveur toutes les données du Gantt.
*   **+ Ajouter une tâche** : crée une nouvelle tâche directement depuis la vue Gantt (ouvre l’éditeur de tâche).

Si le projet n’a aucune tâche, un message vous invite à ajouter des tâches avec des dates de début et de fin.

---

## La légende

Quand le projet a des tâches, une **légende** apparaît à côté du titre « | Timeline » :
*    **Critique** (rouge) : tâches du chemin critique.
*    **Jalon** (orange) : points de contrôle de durée nulle.
*    **Tâche** (bleu) : tâches ordinaires.
*    **Jour non travaillé** (colonnes ombrées, dans les vues Jour et Semaine) : week-ends et jours fériés du calendrier de travail.
*    **Référence** (trait fin sous la barre) : les dates approuvées, quand vous choisissez une référence.

Les **tâches récapitulatives** (type « Tâche récapitulative ») sont dessinées en **gris foncé**.

---

## Comparer avec une référence

Une **référence** est une photographie du plan approuvé, créée sur la page **Charte** (chapitre 8, « Références et écarts »). Dans le Gantt, le menu **Comparer avec la référence** en choisit une : un trait fin avec les dates approuvées apparaît sous chaque barre, et le résumé de chaque tâche indique les dates de la référence et l’**écart en jours** de sa fin (positif quand la tâche finit plus tard que prévu). Choisissez **Aucune référence** pour la retirer.

---

## Exporter le diagramme

Les boutons **PNG** et **PDF** enregistrent le diagramme tel que vous le voyez, avec la vue et la référence choisies : PNG comme image, PDF comme une page A4 à l’italienne. Le nom du fichier contient le nom du projet et la date du jour. L’export se fait sur votre ordinateur : rien n’est envoyé ailleurs.

---

## Codes WBS

Lorsqu’une tâche fait partie d’une WBS (Work Breakdown Structure), son **code WBS** (par exemple « 1.1 », « 1.2.3 ») apparaît avant le titre sur la barre et dans le résumé. Il aide à repérer la position de chaque tâche dans la structure du projet.

> **Remarque :** dans la version actuelle, l’interface ne propose pas d’éditeur de structure WBS : les codes n’apparaissent que pour les tâches auxquelles un nœud WBS est déjà affecté. Si aucune tâche n’en a, les barres affichent simplement le titre.

---

## Le chemin critique

Certaines tâches sont plus importantes que d’autres à terminer à temps.
Si vous retardez « Acheter les chaises », peut-être que rien ne se passe.
Mais si vous retardez « Construire le toit », vous retardez toute la maison !

Les tâches qui ne peuvent pas être retardées sans retarder l’ensemble du projet forment le **chemin critique**.
LibrePM les colore en **rouge** dans le Gantt et affiche le badge **Chemin critique** dans le résumé.

Le chemin critique est calculé automatiquement par le **moteur de planification** de LibrePM à l’aide de l’algorithme CPM (Critical Path Method), à partir des dates prévues et des dépendances entre les tâches.

---

## Chapitre suivant

Voir le chapitre 5 : **Notes, indicateurs et gestion des données**.
