# Cahier des charges et conception

## Objectif et périmètre

Centraliser la réservation des salles, laboratoires et équipements universitaires. Le système couvre la recherche, la demande, la validation, l’annulation, le planning, l’historique, les règles et les échanges CSV. Une liste d’attente automatique reste une extension facultative hors périmètre.

## Acteurs

| Acteur | Responsabilités |
|---|---|
| Demandeur | Rechercher, soumettre, modifier une demande personnelle en attente et annuler sa réservation |
| Gestionnaire | Approuver, refuser et annuler les réservations |
| Administrateur | Gérer les ressources, les équipements, les indisponibilités et les règles ; traiter les demandes |

## Besoins et critères d’acceptation

| Besoin | Critère |
|---|---|
| Ressources | Nom, type, capacité positive, localisation et état enregistrés |
| Recherche | Seules les ressources disponibles, de capacité suffisante et libres sur le créneau sont retournées |
| Demande | Motif obligatoire, dates valides, durée et délai conformes aux règles |
| Validation | Une seule réservation confirmée par ressource sur un intervalle donné |
| Annulation | Le statut devient ANNULEE et le créneau redevient disponible |
| Planning | Vue jour ou semaine, historique par date, export CSV |
| Occupation | Minutes confirmées sur la période divisées par les minutes théoriques de toutes les ressources |
| Import | CSV UTF-8 à séparateur point-virgule, en-tête et identifiants contrôlés |
| Réseau | Les clients JavaFX peuvent interroger et soumettre via le serveur TCP |

## Contraintes

Les créneaux utilisent des intervalles semi-ouverts [début, fin[. Deux réservations consécutives peuvent partager une borne. Le délai minimal et la durée maximale sont stockés en minutes. Les réservations en attente ne consomment pas le créneau. Les demandes sont revérifiées à la confirmation. Les dates sont interprétées dans le fuseau local de la machine serveur.

## Modèle relationnel

| Table | Clés et contraintes |
|---|---|
| utilisateur | PK id, email unique, rôle énuméré |
| ressource | PK id, unicité nom et localisation, capacité positive |
| equipement | PK id, FK ressource_id, désignation unique par ressource, quantité positive |
| reservation | PK id, FK ressource_id et utilisateur_id, fin après début, statut énuméré |
| indisponibilite | PK id, FK ressource_id, fin après début |
| regles | PK id, durée maximale positive et délai minimal non négatif |

Une ressource possède plusieurs réservations, équipements et indisponibilités. Un utilisateur possède plusieurs réservations. Les contraintes d’intervalle sont appliquées dans les transactions applicatives.

## Architecture

Le projet suit une organisation MVC simplifiée pour partager le métier entre JavaFX et le site web.

| Élément | Responsabilité |
|---|---|
| Model | Enregistrements Java et énumérations du domaine |
| BookingRules | Validation des dates, du motif, du délai et de la durée |
| Repository | Accès JDBC, transitions de statut, transactions et contrôle des rôles |
| Db | Création des connexions JDBC |
| Main | Vues JavaFX et contrôleurs d’événements |
| WebMain et ressources web | Serveur HTTP local et interface HTML/CSS/JavaScript |
| RpcServer, Rpc, RemoteRepository | Échanges TCP et délégation au serveur |
| Csv | Lecture, validation et export des fichiers CSV |

Les vues restent séparées des règles et des requêtes SQL. Les interfaces partagent le même dépôt. Une Map indexe les ressources, les listes représentent le planning trié, les Set détectent les identifiants dupliqués et les Streams filtrent, trient et regroupent les données.

## Concurrence

La transaction de confirmation verrouille la ligne de la ressource avec `SELECT ... FOR UPDATE`. Elle vérifie les réservations confirmées et les indisponibilités avant de changer le statut. Toutes les confirmations pour cette ressource passent par ce verrou. Le niveau READ COMMITTED permet de lire les modifications validées par une transaction précédente. Le verrou est conservé jusqu’au commit ou rollback.

## Limites de démonstration

La sélection du profil ne constitue pas une authentification. La solution vise une démonstration locale ou un réseau de confiance. Le calcul d’occupation utilise une disponibilité théorique de 24 heures par jour pour chaque ressource.
