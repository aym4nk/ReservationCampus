# Reservation Campus

Application universitaire de réservation de salles, laboratoires et matériel, réalisée en Java 21, JavaFX et MySQL.

## Fonctionnalités

- Recherche de ressources et demandes de réservation
- Validation, refus et annulation
- Administration des ressources et des règles
- Prévention des conflits horaires
- Planning, historique et export CSV
- Interface web et communication réseau par sockets

## Prérequis

- JDK 21
- Eclipse avec Maven (m2e), ou Maven
- MySQL 8 et MySQL Workbench

## Installation

1. Exécuter `database/schema.sql` dans MySQL Workbench pour créer la base et les données de démonstration.
2. Configurer `CAMPUS_DB_URL`, `CAMPUS_DB_USER` et `CAMPUS_DB_PASSWORD` avec les paramètres de votre instance MySQL. Ne pas enregistrer le mot de passe dans Git.
3. Dans Eclipse, choisir **File > Import > Existing Maven Projects**, sélectionner le dossier du projet et terminer l’import.
4. Lancer `ma.campus.Main` avec **Run As > Java Application**. Pour la version web, lancer `ma.campus.WebMain`.

Les variables peuvent être définies dans **Run Configurations > Environment** dans Eclipse. Par défaut, l’URL est `jdbc:mysql://localhost:3306/reservation_campus` et l’utilisateur est `root`.

## Tests

Exécuter `mvn test` avec la configuration MySQL adaptée. Certains tests utilisent la base de données.

## Organisation

- `src/main/java` : code Java
- `src/main/resources` : styles et interface web
- `database` : schéma SQL
- `data` : exemples CSV
- `docs` : conception et guides
