# Chapitre 15 : Subventions et parties prenantes

Les pages **Subventions** et **Parties prenantes** couvrent les financements, les exigences, les obligations et les personnes impliquées dans un projet.

Comme la page Finances, elles travaillent toutes deux sur le **projet actif** (choisi avec le sélecteur de projet de Planner, Kanban, Gantt ou Charter, ou en ouvrant un projet depuis **Projets**). Sans projet, elles affichent *"Sélectionnez un projet"*.

Qui peut modifier quoi dépend du rôle dans le projet : une personne en lecture voit tout, tandis que les champs, les formulaires d'ajout et les boutons de suppression n'apparaissent qu'aux personnes autorisées à modifier les subventions ou les parties prenantes. Chaque suppression demande d'abord une confirmation. Quand le serveur refuse une valeur (une plage de dates erronée, une devise inconnue, un montant négatif), le champ revient à la valeur enregistrée et un message en donne la raison.

---

## La page des subventions

En haut, vous trouverez trois onglets : **Appels**, **Obligations** et **Rapports**.

### Appels

À gauche se trouve la liste **Appels à projets** : chaque appel affiche son titre, son statut, le financeur et l'échéance. Pour en ajouter un, saisissez son titre dans le champ au-dessus de la liste et cliquez sur **Ajouter**. Choisissez un appel pour ouvrir ses détails à droite.

#### Détails de l'appel

Le formulaire **Détails de l'appel** contient :

*   **Titre** (obligatoire) et **Statut** : Identifié, En évaluation, En préparation, Soumis, Attribué, Refusé, Clôturé.
*   **Financeur** et **Code de l'appel chez le financeur**.
*   **Échéance**, ainsi que la **Date de début** et la **Date de fin** de l'activité financée.
*   **Budget disponible**, **Montant accordé** et **Cofinancement**, avec la **Devise**.
*   **Page de l'appel**, **Description** et **Notes**.

Modifiez les champs nécessaires, puis cliquez sur **Enregistrer les modifications** ; **Annuler les modifications** rétablit les valeurs enregistrées. Vider une date ou un montant le supprime. La fin ne peut pas précéder le début.

**Supprimer**, en haut à droite des détails, retire l'appel avec ses exigences et ses candidatures, après confirmation.

#### Éligibilité

La liste **Éligibilité** énumère ce que l'appel demande. Ajoutez une exigence avec **Nouvelle exigence** ; pour chacune, vous pouvez :

*   la cocher quand elle est remplie ;
*   modifier son texte et son type (Éligibilité, Document, Budget, Partenaire, Technique) ;
*   la marquer **Obligatoire** ou facultative ;
*   indiquer la **Pièce justificative** qui la prouve (un document, une référence) ;
*   la supprimer.

L'étiquette à côté du titre donne le verdict : **Éligible** quand toutes les exigences obligatoires sont remplies, sinon le nombre d'exigences obligatoires qui manquent encore. Les exigences facultatives ne bloquent jamais une candidature.

#### Candidatures

Une candidature commence comme **brouillon** : écrivez une note dans **Notes pour un nouveau brouillon** et cliquez sur **Nouveau brouillon**. Un brouillon peut être supprimé, ou envoyé avec **Envoyer** dès que l'appel est éligible. L'envoi enregistre qui l'a envoyé et quand, et fait passer l'appel à *Soumis* s'il était encore en cours d'identification, d'évaluation ou de préparation.

Une candidature envoyée reste enregistrée : elle ne peut qu'être **retirée**, après confirmation, et une candidature retirée ne change plus.

#### Projet de l'appel

Quand un appel est **Attribué**, le panneau **Projet de l'appel** apparaît. Indiquez le **Nom du projet** et, si vous le souhaitez, un **Modèle**, puis cliquez sur **Lancer le projet**. Le nouveau projet reçoit :

*   l'appel, déjà attribué, avec ses exigences ;
*   le montant accordé comme subvention dans ses financements, et le cofinancement s'il y en a un.

Un appel ne lance qu'un seul projet : ensuite, le panneau affiche **Ouvrir le projet**, qui mène au tableau de bord de ce projet. Le relancer, même depuis un autre appareil, ouvre le même projet au lieu d'en créer un second.

Quand l'appel vient d'AssociaGo, une note sous le titre indique la demande dont il provient.

### Obligations

Vous enregistrez ici ce que le projet doit à ses financeurs : rapports, publicité, audits. Saisissez un titre dans **Nouvelle obligation**, choisissez une **Échéance** s'il y en a une et cliquez sur **Ajouter**. Dans le tableau, vous pouvez modifier :

*   **Titre** et **Type** : Contractuelle, Subvention, Réglementaire, Rapports.
*   **Échéance** : la vider supprime l'échéance.
*   **Jours de rappel avant** : combien de jours à l'avance arrive le rappel (de 0 à 365).
*   **Responsable** : une personne du projet ; si personne n'est choisi, c'est le **Responsable du projet** qui répond.
*   **Statut** : En attente, En cours, Terminée.

Une obligation dont l'échéance est passée et qui n'est pas terminée affiche d'elle-même l'étiquette **En retard** : vous ne la posez pas à la main.

#### Rappels

À partir du nombre de jours indiqué avant l'échéance, la personne responsable (ou le responsable du projet) reçoit un rappel une fois par échéance : un message dans l'application, une notification du système si elle est activée dans les préférences de notification, et une entrée sous la cloche. **Ouvrir** dans la cloche mène directement aux obligations du projet. Modifier l'échéance ou les jours de rappel réarme le rappel.

### Rapports

Le tableau **Périodes de rapport** liste les périodes sur lesquelles vous rendez compte. Remplissez **Nouvelle période**, **Du**, **Au** et, si vous la connaissez, **Remise du rapport**, puis cliquez sur **Ajouter**. Chaque champ d'une période reste modifiable dans sa ligne : nom, dates, remise du rapport (qui peut être vidée) et **Statut** : À venir, Ouverte, Soumise, Acceptée.

---

## La page des parties prenantes

En haut, vous trouverez quatre onglets : **Cartographie des parties prenantes**, **Commanditaires**, **Donateurs** et **Partenaires**. Les champs sont enregistrés quand vous les quittez, les listes et les cases dès que vous les modifiez.

### Cartographie des parties prenantes

#### La matrice

La **Matrice influence / intérêt** est un tableau : les lignes sont les niveaux d'influence (Critique, Élevé, Moyen, Faible), les colonnes les niveaux d'intérêt (Faible, Moyen, Élevé). Chaque cellule nomme les parties prenantes qui s'y trouvent. Choisir un nom, à la souris ou avec Tab et Entrée, mène à la ligne de cette personne dans le registre.

Les couleurs des cellules suivent les quatre approches habituelles, nommées dans la légende sous la matrice et dans la colonne **Approche** du registre :

*   **Gérer étroitement** : influence élevée ou critique, intérêt élevé.
*   **Satisfaire** : influence élevée ou critique, intérêt moindre.
*   **Tenir informé** : influence moindre, intérêt élevé.
*   **Surveiller** : toutes les autres.

#### Le registre

Saisissez un nom dans **Nouvelle partie prenante** et cliquez sur **Ajouter**. Colonnes : **Nom**, **Organisation**, **Rôle**, **Influence**, **Intérêt**, **Approche** et **Canal** (E-mail, Téléphone, Réunion, Portail). Changer l'influence ou l'intérêt déplace la personne dans la matrice. La flèche au bout de la ligne ouvre la **Stratégie d'implication** et les **Notes**.

### Commanditaires

Saisissez un nom dans **Nouveau commanditaire** et cliquez sur **Ajouter**. Chaque commanditaire a une fiche avec **Nom**, **Type** (Entreprise, Particulier, Fondation, Administration publique, Autre), **Organisation**, **Contact**, **E-mail** et **Notes**.

Sous **Engagements**, **Ajouter un engagement** enregistre ce que le commanditaire a promis : **Description**, **Montant**, **Devise**, **Statut** (Proposé, Convenu, Actif, Terminé, Retiré) et **Date de l’accord**. Supprimer un commanditaire supprime aussi ses engagements.

### Donateurs

Saisissez un nom dans **Nouveau donateur** et cliquez sur **Ajouter**. Chaque donateur a une fiche avec **Nom**, **Type**, **Organisation**, **Téléphone**, **E-mail** et **Notes**.

Sous **Dons**, **Ajouter un don** enregistre un don : **Date**, **Montant**, **Devise**, **Affecté** pour les fonds à destination imposée, la **Restriction** elle-même et **Notes**. Supprimer un donateur supprime aussi ses dons.

#### Soutiens partagés avec d'autres projets

Un commanditaire ou un donateur enregistré par un autre projet, mais lié à celui-ci par un engagement ou un don, apparaît avec une note : ici, sa fiche est en lecture seule, tandis que ses engagements ou ses dons envers ce projet restent modifiables. Il ne peut être supprimé que depuis le projet qui l'a enregistré, et seulement s'il n'a plus rien dans d'autres projets.

### Partenaires

Le tableau **Organisations partenaires** sert aux projets en consortium. Saisissez un nom dans **Nouveau partenaire** et cliquez sur **Ajouter**. Colonnes : **Nom**, **Pays**, **Rôle** (Coordinateur, Partenaire, Associé, Sous-traitant), **Contact**, **E-mail**, **Part du budget** et **Notes**.

---

## Dans le tableau de bord

Le panneau **Couverture du financement** du tableau de bord montre quelle part du budget les financements actifs couvrent, dans la devise du budget, avec l'écart qui reste. Les financements dans d'autres devises ne sont pas convertis : le panneau indique combien de sources il a laissées de côté. **Ouvrir le financement** mène à l'onglet Financement de la page Finances. Le panneau n'apparaît qu'aux personnes autorisées à lire le budget.

## Dans les exports

Les appels avec leurs exigences et candidatures, les obligations, les périodes de rapport, les parties prenantes, les partenaires, les commanditaires avec leurs engagements et les donateurs avec leurs dons voyagent avec le projet dans l'export de l'espace de travail et reviennent avec l'import. Les obligations reviennent sans personne responsable ni liens, qui appartiennent à l'espace de travail d'origine.

---

## Chapitre suivant

Voir le chapitre 16 : **Maîtrise des modifications et branches**.
