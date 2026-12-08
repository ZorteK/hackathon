---
title: "Socle technique — Garage vélo en gare"
template: arch-spine
status: draft
created: "2026-12-08"
updated: "2026-12-08"
mode: freeform
sources:
  - ../initiative-garage-velo.md
  - ../prd-garage-velo/prd-garage-velo.md
  - ../prd-garage-velo/cas-usage-detailles.md
  - ../../../pom.xml
  - ../../../src/main/java/com/sncf/box/garagevelo/GarageService.java
  - ../../../src/main/java/com/sncf/box/garagevelo/GarageController.java
  - ../../../src/main/resources/static/app.js
  - ../../../src/test/java/com/sncf/box/garagevelo/GarageServiceTest.java
---

# Socle technique — Garage vélo en gare

## Table of Contents
- [Context and inherited invariants](#context-and-inherited-invariants)
- [Coupling radar](#coupling-radar)
- [Design paradigm and boundaries](#design-paradigm-and-boundaries)
- [Invariants and decisions](#invariants-and-decisions)
- [Consistency conventions](#consistency-conventions)
- [Stack](#stack)
- [Structural seed and operations](#structural-seed-and-operations)
- [Contract index](#contract-index)
- [Capability map](#capability-map)
- [Explicitly deferred decisions](#explicitly-deferred-decisions)
- [Open questions](#open-questions)

## Context and inherited invariants

**Portée retenue :** socle technique pour une démo de hackathon seulement. Ce document s’appuie sur l’[initiative](../initiative-garage-velo.md), le [PRD produit](../prd-garage-velo/prd-garage-velo.md), les [cas d’usage détaillés](../prd-garage-velo/cas-usage-detailles.md) et le code Spring Boot existant.

Le socle doit préserver les invariants de réservation et libération définis par le PRD. Les règles de prix, de vérification du billet SNCF et de paiement restent ouvertes; aucune architecture future ne doit les présenter comme déjà implémentées.

**Persistance confirmée :** l’état des réservations doit survivre au redémarrage grâce à une base embarquée locale.

## Coupling radar

Les deux capacités partagent les mêmes notions de gare, place et réservation. E01 possède leur disponibilité et leur cycle de vie. E02, encore différé, consommera la réservation et la période pour calculer un prix; il ne doit pas introduire un deuxième propriétaire de réservation.

La démo n’a ni authentification réelle, ni fournisseur de gare, ni billetterie, ni paiement. Aucun appel réseau externe ni événement asynchrone n’est nécessaire au socle local. Toute future intégration reste dans l’application tant qu’une décision d’epic ne justifie pas une frontière distincte.

## Design paradigm and boundaries

**Paradigme : monolithe modulaire.** Un seul processus Spring Boot sert les fichiers web statiques et l’API REST. Le navigateur communique avec l’API sur la même origine. Le déploiement reste un JAR exécuté sur l’ordinateur du démonstrateur.

```mermaid
flowchart LR
    Browser[Navigateur : HTML / CSS / JavaScript] -->|HTTP même origine| Api[Contrôleurs REST]
    Api --> App[Services applicatifs et règles de réservation]
    App --> Repo[Port de persistance]
    Repo --> Db[(H2 fichier local)]
    App --> Catalog[Catalogue fictif des gares]
```

Le navigateur ne lit jamais la base directement. Les contrôleurs traduisent HTTP; les services applicatifs appliquent les règles; un composant de persistance lit et écrit les réservations. Le catalogue des gares reste une donnée de démonstration en configuration tant qu’aucune source réelle n’est choisie.

**Frontière de sécurité :** l’application écoute uniquement sur l’interface locale. Cette démo n’accepte que des données fictives. Elle ne contient pas d’authentification, d’identifiants clients, de vrais billets, de secrets de paiement ou de données personnelles.

Le lancement doit configurer l’adresse d’écoute sur `127.0.0.1`; le comportement par défaut du serveur n’est pas considéré comme une garantie de confinement.

## AI and probabilistic boundaries
<!-- settled out: Le produit décrit n’utilise aucun composant IA ou probabiliste. -->

## Invariants and decisions

### AD-1 — Garder un seul processus applicatif [ADOPTED]
- **Binds:** E01, E02
- **Prevents:** Déploiements séparés de l’interface, de l’API ou des règles métier pour la démo.
- **Rule:** Le serveur Spring Boot sert l’interface statique et l’API REST dans un seul processus.
- **Why:** Le code existant utilise déjà ce modèle et la démo tourne sur un ordinateur.

### AD-2 — Persister les réservations dans H2 fichier [ADOPTED]
- **Binds:** E01, E02
- **Prevents:** Perte des réservations au redémarrage et apparition d’une base distante à administrer.
- **Rule:** Le service de réservation lit et écrit les réservations dans une base H2 locale persistante.
- **Why:** Le propriétaire a choisi une base embarquée locale et retenu H2.

### AD-3 — Garder la réservation atomique
- **Binds:** E01
- **Prevents:** Double attribution de la dernière place et perte de mise à jour lors d’une libération.
- **Rule:** Le service sérialise chaque mutation dans une transaction; une contrainte SQL interdit deux réservations actives pour la même place, gare et date.
- **Why:** La réservation existante protège la concurrence dans un processus; la persistance doit préserver cette garantie.

### AD-4 — Ne pas intégrer les services futurs sans règles approuvées
- **Binds:** E02
- **Prevents:** Règles de prix, de billet ou de paiement inventées dans le socle technique.
- **Rule:** Le socle ne contacte aucun service de billetterie ni prestataire de paiement tant que leurs contrats et règles ne sont pas définis.
- **Why:** Ces décisions restent ouvertes dans le [PRD](../prd-garage-velo/prd-garage-velo.md#deferred-decisions-and-risks).

**Vérification des objectifs :** le PRD propose des bandes OKR non encore approuvées. AD-1 à AD-4 préservent les invariants de réservation; les objectifs de mesure et de prix exigent encore validation et instrumentation.

## Consistency conventions

| Préoccupation | Convention |
|---|---|
| Identifiants de réservation | UUID, conforme au modèle existant |
| Dates du MVP | Date ISO `YYYY-MM-DD`, sans heure, conforme à l’API existante |
| Erreurs API | Réponse JSON avec un champ `message`, conforme au gestionnaire existant |
| Contrat HTTP | API REST sous `/api`; mêmes origines pour la page et l’API |
| Mutations de réservation | Passent par le service applicatif; aucune mutation depuis le navigateur vers la base |
| Persistance | Le dépôt de réservations masque H2 aux contrôleurs |
| Configuration locale | Chemin H2 configurable; base locale sous `data/` exclue du dépôt Git |
| Journaux | Erreurs techniques sans billet, données personnelles ni secrets; démo à données fictives |
| Concurrence | Transaction sur la mutation et unicité d’une place par gare/date; une seule instance locale |
| Nommage | Conserver les noms métier actuels `GarageStation`, `GarageReservation`, `GarageAvailability` jusqu’à un refactor justifié |

**[ASSUMPTION: Le fuseau métier n’est pas utile au MVP basé sur une date locale, mais devra être décidé si les réservations deviennent horaires.]**

## Stack

| Technologie | Version ou état | Justification / source |
|---|---|---|
| Java | 21 | Version déclarée dans le [`pom.xml`](../../../pom.xml) |
| Spring Boot | 3.4.5 | Version parent déjà déclarée dans le [`pom.xml`](../../../pom.xml) |
| Maven | Version du projet; Maven 3.9+ dans le [README](../../../README.md) | Build et lancement existants |
| Spring Web | Starter existant | Sert l’API REST et les fichiers statiques |
| Spring JDBC | À ajouter, version gérée par Spring Boot | Accès SQL explicite, sans couche ORM pour le petit modèle |
| H2 | À ajouter en portée runtime, version gérée par Spring Boot | Base embarquée choisie pour la persistance locale |
| Interface | HTML, CSS et JavaScript natifs | Fichiers statiques existants; aucune chaîne de build front-end |
| Tests | Spring Boot Test / JUnit Jupiter | Dépendance de test existante; compléter par des tests de persistance et redémarrage |

Spring Boot documente l’auto-configuration des bases embarquées H2 et l’usage des dépendances JDBC : [référence Spring Boot 3.4 — accès aux données SQL](https://docs.spring.io/spring-boot/3.4/reference/data/sql.html). **[ASSUMPTION: conserver les versions actuelles du projet pour la démo; aucune mise à niveau de framework n’est incluse dans cette spécification.]**

## Structural seed and operations

**Structure cible minimale**

```text
src/main/java/com/sncf/box/garagevelo/
  GarageController.java
  GarageService.java
  GarageReservationRepository.java   # nouveau port / adaptateur JDBC
  GarageReservation.java
src/main/resources/
  application.properties
  schema.sql                         # ou migrations, à confirmer au premier changement de schéma
  static/                            # interface actuelle
data/                                # base locale, ignorée par Git
```

**État et déploiement**
- Une instance locale lancée par `mvn spring-boot:run` ou par le JAR empaqueté.
- Base H2 fichier dans un répertoire local hors du JAR et hors du contrôle de version.
- URL H2 fichier avec `DB_CLOSE_ON_EXIT=FALSE`, pour laisser Spring Boot fermer la base avec l’application.
- Adresse d’écoute `127.0.0.1`; le serveur n’est pas exposé au réseau local.
- Les données survivent aux redémarrages normaux de l’application.
- Réinitialisation de la démo : arrêter le serveur, puis supprimer explicitement le fichier de base.
- Sauvegarde : copie manuelle de la base lorsque l’application est arrêtée; aucune sauvegarde automatique.
- Aucun conteneur, cluster, cache, file de messages, service cloud ou service payant externe.

**Limite de fonctionnement :** une seule instance du serveur utilise le fichier H2 à la fois. Aucun objectif chiffré de charge, disponibilité, restauration ou coût n’a été fourni; aucun SLO de production n’est revendiqué.

**Vérifications minimales de l’implémentation**
- Une réservation reste visible après l’arrêt et le redémarrage du serveur.
- Une libération reste appliquée après redémarrage et rend la place disponible.
- Des demandes simultanées pour la dernière place ne créent jamais deux réservations actives sur cette place.
- Les appels API et réponses d’erreur existants restent compatibles avec l’interface.

**Modèle conceptuel**

```mermaid
erDiagram
    GARAGE_STATION ||--o{ GARAGE_RESERVATION : "accueille"
```

`GARAGE_STATION` représente le catalogue fictif actuel; `GARAGE_RESERVATION` représente l’état durable. La structure physique et les migrations détaillées appartiennent à l’epic qui implémentera la persistance.

## Contract index

| Contrat | État | Epic propriétaire | Chemin canonique |
|---|---|---|---|
| API de réservation et disponibilité | Existant; conserve le contrat REST actuel | E01 | [`GarageController.java`](../../../src/main/java/com/sncf/box/garagevelo/GarageController.java) |
| Règles et cycle de vie de réservation | Existant en mémoire; à déplacer derrière une persistance durable | E01 | [`GarageService.java`](../../../src/main/java/com/sncf/box/garagevelo/GarageService.java) |
| Stockage H2 et accès aux réservations | À créer; pas encore un contrat d’API public | E01 | Décisions de schéma à prendre au niveau `arch-epic` |
| Prix, billet SNCF et paiement | Différé; aucun contrat défini | E02 | À définir après stabilisation des règles dans le PRD |

## Capability map

| Capacité / epic | Module ou service | Décisions et conventions |
|---|---|---|
| CAP-1 — Disponibilité, E01 | `GarageController` → service de réservation → dépôt | AD-1, AD-2, AD-3; date ISO |
| CAP-2 — Réserver et libérer, E01 | Service de réservation → dépôt H2 | AD-2, AD-3; UUID; mutations transactionnelles |
| CAP-3 — Calculer un tarif, E02 | Non créé; à concevoir avec les règles métier | AD-4 |
| CAP-4 — Billet et paiement, E02 | Non créés; intégrations et contrats à décider | AD-4 |

## Explicitly deferred decisions

| Décision différée | Propriétaire | Déclencheur |
|---|---|---|
| Tables, contraintes SQL, stratégie de verrouillage et migrations | E01, dans un `arch-epic` si la persistance partagée l’exige | Avant la première écriture H2 |
| Chemin exact du fichier H2 et commande officielle de réinitialisation | E01 | Avant la livraison de la persistance |
| Accès simultané de plusieurs personnes ou plusieurs instances | Produit / E01 | Si la démo quitte le mode localhost mono-instance |
| Authentification, autorisation et données personnelles | Produit / E01 | Avant tout compte réel ou toute donnée personnelle |
| Périodes, fuseau, règles tarifaires, billet et paiement | Produit / E02 | Avant l’implémentation tarifaire |
| Données réelles de capacité et contrôle d’accès physique | Produit et exploitant | Avant un pilote en gare |
| Mise à niveau de Java ou Spring Boot | Équipe technique | Avant une livraison au-delà de la démo, après vérification de compatibilité |

## Open questions

- **[ASSUMPTION] Données :** utiliser uniquement des gares, réservations et identités fictives dans la démo locale.
- **[ASSUMPTION] Accès :** ne pas rendre le serveur accessible depuis le réseau local ou Internet.
- **[ASSUMPTION] Exploitation :** une sauvegarde manuelle et une réinitialisation par suppression du fichier H2 suffisent pour le hackathon.
- **[ASSUMPTION] Persistance :** les réservations libérées peuvent rester stockées pour la démo; leur politique de rétention n’est pas définie.
- **OKR et télémétrie :** les seuils du PRD ne sont pas approuvés et aucune télémétrie n’est instrumentée. Owner: équipe produit; E01/E02 en ont besoin avant un pilote hors démo.
