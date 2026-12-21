# Chapitre 12 : Import, export et intégrations

La page **Intégrations**, intitulée **Intégrations et données**, gère les flux de calendrier, les dépôts de code, les imports, les exports et les profils de correspondance.

Le bouton **Actualiser** de l’en-tête recharge les profils de correspondance.

---

## Calendrier externe (iCal)

LibrePM génère un **flux iCal** (norme ICS) personnel : un lien qu'une application de calendrier, comme Microsoft Outlook ou Apple Calendrier, lit pour afficher vos tâches et les jalons de vos projets.

La carte **« Calendrier externe (iCal) »** est la même que dans les **Paramètres** (Chapitre 13) : ce que vous changez ici vaut aussi là-bas.
*   Le champ en lecture seule avec le lien et le bouton **Copier**.
*   **Régénérer le jeton** : crée un nouveau lien, après confirmation. L'ancien lien cesse aussitôt de fonctionner et doit être remplacé dans chaque calendrier où vous l'avez ajouté.
*   **Désactiver le flux** : éteint le flux, après confirmation. Aucun lien ne fonctionne tant que vous ne choisissez pas **Activer avec un nouveau lien**.

---

## Webhooks sortants

Dans la carte **Webhooks sortants**, vous choisissez un programme qui doit être informé de ce qui se passe dans vos projets : une discussion d’équipe, un tableur, un script. Pour chaque destination, vous indiquez un nom, l’adresse et les événements : projet créé, tâche créée, tâche terminée, livrable terminé, rapport de subvention envoyé. Seuls les événements des projets que votre profil peut lire sont envoyés.

*   Les adresses publiques doivent utiliser `https://`. Une adresse de cet ordinateur ou du réseau privé n’est acceptée que si vous cochez **Autoriser cet ordinateur et le réseau privé**.
*   Quand vous ajoutez la destination, LibrePM affiche le **secret de signature** **une seule fois** : copiez-le dans le programme qui reçoit.
*   Chaque requête porte l’en-tête `X-LibrePM-Signature` : `sha256=` suivi du HMAC-SHA256, calculé avec le secret, de la valeur de `X-LibrePM-Timestamp`, d’un point et du corps de la requête. Le programme recalcule la signature et écarte les requêtes qui ne correspondent pas. L’en-tête `X-LibrePM-Event` indique de quel événement il s’agit.
*   Seuls le code, le nom et l’état du projet et de la tâche circulent, jamais les descriptions, les personnes ou les montants.
*   **Envoyer un test** vérifie aussitôt la destination. Sous **Dernières livraisons**, vous voyez le résultat de chaque envoi : un envoi échoué est réessayé de lui-même, avec une attente d’une minute à six heures, et s’arrête après dix tentatives. **Réessayer maintenant** le renvoie tout de suite.

---

## Dépôts de code

La carte **Dépôts de code** relie le projet sélectionné à un dossier Git de cet ordinateur, à un dépôt GitHub ou à un projet GitLab. Il faut le droit de modifier le projet ; qui lit le projet voit la liste et le code relié aux tâches.

### Relier un dépôt

1. Appuyez sur **Ajouter un dépôt** et choisissez **Dossier local**, **GitHub** ou **GitLab**.
2. Pour un dossier local, indiquez son chemin ou appuyez sur **Choisir…** : LibrePM le lit seulement, avec la commande `git` installée sur l’ordinateur, et ne le modifie jamais. Sur une installation serveur, seuls les dossiers autorisés par l’administrateur peuvent être reliés.
3. Pour GitHub, écrivez `propriétaire/dépôt` ; pour GitLab, l’adresse de l’instance (https) et `groupe/projet`. Le **jeton d’accès** est facultatif et sert aux dépôts privés : il est stocké chiffré et n’est plus jamais affiché.

### Citer une tâche dans le code

Chaque tâche a un numéro de registre. Écrivez `#12`, `LP#12` ou `LP-12` dans le message d’un commit, dans le titre ou la description d’une demande de fusion, ou utilisez la branche proposée par LibrePM : l’onglet **Développement** de la tâche affiche le **nom de la branche** (par exemple `lp-12-preparer-la-salle`) à copier. **Analyser** lit les derniers commits et branches d’un dossier local ; **Mettre à jour** demande à GitHub ou GitLab les dernières demandes de fusion. Chaque nouveau lien apparaît dans l’**Historique** de la tâche.

### Webhooks signés

Sur une installation que GitHub ou GitLab peuvent joindre, vous pouvez activer **Recevoir les webhooks**. LibrePM affiche une seule fois l’adresse et le secret à copier dans les réglages de webhooks du dépôt ; chaque appel doit être signé avec ce secret, sinon il est refusé. Si le secret est perdu, générez-en un nouveau en modifiant le dépôt. Jetons et secrets nécessitent le trousseau du système.

### Quand une demande est fusionnée

Quand une demande reliée est fusionnée, l’historique de la tâche l’enregistre et la personne qui porte la tâche reçoit une notification **Code** : l’onglet **Développement** propose **Marquer comme terminée**. Le statut ne change jamais tout seul.

## Exporter des données

La carte **« Importer / exporter des données »** comporte deux groupes de boutons. Dans l’application de bureau, chaque bouton ouvre la boîte de dialogue du système pour choisir le fichier ; un indicateur de progression s’affiche pendant l’opération, puis un message indique le résultat et le chemin du fichier.

### Espace de travail (JSON) → Exporter en JSON
Le bouton **« Exporter en JSON »** (bleu) enregistre un fichier `LibrePM-export-….json` contenant **tous les projets du profil actuel**, avec les tâches, sous-tâches, statuts, priorités, dates, étiquettes et listes de contrôle. Il fonctionne aussi bien avec la base de données locale qu’avec une **base de données partagée** (MariaDB). Le même export est disponible dans le menu du profil, **« Exporter les données (JSON) »**.

### Tâches du projet (CSV) → Exporter en CSV (projet)
Le bouton **« Exporter en CSV (projet) »** (gris, icône de tableur) exporte les tâches du **projet actuel** dans un fichier CSV que vous pouvez ouvrir dans Excel, LibreOffice ou Google Sheets.
*   Le bouton est **désactivé** lorsqu’aucun projet n’est sélectionné.
*   Les descriptions sur plusieurs lignes sont placées entre guillemets : le fichier peut donc être réimporté sans perte.

---

## Importer des données

### Importer du JSON
Le bouton **« Importer du JSON »** ouvre un fichier créé avec **« Exporter en JSON »** et **ajoute** les projets qu’il contient comme **nouveaux projets** du profil actuel (avec leurs tâches, sous-tâches, étiquettes et listes de contrôle). Les données existantes ne sont **ni modifiées ni supprimées** : importer deux fois le même fichier crée deux copies. Si le fichier n’est pas valide, rien n’est importé. À la fin, la page se recharge pour afficher les nouveaux projets.
*   Les étiquettes sont réutilisées lorsque vous en avez déjà une portant le même nom. Si le nom est déjà utilisé par **un autre profil**, l’étiquette n’est pas appliquée et un avertissement vous le signale.
*   Une **sauvegarde chiffrée** (`.enc.json`) ne peut pas être importée ici : utilisez **« Importer une sauvegarde chiffrée »** dans Paramètres (chapitre 13).

### Importer un CSV (projet)
Le bouton **« Importer un CSV (projet) »** ajoute au **projet actuel** les tâches d’un fichier CSV, par exemple un fichier créé avec **« Exporter en CSV (projet) »**. Colonnes reconnues : `title` (obligatoire), `description`, `status`, `priority`, `deadline` (YYYY-MM-DD), `estimatedEffort`. Les lignes sans titre sont ignorées et signalées.

---

### Utilisateurs depuis une feuille ODS ou XLSX

La carte **Utilisateurs depuis un tableur** crée en une fois les profils des membres d’une association ou d’un groupe de travail. ODS est le format principal et s’ouvre avec LibreOffice ; XLSX est l’alternative pour d’autres logiciels ; un CSV avec les mêmes colonnes est aussi accepté. Les boutons **Importer un CSV** et **Importer du JSON** de la carte «Importer / exporter des données» ne chargent pas ce format d’utilisateurs : utilisez cette carte.

1. Téléchargez le **Modèle ODS** ou le **Modèle XLSX**.
2. Saisissez une personne par ligne dans la feuille **members**, à partir de la troisième ligne. Première ligne : noms techniques ; deuxième ligne : libellés lisibles, qui ne sont pas importés. La feuille **examples** contient des exemples fictifs et n’est jamais importée ; **instructions** réunit les instructions et le dictionnaire des champs (pour l’instant en italien seulement).
3. **Chargez le fichier rempli** : LibrePM le lit sans rien enregistrer et affiche chaque ligne avec ses problèmes. Vous pouvez corriger les valeurs dans le tableau, exclure une ligne ou n’afficher que les lignes à corriger ; après une modification, appuyez sur **Revérifier les lignes**.
4. Quand toutes les lignes sont correctes, le bouton **Importer** crée tous les profils ensemble. Si une ligne n’est plus valide entre-temps, par exemple parce qu’un nom d’utilisateur vient d’être pris, aucun profil n’est créé et les lignes à corriger sont indiquées.

| username | displayName | email | active | accountType |
| --- | --- | --- | --- | --- |
| socio.demo01 | Membre exemple 01 | socio.01@example.org | SI | PLACEHOLDER |
| volontario.demo02 | Bénévole exemple 02 | | SI | PLACEHOLDER |

Les exemples sont fictifs. `username` demande de 3 à 50 caractères sans espace ; `displayName` 100 au plus ; l’e-mail est facultatif, 100 au plus. `active` accepte SI ou NO (vide vaut SI). `PLACEHOLDER` crée un espace réservé sans identifiants, attribuable aux équipes ; `UTENTE_DA_ATTIVARE` crée un profil qui ne peut pas se connecter avant son activation. L’activation n’est pas encore disponible dans l’application. Ne mettez jamais de mots de passe, de jetons ni de codes de récupération dans le fichier. Les noms d’utilisateur et e-mails déjà utilisés sont signalés : l’import ne met pas à jour et ne fusionne pas les profils existants.

### Tâches depuis OpenProject ou Jira

La carte **Depuis OpenProject ou Jira** apporte dans le projet sélectionné les lots de travaux exportés d’OpenProject ou les tickets exportés de Jira, en CSV ou XLSX. La source est reconnue d’après les en-têtes des colonnes. Il faut l’autorisation de modifier les tâches du projet.

*   Le chargement est un **essai sans écriture** : pour chaque ligne vous voyez le type, l’état, la priorité, les dates, les heures estimées, la personne assignée et la tâche parente, avec les avertissements (état ou type inconnu, date non valide, personne assignée qui n’est pas membre du projet, tâche parente manquante).
*   Les lignes sans titre ou avec un identifiant répété sont ignorées ; les tâches parentes sont créées avant leurs enfants et une boucle entre tâches parentes est rompue.
*   **Importer** crée toutes les tâches ensemble ; renvoyer la même demande ne les crée pas deux fois.

### Pages wiki depuis Markdown

La carte **Pages wiki depuis Markdown** apporte dans le wiki du projet un fichier `.md` ou une archive `.zip` de dossiers et de fichiers Markdown. Il faut l’autorisation de modifier les connaissances du projet.

*   Les dossiers deviennent l’arborescence des pages ; le `README.md` ou l’`index.md` d’un dossier est la page du dossier ; le premier titre `#` donne son nom à la page.
*   Les fichiers qui ne sont pas en Markdown, les fichiers cachés, ceux qui ne sont pas en UTF-8, ceux de plus de 1 Mo et les chemins qui sortent de l’archive sont exclus et signalés.
*   Ici aussi le chargement n’écrit rien ; **Importer** crée toutes les pages ensemble. Les liens entre fichiers Markdown restent tels quels et ne sont pas réécrits.

### Paquet de l’espace de travail

La carte **Paquet de l’espace de travail** enregistre tous les projets du profil dans un fichier `LibrePM-workspace-….zip` qui contient les données (`workspace.json`) et une liste de contrôle (`manifest.json`) : format, version de LibrePM, nombre de projets et de tâches et empreinte SHA-256 de chaque fichier.

*   **Exporter le paquet** télécharge le fichier.
*   **Importer un paquet** le vérifie en entier avant toute écriture. Si la liste de contrôle manque, si un fichier a été modifié après l’export, si des fichiers ont été ajoutés ou retirés ou si les nombres ne correspondent pas, le paquet est refusé et rien ne change. S’il est valide, les projets sont ajoutés comme nouveaux, comme avec **Importer du JSON**. Renvoyer la même demande, par exemple après une coupure réseau, n’importe pas le paquet une seconde fois.

À la fin, LibrePM relit ce qu’il a enregistré et le compare au fichier ; la même comparaison a lieu après **Importer du JSON**. Les différences apparaissent dans le cadre décrit ci-dessous.

### Récupération guidée après un import : en dernier recours uniquement

La récupération guidée sert **uniquement en dernier recours**, quand la comparaison après un import trouve des différences entre le fichier et les données enregistrées : par exemple un nom raccourci parce qu’il dépassait la longueur permise, ou une étiquette non appliquée parce qu’un autre profil utilise déjà ce nom. Le fichier reste tel quel. Le simple passage entre SQLite et MariaDB n’est pas une migration et ne déclenche pas cette récupération.

Dans le cadre **À vérifier après l’importation**, les différences apparaissent **une par une** :

1. LibrePM affiche la valeur **dans le fichier** et la valeur **enregistrée maintenant**, avec le champ déjà rempli avec la valeur du fichier.
2. Corrigez la valeur (le compteur indique la limite de caractères) et appuyez sur **Confirmer et revérifier**. La correction ne s’applique que si personne n’a modifié la valeur entre-temps ; LibrePM la relit ensuite et la différence ne se ferme que si la nouvelle vérification réussit.
3. **Plus tard** passe à la différence suivante et laisse la différence actuelle ouverte : l’ignorer ne la résout pas. Les différences ouvertes restent dans le cadre, y compris à la prochaine ouverture de la page.

Aucun autre champ n’est écrasé. Si le projet ou la tâche est supprimé, la différence se ferme d’elle-même. D’autres cas de récupération, comme un utilisateur manquant après une migration de la base de données, une appartenance à un projet perdue ou un e-mail déjà pris par un autre profil, ne sont pas encore disponibles.

---

## Profils de correspondance d’import

La dernière carte, **« Profils de correspondance d’import »**, liste les profils de correspondance de colonnes enregistrés pour les imports CSV, avec **Nom**, **Type d’entité** et date de création (**Créé**). Vous pouvez supprimer un profil avec l’icône de corbeille (après confirmation).

S’il n’y a aucun profil, vous voyez *« Aucun profil de correspondance enregistré pour l’instant. »* L’app ne permet pas actuellement de créer de nouveaux profils depuis cette page.

---

## Également disponible dans Paramètres

Le flux de calendrier, l’export et l’import du fichier de base de données (.db) et la **sauvegarde chiffrée** (export et import) se trouvent dans **Paramètres → Sauvegarde et synchronisation** (chapitre 13). Si vous utilisez une **base de données partagée** (MariaDB), voir le chapitre 21.

---

## Chapitre suivant

Voir le chapitre 13 : **Paramètres et préférences**.
