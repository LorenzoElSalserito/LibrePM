# Chapitre 5 : Notes, indicateurs et gestion des données

Les **notes** contiennent des documents et des informations liés aux projets ou aux tâches. Ce chapitre traite aussi des indicateurs, du Markdown et des outils d’export.


---

## Notes

Les **notes** sont des pages où vous pouvez écrire tout ce que vous voulez, en Markdown.
Exemple : « Idées pour le nouveau logo », « Compte rendu de réunion », « Pourquoi nous avons choisi ce fournisseur ».

Ouvrez la page **« Notes »** dans la barre latérale : le titre de la page est **« Notes et fil d’activité »**.

> **Un projet est nécessaire :** la page Notes fonctionne toujours dans le contexte du **projet actuel**. Si vous n’avez pas encore de projet, vous voyez le message *« Sélectionnez ou créez un projet pour gérer les notes. »*
La recherche de la page Notes inclut les notes de projet partagées selon les droits d’accès. La recherche personnelle ne renvoie que vos propres notes non supprimées, par titre ou par contenu ; `%`, `_` et `!` sont des caractères littéraux et n’élargissent pas les résultats.


### Comment créer une note
1. Cliquez sur **« Nouvelle note »** en haut à droite.
2. Une boîte de dialogue vous demande :
    *   **Titre** (obligatoire) : donnez-lui un nom (par exemple « Idées de logo »).
    *   **Type de note** : de quel genre de note s’agit-il ? Choisissez parmi *Mémo* (par défaut), *Justification*, *Compte rendu de réunion*, *Note de risque*, *Note de subvention*, *Note du commanditaire*, *Note d’audit*, *Décision* et *Synthèse*.
    *   **Associer à** : liez la note au **Projet actuel** ou à une **Tâche spécifique**.
    *   Si vous choisissez « Tâche spécifique », une liste déroulante des tâches du projet apparaît.
3. Cliquez sur **« Créer la note »**.

> **Astuce :** si vous avez déjà filtré la barre latérale sur une tâche, la boîte de dialogue présélectionne cette tâche.

Vous pouvez aussi créer des notes ailleurs dans l’app : depuis l’onglet des notes de l’**éditeur de tâche** (chapitre 3) et depuis l’encadré **« Notes du projet »** du tableau de bord (voir plus bas).

### Lier les notes
Les notes ne vivent pas dans le vide : elles sont toujours liées à un **projet** ou à une **tâche**.
Exemple : la note « Idées de logo » appartient au projet « Site web ».

### Notes partagées avec l’équipe
Les notes sont partagées avec tous les **membres du projet** (chapitre 6) :
*   Chaque membre (Propriétaire, Éditeur ou Lecteur) peut **lire** les notes du projet et de ses tâches.
*   Seul l’**auteur** d’une note peut la modifier ou la supprimer.
*   Lorsque quelqu’un crée une note, les autres membres du projet reçoivent une **notification** dans la cloche.

> **Notes et messages, deux choses différentes :** les notes sont des documents rattachés à un projet ou à une tâche. Pour une conversation libre avec l’équipe, utilisez la page **Messages** (chapitre 19).

### Portées des notes (fil d’activité)
La page Notes comporte une barre latérale gauche avec trois **boutons de portée** :
*   **Tout** : toutes les notes des projets dont vous êtes membre.
*   **Boîte de réception** : les notes écrites par les **autres** membres dans vos projets.
*   **Envoyé** : les notes écrites par **vous**.

> **Remarque :** le fil inclut les notes de **tous** les projets dont vous faites partie, pas seulement du projet actuel. Changer de portée réinitialise le filtre de contexte.

### Filtres
Sous les boutons de portée, vous pouvez affiner encore la liste :
*   **Tous les contextes** : le fil de la portée sélectionnée.
*   **Projet** : uniquement les notes rattachées directement au projet actuel.
*   **Tâche** : uniquement les notes d’une tâche (une liste déroulante **« Sélectionner une tâche... »** apparaît pour la choisir).
*   **Tous les types** : un menu pour n’afficher qu’un seul type de note (par exemple uniquement les *Décisions*).
*   **Pièces justificatives uniquement** (icône de bouclier) : n’affiche que les notes marquées comme pièces justificatives.

En haut à droite se trouve aussi un champ **« Rechercher des notes... »** qui filtre les notes par titre et par contenu.

### La liste des notes
Chaque note de la liste affiche son titre, un aperçu du contenu et la date de dernière modification. En outre :
*   Une **bordure gauche verte** signale vos notes, une bordure **grise** celles des autres (pour celles-ci, le nom de l’auteur est aussi affiché).
*   Une icône de bouclier signale une note **Pièce justificative**, un cadenas une note **Figée**.

### L’éditeur
Lorsque vous sélectionnez une note, la zone principale affiche un éditeur Markdown. Vous disposez de **trois modes** (boutons en haut à droite) :
*   **Éditeur** : écrire et modifier la source Markdown.
*   **Éditeur + aperçu** : l’éditeur et l’aperçu en direct côte à côte.
*   **Aperçu** : uniquement le résultat mis en forme.

À côté du titre, vous pouvez changer le **type** de la note. Le bouton **« Enregistrer »** devient **vert** lorsqu’il y a des modifications non enregistrées et affiche **« Enregistré »** lorsque tout est à jour.

> **Lecture seule** : si une note a été écrite par quelqu’un d’autre, vous pouvez la lire mais pas la modifier. Un badge **« Lecture seule »** apparaît à côté du titre et l’éditeur n’affiche que l’aperçu.

### Pièces justificatives, figement et révisions
Sur vos propres notes, vous disposez de quelques outils de gouvernance :
*   **Marquer comme pièce justificative** (icône de bouclier) : signale la note comme preuve documentaire (par exemple un compte rendu à conserver). Cliquez de nouveau pour **« Retirer la pièce justificative »**.
*   **Figer la note** (icône de cadenas) : verrouille la note. Une note **Figée** ne peut pas être modifiée tant que vous ne la déverrouillez pas avec **« Défiger la note »**.
*   **Révisions** (icône d’horloge, disponible pour tout le monde) : ouvre le panneau de l’historique. Chaque fois que vous enregistrez une modification du contenu, LibrePM enregistre une révision numérotée. Cliquez sur une révision pour la recharger dans l’éditeur, puis cliquez sur **« Enregistrer »** pour la restaurer.

### Supprimer des notes
Vous pouvez supprimer les notes dont vous êtes l’auteur en cliquant sur l’**icône de corbeille** de la note dans la liste. Une confirmation vous est demandée.

### Qui lit une note
Le bouton à côté du type de la note indique qui peut la lire ; l'auteur le change à tout moment :
*   **Tout le projet** : quiconque lit le projet, comme avant.
*   **Équipe du projet** : seulement les membres qui peuvent écrire des notes.
*   **Rôles choisis** : seulement les rôles cochés (propriétaire, administrateur, éditeur, lecteur et les rôles du catalogue).

L'auteur lit toujours ses propres notes. Qui ne peut pas lire une note ne la voit ni dans les listes, ni dans la recherche, ni dans le fil, ni dans les notifications.

---

## Wiki, documents et coffre de fichiers

En haut de la page Notes, avec un projet ouvert, quatre boutons changent de vue : **Notes**, **Wiki**, **Documents** et **Fichiers**. Les vues suivent le rôle dans le projet : qui n'a pas accès au wiki et aux documents voit un message qui l'explique.

### Wiki du projet
Les pages forment un arbre : **Nouvelle page** crée une page en haut, **Nouvelle sous-page** une page sous celle qui est ouverte. Le texte est en Markdown, avec aperçu.
*   `[[Titre]]` lie une autre page du projet ; si la page n'existe pas, l'aperçu le signale.
*   `{{tasks}}` insère le tableau des tâches du projet. Filtres : `status`, `type`, `priority`, `tag`, `assignee` (un nom ou `me`), `due=overdue`, `limit`. Exemple : `{{tasks status="En cours" assignee=me}}`. Le tableau se met à jour tout seul et n'exécute aucun code.
*   Chaque enregistrement est une nouvelle **version**. Dans **Historique**, vous comparez deux versions ligne par ligne et **rétablissez** une version antérieure, qui devient la plus récente : rien n'est perdu.
*   Si quelqu'un enregistre la page pendant que vous écrivez, votre enregistrement est refusé et votre texte reste à l'écran : copiez ce qu'il vous faut et rechargez la page.

### Registre des documents
Le registre rassemble les documents de travail du projet : type (plan, rapport, contrat, livrable, politique, procès-verbal, autre), état (brouillon, en relecture, approuvé, remplacé), version, responsable, échéance et fichier joint.
Un document peut satisfaire une **exigence d'appel** (chapitre 15) : lorsqu'il passe à **Approuvé**, l'exigence est cochée. Lier une exigence revient à qui peut modifier les appels.

### Coffre de fichiers
La vue **Fichiers** liste tous les fichiers du projet et de ses tâches, avec taille, auteur et date.
*   **Vérifier tous les fichiers** relit chaque fichier et le compare à l'empreinte prise lors de l'ajout : *Intact*, *Modifié depuis l'ajout* ou *Absent de cet ordinateur*.
*   **Nouvelle version** remplace le contenu que tout le monde télécharge ; les versions antérieures restent dans l'historique, sur l'ordinateur qui les a reçues.
*   Les fichiers restent sur cet ordinateur et dans la base de données du projet.

---

## Écrire avec style (Markdown)

LibrePM prend en charge la mise en forme **Markdown**.

Au lieu de cliquer sur des boutons pour le gras ou les listes, vous utilisez des symboles du clavier.

Voici les principales astuces :

*   **Titres** : placez un `#` avant le texte.
    *   `# Big Title` -> **Big Title**
    *   `## Medium Title` -> **Medium Title**
*   **Gras** : placez deux astérisques `**` autour du mot.
    *   `**Important**` -> **Important**
*   **Italique** : placez un astérisque `*` de chaque côté.
    *   `*Italic*` -> *Italic*
*   **Listes à puces** : placez un tiret `-` suivi d’une espace.
    *   `- Bread`
    *   `- Milk`
*   **Listes numérotées** : placez un nombre suivi d’un point.
    *   `1. First`
    *   `2. Second`
*   **Liens** : placez le texte entre crochets `[]` et l’adresse entre parenthèses `()`.
    *   `[Google](https://google.com)`

Utilisez **Aperçu** pour vérifier le rendu de la note.

---

## Indicateurs du tableau de bord

Le **Tableau de bord** est le résumé de tout votre travail. À la première ouverture, LibrePM démarre ici ; ensuite il rouvre la dernière page utilisée. Ses chiffres sont calculés par LibrePM avec les mêmes règles partout : le tableau de bord, les rapports d'Analytics et les notifications concordent toujours.

*   **Projet affiché** : le menu du haut choisit le projet des tuiles d'indicateurs et des panneaux budget, couverture du financement, obligations, écart d'effort et notes.
*   **Tuiles d'indicateurs** : avancement, tâches en retard, jalons en retard et leur glissement en jours, risques élevés, budget utilisé, couverture du financement, heures enregistrées, obligations à échéance et en retard, rapports en retard. Chaque tuile montre sa valeur et un état (**Conforme**, **À surveiller**, **Critique**) en mots et avec une icône, jamais par la seule couleur. Les chiffres du budget et des subventions n'apparaissent que si votre rôle peut les lire et si les modules sont actifs ; une tuile sans données dit pourquoi.
*   **Santé des projets** : chaque projet actif que vous pouvez lire, par nom, avec son plus mauvais état parmi tâches en retard, jalons en retard et risques élevés. Aucun classement. Choisissez un nom pour l'afficher.
*   **Tâches en retard** et **Jalons en retard** : les dix plus anciens de chaque liste, avec le total.
*   **Budget**, **Couverture du financement**, **Obligations des subventions** : les chiffres du projet affiché, avec la raison lorsqu'ils ne peuvent pas être montrés.
*   **Approbations en attente**, **Notes du projet**, **Temps de concentration**, **Estimations** et **Écart d'effort**, comme avant.
*   **Fichiers du projet** et **Projets terminés / archivés** restent sous les panneaux.

### Personnaliser le tableau de bord
**Personnaliser le tableau de bord**, en haut, ouvre le panneau de modification : **Ajouter un widget** propose tuiles et panneaux, **Rétablir la disposition par défaut** revient au choix initial et **Terminé** ferme le panneau. Chaque widget affiche alors **Déplacer avant**, **Déplacer après** et **Retirer**. Tout fonctionne au clavier, chaque changement est annoncé et enregistré aussitôt dans votre profil, pour vous seul. Avec une base de données partagée, la disposition est la même sur chaque ordinateur qui l'utilise.

Le bouton **Actualiser** en haut recharge toutes les données. Si vous n'avez encore aucun projet, une fenêtre **« Aucun projet pour l'instant »** vous invite à en créer un avec **« Aller aux projets »**.

> **Page liée :** pour un tableau de bord plus avancé avec OKR, références, risques, livrables et charte du projet, allez à la page **Charter** (Chapitre 8).

---

## Enregistrement et export (sauvegarde)

LibrePM enregistre tout automatiquement dans sa base de données : vous n’avez jamais besoin d’appuyer sur « Enregistrer » pour vos projets.
Si vous voulez une copie de sécurité, les outils se trouvent à deux endroits :

*   **Paramètres → Sauvegarde et synchronisation** : export et import du fichier de base de données (.db) et **sauvegarde chiffrée** avec restauration (chapitre 13).
*   **Intégrations → Importer / exporter des données** : export et import JSON des projets, export et import CSV des tâches d’un projet (chapitre 12).

Le menu du profil (en haut à droite) propose aussi l’élément **« Exporter les données (JSON) »**.

> **Astuce :** pour une copie de sécurité complète, utilisez la **sauvegarde complète** (base de données et pièces jointes, chaque fichier vérifié à la restauration) ; l’export de la base de données (.db) et la sauvegarde chiffrée n’enregistrent que la base de données ; l’export JSON est pratique pour déplacer des projets entre profils ou ordinateurs. Sur une **base de données partagée** (MariaDB), les sauvegardes complètes relèvent de l’administrateur du serveur (chapitre 21), mais l’export et l’import JSON restent disponibles.

Pour le **flux de calendrier (iCal)**, voir le chapitre 13.

---

## Chapitre suivant

Voir le chapitre 6 : **Équipe et collaboration**.
