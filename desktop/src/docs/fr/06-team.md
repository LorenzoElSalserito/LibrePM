# Chapitre 6 : Équipe et collaboration

Une **équipe** associe des personnes et des rôles à des projets. Les membres fantômes représentent des ressources sans compte ; les autorisations déterminent les actions disponibles pour chaque membre.

> **Travailler vraiment ensemble :** les autres utilisateurs LibrePM que vous pouvez trouver et ajouter sont ceux de la **même base de données** : d’autres profils créés sur cet ordinateur ou, si votre administrateur a mis en place une base de données MariaDB partagée, les collègues qui utilisent le même serveur. Voir le chapitre 21.

---

## La page Équipe

Cliquez sur **« Équipe »** dans la barre latérale (le titre de la page est **« Gestion de l’équipe »**). Vous y gérez qui a accès à vos projets et avec quel rôle.

### Le tableau de l’équipe
La vue principale est un tableau qui présente les membres de tous vos projets actifs (une ligne par couple membre/projet) :

| Colonne | Ce qu’elle affiche |
|--------|---------------|
| **Membre** | Avatar (cercle avec les initiales), nom affiché et @nom d’utilisateur |
| **Type de compte** | Badge **« LibrePM »** (utilisateur réel) ou badge **« Local »** (utilisateur virtuel) |
| **Projet** | Le projet auquel appartient cette adhésion |
| **Rôle** | Un badge **« Propriétaire »** pour le propriétaire ; pour tous les autres, une liste déroulante avec **Administrateur**, **Éditeur**, **Lecteur** |
| **Rôle système** | Une liste déroulante facultative (**« Aucun »** ou un rôle système), non disponible pour le propriétaire |
| **Actions** |  **« Modifier le membre »** (utilisateurs locaux uniquement) et  **« Retirer du projet »** (non disponible pour le propriétaire) |

### Filtrer par projet
Utilisez le **sélecteur de projet** en haut à gauche pour n’afficher que les membres d’un projet, ou choisissez **« Tous les projets »** pour voir tout le monde.

---

## Rôles et autorisations

Chaque membre d’un projet possède un **rôle de projet** :

| Rôle | Ce qu’il permet |
|------|------------------|
| **Propriétaire** (OWNER) | Tout. C’est la personne qui a créé le projet ; son rôle ne peut pas être modifié et elle ne peut pas être retirée. Seul le propriétaire peut **ajouter** ou **retirer** des membres. |
| **Administrateur** (ADMIN) | Toutes les autorisations sur le contenu du projet, et peut **modifier les rôles** des autres membres. |
| **Éditeur** (EDITOR) | Peut lire et modifier le contenu du projet (tâches, notes, messages...). C’est le rôle par défaut des nouveaux membres. |
| **Lecteur** (VIEWER) | Accès en lecture seule : voit le contenu, mais ne peut ni le modifier ni écrire. |

### Changer un rôle
Dans la colonne **Rôle**, choisissez la nouvelle valeur dans la liste déroulante. La modification est immédiate (un message « Rôle mis à jour » s’affiche). Seuls le **Propriétaire** du projet ou un **Administrateur** peuvent changer les rôles : pour toute autre personne, l’opération est refusée avec une erreur.

### Rôle système (facultatif)
La colonne **Rôle système** associe un membre à un rôle du catalogue (par exemple **Responsable financier** ou **Planificateur**). Lorsqu’il est défini, les membres qui ne sont ni Propriétaire ni Administrateur prennent leurs autorisations dans ce rôle plutôt que dans leur rôle de projet. Laissez **« Aucun »** pour utiliser simplement le rôle de projet. Les rôles fournis avec LibrePM ne peuvent être ni modifiés ni supprimés.

### Le rapport des autorisations
Sous le tableau de l’équipe, la section **Rôles et autorisations** montre ce que peut faire un rôle de projet, un rôle du catalogue ou un membre précis du projet sélectionné : pour chaque domaine (tâches, notes, budgets, Gantt...) elle indique si la lecture et la modification sont autorisées. Les tâches, les notes et les saisies de temps n’ont pas d’autorisation de lecture propre : quiconque peut lire le projet les lit. Pour un membre, elle affiche les autorisations effectives, celles que LibrePM applique à l’enregistrement. **Exporter en CSV** télécharge le tableau complet de tous les rôles, à ouvrir dans un tableur ; **Imprimer** n’imprime que le rapport.

Les personnes ayant le rôle **Lecteur** voient les tâches mais pas les commandes qui les modifient : dans le Planner et le Kanban, le bouton de nouvelle tâche, le glisser-déposer et le menu d’actions sont absents, et un avis rappelle que l’accès est en lecture seule.

Si votre rôle n’inclut pas un domaine du projet (par exemple Finances ou Subventions), la page vous le dit. Si votre rôle ne vous permet pas d’ouvrir un projet, sa fiche dans la page **Projets** vous le dit.

---

## Ajouter des membres à l’équipe

Cliquez sur le bouton **« + Nouveau membre »** en haut à droite. La boîte de dialogue **« Ajouter un membre à l’équipe »** s’ouvre :

### 1. Sélectionner un projet
Choisissez d’abord dans **« Projet \* »** le projet auquel ajouter le membre (obligatoire).

### 2. Choisir le type de membre
Un interrupteur permet de choisir entre deux modes :

#### Connecter un utilisateur LibrePM (ami)
Utilisez ce mode pour ajouter une personne qui existe déjà :
*   La liste déroulante **« Sélectionner un contact \* »** présente deux groupes : **« Contacts »** (vos contacts LibrePM connectés) et **« Membres virtuels »** (les utilisateurs locaux que vous avez déjà créés).
*   Les personnes qui sont déjà membres du projet sélectionné apparaissent désactivées.
*   Cliquez sur **« Ajouter à l’équipe »**. Le membre est ajouté avec le rôle **Éditeur** ; vous pouvez le modifier tout de suite depuis le tableau.

> **Remarque :** un utilisateur LibrePM réel doit d’abord faire partie de vos **Contacts** (voir plus bas). Si vous n’avez encore aucune connexion, la boîte de dialogue vous l’indique.

#### Créer un utilisateur local (virtuel)
Utilisez ce mode pour un **membre de substitution**, c’est-à-dire une personne qui n’utilise pas LibrePM mais doit apparaître dans le projet :
*   Saisissez un **« Nom affiché \* »** (par exemple « Jean Dupont (externe) »).
*   Saisissez un **« Identifiant utilisateur \* »** (par exemple « jean.dupont.ext ») ; il doit être unique dans le système.
*   Cliquez sur **« Créer en local »**. L’utilisateur est créé et ajouté au projet comme **Éditeur**.

Les utilisateurs locaux n’ont pas d’identifiants de connexion. Ils sont utiles pour :
*   les parties prenantes externes ou les fournisseurs qui n’utilisent pas l’app ;
*   assigner des tâches à des personnes qui ne sont pas encore sur LibrePM ;
*   planifier et affecter les ressources avant que l’équipe soit entièrement constituée.

> **Autorisations :** seul le **Propriétaire** du projet peut ajouter des membres.

### Comprendre les types
Le **panneau de droite** de la page (« Gestion des membres ») explique la différence :
*   **LibrePM, Utilisateur réel** : l’un de vos contacts LibrePM, avec son propre compte.
*   **Local, Utilisateur virtuel** : un membre de substitution sans identifiants de connexion, utilisé pour assigner des tâches à des ressources externes.

---

## Modifier un utilisateur local

Pour les utilisateurs locaux, le bouton  **« Modifier le membre »** ouvre une boîte de dialogue où vous pouvez :
*   Modifier le **« Nom affiché \* »** et l’**« Identifiant utilisateur \* »**.
*   Cocher ou décocher les **Projets** dont il fait partie (les projets nouvellement cochés l’ajoutent comme Éditeur, les projets décochés le retirent).

Cliquez sur **« Enregistrer les modifications »** pour confirmer.

---

## Retirer des membres
Pour retirer un membre d’un projet :
1. Trouvez-le dans le tableau.
2. Cliquez sur l’**icône de corbeille** dans la colonne Actions.
3. Confirmez le retrait.

> **Remarque :** seul le **Propriétaire** peut retirer des membres, et le Propriétaire lui-même ne peut pas être retiré.

---

## Contributeurs externes

Sous le tableau des membres se trouve la section **« Contributeurs externes »** : un registre des personnes externes (consultants, relecteurs, partenaires) qui contribuent au travail sans être membres du projet.

1. Cliquez sur **« + Ajouter un externe »**.
2. Renseignez **« Nom affiché \* »**, **E-mail** et **Organisation**.
3. Choisissez éventuellement un **Rôle système**.
4. Choisissez le **Périmètre** : **Projet**, **Livrable** ou **En revue**, ainsi que l’**Entité liée** (pour le périmètre Projet, un projet ou **« Tout »** ; pour les autres, l’ID de l’élément).
5. Cliquez sur **« Ajouter un externe »**.

Le tableau affiche Nom, E-mail, Organisation, Rôle système et Périmètre. Le bouton **« Révoquer l’accès »** retire le contributeur du registre (avec confirmation).

> **Remarque :** les contributeurs externes forment un registre informatif : ils n’obtiennent ni compte ni accès à l’app.

---

## Contacts : votre réseau professionnel

Ouvrez la page **« Contacts »** dans la barre latérale. Vous y gérez votre réseau d’utilisateurs LibrePM et vos membres virtuels.

### Colonne de gauche : votre réseau

#### Demandes reçues
Si quelqu’un vous a envoyé une demande de connexion, vous voyez la carte **« Demandes reçues »** avec :
*   Le nom et le nom d’utilisateur de la personne.
*   Le bouton **« Accepter »** : l’ajoute à votre réseau.
*   Le bouton **« Refuser »** : décline la demande.

Les nouvelles demandes et les connexions acceptées arrivent aussi sous forme de notifications dans la cloche (chapitre 1).

#### Vos contacts
La liste de vos contacts connectés, chacun avec son avatar, son nom affiché et son nom d’utilisateur, et un bouton **« Retirer »** (icône de personne rouge) pour vous déconnecter.

#### Membres virtuels
La carte **« Membres virtuels »** liste les utilisateurs locaux que vous avez créés (badge **« Virtuel »**) :
*    **Modifier** : change le nom affiché et le nom d’utilisateur.
*    **Retirer** : supprime le membre virtuel (avec confirmation).
*   En bas de la carte, vous pouvez en créer un nouveau en saisissant **Nom affiché** et **Nom d’utilisateur**, puis en cliquant sur **« Créer »**. Si vous avez des projets actifs, la boîte de dialogue **« Assigner à des projets »** s’ouvre aussitôt : cochez les projets et cliquez sur **« Assigner »** (il y sera ajouté comme Éditeur), ou cliquez sur **« Passer »**.

### Colonne de droite : rechercher et se connecter

#### Rechercher des contacts
*   Saisissez au moins 2 caractères d’un **nom d’utilisateur, d’un nom ou d’un e-mail** dans le champ **« Nom d’utilisateur ou e-mail... »**.
*   Cliquez sur **« Rechercher... »** (ou appuyez sur Enter).
*   Dans les résultats (qui vous excluent, ainsi que les contacts existants et les demandes en attente), cliquez sur **« Envoyer une demande »**.

#### Demandes envoyées
Sous les résultats, vous voyez vos **« Demandes envoyées »** en attente (« À : nom ») avec un badge **« En attente »**.

---

## Chapitre suivant

Voir le chapitre 7 : **Calendrier**.


## Information sur la vie privée

Avant d’ouvrir les fiches des personnes dans Équipe, Contacts ou Parties prenantes, choisissez **Ouvrir les fiches des personnes**, lisez l’information et cochez la case de prise de connaissance requise. Les fiches ne sont pas affichées auparavant. La touche Esc, les clics en dehors et les raccourcis de navigation ne ferment pas l’information ; la prise de connaissance est nécessaire pour continuer.

La prise de connaissance s’applique au profil du titulaire des fiches sur cet appareil et enregistre une date ISO. Un autre profil doit en prendre connaissance séparément. **Information sur la vie privée**, dans chaque registre, rouvre l’information et propose le modèle ODT. L’app ne remet pas les informations aux personnes et ne recueille pas leurs signatures à votre place.
