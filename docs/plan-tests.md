# Plan de tests

| Entrée | Résultat attendu | Résultat obtenu | Traitement |
|---|---|---|---|
| Deux intervalles qui se chevauchent | Conflit | Test unitaire réussi | Rejet |
| Deux créneaux consécutifs | Aucun conflit | Test unitaire réussi | Acceptation |
| Fin avant début | Rejet | Test unitaire réussi | Message de validation |
| Durée supérieure au maximum | Rejet | Test unitaire réussi | Message de validation |
| Délai insuffisant | Rejet | Test unitaire réussi | Message de validation |
| Deux confirmations concurrentes | Une seule confirmation | Test MySQL à exécuter | Rollback de la seconde |
| Annulation d’une confirmation | Créneau disponible | Test MySQL à exécuter | Statut ANNULEE |
| Demandeur qui approuve | Refus | Test MySQL à exécuter | Message de rôle |
| CSV avec guillemets | Champs correctement lus | Test unitaire réussi | Lecture des champs |

Le test `DatabaseTest` couvre les trois scénarios MySQL et nécessite `CAMPUS_DB_TEST=true` ainsi qu’une connexion valide.
