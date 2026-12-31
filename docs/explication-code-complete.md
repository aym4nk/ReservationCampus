# Charh kamel dyal code

Hada charh b Darija bach tfhem projet w t9der tchar7o f l’oral. Ma khassekch t7fed kol ligne. Lmohim tfhem chkon kaydir ach.

## 1. Fikra l3amma

Lprojet fih site web w application JavaFX. Joujhom kay3ayto 3la nafs règles Java, w Java kayqra w ykteb f MySQL.

    Site web ─┐
              ├─> Repository ─> MySQL
    JavaFX ───┘
    Client réseau ─> RpcServer ─> Repository ─> MySQL

Site web kaykhdem m3a Java f nafs programme. Ila client JavaFX kaykhdem f PC akhor, kaytsift requête l RpcServer b TCP.

## 2. Modèle dyal données

Model.java kay3arref chno homa lma3loumat dyal projet.

| Classe | Chno kat3ni |
|---|---|
| Ressource | Salle ou matériel, smiya, type, capacité, blassa, état |
| Utilisateur | Smiya, email, rôle |
| Reservation | Ressource, utilisateur, début, fin, motif, statut |
| Equipement | Désignation w quantité dyal matériel |
| Indisponibilite | Période li ma kaynch fiha réservation |
| Regles | Durée maximale w délai minimum |

Role, Statut, Etat w Type homa listes de valeurs fixes. Par exemple statut y9der ykoun EN_ATTENTE ou CONFIRMEE. record f Java kayجمع les données dyal objet f declaration wa7da.

## 3. Connexion MySQL

Db.java katqra adresse, nom d’utilisateur w mot de passe. Katqelleb 3lihom f variables d’environnement, sinon f db.properties.

Repository.java howa lwasit bin règles dyal lprojet w tables MySQL. users(), resources() w reservations() kayjibou listes. stmt() kayوجد requête SQL w kay7et les paramètres. update() kayzid ou kaybdel données. scalar() kayqra chiffre, b7al nombre dyal conflits.

read() kat7ell connexion bach tqra. tx() katdir transaction bach wa7ed lkhadma tkمل كاملة ou tترجع كاملة. commit kayثبت les changements, rollback kaylغيهم ila wa9e3 chi erreur. try-with-resources kayسد connexion بوحدو mlli ysali.

## 4. Réservation w prévention dyal conflits

Mlli demandeur kaycliki Soumettre, l’interface katsift utilisateur, ressource, dates w motif.

Repository.request() kayt2ekked belli utilisateur kayn, kaylocki ressource, kayverifi l’état, dates, règle dyal délai, durée w périodes bloquées. Mba3d kayqelleb wach réservation CONFIRMEE katchevaucha m3a créneau. Ila kolchi mzyan, kayzid réservation EN_ATTENTE.

Chevauchement kayt7seb b had logique: début dyal réservation l9dima khas ykoun 9bel fin dyal jdida, w fin dyal l9dima khas ykoun mor début dyal jdida. Donc créneau kaybda f 10:00 ma kayt3aredech m3a wa7ed li sali f 10:00.

Demande EN_ATTENTE ma kat7جزch créneau. Mlli gestionnaire kayconfirmi, code kay3awed ychecki conflit f transaction w kaylocki ressource. Ila jouj gestionnaires kayconfirmiw f nafs lwe9t, ghir wa7ed y9der yconfirmi. Ila réservation t’annulat, ma katb9ach f statut CONFIRMEE, w recherche katعتبر créneau khawi.

BookingRules.java fih règles basita: fin mor début, motif maشي khawi, durée ma tfoutch limite w délai minimum m7tarem.

Repository.change() kayبدل statut. Demandeur ma y9derch yconfirmi. Gestionnaire ou Admin y9dro. Demandeur y9der ycancel demande dyalo. Les profils hna dyal démonstration, ma kaynach connexion b mot de passe.

## 5. Les classes Java

| Fichier | Dour dyalo |
|---|---|
| Main.java | Écrans JavaFX, planning, recherche w actions |
| Model.java | Objets, rôles, types w statuts |
| BookingRules.java | Vérifications dyal dates w motif |
| Repository.java | Règles métier w requêtes SQL |
| Db.java | Connexion l MySQL |
| Csv.java | Lecture w export CSV |
| Rpc.java | Conversion dyal requêtes b JSON |
| RpcServer.java | Kaytsenna clients TCP w kaynadi Repository |
| RemoteRepository.java | JavaFX client kaytsift requête l serveur réseau |
| WebMain.java | Serveur HTTP dyal site w point d’entrée dyal API |

Main.java kayوجد onglets planning, recherche/demande w administration. load() kayjib données jdod. planning() katfiltri w katرتب réservations w katحسب occupation. search() katجيب les ressources disponibles. Boutons kaynadiw méthodes dyal Repository.

Csv.java kayqra fichier point-virgule, kay7terem guillemets, kayverifi colonnes, dates w ids. Site fih import ressources. Lcode kay9ra CSV dyal utilisateurs w réservations zada, walakin import MySQL men l’interface mفعّل ghir l ressources.

Rpc kat7wel les données l JSON. Avant JSON kaykteb nombre dyal bytes bach serveur y3ref fin katssali requête. RpcServer kayستقبل plusieurs clients, w kayختار l’opération b smitha, b7al search ou request.

## 6. Site web

index.html fih champs w boutons. style.css kayضبط couleurs, menu w formulaires. calendar.css kayضبط grille dyal nhar/simana. app.js kayجيب données w kayربط boutons b Java.

| Fonction f app.js | Chno katdir |
|---|---|
| api | Katsift requête l serveur Java |
| reloadData | Katjib utilisateurs, ressources, réservations w règles |
| renderCalendar | Katقسم réservations 3la ayam |
| renderTable | Katbayan planning f tableau |
| findResources | Katقلب 3la ressources libres |
| changeReservation | Katconfirmi, trefusi ou tcancel |
| importResources | Katقرا CSV w katsifto l Java |
| exportPlanning | Katوجد fichier CSV |

WebMain kayخدم site f localhost:8080. App.js kayposti l API. WebMain kayعيط l RpcServer.dispatch(), w had lméthode katوصل l Repository.

## 7. Base de données

database/schema.sql kayخلق database reservation_campus w 6 tables.

| Table | Chno fiha |
|---|---|
| utilisateur | Comptes démonstration w rôle |
| ressource | Salles, labos, matériel |
| reservation | Demandes w réservations |
| equipement | Matériel w quantité |
| indisponibilite | Périodes bloquées |
| regles | Durée maximale w délai minimum |

Foreign key katربط réservation b ressource w utilisateur li kaynin. UNIQUE katمنع email ou smiya/localisation يتعاودو. Check katمنع capacité khawya w date fin 9bel date début.

## 8. Exemple sahl l’oral

> Demandeur kayqelleb 3la salle w kaydir demande. Repository kaychecki dates, motif w disponibilité, w kayسجل demande en attente. Gestionnaire kayconfirmi ou yrefusi. F confirmation, MySQL kaylocki salle w kaychecki chevauchement f transaction bach ma tconfirmach jouj demandes f nafs créneau.
