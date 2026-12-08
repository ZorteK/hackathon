# Cas d’usage détaillés — Garage vélo en gare

Ce document détaille les parcours du MVP et le parcours tarifaire décrit pour l’itération suivante. Les règles provenant de la démo sont indiquées comme telles; les choix absents de l’énoncé restent ouverts.

**Sources :** [plan du MVP](../../plan-garage-velo-mvp.md), [PRD initiative](prd-garage-velo.md), [service de réservation](../../../src/main/java/com/sncf/box/garagevelo/GarageService.java), [contrôleur API](../../../src/main/java/com/sncf/box/garagevelo/GarageController.java), [interface](../../../src/main/resources/static/index.html) et [logique de l’interface](../../../src/main/resources/static/app.js).

## Acteurs et périmètre de la démo

- **Voyageur :** choisit une gare et une date, réserve une place, consulte ses réservations et libère une place.
- **Système Garage vélo :** vérifie la capacité, attribue un emplacement et met à jour la disponibilité.
- **Service de paiement et service de validation du billet SNCF :** acteurs externes envisagés pour l’itération tarifaire; aucun n’est intégré à la démo.

La démo propose quatre gares fictives : Paris Gare de Lyon (8 places), Paris Montparnasse (6), Lille Flandres (5) et Strasbourg (4). L’utilisateur est préconnecté; ses réservations sont stockées en mémoire et partagées dans la démonstration. La réservation porte sur une date, pas sur un créneau horaire.

## UC-01 — Consulter les disponibilités d’un garage

**But :** savoir si un emplacement est disponible à une gare pour une date donnée.

| Élément | Description |
|---|---|
| Acteur principal | Voyageur |
| Déclencheur | Le voyageur ouvre la démo ou change la gare ou la date |
| Préconditions | Le service est accessible; une gare et une date sont sélectionnées |
| Résultat nominal | Le nombre de places disponibles et la capacité totale sont affichés |
| Données | Identifiant de gare, date, capacité, nombre réservé, nombre disponible |

**Scénario nominal**
1. Le système présente les gares disponibles.
2. Le voyageur choisit une gare.
3. Le voyageur choisit aujourd’hui ou une date future.
4. Le système vérifie la gare et la date.
5. Le système compte les réservations actives pour cette gare et cette date.
6. Le système affiche les places disponibles sur la capacité totale.
7. Si une place est disponible, le système autorise la réservation.

**Variantes et erreurs**
- Si le garage est complet, le système affiche « complet pour cette date » et désactive la réservation.
- Si la gare est inconnue, le système refuse la demande avec une erreur explicite.
- Si la date est mal formée ou antérieure à aujourd’hui, le système refuse la demande sans modifier les réservations.
- Si la réponse d’une ancienne consultation arrive après un changement de gare ou de date, l’interface l’ignore.

**Postcondition :** aucune réservation n’est créée par la seule consultation.

## UC-02 — Réserver une place pour aujourd’hui

**But :** obtenir un emplacement dans un garage pour la journée courante.

| Élément | Description |
|---|---|
| Acteur principal | Voyageur |
| Déclencheur | Le voyageur confirme « Réserver ma place » |
| Préconditions | Une gare valide et aujourd’hui sont sélectionnées; une place est disponible |
| Résultat nominal | Une réservation active avec un numéro d’emplacement est créée et affichée |
| Garantie en cas d’échec | Aucune réservation partielle; la disponibilité reste cohérente |

**Scénario nominal**
1. Le voyageur choisit une gare et conserve la date du jour.
2. Le système affiche la disponibilité actualisée.
3. Le voyageur confirme la réservation.
4. Le système revérifie la capacité côté serveur au moment de la demande.
5. Le système attribue le premier numéro d’emplacement libre.
6. Le système crée une réservation active et retourne son identifiant et son emplacement.
7. L’interface confirme la réservation, actualise la disponibilité et l’ajoute à « Mes réservations ».

**Variantes et erreurs**
- Si la dernière place vient d’être réservée, le système refuse la nouvelle demande et indique que le garage est complet.
- Si deux demandes concurrentes ciblent la dernière place, une seule peut réussir; l’autre reçoit un conflit.
- Si la gare ou la date est invalide, le système refuse la demande sans créer de réservation.
- Si l’API échoue, l’interface affiche l’erreur et permet de consulter à nouveau la disponibilité.

**Postcondition en cas de succès :** le nombre de places disponibles diminue de un pour cette gare et cette date.

## UC-03 — Réserver une place pour une date future

**But :** garantir un emplacement à une date de voyage future.

| Élément | Description |
|---|---|
| Acteur principal | Voyageur |
| Déclencheur | Le voyageur choisit une date future et confirme la réservation |
| Préconditions | La gare est valide; la date n’est pas passée; une place est disponible ce jour-là |
| Résultat nominal | Une réservation active est créée pour la date future |
| Garantie en cas d’échec | Aucune place n’est attribuée si la date est invalide ou le garage complet |

**Scénario nominal**
1. Le voyageur choisit une gare.
2. Le voyageur sélectionne une date future.
3. Le système vérifie la disponibilité pour cette gare et cette date, indépendamment des autres dates.
4. Le système affiche la capacité et les places disponibles.
5. Le voyageur confirme la réservation.
6. Le système revérifie la capacité côté serveur.
7. Le système attribue un emplacement disponible et crée la réservation.
8. L’interface affiche la date et le numéro d’emplacement dans la confirmation et la liste des réservations.

**Variantes et erreurs**
- Si la date est dans le passé ou invalide, le système refuse la consultation et la réservation.
- Si aucune place n’est disponible pour cette date, le système ne crée pas de réservation et invite le voyageur à essayer une autre date.
- Si la capacité change entre l’affichage et la confirmation, la vérification serveur prévaut; le système ne confirme pas une place devenue indisponible.

**Postcondition en cas de succès :** la réservation occupe une place uniquement pour la gare et la date choisies.

## UC-04 — Retrouver et libérer une réservation

**But :** permettre au voyageur de retrouver l’emplacement attribué et de le libérer lorsqu’il récupère son vélo.

| Élément | Description |
|---|---|
| Acteur principal | Voyageur |
| Déclencheur | Le voyageur consulte ses réservations ou demande à libérer une place |
| Préconditions | Une réservation active existe |
| Résultat nominal | La réservation est libérée et la place redevient disponible |
| Garantie en cas d’échec | Une réservation inconnue ou déjà libérée ne modifie pas l’état |

**Scénario nominal**
1. Le voyageur ouvre la section « Mes réservations ».
2. Le système affiche les réservations actives de la démo, avec gare, date et numéro d’emplacement.
3. Le voyageur choisit « Libérer ma place ».
4. L’interface demande une confirmation.
5. Le voyageur confirme.
6. Le système désactive la réservation.
7. L’interface retire la réservation de la liste et actualise la disponibilité.

**Variantes et erreurs**
- Si le voyageur annule la confirmation, la réservation reste active.
- Si l’identifiant n’existe pas, le système retourne une erreur « réservation inexistante ».
- Si la réservation a déjà été libérée, le système signale le conflit et ne la libère pas une seconde fois.
- Si la libération échoue, l’interface conserve la réservation visible et permet de réessayer.

**Postcondition en cas de succès :** le système peut attribuer de nouveau cet emplacement pour cette gare et cette date.

## UC-05 — Réserver avec tarif selon la durée et billet SNCF

**Statut :** parcours cible proposé; règles métier et intégrations à préciser avant une spécification exécutable.

**But :** permettre au voyageur de connaître et payer le prix d’une réservation, avec tarif réduit si son billet SNCF est valide et majoration selon les jours calendaires.

| Élément | Description |
|---|---|
| Acteur principal | Voyageur |
| Acteurs secondaires | Service de tarification; service de validation du billet SNCF; prestataire de paiement |
| Déclencheur | Le voyageur demande une réservation tarifée |
| Préconditions | Une gare et une période d’occupation peuvent être sélectionnées; la disponibilité peut être vérifiée |
| Résultat attendu | Le voyageur reçoit une réservation confirmée après application du prix et du paiement |
| État de la démo | Aucun tarif, billet SNCF ni paiement n’est implémenté |

**Parcours candidat, à valider**
1. Le voyageur choisit une gare et une période d’occupation.
2. Le système vérifie la disponibilité sur toute la période demandée.
3. Le système calcule une proposition de prix selon la durée et les jours calendaires concernés.
4. Le voyageur fournit ou sélectionne un billet SNCF.
5. Le système vérifie la validité du billet et son admissibilité à la réduction.
6. Le système affiche le prix final, les composantes tarifaires et la période.
7. Le voyageur confirme le prix et demande le paiement.
8. Le prestataire confirme ou refuse le paiement.
9. Après confirmation du paiement, le système confirme la réservation et communique les informations d’emplacement.

**Variantes qui exigent une décision produit**
- Billet invalide, expiré, non admissible ou service de validation indisponible.
- Paiement refusé, en attente, interrompu ou confirmé sans confirmation de réservation.
- Disponibilité perdue pendant le paiement.
- Annulation, remboursement, modification ou prolongation de la période.
- Période traversant minuit, plusieurs jours calendaires ou un changement d’heure.
- Cumul ou non de la réduction billet et de la majoration.

**Décisions ouvertes**
- Unité de réservation : journée entière, heures ou créneaux.
- Définition du jour calendaire et règles de comptage des dates traversées.
- Montants, paliers, ordre de calcul, cumul des tarifs et règles d’arrondi.
- Critères de validité du billet, preuve demandée et moyen d’accès aux données SNCF.
- Prestataire de paiement, confirmation, expiration, remboursement et rapprochement.
- Moment où la place est retenue : avant le paiement, pendant une réservation temporaire ou après son succès.

**Postconditions à définir :** confirmer la réservation seulement après la combinaison approuvée de vérification de disponibilité et de résultat de paiement; définir le comportement de compensation en cas d’échec partiel avant le lancement de cette capacité.
