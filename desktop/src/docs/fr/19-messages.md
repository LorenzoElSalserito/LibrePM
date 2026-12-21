# Chapitre 19 : Messages de projet

La page **Messages** offre une conversation textuelle pour chaque projet, accessible à ses membres. Les **Notes** restent des documents Markdown distincts.

> **Les messages et les notes sont deux choses différentes.** Un message est du texte brut dans la discussion d’un projet ; une note est un document Markdown rattaché à un projet ou à une tâche, avec un titre et un aperçu. Les messages ne génèrent pas de notifications dans la cloche, contrairement aux notes.

---

## Ouvrir les messages

Dans la barre latérale, ouvrez le groupe **Collaboration** et sélectionnez **Messages**.

En haut se trouvent le titre **« Messages »** avec la ligne *« Conversations partagées au sein du projet. »* et, à droite, un **sélecteur de projet**.
*   Choisissez le projet dont vous voulez voir la conversation.
*   Attention : le sélecteur change le **projet actif** pour toute l’app ; le Planificateur, le Kanban et les autres pages passent donc aussi à ce projet.
*   Si vous n’avez encore aucun projet, vous voyez *« Sélectionnez ou créez un projet pour commencer. »*

---

## Lire la conversation

La carte centrale affiche les messages du projet, du **plus ancien en haut au plus récent en bas**. Chaque message indique :
*   **Qui l’a écrit** : **« Vous »** pour vos propres messages ; pour les messages des autres, le nom affiché de l’auteur (ou « Ancien membre » si cet utilisateur n’existe plus).
*   La **date et l’heure** d’envoi.
*   Le **texte**, avec les retours à la ligne que vous avez saisis.

Si la conversation est vide, vous lisez *« Aucun message pour l’instant. Lancez la conversation. »*

### Actualisation automatique
La page vérifie d’elle-même l’arrivée de nouveaux messages **toutes les 10 secondes**. Si vous ne voulez pas attendre, cliquez sur **« Actualiser »**.

### Messages plus anciens
La conversation s’affiche par pages de **50 messages** :
*   **« Plus anciens »** : charge les 50 messages précédents (activé uniquement lorsque la page actuelle est pleine).
*   **« Plus récents »** : revient vers les messages les plus récents.

---

## Écrire un message

En bas de la page se trouve l’encadré **« Nouveau message »** :
1. Saisissez le texte (jusqu’à **4000 caractères** ; le compteur en bas à gauche indique combien vous en avez utilisé, par exemple « 120/4000 »).
2. Cliquez sur **« Envoyer le message »**. Pendant l’envoi, la zone de saisie est vidée, son champ de texte et le sélecteur de projet sont désactivés, et le bouton affiche « Envoi… ».
3. Une fois la demande confirmée par le backend, le message apparaît dans la conversation et l’affichage revient aux messages les plus récents.
4. Si l’envoi échoue et que vous êtes toujours sur le même projet, le brouillon d’origine est restauré et une erreur s’affiche. Résolvez le problème et cliquez de nouveau sur **« Envoyer le message »**.

Le bouton reste désactivé tant que le texte est vide. Les messages sont en **texte brut** : ni Markdown, ni pièces jointes, ni réactions, et une fois envoyés, ils **ne peuvent être ni modifiés ni supprimés**.

---

## Qui peut lire et écrire

Les messages suivent votre rôle dans le projet (chapitre 6) :

| Rôle | Lecture | Écriture |
|------|------|-------|
| **Propriétaire** | Oui | Oui |
| **Administrateur** | Oui | Oui |
| **Éditeur** | Oui | Oui |
| **Lecteur** | Oui | Non |
| Non-membre | Non | Non |

Si vous tentez une action que votre rôle ne permet pas, un avis rouge apparaît en haut de la page avec un bouton **« Réessayer »**.

Avec la **même base de données partagée** (chapitre 21), les membres du projet voient la même conversation depuis leurs propres ordinateurs.

---

## Chapitre suivant

Voir le chapitre 20 : **Suivi du temps**.
