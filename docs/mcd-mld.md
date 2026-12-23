# Passeport Digital – MCD, MLD et dictionnaire de données

## 1. Conventions

Le MCD décrit les données des trois applications ; la base du Passeport ne contient que ses 6 tables, et le reste est lu par les API du Portail et du Référentiel.

| Sujet | Convention |
| --- | --- |
| Base de données | PostgreSQL. Chaque application a sa propre base. Celle du Passeport ne contient que ses 6 tables (GOAL, PROOF, PROOF\_SKILL, HISTORY, NOTIFICATION\_PREFERENCE, EMAIL\_OUTBOX) ; les données du Portail et du Référentiel sont lues par leurs API |
| Références externes | Un utilisateur, un projet, un livrable ou une compétence est désigné par l'identifiant de son propriétaire, stocké sans clé étrangère ; le code du Passeport le vérifie par l'API |
| Contrats d'API | Publiés dans le dépôt commun bsf-contracts : UUID v4, dates ISO 8601 en UTC, versions /v1/ |
| Noms | En anglais : tables en MAJUSCULES, champs en snake\_case (PROOF\_SKILL, submitted\_at). Le MCD garde les noms conceptuels en français |
| Identifiants | UUID v4 ; les formations sont identifiées par leur code (M2I, MAALSI) ; les compétences sont désignées par leur code dans le Référentiel (par exemple SPRING\_BOOT), stable et identique dans tous les environnements |
| Dates | TIMESTAMPTZ, stockées en UTC, affichées en heure de Paris |
| Listes de valeurs | Texte en MAJUSCULES avec une contrainte CHECK ; les libellés affichés sont en section 6 |
| Textes longs | TEXT ; données structurées en JSONB |
| Liens | VARCHAR(2048), commençant par http:// ou https:// |
| Suppression | Aucune suppression des décisions ni de l'historique. Seule une preuve sans aucune décision peut être retirée, et le retrait est tracé dans HISTORY |

**Légende des colonnes du dictionnaire** : O = obligatoire, F = facultatif, C = obligatoire sous condition ; PK = clé primaire, FK = clé étrangère, UQ = valeur unique.

## 2. Règles de gestion

Les cardinalités du MCD découlent de ces 17 règles.

| N° | Règle de gestion |
| --- | --- |
| RG01 | Un utilisateur possède un ou plusieurs rôles (liste roles du jeton de connexion). |
| RG02 | Un alternant est inscrit dans une seule formation ; un validateur n'est inscrit dans aucune. |
| RG03 | Un tuteur suit zéro, un ou plusieurs alternants ; un alternant a un seul tuteur actif. |
| RG04 | Un référent valide pour sa formation, d'après son rôle (REFERENT\_M2I ou REFERENT\_MAALSI) ; la responsable pédagogique valide pour les deux formations. Ce droit vient du rôle, pas d'un lien de suivi. |
| RG05 | Un projet relève d'une seule formation. |
| RG06 | Une compétence est désignée par son code, qui ne change jamais ; une compétence retirée (DEPRECATED) reste lisible. |
| RG07 | Un alternant participe à zéro, un ou plusieurs projets, avec un rôle ; un projet a zéro, un ou plusieurs participants. |
| RG08 | Un projet cible zéro, une ou plusieurs compétences, avec une précision facultative sur la preuve attendue ; une compétence est ciblée par zéro, un ou plusieurs projets. |
| RG09 | Un livrable est contenu dans un seul projet. |
| RG10 | Les contributeurs d'un livrable sont les membres actifs du projet au moment du dépôt. |
| RG11 | Un objectif est assigné à un seul alternant, porte sur une seule compétence et découle d'un seul projet. |
| RG12 | Une preuve est déposée par un seul alternant et illustre un seul projet. |
| RG13 | Une preuve provient d'au plus un livrable ; un livrable peut être revendiqué une fois par chacun de ses contributeurs. |
| RG14 | Une preuve couvre une ou plusieurs compétences, chacune au moyen d'une ligne Preuve-Compétence. |
| RG15 | Une ligne Preuve-Compétence porte sur une seule compétence et est décidée par au plus un validateur. |
| RG16 | Une entrée d'historique a au plus un auteur ; sans auteur, c'est une action du système. |
| RG17 | Un utilisateur a zéro ou plusieurs préférences de notification, une par type d'e-mail. |

## 3. MCD (modèle conceptuel)

Le MCD compte 12 entités : 7 appartiennent au Portail ou au Référentiel, 5 au Passeport, et 19 associations les relient.

*La partie commune relie utilisateurs, projets et compétences (MCD, vue 1 · partie commune (Portail, Référentiel))*

```mermaid
erDiagram
    UTILISATEUR }|--o{ ROLE : "posséder"
    UTILISATEUR }o--o| FORMATION : "être inscrit"
    UTILISATEUR ||--o{ SUIVI : "assurer (tuteur)"
    SUIVI }o--|| UTILISATEUR : "suivre (alternant)"
    UTILISATEUR }o--o{ PROJET : "participer (role_projet)"
    PROJET }o--|| FORMATION : "relever de"
    PROJET }o--o{ COMPETENCE : "cibler (proof_details)"
    PROJET ||--o{ LIVRABLE : "contenir"

    UTILISATEUR { uuid id string nom string prenom string email boolean actif }
    ROLE { string code string libelle }
    FORMATION { string code string libelle }
    SUIVI { uuid id date date_debut date date_fin }
    PROJET { uuid id string titre string besoin string objectifs string statut date date_debut date date_fin boolean confidentiel }
    COMPETENCE { string code string libelle string type string categorie string statut }
    LIVRABLE { uuid id string titre string lien string statut datetime date_validation }
```

*Le Passeport ajoute 5 entités autour de la preuve (MCD, vue 2 · entités du Passeport)*

```mermaid
erDiagram
    UTILISATEUR ||--o{ PREUVE : "déposer"
    PREUVE }o--|| PROJET : "illustrer"
    PREUVE }o--o| LIVRABLE : "revendiquer"
    PREUVE ||--|{ PREUVE_COMPETENCE : "couvrir"
    PREUVE_COMPETENCE }o--|| COMPETENCE : "prouver"
    PREUVE_COMPETENCE }o--o| UTILISATEUR : "décider (validateur)"
    OBJECTIF }o--|| UTILISATEUR : "être assigné"
    OBJECTIF }o--|| PROJET : "découler de"
    OBJECTIF }o--|| COMPETENCE : "porter sur"
    HISTORIQUE }o--o| UTILISATEUR : "tracer"
    PREFERENCE_NOTIFICATION }o--|| UTILISATEUR : "paramétrer"

    PREUVE { uuid id string type_preuve string lien string contribution datetime date_depot datetime date_modification }
    PREUVE_COMPETENCE { uuid id string statut string commentaire string nom_validateur datetime date_decision datetime date_maj int version }
    OBJECTIF { uuid id string statut datetime date_creation datetime date_maj }
    HISTORIQUE { uuid id string type_objet uuid id_objet string action string nom_auteur datetime date_action string ancien_statut string nouveau_statut string motif json donnees_avant }
    PREFERENCE_NOTIFICATION { string type_email boolean active }
    UTILISATEUR { uuid id }
    PROJET { uuid id }
    COMPETENCE { string code }
    LIVRABLE { uuid id }
```

Dans la vue 2, les entités de la vue 1 sont rappelées en pointillé, avec leur seul identifiant. Le tableau ci-dessous reprend toutes les associations et leurs cardinalités.

| Association | Entité A (cardinalité) | Entité B (cardinalité) | Propriété | Règle |
| --- | --- | --- | --- | --- |
| POSSÉDER | UTILISATEUR (1,n) | ROLE (0,n) |  | RG01 |
| ÊTRE INSCRIT | UTILISATEUR (0,1) | FORMATION (0,n) |  | RG02 |
| ASSURER | UTILISATEUR (0,n) | SUIVI (1,1) |  | RG03 |
| SUIVRE ALTERNANT | SUIVI (1,1) | UTILISATEUR (0,n) |  | RG03 |
| RELEVER DE | PROJET (1,1) | FORMATION (0,n) |  | RG05 |
| PARTICIPER | UTILISATEUR (0,n) | PROJET (0,n) | role\_projet | RG07 |
| CIBLER | PROJET (0,n) | COMPETENCE (0,n) | proof\_details | RG08 |
| CONTENIR | PROJET (0,n) | LIVRABLE (1,1) |  | RG09 |
| ÊTRE ASSIGNÉ | OBJECTIF (1,1) | UTILISATEUR (0,n) |  | RG11 |
| DÉCOULER DE | OBJECTIF (1,1) | PROJET (0,n) |  | RG11 |
| PORTER SUR | OBJECTIF (1,1) | COMPETENCE (0,n) |  | RG11 |
| DÉPOSER | UTILISATEUR (0,n) | PREUVE (1,1) |  | RG12 |
| ILLUSTRER | PREUVE (1,1) | PROJET (0,n) |  | RG12 |
| REVENDIQUER | PREUVE (0,1) | LIVRABLE (0,n) |  | RG13 |
| COUVRIR | PREUVE (1,n) | PREUVE\_COMPETENCE (1,1) |  | RG14 |
| PROUVER | PREUVE\_COMPETENCE (1,1) | COMPETENCE (0,n) |  | RG15 |
| DÉCIDER | PREUVE\_COMPETENCE (0,1) | UTILISATEUR (0,n) |  | RG15 |
| TRACER | HISTORIQUE (0,1) | UTILISATEUR (0,n) |  | RG16 |
| PARAMÉTRER | PREFERENCE\_NOTIFICATION (1,1) | UTILISATEUR (0,n) |  | RG17 |

Les référents et la responsable pédagogique n'ont pas de lien de suivi : leur droit de valider vient de leur rôle (RG04). Les contributeurs d'un livrable se déduisent de PARTICIPER (RG10).

## 4. MLD (modèle logique)

La base du Passeport contient 6 tables : 5 issues du MCD, et une table technique, EMAIL\_OUTBOX, qui garde les e-mails à envoyer. Les entités du Portail et du Référentiel ne deviennent pas des tables chez nous : elles sont lues par API, et leurs identifiants sont stockés sans clé étrangère.

**Règles de passage**

1. Chaque entité du Passeport devient une table ; son identifiant devient la clé primaire.
2. Une association entre deux entités du Passeport, avec une cardinalité (1,1) ou (0,1) d'un côté, devient une clé étrangère dans la table de ce côté : obligatoire pour (1,1), facultative pour (0,1).
3. Une association vers une entité du Portail ou du Référentiel devient une colonne qui contient son identifiant, sans clé étrangère : obligatoire pour (1,1), facultative pour (0,1).

*Les tables du Passeport pointent vers les données communes (MLD, vue 2 · tables du Passeport)*

```mermaid
erDiagram
    PROOF ||--|{ PROOF_SKILL : "couvre"

    GOAL {
        uuid id PK
        uuid apprentice_id "Portail / bsf-auth"
        uuid project_id "Portail"
        varchar skill_code "Référentiel"
        varchar status "TARGETED, IN_PROGRESS, ACQUIRED"
        timestamptz created_at
        timestamptz updated_at
    }
    PROOF {
        uuid id PK
        uuid apprentice_id "Portail / bsf-auth"
        uuid project_id "Portail"
        uuid deliverable_id "Portail, facultatif"
        varchar proof_type
        varchar url
        text contribution
        timestamptz submitted_at
        timestamptz modified_at "facultatif"
    }
    PROOF_SKILL {
        uuid id PK
        uuid proof_id FK
        varchar skill_code "Référentiel"
        varchar status "PENDING, CHANGES_REQUESTED, VALIDATED, REJECTED"
        uuid validator_id "facultatif"
        varchar validator_name "facultatif"
        text comment "facultatif"
        timestamptz decided_at "facultatif"
        timestamptz updated_at
        int version
    }
    HISTORY {
        uuid id PK
        varchar object_type "PROOF, PROOF_SKILL, GOAL"
        uuid object_id
        varchar action "CREATE, UPDATE, WITHDRAW, STATUS_CHANGE"
        uuid author_id "facultatif"
        varchar author_name
        timestamptz action_at
        varchar old_status "facultatif"
        varchar new_status "facultatif"
        text reason "facultatif"
        jsonb previous_data "facultatif"
    }
    NOTIFICATION_PREFERENCE {
        uuid user_id PK
        varchar email_type PK
        boolean active
    }
    EMAIL_OUTBOX {
        uuid id PK
        varchar recipient_email
        varchar subject
        text body
        varchar email_type
        varchar status "PENDING, SENT, FAILED"
        int attempts
        timestamptz created_at
        timestamptz sent_at "facultatif"
        text last_error "facultatif"
    }
```

**Schéma relationnel** (clé primaire en premier, # = clé étrangère interne, → = identifiant d'une donnée du Portail ou du Référentiel, sans clé étrangère, ? = facultatif)

```
GOAL (id, status, created_at, updated_at, apprentice_id→, project_id→, skill_code→)
PROOF (id, proof_type, url, contribution, submitted_at, modified_at?, apprentice_id→, project_id→, deliverable_id→?)
PROOF_SKILL (id, status, comment?, validator_name?, decided_at?, updated_at, version, #proof_id, skill_code→, validator_id→?)
HISTORY (id, object_type, object_id, action, author_name, action_at, old_status?, new_status?, reason?, previous_data?, author_id→?)
NOTIFICATION_PREFERENCE (user_id→, email_type, active)
EMAIL_OUTBOX (id, recipient_email, subject, body, email_type, status, attempts, created_at, sent_at?, last_error?)
```

**Contraintes d'unicité et de vérification**

| Table | Contrainte |
| --- | --- |
| GOAL | (apprentice\_id, project\_id, skill\_code) unique ; status dans sa liste |
| PROOF | (apprentice\_id, deliverable\_id) unique quand deliverable\_id est renseigné ; url commence par http:// ou https:// |
| PROOF\_SKILL | (proof\_id, skill\_code) unique ; status dans sa liste ; si le statut est VALIDATED, REJECTED ou CHANGES\_REQUESTED, validator\_id, validator\_name et decided\_at sont renseignés ; si le statut est REJECTED ou CHANGES\_REQUESTED, comment est renseigné |
| NOTIFICATION\_PREFERENCE | (user\_id, email\_type) clé primaire ; email\_type dans sa liste. EMAIL\_OUTBOX : status dans sa liste ; attempts ≥ 0 |

**Contraintes vérifiées par le code** (services Spring, couvertes par des tests)

- Les identifiants apprentice\_id, project\_id, deliverable\_id, skill\_code, validator\_id, author\_id et user\_id sont vérifiés par les API du Portail et du Référentiel avant l'enregistrement.
- Une ligne GOAL n'existe que si l'alternant participe au projet et si le projet cible la compétence (données du Portail).
- Une ligne PROOF\_SKILL n'existe que s'il y a une ligne GOAL pour le même alternant, le même projet et la même compétence, et si elle n'est pas déjà validée.
- Le validateur n'est jamais l'auteur de la preuve, et il a le droit de valider pour cet alternant : son tuteur, le référent de sa formation ou la responsable pédagogique.
- La colonne version de PROOF\_SKILL fait échouer une décision enregistrée sur une version dépassée : la première décision l'emporte.

## 5. Dictionnaire de données

Les noms des tables et des champs sont en anglais. La base du Passeport contient 6 tables ; les autres données sont lues par les API du Portail et du Référentiel.

### 5.1 Données lues par API

| Donnée | Source | Champs utilisés par le Passeport |
| --- | --- | --- |
| Utilisateur | Jeton de connexion et API du Portail | id (sub du jeton, UUID jamais réaffecté), lastName, firstName, email, active, programCode (M2I ou MAALSI), cohort (promotion), roles |
| Tuteur et alternants | API du Portail (GET /api/v1/users/{tutorId}/apprentices) | Alternants d'un tuteur ; un seul tuteur actif par alternant |
| Alternants d'une formation, tuteur d'un alternant, référents d'une formation | API du Portail (les deux premiers prévus au contrat, les référents demandés) | Profil : identifiant, nom, prénom, e-mail, et pour un alternant sa formation et sa promotion. Sert aux référents et aux notifications |
| Projet | API du Portail | id, title, problem (le besoin), objectives (affiché sous le titre), programCode, status, startDate et endDate (dates réelles, facultatives) ; confidential réservé, pas encore renvoyé (absent = false) |
| Participation | API du Portail | Membres d'un projet et leur rôle |
| Compétences ciblées | API du Portail | skillRefId (code de la compétence dans le Référentiel) et proofDetails (précision facultative sur la preuve attendue) |
| Livrable | API du Portail | id, project, title, url, status, validated\_at ; contributeurs = membres actifs du projet au moment du dépôt ; jamais supprimé |
| Compétence | API du Référentiel | code (stable, par exemple SPRING\_BOOT), name, type, category, status (DRAFT, ACTIVE, DEPRECATED) ; une compétence DEPRECATED reste lisible par son code ; l'échelle de niveaux de 1 à 4 n'est pas utilisée |

### 5.2 Tables du Passeport

**GOAL** — où en est un alternant sur une compétence ciblée par un projet (entité OBJECTIF du MCD).

| Champ | Type | O/F | Contraintes | Description |
| --- | --- | --- | --- | --- |
| id | UUID | O | PK | Identifiant de l'objectif |
| apprentice\_id | UUID | O | UUID du Portail | Alternant |
| project\_id | UUID | O | UUID du Portail | Projet qui cible la compétence |
| skill\_code | VARCHAR(64) | O | Code du Référentiel | Compétence ciblée |
| status | VARCHAR(20) | O | TARGETED, IN\_PROGRESS, ACQUIRED ; défaut TARGETED | Recalculé dans la même transaction que chaque changement de PROOF\_SKILL |
| created\_at | TIMESTAMPTZ | O |  | Date de ciblage |
| updated\_at | TIMESTAMPTZ | O |  | Dernier changement de statut |

Calcul du statut : ACQUIRED dès qu'une ligne PROOF\_SKILL est validée (il ne revient jamais en arrière) ; IN\_PROGRESS si une ligne est PENDING ou CHANGES\_REQUESTED ; TARGETED sinon, y compris après un refus ou un retrait. Le niveau affiché vaut « acquis » si le statut est ACQUIRED, « ciblé » sinon.

**PROOF** — lien déposé par l'alternant pour un projet (entité PREUVE du MCD).

| Champ | Type | O/F | Contraintes | Description |
| --- | --- | --- | --- | --- |
| id | UUID | O | PK | Identifiant de la preuve |
| apprentice\_id | UUID | O | UUID du Portail | Auteur, qui ne peut jamais la valider |
| project\_id | UUID | O | UUID du Portail | Projet de rattachement |
| deliverable\_id | UUID | F | UUID du Portail | Renseigné si la preuve vient d'un livrable revendiqué |
| proof\_type | VARCHAR(20) | O | Liste proof\_type | Type choisi par l'alternant |
| url | VARCHAR(2048) | O | http(s) | Lien vers la preuve ; aucun fichier stocké |
| contribution | TEXT | O | Non vide | Description de sa contribution |
| submitted\_at | TIMESTAMPTZ | O |  | Date du premier dépôt |
| modified\_at | TIMESTAMPTZ | F |  | Dernière modification ou dernier complément ; la version précédente est gardée dans HISTORY |

Une preuve couvre au moins une compétence. Tant qu'aucune de ses lignes PROOF\_SKILL n'a de décision, l'alternant peut la modifier ou la retirer : la preuve et ses lignes sont alors supprimées, et le retrait est tracé dans HISTORY. Après une décision, elle n'est plus jamais supprimée.

**PROOF\_SKILL** — la décision, compétence par compétence (entité PREUVE\_COMPETENCE du MCD).

| Champ | Type | O/F | Contraintes | Description |
| --- | --- | --- | --- | --- |
| id | UUID | O | PK | Identifiant de la ligne |
| proof\_id | UUID | O | FK PROOF | Preuve |
| skill\_code | VARCHAR(64) | O | Code du Référentiel | Compétence visée |
| status | VARCHAR(25) | O | Liste proof\_skill.status ; défaut PENDING | Statut de la compétence dans cette preuve |
| validator\_id | UUID | C | UUID du Portail | Obligatoire dès qu'une décision est prise |
| validator\_name | VARCHAR(201) | C |  | Nom copié au moment de la décision, lisible même après le départ de la personne |
| comment | TEXT | C | Non vide si renseigné | Obligatoire pour un refus ou un complément demandé (c'est le motif) ; facultatif pour une validation |
| decided\_at | TIMESTAMPTZ | C |  | Date de la dernière décision, affichée dans le passeport |
| updated\_at | TIMESTAMPTZ | O |  | Dernier changement de la ligne |
| version | INTEGER | O | Défaut 0 | Incrémentée à chaque changement ; garantit que la première décision enregistrée l'emporte |

**HISTORY** — trace de chaque changement, en ajout seul (entité HISTORIQUE du MCD).

| Champ | Type | O/F | Contraintes | Description |
| --- | --- | --- | --- | --- |
| id | UUID | O | PK | Identifiant de l'entrée |
| object\_type | VARCHAR(30) | O | Liste object\_type | Objet concerné |
| object\_id | UUID | O |  | Identifiant de l'objet (sans clé étrangère, car il vise plusieurs tables) |
| action | VARCHAR(30) | O | Liste action | Création, modification, retrait ou changement de statut |
| author\_id | UUID | F | UUID du Portail | Auteur ; vide pour une action du système |
| author\_name | VARCHAR(201) | O |  | Nom copié au moment de l'action, ou « Système » |
| action\_at | TIMESTAMPTZ | O |  | Date et heure de l'action |
| old\_status | VARCHAR(25) | F |  | Statut avant l'action |
| new\_status | VARCHAR(25) | F |  | Statut après l'action |
| reason | TEXT | F |  | Commentaire ou motif de la décision |
| previous\_data | JSONB | F |  | Contenu de la preuve avant une modification, un complément ou un retrait |

**NOTIFICATION\_PREFERENCE** — choix des e-mails reçus par chaque utilisateur (entité PREFERENCE\_NOTIFICATION du MCD).

| Champ | Type | O/F | Contraintes | Description |
| --- | --- | --- | --- | --- |
| user\_id | UUID | O | PK, UUID du Portail | Utilisateur |
| email\_type | VARCHAR(30) | O | PK, liste email\_type | Type d'e-mail |
| active | BOOLEAN | O | Défaut true | false : l'utilisateur ne reçoit plus cet e-mail |

**EMAIL\_OUTBOX** — e-mails à envoyer (table technique, hors MCD). Chaque e-mail est enregistré au moment du dépôt ou de la décision, puis envoyé ; en cas d'échec, il est renvoyé plus tard sans rappeler l'API du Portail.

| Champ | Type | O/F | Contraintes | Description |
| --- | --- | --- | --- | --- |
| id | UUID | O | PK | Identifiant de l'e-mail |
| recipient\_email | VARCHAR(255) | O | Format e-mail | Adresse du destinataire, lue dans l'API du Portail au moment de l'événement |
| subject | VARCHAR(255) | O |  | Sujet de l'e-mail |
| body | TEXT | O |  | Texte de l'e-mail |
| email\_type | VARCHAR(30) | O | Liste email\_type | Type d'e-mail (preuve validée, nouvelle preuve…) |
| status | VARCHAR(20) | O | PENDING, SENT, FAILED ; défaut PENDING | État de l'envoi |
| attempts | INTEGER | O | Défaut 0 | Nombre d'essais d'envoi |
| created\_at | TIMESTAMPTZ | O |  | Date de création |
| sent\_at | TIMESTAMPTZ | F |  | Date d'envoi réussi |
| last\_error | TEXT | F |  | Dernière erreur rencontrée |

## 6. Énumérations

Chaque liste est stockée en texte en majuscules avec une contrainte CHECK ; le libellé affiché est celui des écrans.

| Liste | Code stocké | Libellé affiché |
| --- | --- | --- |
| programCode (code de formation) | M2I, MAALSI | M2i – Lead Dev, MAALSI – DevOps |
| roles (jeton de connexion) | Accès au Passeport : ALTERNANT, TUTEUR, REFERENT\_M2I, REFERENT\_MAALSI, RESPONSABLE\_PEDAGOGIQUE ; sans accès : ADMINISTRATEUR, PORTEUR, EXPERT | Alternant, Tuteur, Référent M2i, Référent MAALSI, Responsable pédagogique |
| skill.status (Référentiel) | DRAFT, ACTIVE, DEPRECATED | Brouillon, Active, Retirée (« Compétence archivée » dans le passeport) |
| goal.status | TARGETED, IN\_PROGRESS, ACQUIRED | Ciblée, Travaillée, Acquise |
| proof.proof\_type | CODE, DOCUMENT, VIDEO, CODE\_REVIEW, PRESENTATION, OTHER | Code, Document, Vidéo, Revue de code, Soutenance, Autre |
| proof\_skill.status | PENDING, CHANGES\_REQUESTED, VALIDATED, REJECTED | En attente, Complément demandé, Validée, Refusée |
| history.object\_type | PROOF, PROOF\_SKILL, GOAL | — |
| history.action | CREATE, UPDATE, WITHDRAW, STATUS\_CHANGE | Création, Modification, Retrait, Changement de statut |
| notification\_preference.email\_type | PROOF\_VALIDATED, CHANGES\_REQUESTED, PROOF\_REJECTED, NEW\_PROOF | Preuve validée, Complément demandé, Preuve refusée, Nouvelle preuve à valider |
| email\_outbox.status | PENDING, SENT, FAILED | À envoyer, Envoyé, En échec |
| Statuts de projet et de livrable | Projet : CADRE, EQUIPE\_AFFECTEE, EN\_COURS, TERMINE, CAPITALISE, ABANDONNE ; livrable : DEPOSE, VALIDE, REFUSE (seul VALIDE est lu par le Passeport) | Fournis par le Portail ; seuls les livrables validés sont à revendiquer |

## 7. Points à confirmer

Trois points restent à valider avec les autres groupes ou la responsable.

| Point | Proposition | Avec qui |
| --- | --- | --- |
| Échelle de niveaux de 1 à 4 du Référentiel | Non utilisée par le Passeport, qui garde deux états (ciblée, acquise) ; à signaler au Référentiel | Référentiel |
| Référents d'une formation | À ajouter au contrat d'API, accessible à un alternant de cette formation (pour les notifications) | Portail |
| Durée de conservation des preuves et de l'historique | Fixée par l'école (RGPD) | Responsable |

### Données à demander au Portail

Voici les données dont le Passeport a besoin et que le Portail doit lui fournir, par la connexion ou par son API.

| Donnée | Champs attendus | Utilisée pour |
| --- | --- | --- |
| Jeton de connexion | sub (UUID de l'utilisateur), email, roles (liste) | Savoir qui est connecté et quels écrans lui montrer |
| Utilisateur | id, lastName, firstName, email, active, programCode (M2I ou MAALSI), cohort | Afficher les noms, retrouver la formation d'un alternant |
| Tuteur et alternants | Alternants d'un tuteur (GET /api/v1/users/{tutorId}/apprentices) ; alternants d'une formation et tuteur d'un alternant (prévus) ; référents d'une formation (à ajouter) | Filtrer les preuves à valider et les passeports visibles ; prévenir le tuteur et les référents d'un nouveau dépôt |
| Projet | id, title, problem, objectives, programCode, status, startDate, endDate ; confidential plus tard (facultatif) | Tableau de bord, détail du projet |
| Participation | Membres d'un projet et leur rôle | Savoir sur quels projets un alternant peut déposer |
| Compétences ciblées | skillRefId (code de la compétence, par exemple SPRING\_BOOT) et proofDetails, pour chaque projet | Proposer les bonnes compétences au dépôt et afficher la preuve attendue |
| Livrable | id, project\_id, title, url, status, validated\_at | Revendiquer un livrable validé comme preuve |
| Contributeurs d'un livrable | Membres actifs du projet au moment du dépôt (pas de liste à part) | Proposer le livrable aux bons alternants |
| Statuts de livrable | Déposé, Validé, Refusé | Ne proposer que les livrables validés |

Le Portail ne supprime jamais un livrable : il reste toujours lisible.
