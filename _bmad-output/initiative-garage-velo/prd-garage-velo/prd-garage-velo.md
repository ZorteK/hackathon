---
title: "Garage vélo en gare — spécification produit"
template: prd
status: draft
created: "2026-12-08"
updated: "2026-12-08"
mode: fast
sources:
  - ../../plan-garage-velo-mvp.md
  - ../../../README.md
  - ../../../src/main/java/com/sncf/box/garagevelo/GarageService.java
  - ../../../src/main/java/com/sncf/box/garagevelo/GarageController.java
  - ../../../src/main/resources/static/index.html
  - ../../../src/main/resources/static/app.js
companions:
  - cas-usage-detailles.md
---

# Garage vélo en gare — spécification produit

## Table of Contents
- [Problem and users](#problem-and-users)
- [OKRs](#okrs)
- [Scope and non-goals](#scope-and-non-goals)
- [Invariants](#invariants)
- [Shared nouns and seams](#shared-nouns-and-seams)
- [Journeys](#journeys)
- [Capabilities Matrix](#capabilities-matrix)
- [Epic map](#epic-map)
- [Deferred decisions and risks](#deferred-decisions-and-risks)

## Problem and users

**Lecteurs :** l’équipe hackathon qui va transformer ce PRD en epics puis en stories. Le document s’appuie sur le [plan du MVP](../../plan-garage-velo-mvp.md), le [guide de la démo](../../../README.md) et le code existant.

Les voyageurs qui se rendent en gare à vélo ont besoin d’une place sécurisée pour stationner leur vélo pendant leur voyage. Le produit doit leur permettre de vérifier la disponibilité et de réserver une place en gare pour aujourd’hui ou une date future, puis de la libérer. L’itération suivante ajoute un prix lié à la durée, une réduction liée à un billet SNCF valide et une majoration selon les jours calendaires.

**[ASSUMPTION: Le premier public est composé de voyageurs qui combinent vélo et train; le brief ne distingue pas les trajets quotidiens des voyages occasionnels.]** La démo actuelle couvre déjà la sélection d’une gare et d’une date, la consultation de disponibilité, la réservation et la libération. Elle utilise des gares fictives, un utilisateur préconnecté et des données en mémoire; ces limites décrivent le prototype, pas nécessairement le produit cible.

## OKRs

**Objectif —** permettre au voyageur de réserver une place et de comprendre le prix avant de s’engager. **[ASSUMPTION: cet objectif résume l’intention du brief; les résultats attendus et les seuils restent à valider.]**

| ID | Résultat clé proposé | Situation actuelle | Passable | Good | Excellent | Mesure et moment de lecture | Epics |
|---|---|---|---|---|---|---|---|
| OKR-1 | Part des demandes de réservation éligibles qui aboutissent à une confirmation | Non mesurée; la démo n’a pas de télémétrie produit | 70 % | 85 % | 95 % | Réservations confirmées ÷ demandes valides avec une place disponible; instrumentation requise; lecture pendant le pilote | E01 |
| OKR-2 | Part des paiements dont le montant débité correspond au prix annoncé et aux règles tarifaires approuvées | Non mesurée; le paiement n’existe pas dans la démo | 99 % | 99,5 % | 100 % | Comparaison du montant débité, du devis affiché et du tarif applicable; lecture pendant le pilote payant | E02 |

**[ASSUMPTION: Les bandes chiffrées sont des propositions de départ, pas des objectifs approuvés.]** Aucun volume de pilote, outil d’analytique, baseline ou responsable de mesure n’est défini dans le brief. La double attribution est suivie comme invariant et non comme indicateur de performance.

**Contre-métriques proposées :** taux d’abandon après affichage du prix pour OKR-2; demandes refusées alors qu’une place semblait disponible pour OKR-1. **[ASSUMPTION: ces signaux nécessitent une instrumentation et leurs seuils restent à définir.]**

## Scope and non-goals

**Inclus — première version déjà démontrée**
- Consulter les garages proposés et leur disponibilité pour une gare et une date.
- Réserver une place pour aujourd’hui ou une date future.
- Retrouver les réservations actives et libérer une place.

**Inclus — itération suivante décrite dans le brief**
- Calculer un prix selon la durée.
- Appliquer un tarif réduit lorsqu’un voyageur possède un billet SNCF valide.
- Appliquer une majoration selon les jours calendaires.
- Présenter le prix avant paiement et encaisser le paiement. **[ASSUMPTION: le brief mentionne le paiement; l’ordre exact entre devis, validation du billet et réservation reste à définir.]**

**À explorer plus tard, sans engagement de livraison**
- Carte des places ou des garages.
- Casiers.
- Historique des réservations.

**Non-objectifs**
- Le brief ne fixe aucun « jamais » valable pour le produit complet.
- L’absence d’authentification réelle, de paiement, de données SNCF, de persistance et de contrôle physique de porte concerne la démo actuelle, selon le [plan du MVP](../../plan-garage-velo-mvp.md); elle ne suffit pas à exclure ces sujets du produit cible.

## Invariants

- **INV-1 — Pas de double attribution:** IF two requests target the last place at one station on one date, THEN the system shall confirm only one reservation.
- **INV-2 — Capacité rendue:** WHEN a traveller releases an active reservation, the Garage vélo en gare system shall return the place to availability for that station and date.
- **INV-3 — Disponibilité vérifiée:** WHEN the system receives a reservation request, THEN the system shall verify capacity before confirmation.

Ces invariants reprennent les règles du MVP déjà construites et validées dans le [plan](../../plan-garage-velo-mvp.md). **[ASSUMPTION: l’allocation par jour reste la règle du premier produit; l’itération tarifée peut nécessiter des créneaux ou des périodes plus précises.]**

## Shared nouns and seams

| Nom partagé | Définition et états connus | Système qui détient la donnée |
|---|---|---|
| Gare | Lieu où se trouve un garage; la démo contient quatre gares fictives | Démo : catalogue en mémoire. Produit cible : source à décider |
| Garage | Installation sécurisée avec une capacité de stationnement | Démo : capacité fixe par gare. Produit cible : source à décider |
| Place | Emplacement attribuable dans un garage; disponible ou réservé dans la démo | Démo : calculé par le service de réservation |
| Réservation | Association d’un voyageur, d’une gare, d’une date et d’une place; active ou libérée dans la démo | Démo : mémoire du serveur. Produit cible : persistance à décider |
| Période | Durée d’occupation du garage; la démo utilise une date, le prix futur dépend de la durée | Règle de période à définir |
| Billet SNCF | Billet déclaré valide qui ouvre droit à une réduction | Validation et source de vérité à définir |
| Devis / tarif | Prix calculé à partir de la durée, de la réduction billet et de la majoration calendaire | Règles à définir; moteur tarifaire à décider |
| Paiement | Règlement du prix annoncé | Prestataire, états et source de vérité à décider |

**Seams avec des systèmes externes**

| Système ou partie externe | Échange nécessaire | État actuel |
|---|---|---|
| Données des gares et des capacités | Identifiants, capacité et disponibilité des garages | La démo utilise des données fictives locales; intégration cible non définie |
| Billetterie ou données SNCF | Vérifier qu’un billet est valide et déterminer le droit à réduction | Aucune intégration; méthode d’accès et autorisation à confirmer |
| Prestataire de paiement | Créer, confirmer ou échouer un paiement; rapprocher le montant du devis | Aucun prestataire ni cycle de remboursement défini |
| Accès physique au garage | Relier la réservation à l’entrée sécurisée et à la récupération du vélo | Hors démo; dispositif et responsabilité opérationnelle non définis |

## Journeys

**UJ-1 — Réserver et libérer une place (MVP existant).** Un voyageur choisit une gare et une date, consulte la disponibilité, réserve une place, retrouve son emplacement, puis libère la réservation lorsqu’il récupère son vélo. La disponibilité est actualisée après l’opération. E01 porte ce parcours.

```mermaid
flowchart LR
    A[Choisir gare et date] --> B[Consulter disponibilité]
    B --> C{Place disponible ?}
    C -->|Oui| D[Confirmer réservation]
    C -->|Non| E[Choisir une autre date ou gare]
    D --> F[Retrouver sa place]
    F --> G[Libérer la réservation]
    G --> H[Place de nouveau disponible]
```

**UJ-2 — Réserver avec un prix réduit par un billet valide (itération suivante).** **[ASSUMPTION: le voyageur choisit une durée, le système calcule et affiche le prix avec les règles calendaires, le billet est vérifié, puis le voyageur paie et reçoit une confirmation.]** Le brief ne précise ni le moment où le billet est contrôlé, ni le mode de paiement, ni les effets d’un échec ou d’une annulation. E02 porte ce parcours.

```mermaid
flowchart LR
    A[Choisir gare et période] --> B[Calculer durée et majoration calendaire]
    B --> C[Présenter le prix]
    C --> D[Évaluer le billet SNCF]
    D --> E[Appliquer la réduction admissible]
    E --> F[Payer]
    F --> G[Confirmer la réservation]
```

**[ASSUMPTION: ce schéma illustre un parcours candidat, pas un ordre approuvé.]**

## Capabilities Matrix

| ID | Capability | Owning Epics | OKRs Moved |
|---|---|---|---|
| CAP-1 | Consulter la disponibilité d’un garage par gare et date | E01 | OKR-1 |
| CAP-2 | Réserver, retrouver et libérer une place | E01 | OKR-1 |
| CAP-3 | Calculer un prix selon la durée et les jours calendaires | E02 | OKR-2 |
| CAP-4 | Appliquer une réduction lorsque le billet SNCF est valide et encaisser le paiement | E02 | OKR-2 |

Les cartes, casiers et historiques restent des pistes à qualifier; aucun CAP ni epic de livraison ne leur est attribué avant décision.

## Epic map

### E01: Réservation et gestion des places

**CAP-1, CAP-2.** Pour un voyageur à vélo, E01 rend possible la consultation d’une place pour aujourd’hui ou une date future, sa réservation et sa libération. Le résultat vérifiable est une réservation confirmée pour une place disponible, sans double attribution, puis une capacité rendue après libération. E01 contribue à OKR-1. Cette capacité est déjà présente dans la démo; la persistance, les données réelles de capacité et l’accès physique restent à traiter selon le périmètre retenu.

**Saved for this epic:**
- Réservation possible pour aujourd’hui ou une date future.
- L’utilisateur retrouve sa réservation et peut libérer sa place.

### E02: Tarification et paiement avec avantage billet

**CAP-3, CAP-4.** Pour un voyageur qui réserve un garage, E02 calcule un prix lié à la durée, applique une réduction liée à un billet SNCF valide et une majoration selon les jours calendaires, puis permet le paiement. Le résultat vérifiable est un montant débité conforme au devis et aux règles approuvées. E02 contribue à OKR-2 et dépend des notions partagées de période, réservation, billet, tarif et paiement.

**Saved for this epic:**
- Le prix dépend de la durée.
- Un billet SNCF valide donne accès à un tarif réduit.
- Une majoration s’applique selon les jours calendaires.

**Pistes non découpées en epics :** carte, casiers et historique. L’utilisateur a confirmé le découpage E01 puis E02; ces pistes restent différées.

**Premier epic choisi :** E02, après E01 déjà démontré. E02 porte les règles produit non définies et précède les pistes de carte, casiers et historique.

## Deferred decisions and risks

| ID | Décision ou question différée | Qui la tranche | Échéance de décision |
|---|---|---|---|
| OQ-1 | Quelle durée est vendue : journée entière, heures ou créneau? Comment compter les jours calendaires traversés? | Équipe produit / propriétaire de E02, à désigner | Avant de figer les règles tarifaires |
| OQ-2 | Quels montants, paliers et ordre de calcul s’appliquent à la durée, à la réduction et à la majoration? Les avantages se cumulent-ils? | Équipe produit / propriétaire de E02, à désigner | Avant l’implémentation du calcul de prix |
| OQ-3 | Qu’est-ce qu’un billet « valide » et comment le vérifier? Quel billet ouvre droit à quelle réduction? | Équipe produit et interlocuteur SNCF, à désigner | Avant de concevoir la vérification billet |
| OQ-4 | Quel prestataire et quel cycle de paiement, annulation, remboursement et échec faut-il prendre en charge? | Propriétaire de E02, à désigner | Avant le choix d’intégration de paiement |
| OQ-5 | Le premier pilote conserve-t-il une réservation par date ou exige-t-il des périodes horaires? | Équipe produit, à désigner | Avant de faire évoluer le modèle de réservation |
| OQ-6 | Comment obtenir les capacités réelles des gares et empêcher une réservation d’une place indisponible sur site? | Équipe produit et exploitant, à désigner | Avant tout pilote avec des données réelles |
| OQ-7 | Comment le voyageur accède-t-il au garage sécurisé et qui contrôle l’ouverture? | Équipe produit et exploitant, à désigner | Avant tout pilote dans un garage réel |
| OQ-8 | La carte, les casiers et l’historique sont-ils à livrer, et dans quel ordre? | Équipe produit, à désigner | Après priorisation de E01 et E02 |
| OQ-9 | Quels seuils OKR retenir et quelle instrumentation mettre en place pour les mesurer? | Équipe hackathon | Avant de transformer le PRD en tickets |

**Risques transverses**
- **Règles tarifaires ambiguës :** durée, passage de minuit, cumul des avantages et arrondis peuvent produire des prix incohérents. Réduire ce risque en validant une table de cas tarifaires avant E02.
- **Billet difficile à vérifier :** la source et les critères de validité ne sont pas connus. Ne pas promettre la réduction automatisée avant d’avoir défini une méthode compatible avec les données disponibles.
- **Capacité de garage non synchronisée :** la démo emploie des capacités fictives. Un pilote réel exige une source fiable et une procédure de correction des places indisponibles.
- **Accès physique non couvert :** une réservation logicielle ne garantit pas l’accès à une installation sécurisée. Définir l’intégration et l’exploitation avant un essai en gare.
- **Mesure de réussite absente :** la démo n’instrumente pas le parcours. Ajouter les événements nécessaires avant d’évaluer les OKR proposés.
