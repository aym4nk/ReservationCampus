# Guide pour lire le code

Le projet garde des fonctionnalités avancées, mais chaque classe a une tâche précise. Pour une présentation, tu peux expliquer le parcours en suivant les étapes ci-dessous.

## 1. Les données

Model.java définit les objets du projet. Une Ressource est une salle ou un équipement. Une Reservation contient une ressource, un utilisateur, deux dates, un motif et un statut.

Les types LocalDateTime, int et String indiquent clairement la forme de chaque donnée. Les statuts et rôles sont des listes fixes dans les énumérations.

## 2. Une demande

La page appelle la fonction request depuis app.js. WebMain reçoit la demande HTTP. RpcServer choisit la bonne opération. Enfin, Repository.request() vérifie la demande puis l’enregistre dans MySQL.

Le parcours se résume ainsi :

    Formulaire → WebMain → RpcServer → Repository → MySQL

## 3. La règle anti-conflit

Repository.change() reçoit l’action du gestionnaire. Pour confirmer une demande, il verrouille la ressource, cherche un créneau confirmé qui se chevauche, puis enregistre le nouveau statut. Ces étapes sont regroupées dans une transaction.

BookingRules.java contient les validations simples comme « la fin doit être après le début ». Cette séparation aide à retrouver une règle sans chercher dans les écrans.

## 4. Le site

index.html contient les formulaires et les zones d’affichage. style.css règle les couleurs et la mise en page générale. calendar.css dessine le calendrier. app.js charge les données et relie les boutons aux opérations Java.

Les principales fonctions de app.js ont chacune un rôle lisible :

| Fonction | Rôle |
|---|---|
| api | Envoyer une opération au serveur Java |
| reloadData | Recharger les utilisateurs, ressources et réservations |
| renderCalendar | Afficher les réservations dans le calendrier |
| renderTable | Afficher le même planning sous forme de tableau |
| findResources | Chercher les ressources disponibles |
| changeReservation | Approuver, refuser ou annuler |

## 5. Les fichiers Java

| Fichier | À quoi il sert |
|---|---|
| Main.java | Écran JavaFX |
| Model.java | Objets, rôles et statuts |
| BookingRules.java | Vérifications des dates et motifs |
| Repository.java | Règles métier et requêtes SQL |
| Db.java | Connexion JDBC |
| RpcServer.java | Opérations reçues du réseau ou du site |
| WebMain.java | Site local et interface avec Java |
| Csv.java | Lecture et export CSV |

## Exemple court pour l’oral

> Le demandeur choisit une salle et un créneau. Le serveur vérifie les dates, le motif et la disponibilité, puis crée une demande en attente. Quand le gestionnaire la confirme, la base verrouille la salle et vérifie à nouveau qu’aucune réservation confirmée ne chevauche ce créneau.
