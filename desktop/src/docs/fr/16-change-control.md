# Chapitre 16 : Maîtrise des modifications et branches

La page **Maîtrise des modifications** regroupe les demandes de modification, les branches de scénario et le registre des décisions.

Elle travaille sur le **projet actif** (choisi avec le sélecteur de projet du Planificateur, du Kanban, du Gantt ou de la Charte, ou en ouvrant un projet depuis **Projets**). Sans projet, elle affiche *« Sélectionnez un projet »*.

En haut se trouvent trois onglets : **Demandes de modification**, **Branches** et **Registre des décisions**.

> **Avertissement :** la suppression des demandes et des décisions modifiables est immédiate. Le retrait des propositions et la suppression des branches nécessitent une confirmation. Les enregistrements de fusion sont protégés.

---

## Demandes de modification

À gauche se trouve la liste des demandes ; à droite, le formulaire de la demande sélectionnée.

### Créer une demande
1. Cliquez sur **"Nouveau"**.
2. LibrePM crée une « Nouvelle demande de modification » en **Brouillon**, à votre nom, et l’ouvre à droite.
3. Remplissez le titre, la priorité, le périmètre, la description, la motivation et l’impact attendu. Les champs de texte sont enregistrés quand vous les quittez ; priorité et périmètre dès que vous les choisissez.

### Le parcours d’une demande

Le menu **Statut** n’affiche que les étapes possibles à partir de là :

*   **Brouillon** → **Soumise** : la personne qui rédige la demande la soumet. Depuis **Soumise**, elle peut la remettre en **Brouillon** pour la retirer.
*   **En revue**, **Approuvée** et **Refusée** sont décidés par la personne qui gère le projet, c’est-à-dire le propriétaire ou un administrateur. Une approbation se rouvre en la remettant en **En revue**. Faire sortir une demande de **En revue** ou de **Approuvée** revient aussi à la seule personne qui gère le projet.
*   **Mise en œuvre** ne se choisit jamais à la main : ce statut arrive quand une branche liée à la demande est fusionnée.

Une demande approuvée, rejetée ou mise en œuvre est un document : son contenu est en lecture seule. Seuls les brouillons et les demandes rejetées sans branche ni décision liée peuvent être supprimés.

Sous le formulaire se trouvent **Branches liées** et **Décisions liées** : cliquez sur une branche pour ouvrir son aperçu.

---

## Branches

Une branche rassemble des propositions sans copier les tâches. **Nouvelle branche** crée un scénario actif. Les statuts sélectionnables sont Active, Approuvée, Rejetée et Archivée : **Fusionnée** n’est attribué que par une fusion réussie. La carte de la branche indique la demande liée et son statut.

### Proposer des modifications

1. Ouvrez **Aperçu et fusion** sur la branche.
2. Pour une tâche : choisissez-la et modifiez le titre, la description, le début et la fin prévus, l’échéance ou l’estimation en heures, puis appuyez sur **Enregistrer la proposition**. Une description vide propose de la supprimer. La tâche d’origine reste inchangée.
3. Pour le budget, si vous pouvez le voir : dans **Proposer des modifications du budget**, choisissez une ligne et saisissez le nouveau montant prévu. Les lignes calculées à partir de la quantité et du coût unitaire se modifient dans une révision du budget, pas ici.
4. Vérifiez le tableau **Valeur initiale**, **Valeur proposée**, **Valeur actuelle**. **Actualiser l’aperçu** relit les données actuelles.
5. En cas de conflit, supprimez la proposition après confirmation et recréez-la sur les valeurs à jour. Aucune donnée n’est écrasée pour résoudre un conflit.
6. Pour les lignes d’un budget en vigueur avec une révision en cours, la valeur de départ est celle de la révision, où ira le montant. Si le budget est remplacé, ou si la ligne disparaît ou devient calculée dans la révision, la proposition est signalée et la branche ne peut pas être fusionnée tant qu’elle reste.

### Impact et référence

La section **Impact** indique ce qui changerait : la fin du projet (la fin prévue ou l’échéance la plus tardive), les heures estimées et, pour qui peut voir le budget, le total prévu de chaque budget concerné. Avec **Comparer avec une référence**, vous voyez pour chaque tâche proposée sa fin dans la référence, la fin proposée et l’écart en jours. La comparaison n’écrit rien.

### Proposer la fusion

**Proposer la fusion** crée la demande liée si la branche n’en a pas, avec l’impact sur le planning déjà rédigé, et la soumet. Chaque demande couvre une seule branche. Les totaux budgétaires restent hors de ce texte, car tous les membres du projet peuvent lire la demande. Dès lors, les propositions sont verrouillées : pour les modifier, la demande doit revenir en **Brouillon**. Ainsi, la personne qui approuve voit exactement ce qui sera appliqué.

### Fusionner les modifications

En tant que propriétaire ou administrateur, appuyez sur **Fusionner les modifications** sur une branche active ou approuvée et confirmez. Enregistrez ou abandonnez d’abord les brouillons en cours.

*   Si la branche a une demande liée, celle-ci doit être **Approuvée** ; après la fusion, elle passe à **Mise en œuvre**.
*   Les lignes de budget demandent aussi l’autorisation de modifier le budget. Un budget en brouillon prend le nouveau montant tout de suite. Un budget en vigueur ne change pas : le montant va dans sa révision en brouillon, que LibrePM crée si besoin et qui s’approuve ensuite depuis le module Finances. Un budget remplacé n’accepte aucune proposition.
*   Si des dates ou des estimations changent, LibrePM recalcule le planning du projet.

Le serveur revérifie toutes les propositions : si l’une échoue, aucune n’est appliquée. La création ou la suppression de tâches, les pièces jointes et les autres champs restent hors de la fusion.

Après la réussite, la branche et ses décisions passent en lecture seule. **Fusion vérifiée** désigne la fusion enregistrée par le serveur ; **Historique non vérifié** désigne un ancien statut qui ne prouve pas l’application des modifications. Les propositions non prises en charge restent consultables. Une branche avec des propositions ou des décisions ne peut pas être supprimée.

---

## Registre des décisions

Garde la trace des décisions prises dans le projet, avec leur date.

1. Cliquez sur **"Ajouter"** : LibrePM crée une « Nouvelle décision » à votre nom, datée du jour.
2. Pour chaque entrée, vous pouvez écrire le **titre** (première ligne), la **Décision** et la **Justification**.
3. Les textes sont enregistrés quand vous quittez le champ.

À droite de chaque entrée, vous voyez la demande et la branche auxquelles la décision est liée, sa date et l’**icône corbeille** pour la supprimer.

Les décisions liées à une branche fusionnée et l’enregistrement de fusion du serveur sont en lecture seule, avec les valeurs initiales et finales conservées.

---

## Chapitre suivant

Voir le chapitre 17 : **Portefeuille et programmes**.
