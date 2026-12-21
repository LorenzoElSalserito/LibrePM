# Chapitre 14 : Finances du projet

La page **Finances** planifie ce qu’un projet va dépenser, enregistre ce qu’il dépense et montre où il en est : budgets avec leurs versions, financement, coûts, taux horaires et analyses.

---

## Sur quel projet travaillez-vous ?

La page **Finances** n’a pas de sélecteur propre : elle affiche toujours le **projet actif**, c’est-à-dire celui choisi avec le sélecteur de projet du Planificateur, du Kanban, du Gantt ou de la Charte, ou en ouvrant un projet depuis la page **Projets**. Au démarrage, le projet actif est le premier de la liste.

S’il n’y a aucun projet, la page affiche le message *« Sélectionnez un projet »*.

En haut, vous trouvez cinq onglets : **Budget**, **Financement**, **Coûts**, **Taux** et **Analyses**.

Quiconque voit le projet lit tous les onglets. Modifier les budgets, le financement et les taux demande l’autorisation de modifier les budgets ; enregistrer des coûts demande celle de gérer les coûts (rôles et autorisations au chapitre 6). Sans elles, rien ne peut être modifié et les boutons n’apparaissent pas.

---

## Onglet Budget

### États d’un budget
Un budget passe par trois états, affichés à côté de son nom et dans la liste **Budget** :

| État | Ce que cela signifie |
|------|----------------------|
| **Brouillon** | Tout peut changer : nom, lignes, quantités et montants. Un brouillon peut être supprimé. |
| **Approuvé** | Le budget en vigueur. Les montants prévus sont verrouillés ; l’engagé et la prévision évoluent encore, et les coûts sont enregistrés sur ses lignes. Un projet n’a qu’un budget approuvé à la fois. |
| **Remplacé** | Une version antérieure, remplacée par une révision. Elle reste lisible et ne change plus. |

Une courte note sous le nom indique ce que permet le budget sélectionné.

### Créer un budget
1. Cliquez sur **« Nouveau budget »**.
2. LibrePM crée un brouillon nommé « Budget » et le sélectionne. Cliquez sur le nom pour le renommer.

La liste **Budget** présente tous les budgets du projet sous la forme *nom · version · état*. Choisissez-en un pour voir ses montants et ses lignes.

### Le résumé
Au-dessus des lignes, quatre montants résument le budget sélectionné :

*   **Prévu** : la somme des montants prévus.
*   **Engagé** : ce qui est déjà engagé (commandes, contrats).
*   **Dépensé** : les coûts enregistrés sur ses lignes.
*   **Disponible** : prévu moins dépensé moins engagé. Il passe au rouge sous zéro.

### Seuil d'alerte
Sous le résumé, **Seuil d'alerte (%)** fixe le moment où la personne responsable du projet est avertie : 80 % sauf si vous choisissez un autre nombre entier de 1 à 100. Quand les coûts enregistrés sur le budget atteignent cette part du prévu, puis à nouveau 100 %, le propriétaire du projet reçoit une notification avec la raison **Vous êtes responsable**, une fois pour chacun ; si la dépense redescend, l'alerte est de nouveau prête. Le seuil peut être modifié sur tout budget qui n'a pas été remplacé, il est conservé par les révisions et voyage avec l'export. Seuls les rôles qui peuvent modifier le budget l'enregistrent ; la notification peut être désactivée dans les préférences de notification.

### Lignes budgétaires
Dans un brouillon, cliquez sur **« Ajouter une ligne »** pour insérer une ligne « Nouvelle ligne budgétaire » dans la catégorie **Divers**. Les cellules se modifient directement :

| Colonne | Contenu |
|---------|---------|
| **Nom** | Le nom de la ligne |
| **Catégorie** | Personnel, Fournisseurs, Logiciels, Déplacements, Événements, Équipement, Frais généraux, Divers |
| **Quantité** et **Coût unitaire** | Facultatifs : par exemple 12 jours à 50,00. Quand les deux sont remplis, le montant prévu est leur produit et ne se saisit pas. |
| **Prévu** | Le montant budgété |
| **Engagé** | Le montant déjà engagé |
| **Réel** | La somme des coûts enregistrés dans l’onglet **Coûts**, en lecture seule |
| **Prévision** | Votre estimation à l’achèvement |

Textes et montants sont enregistrés quand vous quittez la cellule ; la catégorie dès que vous la choisissez. L’**icône de corbeille** en fin de ligne demande confirmation (*« Supprimer cette ligne ? »*) : la ligne part avec les coûts qui y sont enregistrés. La ligne **Total** additionne les colonnes de montants.

### Approuver un budget
Dans un brouillon, cliquez sur **« Approuver »** et confirmez. Le budget entre en vigueur et ses montants prévus sont verrouillés. Si un autre budget est déjà en vigueur, LibrePM refuse : modifiez alors le budget en vigueur par une révision.

### Réviser le budget en vigueur
Pour changer le plan d’un budget approuvé :

1. Sélectionnez-le et cliquez sur **« Nouvelle révision »**. LibrePM crée un brouillon avec le numéro de version suivant et une copie de chaque ligne, sans coûts.
2. Modifiez le plan de la révision : montants, quantités, nouvelles lignes. Les lignes copiées du budget en vigueur ne peuvent pas être supprimées si des coûts ou des financements y sont enregistrés : ramenez plutôt leur montant prévu à zéro.
3. Cliquez sur **« Approuver »**. La révision entre en vigueur, la version précédente devient **Remplacé** et les coûts qui y sont enregistrés passent aux lignes correspondantes de la révision.

Un budget en vigueur n’accepte qu’une révision ouverte à la fois. Si, pendant que la révision est ouverte, un coût est enregistré sur une ligne du budget en vigueur que la révision n’a plus, l’approbation est refusée : déplacez d’abord ce coût vers une autre ligne.

### Historique
**« Historique »** ouvre le relevé de ce qui a changé dans le budget sélectionné et dans les versions qu’il révise, du plus récent au plus ancien : lignes ajoutées et supprimées, chaque valeur modifiée (de quoi à quoi), approbations et remplacements, avec date, version et auteur.

### Supprimer un budget
**« Supprimer le budget »** n’apparaît que pour les brouillons. Il demande confirmation et retire le brouillon avec ses lignes.

---

## Onglet Financement

Cliquez sur **« Ajouter une source de financement »** pour créer une ligne « Nouvelle source de financement » de type **Interne**. Ici aussi, chaque cellule se modifie sur place :

| Colonne | Ce qu’elle contient |
|--------|---------------|
| **Nom** | Le nom de la source |
| **Type** | Interne, Subvention, Commanditaire, Don, Cofinancement |
| **Montant total** | Le montant mis à disposition |
| **Devise** | Le code de la devise (EUR par défaut) |
| **Statut** | Active, En attente, Épuisée, Annulée |
| **Nom du contact** / **E-mail du contact** | Votre contact chez le financeur |
| **Affecté** | Cochez la case si les fonds sont assortis d’une restriction d’usage |

Lorsque vous cochez **Affecté**, un champ *« Description de l’affectation... »* (avec une icône de cadenas) apparaît sous la ligne pour décrire la restriction.

L’**icône de corbeille** demande confirmation (*« Supprimer cette source de financement ? »*). En l’absence de sources, vous verrez *« Aucune source de financement »*. Les sources annulées ne comptent pas dans la couverture.

---

## Onglet Coûts

L’onglet **Coûts** est le registre des dépenses une par une.

1. Dans **Enregistrer un coût**, choisissez la **Ligne budgétaire**, la **Date** (aujourd’hui par défaut), le **Montant** et une **Description**.
2. Cliquez sur **« Enregistrer »** : le coût apparaît dans la liste et s’ajoute au montant réel de la ligne.

Seules les lignes des brouillons et du budget en vigueur sont proposées : les versions remplacées ne reçoivent plus de coûts. Le coût prend la devise de sa ligne.

*   Le **crayon** ouvre le coût sur place : corrigez le montant, la date, la description ou déplacez-le vers une autre ligne ; les montants réels des deux lignes suivent. Cliquez sur **« Enregistrer les modifications »** (ou **« Annuler »**).
*   La **corbeille** demande confirmation (*« Supprimer ce coût ? »*) et retire le montant du réel de sa ligne.

Les coûts ont besoin d’une ligne budgétaire : si le projet n’en a aucune, l’onglet invite à en ajouter une d’abord dans l’onglet **Budget**.

---

## Onglet Taux

Les taux horaires transforment en coût le temps saisi sur le projet (chapitre 3 et page **Suivi du temps**).

1. Dans **Ajouter un taux**, choisissez dans **S’applique à** : **Tout le projet**, ou une personne parmi le propriétaire et les membres.
2. Indiquez le **Taux horaire**, **Valable du** et, si le taux prend fin, **Valable jusqu’au**. Laissez le dernier jour vide pour un taux encore en usage.
3. Cliquez sur **« Ajouter »**.

Chaque heure saisie est valorisée au taux de la personne ce jour-là ; si elle n’en a pas, à celui du projet. Les périodes d’un même taux ne peuvent pas se chevaucher : fermez l’ancien (en indiquant son dernier jour) avant d’ajouter le suivant. Le **crayon** modifie un taux, la **corbeille** le supprime après confirmation.

---

## Onglet Analyses

Si le projet n’a pas encore de budget, l’onglet affiche *« Créez un budget pour afficher les analyses »* et seulement le rapport par période.

Sinon, les analyses reposent sur le budget en vigueur ; à défaut, sur le brouillon de version la plus élevée. Vous trouverez :

*   **Les montants du budget** : prévu, engagé, dépensé, disponible et prévision, avec la barre **Rythme de consommation** (dépensé par rapport au prévu : vert sous le seuil d'alerte, jaune à partir du seuil, rouge à partir de 100 %).
*   **Coût du temps saisi** : les heures saisies, leur coût aux taux du projet et ce que le budget prévoit pour le personnel. Les heures sans taux sont comptées à part, avec un rappel pour en ajouter un dans **Taux**.
*   **Couverture du financement** : le financement du projet, la part du total prévu qu’il couvre et l’**Écart à couvrir** en rouge s’il manque quelque chose.
*   **Réel par catégorie** : les coûts regroupés par catégorie.
*   **Coûts par période** : choisissez **Du** et **Au** (par défaut l’année en cours ; cinq ans au maximum) et cliquez sur **« Afficher »**. Le tableau liste, mois par mois, les coûts par catégorie, le coût du temps saisi et le total, avec les totaux de la période en bas.

---

## Export et import

Le fichier d’**« Exporter en JSON »** (chapitre 12) contient les budgets avec leurs versions et leurs lignes, les coûts, le financement et les taux horaires du projet. Les taux de personnes précises ne sont pas exportés, car ces personnes pourraient ne pas exister là où le fichier est importé.

---

## Pour commencer

1. Choisissez le projet actif (par exemple avec le sélecteur du Planificateur).
2. Allez sur la page **Finances** → onglet **Budget** → **« Nouveau budget »**.
3. Ajoutez des lignes avec **« Ajouter une ligne »** et remplissez les montants prévus, ou la quantité et le coût unitaire.
4. Cliquez sur **« Approuver »** quand le plan est arrêté.
5. Dans l’onglet **Financement**, enregistrez qui finance le projet ; dans l’onglet **Taux**, fixez le taux horaire.
6. Au fil des dépenses, enregistrez chacune dans l’onglet **Coûts** et mettez à jour les colonnes **Engagé** et **Prévision**.
7. Quand le plan doit changer, créez une **révision** et approuvez-la.
8. Consultez l’onglet **Analyses** pour le rythme de consommation, le coût du temps saisi, la couverture et les coûts d’une période.

---

## Chapitre suivant

Voir le chapitre 15 : **Subventions et parties prenantes**.
