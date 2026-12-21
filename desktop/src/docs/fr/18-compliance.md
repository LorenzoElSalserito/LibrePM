# Chapitre 18 : Confidentialité et contrôle des données

LibrePM conserve les données dans une base de données locale ou dans une base de données partagée configurée par un administrateur. Ce chapitre décrit les contrôles disponibles sur les données personnelles et leurs limites.

---

## Vos données (Paramètres)

Ouvrez **Paramètres** et faites défiler jusqu’à la carte **« Vos données »** en bas de la page. Vous y trouvez deux boutons :

*   **« Exporter mes données »** : enregistre une demande d’export de vos données personnelles. Vous voyez le message *« Export des données demandé »*.
*   **« Demander la suppression des données »** : après une confirmation (*« Voulez-vous vraiment demander la suppression des données ? Cette action est irréversible. »*), enregistre une demande de suppression. Vous voyez le message *« Demande de suppression envoyée »*.

> **Important :** ces boutons **enregistrent une demande** (à l’état « en attente ») qui doit ensuite être traitée par la personne qui administre l’installation : ils ne produisent aucun fichier et ne suppriment rien immédiatement. Pour obtenir tout de suite une copie de vos données, utilisez plutôt l’export de la base de données décrit aux chapitres 5, 12 et 13.

---

## Catégories de données et conservation

La base de données de LibrePM contient déjà cinq catégories de données prédéfinies, chacune avec un niveau de sensibilité et une durée de conservation suggérée :

| Catégorie | Sensibilité | Conservation suggérée |
|----------|-------------|---------------------|
| Données personnelles | Sensible | 3 ans |
| Données financières | Restreinte | 10 ans |
| Données de projet | Normale | sans expiration |
| Pièces justificatives | Sensible | 10 ans |
| Journaux d’audit | Normale | 2 ans |

> **Remarque :** les catégories et les politiques de conservation relèvent de la configuration du backend : elles ne sont actuellement ni visibles ni modifiables dans l’interface, et LibrePM ne supprime pas automatiquement les données à l’expiration de ces durées.

---

## Accessibilité

Quelques mesures déjà présentes dans l’interface :
*   **Mouvements réduits** : si vous avez activé la réduction des animations dans votre système d’exploitation (`prefers-reduced-motion`), LibrePM limite au minimum les animations et les transitions.
*   **Navigation latérale accessible** : les entrées de la barre latérale sont des boutons étiquetés, accessibles avec la touche Tab ; la page active est aussi annoncée aux lecteurs d’écran. Lorsque la barre latérale est réduite, le nom de la page apparaît dans une info-bulle au survol.
*   **Raccourcis clavier** : la palette de commandes (**Ctrl+K**) et les autres raccourcis décrits au chapitre 1 vous permettent de vous déplacer sans souris.
*   **Thème clair et sombre** : choisissez celui qui vous semble le plus lisible dans **Paramètres** (chapitre 13).

---

## Chapitre suivant

Voir le chapitre 19 : **Messages de projet**.
