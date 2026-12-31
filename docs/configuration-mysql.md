# Configuration MySQL

L'application utilise la même instance MySQL que MySQL Workbench. Le fichier `db.properties` contient les valeurs par défaut, mais le mot de passe ne doit pas être enregistré dans le projet.

Avant de démarrer l'application, définir le mot de passe du compte utilisé dans Workbench :

```powershell
$env:CAMPUS_DB_USER = "root"
$env:CAMPUS_DB_PASSWORD = "votre_mot_de_passe_workbench"
```

Puis lancer `WebMain` depuis Eclipse ou avec Maven. Les variables `CAMPUS_DB_URL`, `CAMPUS_DB_USER` et `CAMPUS_DB_PASSWORD` sont prioritaires sur `db.properties`.

Si la base n'existe pas encore, exécuter `database/schema.sql` dans Workbench.
