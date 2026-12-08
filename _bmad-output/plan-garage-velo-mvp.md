---
title: 'Démo web du garage vélo sécurisé'
type: feature
ticket: ''
created: '2026-12-08'
status: built
baseline_revision: 'd0f333aec55c8037cebf0bbc423aa7154dcce9c6'
route: full
route_source: auto
risk: medium
review: quick
review_source: pinned
lenses_ran:
  - quick
review_loop_iteration: 0
context:
  - pom.xml
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** Les utilisateurs qui viennent en gare à vélo ont besoin d'une place sécurisée; la démo doit montrer le parcours essentiel sans attendre les fonctions de paiement ou de partenariat.

**Approach:** Créer une application web locale simple permettant de choisir une gare et un jour, d'obtenir une place disponible et de la libérer. Le parcours de réservation immédiate et celui d'une réservation future sont inclus.

**Décision — serveur :** Utiliser Spring Boot et servir l'interface web depuis l'application, pour une démo intégrée avec API REST.

**Décision — identité de démo :** L'utilisateur sera préconnecté; aucun écran ni système de connexion ne sera développé.

## Boundaries & Constraints

**Always:** Une place ne peut pas être attribuée deux fois pour la même gare et le même jour. Une place libérée redevient disponible. La disponibilité est vérifiée côté serveur.

**Never:** Pas de paiement, de service de données SNCF, de majoration, de matériel de garage, de compte ou d'authentification réels, ni de persistance garantie après redémarrage. Pas de dépendance à un système de contrôle physique de porte.

## I/O & Edge-Case Matrix

| ID | Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----|----------|--------------|---------------------------|----------------|
| REQ-01 | Réservation immédiate | Gare, date du jour, places libres | Attribue une place et affiche son numéro | Erreur explicite si gare/date invalide ou garage complet |
| REQ-02 | Réservation future | Gare, date future, places libres ce jour-là | Attribue une place pour cette date et affiche la confirmation | Aucune réservation si aucune place n'est disponible ce jour-là |
| REQ-03 | Récupération | Réservation active de l'utilisateur | Affiche la place puis la libère à confirmation | Refuse une place non réservée ou déjà libérée |
| INV-1 | Concurrence d'attribution | Dernière place demandée simultanément | Une seule demande obtient la place | L'autre reçoit un message « complet » |

</frozen-after-approval>

## Code Map

- `pom.xml` -- Projet Maven Java 21 sans dépendance d'application; point d'entrée de configuration du build.
- `src/main/java/` -- Répertoire Java vide; aucun modèle, API ou serveur existant à préserver.
- `src/main/resources/` -- Répertoire vide; emplacement possible pour les pages statiques de la démo.
- `src/test/java/` -- Répertoire de tests vide; ajouter les vérifications ciblées pour l'allocation et la libération.
- `.idea/vcs.xml` -- Changement déjà staged par l'environnement; ne pas modifier ni inclure dans les changements de fonctionnalité.

## Tasks & Acceptance

**Execution:**
- [x] `pom.xml` -- Ajouter uniquement les dépendances et commandes nécessaires au serveur web et aux tests -- le dépôt est un Maven Java 21 vierge.
- [x] `src/main/java/` -- Implémenter les garages de démonstration, l'état des réservations par date et les opérations d'attribution/libération -- fournir le comportement métier par une API locale.
- [x] `src/main/resources/` -- Ajouter une interface web simple pour sélectionner gare/date, réserver, consulter son emplacement et le libérer -- rendre les trois parcours démontrables depuis un navigateur.
- [x] `src/test/java/` -- Couvrir disponibilité, réservation pour une date future, libération, garage complet et attribution concurrente -- prévenir la double attribution.

**Acceptance Criteria:**
- REQ-01: WHEN un utilisateur demande une place disponible pour aujourd'hui, THE SYSTEM SHALL lui attribuer et afficher un emplacement.
- REQ-02: WHEN un utilisateur demande une place pour une date future, THE SYSTEM SHALL vérifier la capacité de cette date avant de confirmer l'emplacement.
- REQ-03: WHEN l'utilisateur confirme la récupération de sa réservation, THE SYSTEM SHALL libérer son emplacement et actualiser la disponibilité affichée.
- INV-1: WHEN plusieurs demandes concurrentes ciblent la dernière place, THE SYSTEM SHALL ne confirmer qu'une réservation.
- THE SYSTEM SHALL afficher clairement les indisponibilités et les erreurs sans perdre l'état valide des réservations.

## Implementation Notes

Application Spring Boot 3.4.5 avec quatre gares de démonstration, API REST et interface française responsive. L'utilisateur de démonstration est préconnecté; données et réservations sont en mémoire. Six tests couvrent les parcours et erreurs planifiés. Les vérifications Maven ont réussi avec un fichier de paramètres temporaire pointant vers Maven Central, car le miroir Maven configuré sur la machine n'était pas joignable; ce fichier temporaire n'a pas été conservé dans le projet.

## Plan Change Log

## Review Triage Log

- **medium / patch** — `app.js` could apply a delayed availability result after the station/date changed, showing incorrect availability and button state. Added a monotonically increasing request ID and ignored stale success/error responses.
- **false / reject** — `.idea/vcs.xml` was already staged before implementation and the user explicitly asked to preserve it. It is unchanged and is not part of the feature changes.

## Design Notes

Le projet cible est un dépôt Maven Java 21 vide. Une application intégrée (API et page web servie par le même processus) minimise le montage pour la démo; les données de démonstration et réservations restent en mémoire. Les contrôles de disponibilité doivent être atomiques afin que deux clics concurrents ne réservent pas le même emplacement.

## Verification

**Commands:**
- `mvn test` -- expected: tous les tests de l'allocation et de la libération passent.
- `mvn package` -- expected: l'application se compile et se package.
