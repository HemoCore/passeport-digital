# Passeport Digital – Cahier des charges et cadrage

## 1. Contexte et objectifs

Le Passeport Digital est le troisième produit du programme B-School Factory : il montre, pour chaque alternant, les compétences prouvées sur ses projets et validées par une personne habilitée.

| Produit | Rôle | Groupe |
| --- | --- | --- |
| Portail B-School Factory | Déposer, qualifier et suivre les projets ; connexion commune | Groupe Portail |
| Référentiel Compétences | Dictionnaire commun des compétences | Groupe Référentiel |
| Passeport Digital | Portfolio des compétences prouvées de chaque alternant | Notre groupe |

Le projet est réalisé par des alternants de Master 2 M2i (Lead Dev) ; l'application sert aux alternants des deux formations, M2i (Lead Dev) et MAALSI (DevOps).

**Objectifs**

- Rendre visibles et vérifiables les compétences des alternants.
- Relier chaque compétence à une preuve concrète (code, document, démo) et à une validation.
- Donner au tuteur entreprise et au responsable pédagogique une vue claire de la progression.

**Hors périmètre** : l'IA, le partage par lien (public ou interne) et le stockage de fichiers. Les projets confidentiels sont reportés à une version ultérieure.

## 2. Vision et utilisateurs

Une compétence n'apparaît dans le passeport que si une preuve a été validée par un validateur habilité.

**Le problème résolu** : aujourd'hui, les compétences des alternants sont peu visibles et difficiles à vérifier. Le Passeport les relie à des preuves concrètes et à une validation tracée.

| Utilisateur | Ce qu'il fait | Ce qu'il voit |
| --- | --- | --- |
| Alternant | Consulte ses projets, dépose ses preuves (liens), décrit sa contribution, complète ou redépose une preuve | Son passeport uniquement |
| Tuteur entreprise (validateur), un par alternant | Valide, refuse ou demande un complément sur les preuves de son alternant | Le passeport de son alternant |
| Référent de formation (validateur) ; la responsable pédagogique couvre les deux formations | Valide, refuse ou demande un complément sur les preuves des alternants de sa promo | Les passeports des alternants de sa formation (ou des deux formations) |

Dans le Passeport, « validateur » est un rôle déduit des rôles de la connexion commune : le tuteur pour son alternant, le référent pour sa formation (REFERENT\_M2I ou REFERENT\_MAALSI), et la responsable pédagogique de la B-School pour les deux formations. Ce choix laisse l'école libre de s'organiser : une formation peut avoir plusieurs référents.

## 3. Rôles, suivi et visibilité

Les droits viennent des rôles du jeton de connexion, fourni par le Portail, et du lien entre un tuteur et son alternant, lu par l'API du Portail.

**Rôles du jeton et droits dans le Passeport**

| Rôle du jeton | Dans le Passeport |
| --- | --- |
| ALTERNANT | Espace alternant : ses projets, ses preuves, son passeport |
| TUTEUR | Validateur des preuves de son alternant (un seul tuteur actif par alternant) |
| REFERENT\_M2I, REFERENT\_MAALSI | Validateur des preuves des alternants de sa formation |
| RESPONSABLE\_PEDAGOGIQUE | Validateur pour les deux formations (la responsable pédagogique de la B-School) |
| ADMINISTRATEUR, PORTEUR, EXPERT | Pas d'accès au Passeport |

Le rôle « validateur » n'existe pas dans le jeton : le Passeport le déduit de ces rôles. Une formation peut avoir plusieurs référents.

**Qui voit quoi**

- L'alternant voit son passeport ; les autres alternants ne le voient pas.
- Le tuteur entreprise voit le passeport de son alternant.
- Le référent voit les passeports des alternants de sa formation ; la responsable pédagogique, ceux des deux formations.
- Personne d'autre n'y a accès : il n'y a pas de partage par lien ; l'export PDF permet de montrer son passeport.
- Les validateurs voient les passeports en lecture seule.

**Projets confidentiels (version ultérieure)**

- Le Portail ne gère pas les projets confidentiels dans son MVP : la règle est reportée à une version ultérieure.
- Un champ confidential, facultatif, sera ajouté plus tard au contrat d'API ; absent, il vaut false. Le Passeport le lit dès maintenant, et n'aura rien à changer le jour où il arrivera.
- La règle prévue : le référent et la responsable pédagogique voient les compétences acquises, mais ni le projet ni la preuve (mention « Projet confidentiel ») ; seul le tuteur valide ces preuves.

## 4. Règles métier

Une compétence a deux niveaux, ciblée ou acquise, et une seule preuve validée suffit pour qu'elle soit acquise.

**Compétences**

- Les compétences ciblées viennent uniquement des projets (Portail) ; leur liste vient du Référentiel. Pour chaque compétence ciblée, le Portail peut préciser la preuve attendue (proofDetails), affichée dans le formulaire de dépôt.
- Un alternant ne voit que les projets dont il est ou a été membre : un projet CADRE, qui n'a pas encore d'équipe, n'apparaît donc jamais, sans filtre côté Passeport. Selon le statut du projet dans le Portail : EQUIPE\_AFFECTEE s'affiche « À venir » avec ses compétences ciblées, sans dépôt possible ; EN\_COURS permet le dépôt ; TERMINE et CAPITALISE restent affichés avec leur période et acceptent encore un dépôt ou un complément ; ABANDONNE s'affiche sans dépôt possible, les compétences déjà acquises restant dans le passeport.
- Sous le titre d'un projet, le Passeport affiche ses objectifs (objectives). La période s'affiche « Depuis … » tant que le projet est en cours, puis « début – fin » une fois clos.
- Un projet appartient à une seule promo ; seule la liste des compétences change entre M2i et MAALSI.
- Statut d'une compétence pour un alternant : ciblée → travaillée (une preuve est en attente) → acquise (une preuve est validée). Après un refus, elle redevient ciblée.
- Une compétence retirée du Référentiel (statut DEPRECATED) n'est jamais supprimée : elle reste visible dans les passeports où elle est déjà acquise, avec la mention « Compétence archivée ».

**Preuves**

- Une preuve est un lien (GitHub, Drive…) : aucun fichier n'est stocké. Aucun type de preuve n'est imposé.
- Une preuve est rattachée à un projet et peut couvrir plusieurs compétences de ce projet.
- Une compétence déjà acquise ne peut plus être cochée dans un nouveau dépôt.
- Un livrable validé dans le Portail peut être revendiqué comme preuve par chaque membre de l'équipe, qui décrit sa contribution ; il est ensuite validé pour chaque personne. Ses contributeurs sont les membres actifs du projet au moment du dépôt. Le Portail ne supprime jamais un livrable : il reste toujours lisible.
- Tant qu'aucune décision n'est prise, l'alternant peut modifier ou retirer sa preuve ; le retrait est enregistré dans l'historique.
- Après un refus, l'alternant peut déposer une nouvelle preuve.

**Validation**

- Le validateur ouvre toujours la preuve et décide compétence par compétence : valider, demander un complément ou refuser. Il n'y a pas de validation en lot.
- Le commentaire est obligatoire pour refuser ou demander un complément ; le motif est visible par l'alternant.
- Il enregistre en une fois les décisions de toutes les compétences de la preuve.
- L'alternant ne valide jamais ses propres preuves.
- Si deux validateurs décident en même temps sur la même preuve, la première décision enregistrée l'emporte ; l'autre est prévenu.
- Chaque dépôt, complément, retrait et décision est historisé (auteur, date, ancien et nouveau statut, motif) ; l'historique n'est jamais modifiable.

**Notifications**

- Les e-mails partent au moment de l'action, jamais en différé.
- Quand l'alternant dépose une preuve, le Passeport prévient son tuteur, les référents de sa formation et la responsable pédagogique, selon leurs préférences ; la responsable voit de toute façon la preuve dans sa file.
- Quand un validateur prend une décision, le Passeport prévient l'alternant (preuve validée, complément demandé ou refus, avec le motif).
- Chaque e-mail est d'abord enregistré dans la base ; s'il n'a pas pu partir, il est renvoyé plus tard, sans rappeler l'API du Portail.
- Chaque utilisateur règle ses e-mails dans Paramètres. L'e-mail « nouvelle preuve à valider » est activé au départ pour les tuteurs et les référents, et désactivé au départ pour la responsable pédagogique, qui peut l'activer.

**Statuts d'une compétence dans une preuve**

| Statut | Signification |
| --- | --- |
| En attente | Déposée ou complétée, aucune décision prise |
| Complément demandé | Le validateur attend une précision ; l'alternant complète et la preuve repasse « En attente » |
| Validée | La compétence est acquise |
| Refusée | Décision définitive pour cette preuve ; l'alternant peut redéposer |

**Après le diplôme** : le passeport est archivé, lisible mais non modifiable. La durée de conservation est fixée plus tard par l'école.

## 5. Parcours

L'alternant dépose, le validateur décide, et la compétence devient acquise dès qu'une preuve est validée.

**Parcours de l'alternant**

1. Il se connecte (connexion commune, faite par le groupe Portail).
2. Il arrive sur son tableau de bord : sa progression, ses projets, leurs compétences ciblées et ses actions à faire.
3. Il choisit un projet, puis une ou plusieurs compétences ciblées de ce projet.
4. Il dépose une preuve : un lien, un type et sa contribution ; ou il revendique un livrable validé du Portail.
5. Tant qu'aucune décision n'est prise, il peut modifier ou retirer sa preuve.
6. Il suit le statut de chaque compétence dans « Mes preuves » ; si un complément est demandé, il complète et renvoie.
7. Après un refus, il peut déposer une nouvelle preuve.
8. Une fois validée, la compétence est acquise dans son passeport.

**Parcours du validateur**

1. Il se connecte et arrive sur son tableau de bord : preuves en attente, compléments demandés, progression de ses alternants.
2. Il ouvre la file des preuves en attente, uniquement pour les alternants qu'il suit, les plus anciennes en premier.
3. Il ouvre une preuve : lien, contribution, projet et compétences visées.
4. Pour chaque compétence, il valide, demande un complément ou refuse, avec un commentaire obligatoire pour les deux derniers cas.
5. Il enregistre ses décisions en une fois ; la preuve sort de sa file.

**Cycle d'une preuve**

*Une compétence n'est acquise qu'après validation (cycle d'une preuve · une décision par compétence)*

```mermaid
stateDiagram-v2
    [*] --> PENDING : dépôt de la preuve
    PENDING --> VALIDATED : le validateur valide
    PENDING --> CHANGES_REQUESTED : complément demandé (commentaire obligatoire)
    PENDING --> REJECTED : refus (commentaire obligatoire)
    CHANGES_REQUESTED --> PENDING : l'alternant complète
    PENDING --> [*] : retrait, tant qu'aucune décision n'a été prise
    VALIDATED --> [*] : la compétence devient acquise
    REJECTED --> [*] : l'alternant peut redéposer
```

Seul le complément renvoie la preuve « En attente » ; après un refus, l'alternant peut déposer une nouvelle preuve.

## 6. Écrans et règles d'affichage

Tous les écrans sont prévus ; les 22 maquettes sont dans Figma, une page par utilisateur : [maquettes Figma](https://www.figma.com/design/XgHa3XLQDeIZK3Wz4MUFPX).

| Utilisateur | Écrans |
| --- | --- |
| Alternante | Tableau de bord · Détail du projet · Déposer une preuve · Revendiquer un livrable · Compléter une preuve · Mes preuves · Mon passeport · Paramètres |
| Responsable pédagogique | Tableau de bord · Preuves à valider · Mes alternants · Passeport d'un alternant (lecture seule) · Historique des validations |
| Tuteur entreprise | Tableau de bord · Preuves à valider · Mes alternants · Passeport de l'alternant (lecture seule) · Historique des validations |

**Règles d'affichage**

- Un menu par rôle : l'alternant ne voit pas la validation ; le validateur ne voit pas « Mon passeport » ni « Mes preuves ».
- Dans « Mes preuves », un statut par compétence ; le motif s'affiche sous la compétence concernée.
- Une preuve en attente propose « Modifier » et « Retirer » ; une preuve refusée propose « Redéposer ».
- Au dépôt, les compétences déjà acquises sont grisées et non cochables.
- Le message « Après l'envoi » précisera, dans une version ultérieure, que la preuve d'un projet confidentiel va uniquement au tuteur entreprise.
- Les badges de statut ont une couleur et une icône par statut (voir la charte graphique).
- Le « changement d'utilisateur » des maquettes sert uniquement à la démo : dans l'application, c'est la connexion qui donne le rôle.

## 7. Modèle de données

Le Passeport gère 6 objets ; il lit les autres par les API du Portail et du Référentiel, jamais dans leurs tables.

| Objet | Propriétaire | Champs principaux |
| --- | --- | --- |
| Utilisateur | Portail | id, nom, prénom, e-mail, rôle(s), formation (pour un alternant), actif |
| Formation (promo) | Portail | code (M2I, MAALSI), libellé |
| Suivi | Portail (lu par API) | lien tuteur → alternants (un seul tuteur actif par alternant) ; les référents sont reconnus par leur rôle |
| Projet | Portail (lu par API) | id, titre, formation, statut, confidentiel |
| Participation | Portail (lu par API) | alternant, projet, rôle dans le projet |
| Livrable | Portail (lu par API) | id, projet, titre, lien, statut, contributeurs |
| Compétence | Référentiel (lu par API) | code (stable, par exemple SPRING\_BOOT), nom, type, catégorie, statut (DRAFT, ACTIVE, DEPRECATED) |
| Objectif | Passeport | alternant, projet, compétence, statut (ciblée, travaillée, validée) |
| Preuve | Passeport | id, alternant, projet, livrable (facultatif), type, lien, contribution, date de dépôt |
| Preuve-Compétence | Passeport | preuve, compétence, statut, validateur, nom du validateur, commentaire, date de décision, version |
| Historique | Passeport | objet, action (création, modification, retrait, décision), auteur, date, ancien et nouveau statut, motif |
| Préférence de notification | Passeport | utilisateur, type d'e-mail, activé |
| E-mail à envoyer | Passeport | destinataire, sujet, texte, statut (à envoyer, envoyé, en échec), nombre d'essais, dates |

**Règles techniques**

- Statuts de Preuve-Compétence : PENDING, CHANGES\_REQUESTED, VALIDATED, REJECTED (affichés « En attente », « Complément demandé », « Validée », « Refusée »).
- Le champ « version » de Preuve-Compétence garantit que la première décision enregistrée l'emporte.
- Le nom du validateur est copié au moment de la décision, pour rester lisible après son départ.
- Le statut d'un Objectif est recalculé dans la même transaction que chaque décision.
- L'historique est en ajout seul : aucune modification ni suppression.
- Les identifiants des données des autres groupes sont ceux du groupe propriétaire, avec des types compatibles dès le développement. Les formations sont identifiées par leur code (M2I, MAALSI). Le dictionnaire de données et le MCD/MLD détaillent chaque table.

## 8. Backlog

Le backlog est suivi dans Jira, espace Passeport Digital Project ([ouvrir dans Jira](https://olfa-laarif.atlassian.net/browse/PDP)) : 23 stories et 9 tâches techniques, réparties en 10 epics et 6 sprints. Chaque story contient ses critères d'acceptation.

## 9. Architecture, déploiement et sécurité

L'application est développée et déployée sur nos propres postes, avec nos moyens de déploiement .

*L'application tourne sur nos postes, avec Docker (architecture du Passeport · déploiement sur nos postes)*

```mermaid
flowchart LR
    nav[Navigateur] --> front["Front Angular<br/>port 4201"]
    front -->|"appels HTTP avec le jeton"| back["Back-end Spring Boot<br/>port 8080"]
    back --> db[("PostgreSQL<br/>6 tables du Passeport")]
    back -->|"jeton de l'utilisateur"| auth["bsf-auth<br/>connexion, profils, tuteurs, référents"]
    back -->|"jeton de l'utilisateur"| portail["API du Portail<br/>projets, équipe, compétences ciblées, livrables"]
    back --> ref["API du Référentiel<br/>compétences par code"]
    nav -.->|"connexion OIDC (PKCE)"| auth
```

| Brique | Choix |
| --- | --- |
| Interface web | Angular |
| Back-end | Java Spring Boot (contrôleurs, services, accès aux données) |
| Base de données | PostgreSQL, base propre au Passeport (6 tables), créées par migrations versionnées |
| Connexion | Connexion commune OIDC du Portail (bsf-auth) : jeton JWT signé en RS256, vérifié par le Passeport |
| Données des autres groupes | Lues par les API du Portail et du Référentiel, jamais dans leurs tables |
| Preuves | Des liens (GitHub, Drive…), aucun fichier stocké |
| Déploiement | Sur les postes de l'équipe, avec Docker : une commande lance le front, le back et la base |
| Code source | Un dépôt Git privé, branches main, develop et feature, relecture avant fusion |

**Base de données**

- Chaque application a sa propre base : le Portail en a deux (connexion et Portail), le Passeport une seule, avec ses 6 tables.
- Le Passeport stocke les identifiants des utilisateurs, projets, livrables et compétences (UUID), sans clé étrangère vers les autres applications ; son code les vérifie par les API.
- Les échanges passent par des contrats d'API écrits, publiés dans le dépôt commun bsf-contracts (UUID v4, dates ISO 8601 en UTC, versions /v1/).
- Pendant le développement, les API des autres groupes sont simulées à partir de leurs contrats OpenAPI (serveur bouchon, par exemple Prism dans Docker).
- Une intégration des trois applications est prévue avant le prototype du 8 février.

**Connexion**

- Connexion commune OIDC, gérée par le service d'authentification du Portail (bsf-auth) ; la page de connexion, commune aux trois produits, porte la charte du Portail.
- Jeton JWT signé en RS256, clé publique sur /.well-known/jwks.json. Champs : sub (UUID de l'utilisateur, jamais réaffecté), email, roles (une liste).
- Le Passeport tourne sur le port 4201 en développement (Portail 4200, Référentiel 4202) ; son adresse de retour est http://localhost:4201/callback.
- Le Passeport vérifie la signature, l'émetteur et l'expiration du jeton avec la clé publique, mais pas l'audience (règle commune du contrat de bsf-auth) ; il ne gère ni compte ni mot de passe. Le jeton d'accès n'est jamais transmis dans une adresse web.
- Flux authorization code avec PKCE, client public passeport-dev, sans secret ; /oauth2/authorize s'ouvre par une navigation du navigateur, jamais par un appel AJAX.
- Le jeton d'accès dure 30 minutes et la session de bsf-auth 8 heures, sans jeton de renouvellement : à l'expiration ou sur une erreur 401, le Passeport relance la connexion en gardant la saisie en cours ; tant que la session de bsf-auth est ouverte, aucun mot de passe n'est redemandé.
- Déconnexion (ADR-003) : les jetons sont effacés, puis l'utilisateur est envoyé sur /connect/logout avec son id_token (id_token_hint) et revient sur http://localhost:4201/ ; la session commune au Portail et au Passeport est fermée.
- Référence : contrat de bsf-auth dans le dépôt bsf-contracts : https://github.com/AsKing07/bsf-contracts/tree/main/auth
- En développement, un générateur de jetons de test peut remplacer la connexion ; il est désactivé en production.

**API du Référentiel**

- Le Passeport désigne chaque compétence par son code (par exemple SPRING\_BOOT), stable et identique dans tous les environnements, jamais par son id technique.
- Il ne stocke ni le nom ni la description : il les relit dans l'API, en gardant le référentiel en cache (moins de 100 compétences, chargées en une requête, gardées 5 à 15 minutes).
- L'échelle de niveaux de 1 à 4 du Référentiel n'est pas utilisée : le Passeport garde deux états, ciblée et acquise.
- L'API est appelée depuis le back-end, jamais directement depuis le navigateur.
- Elle est hébergée sur une offre gratuite qui se met en veille après 15 minutes sans appel ; le réveil prend 30 à 60 secondes. Le Passeport attend jusqu'à 60 secondes, et l'API est réveillée avant chaque démo.

**Règles de déploiement**

- Configuration par variables d'environnement : aucune adresse ni aucun mot de passe dans le code.
- Toute l'équipe utilise les mêmes versions, grâce aux conteneurs Docker.
- L'intégration continue (build et tests automatiques) est prévue dans le backlog (PDP-21).

**Sécurité**

- Droits vérifiés côté serveur pour chaque rôle (Spring Security).
- Connexions et décisions journalisées.
- Si l'entreprise transmet des règles de sécurité, elles sont appliquées (PDP-147).

## 10. Charte graphique

La charte est créée par notre groupe  ; elle est appliquée dans les maquettes Figma.

| Élément | Choix |
| --- | --- |
| Logo horizontal | Menu latéral (230 × 77 px, aligné à gauche), page de connexion, export PDF |
| Icône du passeport seule | Favicon uniquement |
| Couleur principale | Vert sapin #063B3B : boutons, titres, menu actif |
| Couleur d'accent | Vert émeraude doux #2E9E5B : barres de progression et petits détails, jamais sous du texte blanc ; le bouton « Valider » choisi utilise un vert plus foncé, #1F7A47, pour que son texte blanc reste lisible. Le logo garde ses verts d'origine |
| Couleur secondaire | Ocre #B4581A (texte en #9A4A14) sur fond #FCEFE3 : éléments « à faire » et compléments demandés |
| Fonds et bordures | Fond de page #F2F7F5, cartes blanches, bordures #E3E8E6 |
| Typographie | Inter ; texte 16 px, libellés 14 px minimum, titres de page 32 px, titres de section 22 px |

**Badges de statut** (fond clair, texte foncé, icône)

| Statut | Fond | Texte |
| --- | --- | --- |
| Acquise, Validée | #E6F4EC | #1F7A47 |
| Travaillée, Complément demandé | #FCEFE3 | #9A4A14 |
| Ciblée | #EDF1F4 | #45556A |
| En attente | #EEF0F2 | #5B6470 |
| Refusée, Confidentiel | #FCE8E8 | #A32020 |

## 11. Dépendances avec les autres groupes

Le Passeport attend des données du Portail et du Référentiel ; il développe avec des mocks tant que leurs API ne sont pas prêtes.

| Groupe | Ce que le Passeport attend |
| --- | --- |
| Portail | Connexion commune OIDC : jeton avec sub, email et roles |
| Portail | Utilisateurs : id, nom, prénom, e-mail, actif, formation (code M2I ou MAALSI) |
| Portail | Lien tuteur → alternants (GET /api/v1/users/{tutorId}/apprentices) |
| Portail | Alternants d'une formation et tuteur d'un alternant (prévus au contrat), avec le profil : identifiant, nom, prénom, e-mail, et pour un alternant sa formation et sa promotion ; référents et responsable pédagogique d'une formation, avec leurs rôles, accessibles à un alternant de cette formation (GET /api/v1/programs/{programCode}/referents, prévu au contrat) |
| Portail | Projets : id, titre, besoin (problem), objectifs (objectives), formation, statut, dates de début et de fin réelles (startDate, endDate, facultatives) ; champ confidentiel plus tard |
| Portail | Participants de chaque projet et leur rôle |
| Portail | Compétences ciblées par projet (skillRefId, le code de la compétence) et précision sur la preuve attendue (proofDetails) |
| Portail | Livrables validés : id, projectId, title, url, status, validatedAt, versionNumber, contributors (membres actifs à la date de dépôt) ; jamais supprimés |
| Référentiel | Compétences : code, nom, type, catégorie, statut ; une compétence DEPRECATED reste lisible par son code ; spécification OpenAPI publiée par l'API elle-même |

**Décisions communes aux trois groupes** : une base par application ; échanges uniquement par API, selon des contrats publiés dans le dépôt bsf-contracts (UUID v4, dates ISO 8601 en UTC, versions /v1/) ; connexion commune OIDC gérée par le Portail ; utilisateurs, formations et liens tuteur-alternant gérés par le Portail ; identifiants créés par le propriétaire de chaque donnée ; formations identifiées par leur code ; un port par produit en développement (Portail 4200, Passeport 4201, Référentiel 4202) ; back-end Java Spring Boot et front Angular ; chaque produit garde sa charte graphique.

## 12. Points encore ouverts

Trois points restent à trancher ; aucun ne bloque le sprint 1.

| Point | Proposition | Avec qui |
| --- | --- | --- |
| Projet confidentiel | Reporté à une version ultérieure ; champ confidential réservé dans le contrat du Portail, pas encore renvoyé (absent = false) | Portail, responsable |
| Adresse de retour en production | À fixer quand l'hébergement sera connu | Portail |
| Durée de conservation des passeports et de l'historique | Fixée par l'école (RGPD) | Responsable |
