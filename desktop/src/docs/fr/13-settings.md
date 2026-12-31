# Chapitre 13 : Paramètres et préférences

La page **Paramètres** regroupe les préférences, les contrôles du profil, les sauvegardes, les flux de calendrier, les notifications et le signalement des problèmes. Ouvrez-la depuis la barre latérale ou le menu du profil.

---

## Enregistrer les préférences

En haut à droite de la page se trouvent deux boutons :
*   **« Enregistrer les modifications »** : devient **vert** lorsqu’il y a des modifications non enregistrées (thème, langue, sauvegarde automatique) et est désactivé lorsque tout est enregistré.
*   **« Rétablir les valeurs par défaut »** : rétablit les paramètres à leurs valeurs d’origine (après confirmation).

Les autres sections (profil d’espace de travail, mot de passe, notifications, exports) agissent **immédiatement**, sans passer par « Enregistrer les modifications ».

---

## Apparence

### Thème
Choisissez entre deux thèmes visuels :
*   **Clair** : une interface nette et lumineuse.
*   **Sombre** : une interface plus foncée, plus reposante pour les yeux en faible luminosité.

La modification s’affiche **immédiatement** en aperçu ; cliquez sur **« Enregistrer les modifications »** pour la rendre définitive.

### Zoom de l’interface
Agrandit ou réduit l’ensemble de l’interface, de 25 % à 200 %. Le réglage s’applique aussitôt et reste propre à cet ordinateur. Au clavier : **Ctrl +** et **Ctrl −** (**Cmd** sur macOS) passent au niveau suivant, **Ctrl 0** revient à 100 %.

### Densité
**Compacte** (par défaut) affiche plus de lignes dans les tableaux et dans le diagramme de Gantt ; **Confortable** laisse plus d’espace entre les éléments. Le réglage s’applique aussitôt et reste propre à cet ordinateur.

### Langue
Choisissez l’une des langues disponibles, chacune affichée sous son propre nom (par exemple **Deutsch** ou **Français**). L’interface, les dates et les montants se mettent à jour aussitôt et les Guides s’ouvrent dans la même langue ; enregistrez pour conserver votre choix au prochain démarrage.

> **Remarque :** la langue de ce **Guide** se choisit séparément, avec le sélecteur en haut de la page Guides.

---

## Profil d’espace de travail

Un ensemble de cartes avec les profils disponibles (par exemple **Personnel**, **Opérations d’équipe**, **Gestion de projet / PMO allégé**, **Associatif et dons**, **Subventions et appels**, **Agence / conseil**, **Consortium R&D**). Chaque carte affiche une description et les modules associés ; le profil actif a une bordure bleue et une coche. Cliquez sur une carte pour l’activer : le choix est enregistré immédiatement.

### Modules
Sous les profils, les interrupteurs **Modules** activent ou désactivent **Planification** (pages Gantt et Ressources), **Finances**, **Subventions** et **Portefeuille**. Un module désactivé quitte le menu ; Finances et Subventions ferment aussi leurs données jusqu’à ce que vous les réactiviez. Rien n’est supprimé : en réactivant le module, vous retrouvez tout comme avant. Choisir un profil applique ses modules ; tant que vous ne choisissez aucun profil et ne touchez à aucun interrupteur, tous les modules restent actifs. Vous pouvez aussi choisir le profil lors de la création de votre profil utilisateur (Chapitre 1).

---

## Flux de travail

La fiche **Flux de travail** décide quels changements de statut chaque type de tâche autorise, pour tout l'espace de travail.
*   Choisissez le **Type de tâche** : le tableau a une ligne pour le statut de départ et une colonne pour le statut d'arrivée.
*   Cochez les changements autorisés et appuyez sur **Enregistrer le flux de travail**. Par exemple, pour les anomalies vous pouvez n'autoriser que « À faire → En cours » et « En cours → Terminé ».
*   Un type sans aucune case cochée reste **libre** : il peut passer à n'importe quel statut. **Autoriser tout changement** revient à cette situation.

Avec un flux défini, le Kanban et l'éditeur ne proposent que les statuts autorisés et LibrePM refuse les autres changements, d'où qu'ils viennent.

## Sécurité

### Changer le mot de passe
Renseignez **Mot de passe actuel**, **Nouveau mot de passe** et **Confirmer le mot de passe** (chaque champ dispose d’un bouton en forme d’œil pour afficher ou masquer le texte), puis cliquez sur **« Changer le mot de passe »**.
*   Le nouveau mot de passe doit comporter au moins **4 caractères** et les deux champs doivent correspondre.
*   Si votre profil n’a pas encore de mot de passe, laissez « Mot de passe actuel » vide.

### Supprimer le mot de passe
Le bouton **« Supprimer le mot de passe »** retire le mot de passe de votre profil ; il exige votre **Mot de passe actuel**. Sans mot de passe, toute personne qui utilise l’ordinateur peut ouvrir votre profil.

> **Mot de passe oublié ?** Vous pouvez le réinitialiser depuis l’écran de connexion en confirmant votre nom d’utilisateur (chapitre 1).

---

## Calendrier externe (iCal)

LibrePM expose un **flux iCal** personnel avec :
*   les tâches **qui vous sont assignées**, non archivées, qui ont une échéance ou un début prévu ;
*   les **jalons** des projets que vous pouvez lire, avec le symbole ◆ devant le titre.

Dans la carte, vous trouvez :
*   **Lien** : votre adresse personnelle, en lecture seule, avec le bouton **Copier**. En dessous, la date à laquelle un calendrier l'a lue pour la dernière fois.
*   **Régénérer le jeton** : crée un nouveau lien après confirmation ; l'ancien cesse de fonctionner.
*   **Désactiver le flux** : après confirmation, le lien cesse aussitôt de fonctionner et la carte l'indique. **Activer avec un nouveau lien** rallume le flux avec une nouvelle adresse.

> **Accessibilité du lien :** le lien pointe vers le backend qui tourne sur votre ordinateur (`localhost`). Il fonctionne avec les applications de calendrier installées sur le même ordinateur tant que LibrePM est ouvert ; les services en ligne comme Google Calendar ne peuvent pas l’atteindre.

La page Intégrations affiche la même carte (Chapitre 12).

---

## Connexion à la base de données

Dans l’application de bureau, choisissez **SQLite** en local ou **MariaDB** partagée. **Base de données active** indique le moteur réellement utilisé ; le formulaire décrit la configuration à appliquer.

1. Sélectionnez le **Type de base de données**. Pour MariaDB, saisissez **Hôte**, **Port**, **Nom de la base de données**, **Utilisateur de la base de données** et **Mot de passe de la base de données**. Tous les champs restent modifiables pour corriger les erreurs.
2. Laissez **TLS avec vérification du certificat et du nom d’hôte** activé pour une connexion protégée. Ne le désactivez que sur un réseau de test maîtrisé.
3. Cliquez sur **Tester la connexion** : l’accès et la compatibilité sont vérifiés sans modifier le schéma distant. Les bases de données sans rapport ou incompatibles sont refusées.
4. Une base de données vide propose **Initialiser un schéma vide**. La confirmation du système crée uniquement le schéma LibrePM : aucune donnée SQLite n’est copiée. L’initialisation est conservée même si le changement de connexion échoue ensuite.
5. Cliquez sur **Appliquer et redémarrer** et confirmez. L’app redémarre son backend local et demande de vous reconnecter à la base de données sélectionnée. La configuration est enregistrée après vérification du backend. En cas d’échec, l’app tente de rétablir la connexion précédente ; corrigez les paramètres et réessayez.

**Mémoriser le mot de passe dans le trousseau du système** n’est disponible qu’avec un stockage protégé du système d’exploitation. Sinon, le mot de passe reste en mémoire pendant la session : rouvrez **Configura database** dans la fenêtre de démarrage et saisissez-le de nouveau. Les mots de passe ne sont jamais enregistrés en clair ; laisser le champ vide conserve un mot de passe disponible uniquement pour la même destination. Modifier l’hôte, le port, la base de données, le nom d’utilisateur ou le TLS impose de le saisir à nouveau.

**Récupération :** lorsque le serveur est injoignable ou que les paramètres sont erronés, **Configura database** reste accessible avant la connexion. Corrigez les champs ou sélectionnez SQLite et appliquez. Revenir à SQLite ouvre la base de données locale conservée ; les données distantes restent sur le serveur. Le changement ne fusionne ni ne transfère les bases de données.

Dans le navigateur ou avec un backend géré en externe, la configuration reste de la responsabilité de l’administrateur. Voir le **chapitre 21** pour le travail partagé et les sauvegardes.

---

## Sauvegarde et synchronisation

### Sauvegarde automatique
Un interrupteur qui enregistre votre préférence (activé par défaut). Il est enregistré avec **« Enregistrer les modifications »**.

> **État actuel :** dans cette version, aucun processus n’effectue de sauvegardes planifiées en fonction de cet interrupteur : ne le considérez pas comme une copie de sécurité.

### Sauvegarde complète (base de données et pièces jointes)
*   **« Enregistrer une sauvegarde complète (.zip) »** (bordure bleue) : enregistre dans un seul fichier `LibrePM-backup-….zip` la base de données locale (tous les profils), **toutes les pièces jointes** et une liste avec la taille et l’empreinte SHA-256 de chaque fichier.
*   **« Restaurer une sauvegarde complète »** (bordure rouge) : après confirmation, LibrePM **vérifie chaque fichier** de la sauvegarde avec son empreinte avant de toucher aux données. Si un fichier a été modifié, manque ou est en trop, la restauration s’arrête avec un message qui indique ce qui ne correspond pas et **rien n’est restauré**. Si la vérification réussit, LibrePM redémarre le backend : la base de données et les pièces jointes actuelles sont mises de côté dans `config/backup` (à côté du fichier `.db`, dans le dossier de données) et remplacées par celles de la sauvegarde, fichier par fichier.
*   Le disque doit disposer d’au moins autant d’espace libre que la taille de la sauvegarde, plus une marge : sinon la vérification ne commence pas et vos données restent telles quelles.

### Fichier de base de données (.db)
*   **« Exporter la base de données (.db) »** (contour bleu) : enregistre une copie complète et cohérente de la base de données locale (tous les profils) dans un fichier `LibrePM-db-….db` choisi avec la boîte de dialogue du système.
*   **« Importer la base de données (.db) »** (contour rouge) : restaure un fichier `.db` exporté précédemment, en **remplaçant toutes les données actuelles**. Après votre confirmation, LibrePM :
    1.  vérifie que le fichier est bien une base de données LibrePM intacte, qui n’a pas été créée par une version plus récente (sinon il est refusé et rien ne change) ;
    2.  enregistre une **copie de sauvegarde** de la base de données actuelle dans `config/backup/librepm-before-import-….db` dans le dossier des données (vous la trouvez avec **« Ouvrir le dossier des données »** dans le menu du profil) ;
    3.  redémarre le backend, applique le fichier et recharge l’app.

Un indicateur de progression s’affiche pendant la restauration ; ne fermez pas l’app avant qu’elle se recharge.

> **Base de données partagée (MariaDB) :** lorsque l’administrateur a configuré une base de données partagée, les boutons `.db` et de sauvegarde chiffrée sont **désactivés** avec un avis : sur un serveur partagé, les sauvegardes relèvent de l’administrateur (chapitre 21). L’export et l’import **JSON** dans Intégrations (chapitre 12) fonctionnent toujours.

### Sauvegarde chiffrée

La phrase secrète reste dans son champ lorsque vous changez sa visibilité ou modifiez d’autres paramètres. Après avoir quitté la page ou rechargé l’app, saisissez-la de nouveau.
Saisissez une **Phrase secrète** (au moins 4 caractères) et cliquez sur **« Exporter chiffré »** : LibrePM enregistre un fichier `LibrePM-encrypted-….enc.json` contenant la base de données chiffrée en **AES-256-GCM**. Conservez la phrase secrète en lieu sûr : sans elle, le fichier ne peut pas être déchiffré.

Pour la restaurer, saisissez **la même phrase secrète**, cliquez sur **« Importer une sauvegarde chiffrée »** et choisissez le fichier. La restauration fonctionne comme l’import `.db` (validation, copie de sauvegarde, redémarrage). Avec une phrase secrète erronée, une erreur s’affiche et vos données actuelles restent inchangées.

---

## Mises à jour et copie automatique

Lorsque vous installez une nouvelle version, LibrePM peut avoir besoin de mettre à jour la structure de vos données. Avant de le faire, il enregistre de lui-même une **copie de sécurité** dans `backups/pre-migration_v…_….db`, à l’intérieur du dossier des données (ouvrez-le avec **« Ouvrir le dossier des données »** dans le menu du profil). Avec une base de données MariaDB partagée, la copie est un fichier `.zip` contenant chaque table. Il conserve les cinq dernières copies et, tant qu’une mise à jour n’a pas abouti, il conserve aussi la copie faite avant la première tentative. Seul votre compte utilisateur peut lire les copies. Si la copie échoue, la mise à jour ne démarre pas et vos données restent telles quelles.

### Si la mise à jour échoue

LibrePM affiche une fenêtre proposant jusqu’à quatre choix :

*   **« Restore the copy »** (uniquement pour une base de données locale avec une copie) : rétablit vos données telles qu’elles étaient avant la mise à jour. Les données dont la mise à jour a échoué ne sont pas supprimées : elles restent dans `backups/failed-upgrade_….db`. LibrePM se ferme ensuite : rouvrez-le avec la version que vous utilisiez auparavant, ou attendez un correctif.
*   **« Open the log folder »** : affiche les fichiers journaux.
*   **« Export diagnostics »** : enregistre un fichier texte ne contenant que les lignes utiles pour expliquer le problème. LibrePM retire les données reconnaissables qu’il peut trouver (adresses e-mail, codes fiscaux, IBAN, numéros de téléphone, nombres longs, texte entre guillemets, adresse de la base de données partagée, votre nom d’utilisateur dans les chemins de fichiers) : vérifiez tout de même le fichier avant de l’envoyer.
*   **« Quit »**.

### Compléter les données

Une mise à jour ne supprime jamais de données. Lorsque LibrePM n’est pas sûr de l’endroit auquel certaines appartiennent, il les place à l’endroit le plus probable et vous demande de confirmer dans la page **« Compléter les données »**. La page apparaît sous Outils uniquement tant que des cas sont en attente, avec leur nombre à côté.

1.  Un bandeau indique combien de cas vous attendent ; cliquez sur **« Commencer l’examen »**.
2.  Vous voyez un cas à la fois : à gauche les données telles qu’elles étaient, à droite leur destination. Conservez la proposition et cliquez sur **« Confirmer »**, ou choisissez un autre projet et cliquez sur **« Déplacer ici »**.
3.  **« Plus tard »** passe au cas suivant sans décider.

Les cas résolus restent listés, avec le choix effectué et la date. Seules les personnes qui peuvent modifier un projet peuvent résoudre ses cas ; pour les commanditaires et les donateurs, l’autorisation de modifier les parties prenantes est également nécessaire.

L’adoption avec AssociaGo apporte aussi des propositions de lien : à gauche la référence d’AssociaGo, à droite le projet ou la personne de LibrePM, déjà choisi quand le nom correspond. **Lier** la lie, **Garder comme référence** la laisse telle quelle. Seul le profil qui a fait l’association voit et règle ces propositions.

---

## Préférences de notification

Un tableau avec un type d’événement par ligne (par exemple *Nouvelle note*, *Tâche assignée*, *Mention*, *Demande de connexion*, *Échéance proche*, *Seuil budgétaire*, *Approbation demandée*) et deux colonnes de canal : **Dans l’application** (la cloche) et **Bureau** (notification du système). Cochez ou décochez une case : chaque modification est enregistrée immédiatement.

Trois boutons appliquent un préréglage à l’ensemble du tableau :
*   **Tout** : tous les événements activés.
*   **Essentielles** : affectations de tâches, mentions, échéances proches et demandes d’approbation.
*   **Critiques uniquement** : uniquement les échéances proches et les seuils budgétaires.

---

## Diagnostic

Le bouton **« Générer le paquet de diagnostic »** télécharge un fichier ZIP utile pour le dépannage. Le paquet ne contient **pas** de données personnelles ni le contenu des projets.

---

## Signaler un bogue

Pour envoyer un signalement de problème :
*   Cliquez sur **« Signaler un bogue »** (bouton jaune avec une icône d’enveloppe).
*   Dans l’application de bureau, cela ouvre votre client de messagerie avec un message prérempli adressé au développeur.
*   Décrivez le problème et envoyez l’e-mail.

---

## Informations

Une carte affichant :
*   **Version** : la version actuelle de LibrePM.
*   **Copyright** : © Lorenzo DM 2026.
*   **Licence** : AGPLv3.
*   **Site web** : lien vers https://www.lorenzodm.it
*   **Soutien** : une invitation à soutenir le développement, avec un bouton **« Dons »**.
*   **Plateforme** : Bureau (Electron) ou Web.

Les mêmes informations sont disponibles depuis le menu du profil → **À propos de LibrePM**.

---

## Vos données

En bas de la page, la carte **« Vos données »** propose **« Exporter mes données »** et **« Demander la suppression des données »**. Elles sont décrites au **chapitre 18** (Confidentialité et contrôle des données).

---

## Stockage distant des documents

Dans **Paramètres → Stockage distant**, vous pouvez envoyer une copie des documents approuvés sur votre propre serveur ou cloud. Les documents restent aussi sur cet ordinateur.
*   **Serveur WebDAV** (Nextcloud, ownCloud, pCloud, Koofr, kDrive, NAS…) : adresse, utilisateur et un **mot de passe d'application**, créé dans les paramètres de sécurité du serveur. Pour un Nextcloud, LibrePM propose la bonne adresse.
*   **Dossier cloud synchronisé** : un dossier tenu par l'application de bureau de votre cloud. LibrePM écrit seulement dans le dossier ; l'application du cloud envoie les fichiers.

**Tester la connexion** vérifie que le stockage répond et accepte l'écriture. Sans https, seuls les serveurs de votre réseau sont admis. Un serveur avec son propre certificat se confirme avec **Faire confiance à ce certificat**, après en avoir vérifié l'empreinte ; si le certificat change, la copie s'arrête et vous le signale.
Le mot de passe reste dans le trousseau du système et n'atteint jamais le reste de l'application. Les copies vont dans `Suite/LibrePM/<projet>/documents/<année>/`, chacune avec un fichier `.sha256` pour la vérifier. Avec **Copier chaque document lorsqu'il est approuvé**, la copie part toute seule ; sinon, utilisez le bouton nuage du registre des documents. Une copie échouée ne bloque jamais le travail : le dernier résultat reste visible ici.

## Suite avec AssociaGo

Dans **Paramètres → Suite avec AssociaGo**, vous associez LibrePM à AssociaGo installé sur cet ordinateur. Une fois associées, chaque application peut retrouver et lier les fiches de l’autre : projets, tâches, jalons et livrables circulent seulement comme référence, c’est-à-dire code de registre, nom et état. Les personnes, les montants, les descriptions et les données personnelles ne passent jamais.
*   **Associer depuis AssociaGo** : cliquez sur **Afficher un code d’association** et saisissez le code de huit caractères dans AssociaGo, dans Paramètres › Suite. Le code est valable cinq minutes et une seule fois ; après cinq codes erronés, l’association est bloquée cinq minutes.
*   **Associer avec le code affiché par AssociaGo** : si AssociaGo est ouvert, l’adresse se remplit seule ; sinon, saisissez celle qu’il affiche. Seules les adresses de cet ordinateur sont acceptées.

AssociaGo ne voit que les projets que le profil qui a associé peut lire. Quand vous créez un projet, terminez un livrable ou envoyez un rapport de subvention, LibrePM le signale à AssociaGo ; si AssociaGo est fermé, l’avis attend et se renvoie seul, et **Événements pour AssociaGo** montre son état avec **Réessayer maintenant**. Seul le profil qui a associé peut dissocier ; les références déjà reçues restent lisibles.

**Adoption** : si vous avez utilisé AssociaGo avant LibrePM, ou l’inverse, le profil qui a fait l’association trouve la section **Adoption**. **Lire les références d’AssociaGo** montre combien de références il y a par type ; pour chaque type, choisissez de les proposer comme projets, comme personnes ou de les garder comme références, puis appuyez sur **Créer les propositions**. LibrePM cherche le projet ou la personne du même nom, sans tenir compte des accents, des majuscules ni de la ponctuation, et ne propose le lien que s’il en trouve un seul. Rien n’est lié tout seul : chaque proposition attend dans **Compléter les données**. Un projet lié montre la référence d’AssociaGo dans **Détail du projet → Info**.

**Réseau local** : si AssociaGo fonctionne sur un autre ordinateur du même réseau, activez **Réseau local** en bas de l’onglet : choisissez l’adresse de cet ordinateur et le port (47812 si vous ne le changez pas), lisez l’avertissement et cochez-le. LibrePM ne répond alors qu’à la suite, par une connexion chiffrée avec son propre certificat, et uniquement aux adresses du réseau local, jamais aux adresses publiques. Pour associer, l’application qui affiche le code affiche aussi l’**empreinte de son certificat** ; dans l’application où vous saisissez le code, appuyez sur **Lire l’empreinte**, vérifiez groupe par groupe qu’elle est identique, puis confirmez-la. Dès lors chaque application n’accepte que ce certificat : s’il change, les appels sont refusés et il faut associer de nouveau. Le certificat dure cinq ans ; un avertissement apparaît un mois avant son expiration. **Régénérer** crée un nouveau certificat et met fin aux associations sur le réseau local. **Désactiver le réseau local** ferme aussitôt le port.

## API locale

Dans **Paramètres → API locale**, vous permettez à d’autres programmes de cet ordinateur, comme un script ou un assistant, de lire et de modifier vos données avec un jeton personnel. L’API locale reste désactivée tant qu’aucun profil ne l’active : un avertissement s’affiche d’abord, à lire et à confirmer avec **J’ai compris**. LibrePM ne répond qu’aux programmes de cet ordinateur ; ceux des autres ordinateurs sont toujours refusés.
*   **Jetons personnels** : dans **Nouveau jeton**, choisissez un nom, les autorisations, domaine par domaine (projets, tâches, indicateurs et rapports, réunions, wiki, registre des documents, itérations et versions, temps saisi, échéances des appels) et l’expiration, de 7 à 365 jours. Le jeton ne s’affiche qu’une fois : copiez-le tout de suite, car LibrePM n’en garde qu’une empreinte.
*   **Autorisations** : un jeton agit comme votre profil, dans les projets que vous pouvez ouvrir et avec les autorisations que vous y avez. Un jeton en lecture seule ne modifie rien et aucun jeton ne dépasse les autorisations du profil.
*   **Limites** : chaque jeton fait au plus 120 requêtes par minute, au-delà le programme doit attendre ; chaque profil garde jusqu’à 20 jetons.
*   **Adresse** : le port change à chaque démarrage de LibrePM. Un programme lit le port actuel dans le fichier `config/backend.port` du dossier de données de LibrePM (`.librepm` dans votre dossier personnel) ; la configuration pour les assistants IA le fait d’elle-même.
*   **Révocation** : **Révoquer** demande confirmation, puis arrête le jeton immédiatement ; un jeton expiré cesse de fonctionner tout seul. Supprimer un profil supprime aussi ses jetons.

Quand l’API est activée, la carte affiche son adresse et celle de la description des routes au format OpenAPI (`openapi.json`, et `openapi-areas.json` pour les réunions, le wiki, les documents, les itérations, le temps et les subventions), qu’un programme lit avec son jeton. Si vous la désactivez, aucun jeton n’est accepté jusqu’à ce que vous la réactiviez.

**Assistants IA (MCP)** : quand l’API est activée, la carte affiche la configuration à copier dans un assistant IA de cet ordinateur compatible avec MCP. L’assistant lance LibrePM comme serveur MCP avec l’un de vos jetons et ne voit que les outils permis par les autorisations du jeton : avec un jeton en lecture seule, par exemple, il ne peut ni créer ni modifier de tâches. LibrePM ne lance jamais de lui-même l’assistant ni le serveur ; révoquer le jeton retire aussitôt l’accès à l’assistant. Ce qu’un assistant lit est envoyé à l’entreprise qui le gère. Donnez-lui seulement les autorisations dont il a besoin.

Pour connecter un assistant, créez un jeton, choisissez l’assistant dans la carte, appuyez sur **Copier** et collez à l’endroit indiqué par la carte. Ouvrez LibrePM avant l’assistant et laissez-le ouvert pendant que vous l’utilisez : si l’assistant a démarré en premier, redémarrez-le. Avec l’AppImage, la configuration contient le chemin du fichier : après une mise à jour, donnez au nouveau fichier le nom et l’emplacement de l’ancien, ou remplacez le chemin dans la configuration de l’assistant. Pour changer une configuration déjà ajoutée, par exemple avec un nouveau jeton, remplacez l’ancienne au lieu d’en ajouter une autre ; avec Claude Code, exécutez d’abord `claude mcp remove --scope user librepm`. Pour trouver un projet l’assistant a aussi besoin de l’autorisation **Lire les projets**. Un exemple pour chacun :

*   **Claude Desktop** : collez la configuration dans le fichier qui s’ouvre depuis **Settings → Developer → Edit Config**, redémarrez Claude Desktop et demandez « Quelles échéances des appels tombent dans les deux prochains mois ? ». Autorisation : **Lire les échéances des appels**.
*   **Claude Code** : exécutez la commande dans un terminal, puis demandez « Lis la page du wiki avec les étapes d’installation et ajoute ce qui a changé aujourd’hui ». Autorisations : **Lire le wiki** et **Écrire de nouvelles versions des pages du wiki** ; les versions précédentes de la page restent.
*   **Codex** : ajoutez les lignes à la fin de `~/.codex/config.toml`, puis demandez « Où en est l’itération active et combien d’heures ai-je saisies cette semaine ? ». Autorisations : **Lire les itérations et les versions** et **Lire le temps saisi**.
*   **Gemini CLI** : ajoutez la configuration à `~/.gemini/settings.json`, puis demandez « Résume le compte rendu de la dernière réunion et ajoute une action pour chaque point ouvert ». Autorisations : **Lire les réunions** et **Ajouter des actions aux réunions** ; chaque action devient une tâche du projet, attribuée à personne.
*   **Autres assistants** : ajoutez la configuration à leur fichier MCP, puis demandez « Quels documents sont encore en révision ? ». Autorisation : **Lire le registre des documents**.

LibrePM ne dit pas à l’assistant qui participe à une réunion, qui est responsable d’un document ni qui a saisi du temps : pour le temps, l’assistant voit les totaux et vos propres saisies. Il lit en revanche les noms écrits dans les textes, par exemple dans un compte rendu.

## Plugins

Dans **Paramètres → Plugins**, vous installez un plugin : un fichier JSON, le *manifeste*, qui ajoute ses propres champs aux tâches, des types de tâches fondés sur ceux qui existent (par exemple un « créneau de bénévolat » fondé sur une réunion) et des listes de tâches enregistrées. Un plugin n’est qu’une description : il n’exécute aucun code et ne peut ni lire ni envoyer vos données.

*   **Avant d’installer** : choisissez le fichier dans **Manifeste du plugin (JSON)**. En cas d’erreur, la carte énumère chaque problème avec sa place dans le fichier. Sinon, elle affiche le nom, la version, l’auteur et ce que le plugin pourra faire, avec ses champs, types et listes ; **Installer le plugin** n’est disponible qu’après avoir coché **J’ai lu ce qu’ajoute le plugin**.
*   **Dans les projets** : un plugin installé ne change rien tant qu’un projet ne l’active pas. Les personnes qui gèrent le projet l’activent dans **Détail du projet → Modules → Plugins** ; le désactiver conserve les valeurs pour son retour.
*   **Dans les tâches** : avec un plugin activé, l’éditeur de la tâche a l’onglet **Plugins** avec les champs que le plugin ajoute. Si la tâche est du type sur lequel le plugin construit un type à lui (par exemple une réunion), **Type du plugin** la transforme en ce type et affiche ses champs. Chaque valeur est contrôlée selon les limites du plugin avant l’enregistrement, que fait **Enregistrer les valeurs du plugin**, à part des champs de la tâche.
*   **Listes** : les listes enregistrées des plugins activés dans le projet apparaissent dans **Détail du projet → Listes**, sous forme de tableau des tâches qui y correspondent, avec les colonnes et l’ordre choisis par le plugin.
*   **Mettre à jour** : un manifeste avec le même identifiant et une version plus récente remplace celui qui est installé ; les valeurs des champs retirés, ou qui ne respectent plus les nouvelles limites, sont supprimées, et la carte le signale avant.
*   **Supprimer** : **Supprimer** retire le plugin de tous les projets et efface toutes les valeurs qu’il conservait.

## Soutien au projet

**Soutenir LibrePM** ouvre une fenêtre interne avec les montants ci-dessous. L’invitation apparaît après la connexion une fois par mois civil local, pour chaque profil de cet appareil ; la fermer ne désactive pas les prochaines invitations mensuelles. Elle ne s’affiche pas par-dessus une autre boîte de dialogue de l’application.

| Montant | Soutien suggéré |
| --- | --- |
| 5 € | une soirée de corrections |
| 10 € — Suggéré | une nouvelle fonctionnalité qui se rapproche |
| 25 € | un mois de maintenance sur trois systèmes |
| 50 € | une semaine entière de développement |
| Autre montant | un montant libre sur PayPal |

Chaque montant fixe ouvre le destinataire PayPal existant de LibrePM avec le montant et la devise EUR préremplis. **Autre montant** ouvre la même page sans montant. Choisissez et confirmez sur PayPal ; l’invitation ne confirme pas qu’un paiement a eu lieu. PayPal nécessite un accès à Internet ; la fenêtre de soutien et les fonctions locales restent disponibles hors ligne.

Le bouton **Soutenir LibrePM** reste en haut du panneau de droite, au-dessus des informations contextuelles qui défilent séparément. Si vous fermez le panneau, le bouton apparaît en bas de la barre latérale gauche. Revenez au travail avec **Continuer à travailler**, le bouton de fermeture, **Esc** ou un clic en dehors de la fenêtre. Fermer une invitation ouverte depuis l’un ou l’autre panneau rend le focus à son bouton.

## Chapitre suivant

Voir le chapitre 14 : **Finances du projet**.


## Information sur la vie privée

Chaque enregistrement d’une connexion MariaDB ouvre d’abord une information sur la vie privée : lisez les responsabilités du titulaire des fiches, téléchargez le modèle ODT et cochez la case de prise de connaissance pour continuer. Cela se répète à chaque enregistrement distant, y compris lors de la récupération avant la connexion. L’information porte sur le fournisseur du serveur, sa localisation et les responsabilités en matière de traitement des données.

La prise de connaissance ne prouve pas que les personnes enregistrées ont reçu ou signé leur information. Fournir le document adapté et conserver les copies signées restent de la responsabilité du titulaire des fiches. Le modèle commun à la suite est un point de départ en italien, à compléter et à relire avant utilisation.
