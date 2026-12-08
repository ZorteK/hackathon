# Le Garage Vélo

Démo hackathon pour réserver une place dans un garage vélo sécurisé en gare.

## Prérequis

- Java 21
- Maven 3.9+

## Lancer l'application

Depuis la racine du projet :

```bash
mvn spring-boot:run
```

Puis ouvrir [http://localhost:8080](http://localhost:8080).

Pour créer et lancer le JAR exécutable :

```bash
mvn package
java -jar target/hackathon-1.0-SNAPSHOT.jar
```

## Utiliser la démo

1. Choisir une gare et une date (aujourd'hui ou une date future).
2. Vérifier les places disponibles, puis réserver.
3. Retrouver la réservation dans **Mes réservations** et libérer la place au départ.

Les gares et capacités sont des données de démonstration. L'utilisateur est préconnecté; les réservations sont partagées dans la démo et conservées uniquement en mémoire. Elles sont effacées à l'arrêt de l'application. Le paiement, la connexion réelle et le partenariat SNCF ne sont pas inclus.

## API

L'interface utilise une API REST disponible sous `/api` :

| Méthode | Route | Description |
|---|---|---|
| `GET` | `/api/stations` | Lister les gares |
| `GET` | `/api/availability?stationId=gare-de-lyon&date=AAAA-MM-JJ` | Consulter les places disponibles |
| `GET` | `/api/reservations` | Lister les réservations actives |
| `POST` | `/api/reservations` | Réserver une place |
| `DELETE` | `/api/reservations/{id}` | Libérer une réservation |

Exemple de réservation :

```bash
DATE=$(date +%F)
curl -X POST http://localhost:8080/api/reservations \
  -H 'Content-Type: application/json' \
  -d "{\"stationId\":\"gare-de-lyon\",\"date\":\"$DATE\"}"
```

La réservation renvoie un identifiant `id`, utilisable pour la libérer :

```bash
curl -X DELETE http://localhost:8080/api/reservations/ID_DE_LA_RESERVATION
```

## Tests

```bash
mvn test
```
