# Chapitre 3 : Tâches, planificateur et Kanban

Les **tâches** décrivent le travail à faire. Le Planificateur et le Kanban offrent différentes façons de les afficher et de les mettre à jour.

Chaque tâche peut comporter :
*   **Statut** : où en est-on ? (À faire, En cours, En revue, Terminé, Bloqué, Annulé)
*   **Priorité** : quelle est l’urgence ? (Visible en un coup d’œil.)
*   **Temps** : échéances, planification et suivi en temps réel (minuteur de concentration).
*   **Sous-tâches** : listes de contrôle détaillées.
*   **Contexte** : notes, pièces jointes et discussions.

LibrePM vous offre trois points d’accès principaux à vos tâches :
1.  **Boîte de réception** : pour noter une idée à la volée sans décider encore à quel projet elle appartient.
2.  **Planificateur (liste)** : pour une vue d’ensemble structurée et triable.
3.  **Kanban (tableau)** : pour un flux de travail visuel et dynamique.

Le Planificateur, le Kanban, le Gantt et le Calendrier travaillent toujours sur le **projet actuel**, que vous pouvez changer avec le sélecteur en haut de chaque page.

---

## Boîte de réception : saisie rapide

La page **« Boîte de réception »** de la barre latérale enregistre des tâches avant qu’elles soient affectées à un projet : *« Saisie rapide de tâches : déplacez-les vers un projet quand vous êtes prêt. »*

### Ajouter une tâche
1. Saisissez le titre dans le champ **« Ajout rapide de tâche... »** en haut.
2. Appuyez sur Enter ou cliquez sur **« Ajouter »**.

La tâche arrive dans votre boîte de réception personnelle, sans que vous ayez à choisir un projet. Un badge dans le coin supérieur droit indique le nombre de tâches dans la boîte de réception.

### Ce que vous voyez pour chaque tâche
*   Le titre et la description, le cas échéant.
*   Des badges de couleur pour le **statut** et la **priorité**.
*   L’**échéance**, si elle est définie.

### Déplacer une tâche vers un projet
1. Cliquez sur **« Déplacer »** à côté de la tâche.
2. Choisissez le projet dans le menu **« Sélectionner un projet »**.
3. Confirmez avec le bouton vert en forme de coche, ou annulez avec le bouton **X**.

La tâche quitte la boîte de réception et apparaît dans le projet choisi (Planificateur, Kanban, etc.).

Si la boîte de réception est vide, vous lisez : *« Votre boîte de réception est vide. Ajoutez une tâche pour commencer. »*

---

## Création avancée de tâches

Depuis le Planificateur et le tableau Kanban, le bouton **« + Tâche »** en haut ouvre l’éditeur complet (le Gantt propose aussi **« Ajouter une tâche »** ; dans le Calendrier, il suffit de cliquer sur un jour).

### L’éditeur de tâche
L’éditeur contient les détails et les actions de la tâche. Pour une nouvelle tâche, le titre est **« Nouvelle tâche »** ; pour une tâche existante, c’est **« Modifier la tâche »** et **trois onglets** apparaissent : **Détails**, **Notes et discussion** et **Historique**.

#### Onglet 1 : Détails
1.  **Titre** (obligatoire) : que devez-vous faire ? (par exemple « Écrire un e-mail »). 500 caractères au maximum.
2.  **Description courte** : une explication de la tâche, jusqu’à 5000 caractères.
3.  **Statut** : choisissez dans une liste déroulante les statuts du flux de travail chargés depuis le système (À faire, En cours, En revue, Terminé, Bloqué, Annulé). La valeur par défaut des nouvelles tâches est À faire.
4.  **Priorité** : quelle est l’urgence ? Choisissez parmi les priorités du système ; chacune a sa propre couleur pour une identification rapide :
    *    **Basse** : peut attendre (gris).
    *    **Moyenne** : normale (bleu, par défaut).
    *    **Haute** : importante (orange).
    *    **Critique** : priorité critique (rouge).
5.  **Échéance** : pour quand ? Choisissez une date avec le sélecteur. Vous pouvez l’effacer si la tâche n’a pas d’échéance.
6.  **Propriétaire** : qui est responsable ? Choisissez parmi les membres de l’équipe du projet.
7.  **Planification et Gantt** (encadré dédié) :
    *   **Type** : choisissez le type de tâche : Tâche, Jalon, Réunion, Appel, Rendez-vous, Échéance, Rappel, Bloc de tâches, Tâche récapitulative, Tâche livrable, Tâche de revue, Tâche financière, Bogue, Fonctionnalité. Sélectionner **Jalon** rend la fin égale au début, et l’effort passe à « 0 min ».
    *   **Début prévu** : quand doit-elle commencer ? Choisissez la date et l’heure.
    *   **Fin prévue** : quand doit-elle se terminer ? Si ce champ est vide lorsque vous choisissez le début, il est automatiquement fixé à début + 1 jour. Il ne peut pas être antérieur au début.
    *   **Effort estimé** : le temps nécessaire, en minutes. Une icône de calculatrice apparaît lorsque l’effort est **calculé automatiquement à partir des dates** : LibrePM compte les jours ouvrés (lun.–ven.) entre le début et la fin (au moins 1), multipliés par 8 heures (480 min/jour). Vous pouvez toujours le remplacer manuellement. À partir de 480 minutes, une étiquette indique l’équivalent en jours (par exemple « ≈ 5.0 jours »).
    *   **Itération** et **Version** : l'itération (voir Backlog et itérations, plus loin) et la version (Chapitre 7) auxquelles appartient la tâche. Les versions archivées ne sont pas proposées.
    *   **Rappel** : choisissez la date et l'heure ; vide signifie aucun rappel. À cette heure, LibrePM affiche une notification système et un message dans la fenêtre, une seule fois, et la conserve parmi les notifications de la cloche ; une fois le rappel remis, le champ redevient vide. Le rappel va à la personne assignée ou, si la tâche n'est pas assignée, à la personne propriétaire du projet ; si LibrePM est fermé à cette heure, il arrive à la prochaine ouverture.
8.  **Planification avancée** (section repliable, cliquez sur son titre pour l’ouvrir) : **Début réel**, **Fin réelle**, **Heures estimées**, **Heures réelles**, ainsi que les champs **Livrable** et **Partie prenante**, où vous saisissez l’ID d’un livrable ou d’une partie prenante liés. Dès que du temps a été saisi sur la tâche (chapitre 20), **Heures réelles** en est la somme et ne peut plus être saisi. **Avancement (%)** indique où en est la tâche, de 0 à 100 ; avec une estimation, le champ affiche les heures restantes. La barre du Gantt l’affiche (chapitre 4) ; une tâche dans un statut terminé compte pour 100 %.
9.  **Contexte financier** (section repliable) : le champ **Contexte de financement** pour noter l’origine de l’argent (par exemple « Subvention XYZ, ligne budgétaire 42 »).
10. **Liste de contrôle** : décomposez une tâche complexe en étapes plus petites, jusqu’à 1000 caractères par élément.
    *   *Exemple* : tâche « Préparer la version » → liste de contrôle : « Mettre à jour la version », « Rédiger le journal des modifications », « Téléverser le build ».
    *   Saisissez un élément et appuyez sur Enter (ou cliquez sur le bouton **+**) pour l’ajouter.
    *   Cochez les éléments au fur et à mesure. Un indicateur en pourcentage montre l’avancement (par exemple « 67 % terminé »).
    *   Cliquez sur le bouton **X** pour retirer un élément.
11. **Étiquettes** : ajoutez des étiquettes pour classer vos tâches.
    *   Saisissez le nom d’une étiquette et appuyez sur Enter (ou cliquez sur **+**) pour l’ajouter.
    *   Les étiquettes apparaissent sous forme de badges. Cliquez sur le **X** d’une étiquette pour la retirer.
    *   Pratique pour regrouper les tâches par thème (par exemple « frontend », « urgent », « design »).
Sur une tâche partagée, vous pouvez conserver ou retirer les étiquettes existantes ; cela ne supprime pas les étiquettes du profil de leur auteur. Les nouvelles étiquettes appartiennent à votre profil.

12. **Notes Markdown (personnelles)** : un éditeur de texte pour des notes mises en forme avec styles, liens et code. Activez l’interrupteur **Aperçu** pour voir le rendu.
13. **Relations** (tâches existantes uniquement) : reliez la tâche à une autre tâche du même projet.
    *   **Liée à** : les deux tâches portent sur le même sujet ; la relation apparaît sur les deux.
    *   **Duplique** : cette tâche répète une autre tâche ; l’autre tâche l’affiche comme **Dupliquée par**.
    *   Choisissez le type et la tâche, puis cliquez sur **Ajouter une relation**. Le **X** à côté d’une relation la supprime. La même relation ne peut pas être ajoutée deux fois.
    *   Les sous-tâches et les blocages ont leurs propres champs : les relations ne modifient pas le calendrier.
14. **Pièces jointes** : faites glisser des fichiers (glisser-déposer) directement sur la zone de téléversement, ou cliquez pour parcourir.
    *   **Nouvelle tâche** : les fichiers sont téléversés lorsque vous enregistrez la tâche.
    *   **Tâche existante** : l’encadré **Pièces jointes** liste les fichiers déjà présents avec leur taille, la personne qui les a téléversés et la date. Cliquez sur **Téléverser un fichier** (ou déposez des fichiers sur l’encadré) pour les téléverser immédiatement, sans enregistrer la tâche.
    *   Cliquez sur l’icône de **téléchargement** pour ouvrir ou enregistrer un fichier. Cela fonctionne aussi pour les fichiers téléversés par un collègue depuis un autre PC : le contenu voyage avec la base de données (chapitre 21).
    *   Seule **la personne qui a téléversé le fichier** voit l’icône de corbeille : après confirmation de **« Supprimer pour tout le monde ? »**, le fichier disparaît pour tous les membres du projet.
    *   **50 Mo** au maximum par fichier. Formats acceptés : images (png, jpg, jpeg, webp, gif), pdf, texte (txt, md, json, csv), documents Office et OpenDocument (doc, docx, xls, xlsx, ppt, pptx, odt, ods, odp, rtf) et zip.
    *   Les pièces jointes du projet (non liées à une tâche) se gèrent depuis l’encadré **Fichiers du projet** du tableau de bord.

Dans le panneau Pièces jointes d’une tâche existante, un fichier en échec reste en file d’attente avec **Réessayer**. Si le fichier est définitivement refusé, **Abandonner le téléversement** efface la tentative locale et vous permet d’enregistrer les autres modifications de la tâche. Cette action ne supprime pas un fichier déjà reçu par le serveur ; la liste se recharge pour l’afficher.

#### Onglet 2 : Notes et discussion (tâches existantes uniquement)
Une **interface de discussion** intégrée à la tâche pour communiquer avec l’équipe. Chaque message est une **note rattachée à la tâche** : vous la retrouvez donc aussi dans la page Notes (chapitre 5) :
*   En haut, l’encadré **Notes liées** liste les notes qui font référence à cette tâche ; un clic sur l’une d’elles l’ouvre dans la page Notes.
*   Vos messages apparaissent à droite (en bleu), ceux des autres membres à gauche (en gris) avec leurs initiales.
*   Chaque message indique l’auteur, la date et l’heure, ainsi que le contenu.
*   Saisissez votre texte dans le champ **« Écrivez une note... »** et appuyez sur Enter ou sur le bouton d’envoi.
*   Sur **vos** messages, vous trouvez le crayon (ouvre la note dans la page Notes pour la modifier) et la corbeille (suppression, avec confirmation). Les messages des autres personnes sont en lecture seule.
*   Les autres membres du projet reçoivent une notification concernant la nouvelle note.

> **Remarque :** cette discussion concerne une seule tâche. Pour une discussion générale sur le projet, utilisez la page **Messages** (chapitre 19).

#### Onglet 3 : Historique (tâches existantes uniquement)
Affiche l’**activité** de la tâche, de la plus récente à la plus ancienne : création, modifications du titre, du type, du statut, de la priorité, du responsable, des dates, de l’effort estimé et de la tâche parente (avec l’ancienne et la nouvelle valeur), modifications de la description, notes ajoutées, ainsi que relations et blocages ajoutés ou retirés. Chaque entrée indique qui l’a effectuée et quand. S’il n’y a encore aucune activité, vous lisez *« Aucun historique pour l’instant »*.

### Enregistrer la tâche

Cliquez sur **Créer la tâche** ou **Mettre à jour**. Les commandes restent désactivées pendant l’enregistrement. L’éditeur se ferme une fois la tâche, la liste de contrôle et les fichiers demandés confirmés.

Si une étape échoue, l’éditeur reste ouvert avec l’erreur et votre brouillon. Corrigez le problème et réessayez dans le même éditeur : les résultats confirmés sont conservés sans créer de doublons de tâches, d’éléments de liste de contrôle ou de pièces jointes. Ces étapes sont des opérations distinctes : une tâche peut déjà exister alors qu’un fichier reste à téléverser. Fermer volontairement l’éditeur abandonne les modifications non enregistrées et les fichiers en attente ; les éléments confirmés restent enregistrés.

Les étiquettes et les éléments de la liste de contrôle sont conservés à la réouverture. Les dates gardent le jour et l’heure locaux sélectionnés. Les champs facultatifs peuvent être effacés ; si des contraintes de planification l’empêchent, une erreur vous permet de corriger les champs concernés. Ouvrir une tâche depuis le Gantt charge l’enregistrement complet : les dates déduites uniquement pour dessiner une barre ne deviennent pas des dates prévues.

**Fermer** abandonne les modifications non enregistrées. **Demander une revue**, disponible pour les tâches existantes, envoie une notification au membre sélectionné.

---

## Le Planificateur : ordre et précision

Ouvrez la page **« Planificateur »** (ou, depuis le Détail du projet, cliquez sur **« Aller au planificateur »**).

La vue **Planificateur** est idéale pour planifier et organiser.

### Commandes de l’en-tête
*   **Sélecteur de projet** : une liste déroulante pour passer d’un projet à l’autre. Choisir l’entrée **« Sélectionner un projet... »** vous amène à la page Projets.
*   **Recherche** (**« Rechercher... »**) : filtre les tâches en cherchant le texte dans le titre ou la description.
*   **+ Tâche** : le bouton bleu pour créer une nouvelle tâche (désactivé si aucun projet n’est sélectionné).

### La liste des tâches
Vos tâches s’affichent les unes sous les autres, chacune avec :

*   **Poignée de glissement** (⋮⋮) : saisissez la ligne pour **réordonner les tâches** en la faisant glisser vers le haut ou vers le bas. LibrePM enregistre automatiquement le nouvel ordre.
*   **Case à cocher** : cliquez sur la case pour faire passer une tâche de Terminé à À faire et inversement. Les tâches terminées apparaissent barrées et en gris.
*   **Titre** : cliquez dessus pour ouvrir l’éditeur de tâche complet.
*   **Indicateurs visuels** :
    *    **Badge de retard** : si l’échéance est dépassée et que la tâche n’est pas Terminé, un badge rouge « EN RETARD » apparaît et la ligne reçoit une bordure rouge.
    *    **Badge de priorité** : un badge de couleur avec le nom de la priorité.
    *    **Échéance** : la date d’échéance avec une icône de calendrier.
    *    **Propriétaire** et  **Responsable** : qui est chargé de la tâche.
    *    **Avancement de la liste de contrôle** : combien de sous-éléments sont terminés (par exemple « 3/5 »).

### Actions rapides
*   **Bouton Notes** : un bouton sur chaque tâche qui vous amène directement à la page Notes filtrée sur cette tâche, sans ouvrir l’éditeur complet.
*   **Menu à trois points** (⋮) :
    *   **Marquer comme terminé** / **Rouvrir** : change le statut de la tâche.
    *   **Supprimer la tâche** : supprime la tâche (avec confirmation).

### État vide
S’il n’y a aucune tâche, un message s’affiche : *« Aucune tâche trouvée. Cliquez sur « + Tâche » pour en créer une. »*

### Vue tableau
Le bouton **Tableau**, à côté de **Liste** en haut, affiche les tâches du projet dans un tableau. LibrePM mémorise ce choix sur cet ordinateur pour votre profil.

*   **Colonnes et tri** : cliquez sur l’en-tête d’une colonne pour trier par ordre croissant, puis cliquez de nouveau pour l’ordre décroissant. Les priorités suivent leur niveau et les valeurs vides restent en bas. Avec **Colonnes**, choisissez celles à afficher ; le titre reste toujours visible.
*   **Filtres** : **Texte** recherche dans le titre et la description ; **Type**, **Statut**, **Priorité** et **Responsable** n’affichent que la valeur choisie (**Tous** les désactive) ; **En retard uniquement** affiche les tâches dont l’échéance est passée et qui ne sont pas terminées. Au-dessus du tableau apparaissent le nombre de tâches affichées et les filtres actifs : cliquez sur un filtre pour le retirer, ou sur **Effacer les filtres**.
*   **Grouper par** : rassemble les tâches par statut, type, priorité ou responsable, avec le nombre de tâches de chaque groupe.
*   **Vues enregistrées** : **Enregistrer comme vue** conserve les filtres, le tri, le regroupement et les colonnes sous un nom. Les vues sont privées, appartiennent au projet dans lequel vous les enregistrez et se rouvrent depuis le menu des vues ; **Supprimer la vue** la supprime après confirmation.
*   **Détail** : cliquez sur le titre d’une tâche pour l’ouvrir à droite du tableau. De là, vous changez le statut et la priorité sans quitter le tableau, ou ouvrez l’éditeur complet avec **Ouvrir l’éditeur**.
*   **Largeur** : faites glisser la ligne entre le tableau et le détail pour modifier les proportions. Au clavier, placez le focus sur la ligne et utilisez les flèches gauche et droite, Début ou Fin. LibrePM mémorise la largeur. Dans les fenêtres étroites, le détail apparaît sous le tableau.

Exemple : pour suivre les jalons en retard, choisissez **Type** → **Jalon**, activez **En retard uniquement** et enregistrez le résultat comme vue nommée « Jalons en retard ».

---

## Le tableau Kanban : le flux de travail

Ouvrez le **Kanban** pour voir les tâches regroupées par statut.

### 1. Colonnes dynamiques
Les colonnes sont chargées à partir des statuts du système : **À faire**, **En cours**, **En revue**, **Terminé**, **Bloqué** et **Annulé**. L’en-tête de chaque colonne affiche :
*   L’**icône du statut** et son **nom** sur un fond coloré.
*   Un **badge de comptage** indiquant le nombre de tâches dans la colonne.

### 2. Glisser-déposer intelligent
*   **Saisir et déplacer** : cliquez sur une carte, maintenez le bouton enfoncé et faites-la glisser vers une autre colonne.
*   Relâchez la souris. Le statut de la tâche change **automatiquement et instantanément** (un message confirme « Tâche déplacée vers... »).
*   La carte déplacée s’incline légèrement avec un effet d’ombre.
*   Une bordure bleue en pointillés met en évidence la colonne cible.

Le statut change directement depuis le tableau, sans ouvrir l’éditeur.

### 3. La carte enrichie
Chaque carte propose ces actions et détails :
*   **Bordure colorée** : le côté gauche de la carte prend la couleur de la **Priorité** (rouge Critique, orange Haute, bleu Moyenne, gris Basse).
*   **Titre** : le nom de la tâche, mis en évidence.
*   **Description** : un aperçu tronqué (2 lignes) de la description de la tâche.
*   **Badge de priorité** : une étiquette de couleur avec le nom de la priorité.
*   **Badge de liste de contrôle** : l’avancement des sous-tâches en un coup d’œil (par exemple `2/4`).
*   **Échéance** : jour et mois de l’échéance. En cas de retard, elle devient **rouge** avec une icône d’avertissement.
*   **Minuteur** :
    *   Chaque carte comporte un bouton **Lecture (▶)** (« Démarrer le minuteur »). Cliquez dessus pour démarrer le minuteur sur cette tâche : c’est le même minuteur unique que celui de la page **Suivi du temps** (chapitre 20), et il continue de tourner quand vous changez de page. Le bouton apparaît aux personnes qui peuvent saisir du temps sur le projet.
    *   **Automatisation :** lorsque vous démarrez le minuteur, une tâche qui n’est pas encore « En cours » y passe d’elle-même, si vous pouvez modifier les tâches et que son flux de travail autorise ce passage.
    *   La bordure droite de la carte de la tâche en cours devient **verte** et son bouton devient **Arrêt (■)** (« Arrêter le minuteur »). La barre du haut affiche le minuteur en cours sur chaque page. Un seul minuteur tourne à la fois : s’il tourne sur une autre tâche, LibrePM vous demande de l’arrêter d’abord.
    *   Un clic sur **Arrêt (■)** ouvre la fenêtre où vous choisissez d’enregistrer le temps, avec les minutes, le jour et le type de travail, ou de l’abandonner. Rien n’est enregistré sans votre choix.
    *   Le temps enregistré s’ajoute aux Heures réelles de la tâche et alimente la carte de chaleur du temps dans Analyses (chapitre 11).
*   **Menu rapide** (⋮) : les trois points en haut à droite proposent **Modifier** (ouvre l’éditeur) et **Supprimer** (avec confirmation).

### 4. Filtres et commandes
*   **Sélecteur de projet** : change le projet affiché sur le tableau.
*   **« Rechercher des tâches... »** : filtre instantanément le tableau par titre.
*   **+ Tâche** : crée une nouvelle tâche.
*   **Actualiser** : recharge depuis le serveur les tâches et les minuteurs en cours.

### 5. Colonnes, lignes et itération
Au-dessus du tableau se trouvent les options du tableau :
*   **Colonnes** : regroupe les cartes par **Statut** (par défaut), **Responsable**, **Priorité**, **Itération** ou **Type**. Glisser une carte dans une autre colonne change ce champ de la tâche : par exemple, avec des colonnes par responsable, la carte passe à la personne de la colonne d'arrivée. **Version** fait aussi partie des choix : chaque colonne est une version du projet, plus **Aucune version** ; les versions archivées ne sont plus proposées. Dans le Kanban, la colonne d'une version archivée montre encore ses tâches mais n'en accepte pas de nouvelles.
*   **Lignes** : divise le tableau en lignes par responsable, priorité ou type. Déposer une carte dans une autre ligne change aussi ce champ.
*   **Itération** : affiche toutes les tâches, seulement celles de l'itération active, seulement le backlog ou une seule itération.

Le tableau lit les tâches du projet et n'en garde aucune copie : ce que vous déplacez ici est la même tâche que dans le Planificateur et le Gantt. Au lieu de glisser, le menu **⋮ → Déplacer vers** liste les colonnes d'arrivée.

Si un flux de travail est défini pour le type de la tâche (Chapitre 13), le tableau ne propose que les statuts autorisés ; un glisser vers un statut non autorisé est refusé avec un avertissement.

### 6. Limites WIP
Avec les colonnes par statut, le bouton **Limites WIP** ouvre les champs pour indiquer le nombre maximal de tâches que vous voulez dans chaque statut en même temps (vide = aucune limite), puis **Enregistrer les limites**.
*   L'en-tête affiche le nombre et la limite, par exemple `3 / 2`.
*   Une colonne à sa limite a une bordure jaune ; au-delà, une bordure rouge et la mention **Au-delà de la limite WIP**.
*   La limite est un avertissement : aucun déplacement n'est bloqué.

## Backlog et itérations

Le bouton **Backlog et itérations**, à côté de **Tableau**, ouvre la planification par courtes périodes de travail.

### Le backlog
À droite se trouve le **backlog** : les tâches ouvertes qui ne sont dans aucune itération. Le menu **Ajouter à une itération…** de chaque ligne la place dans une itération ouverte.

### Créer une itération
**Nouvelle itération** demande **Nom**, **Objectif**, **Début**, **Fin** et **Capacité en heures** (le temps que l'équipe peut y consacrer au total). Après **Créer l'itération**, la fiche affiche :
*   les heures estimées engagées par rapport à la capacité, avec une barre ; si le travail dépasse la capacité, **Plus de travail que de capacité** apparaît ;
*   combien de tâches sont terminées sur le total ;
*   la liste des tâches, chacune avec un bouton pour la renvoyer au backlog.

L'éditeur de tâche a aussi les champs **Itération** et **Version**, dans la section de planification.

### Démarrer et clôturer
*   **Démarrer l'itération** la rend active. Un projet n'a qu'une itération active à la fois.
*   **Clôturer l'itération** demande une confirmation, renvoie au backlog les tâches non terminées et garde un résumé : tâches engagées, terminées, renvoyées au backlog et heures terminées. Le résumé ne contient que des totaux, jamais de données par personne.
*   Les itérations clôturées restent sous **Itérations clôturées**, avec leur résumé ; elles n'acceptent plus de tâches.
*   Dans le champ **Rétrospective**, notez ce qui a bien marché et ce qu'il faut changer, puis **Enregistrer la rétrospective**.

Les personnes qui peuvent seulement lire le projet voient le backlog, les itérations et les limites, sans les commandes pour les modifier.

---

## Liste de contrôle

Utilisez une liste de contrôle pour découper une tâche, comme « Préparer la version », en étapes vérifiables.

1. Ouvrez la tâche dans le Planificateur ou choisissez **Modifier** sur sa carte Kanban.
2. Dans Liste de contrôle, ajoutez « Mettre à jour le journal des modifications » et « Vérifier les artefacts » avec Enter.
3. Choisissez **Mettre à jour** pour enregistrer.
4. Lors d’une modification ultérieure, cochez les étapes terminées et enregistrez. Passez la tâche à Terminé une fois tout le travail achevé.

---

## Séquence de travail

1.  **Noter les tâches entrantes** : pendant la journée, déposez chaque idée dans la **Boîte de réception** ; déplacez-la vers un projet quand vous avez le temps.
2.  **Commencer la journée** : ouvrez le Kanban et regardez la colonne « En cours ».
3.  **Concentration** : cliquez sur « Lecture » sur la tâche la plus importante. Le minuteur démarre, le statut se met à jour.
4.  **Exécution** : travaillez. Si vous avez besoin d’informations, ouvrez la tâche et consultez les pièces jointes ou la liste de contrôle.
5.  **Achèvement** : une fois terminé, faites glisser la carte vers « Terminé ». Arrêtez le minuteur si ce n’est pas déjà fait.
6.  **Bilan** : en fin de journée, regardez la colonne « Terminé » pour passer en revue le travail accompli.

---

## Chapitre suivant

Voir le chapitre 4 : **Planification et Gantt**.
