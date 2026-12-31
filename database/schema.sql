CREATE DATABASE IF NOT EXISTS reservation_campus CHARACTER SET utf8mb4;
USE reservation_campus;
CREATE TABLE IF NOT EXISTS utilisateur (
 id INT AUTO_INCREMENT PRIMARY KEY, nom VARCHAR(120) NOT NULL, email VARCHAR(190) NOT NULL UNIQUE,
 role ENUM('DEMANDEUR','GESTIONNAIRE','ADMIN') NOT NULL
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS ressource (
 id INT AUTO_INCREMENT PRIMARY KEY, nom VARCHAR(120) NOT NULL,
 type ENUM('SALLE','LABORATOIRE','MATERIEL') NOT NULL, capacite INT NOT NULL CHECK(capacite>0),
 localisation VARCHAR(160) NOT NULL, etat ENUM('DISPONIBLE','MAINTENANCE','HORS_SERVICE') NOT NULL,
 UNIQUE(nom,localisation)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS equipement (
 id INT AUTO_INCREMENT PRIMARY KEY, ressource_id INT NOT NULL, designation VARCHAR(120) NOT NULL,
 quantite INT NOT NULL CHECK(quantite>0), FOREIGN KEY(ressource_id) REFERENCES ressource(id),
 UNIQUE(ressource_id,designation)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS reservation (
 id INT AUTO_INCREMENT PRIMARY KEY, ressource_id INT NOT NULL, utilisateur_id INT NOT NULL,
 debut DATETIME NOT NULL, fin DATETIME NOT NULL, motif VARCHAR(500) NOT NULL,
 statut ENUM('EN_ATTENTE','CONFIRMEE','REFUSEE','ANNULEE') NOT NULL,
 CHECK(fin>debut), FOREIGN KEY(ressource_id) REFERENCES ressource(id),
 FOREIGN KEY(utilisateur_id) REFERENCES utilisateur(id), INDEX planning(ressource_id,statut,debut,fin)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS indisponibilite (
 id INT AUTO_INCREMENT PRIMARY KEY, ressource_id INT NOT NULL, debut DATETIME NOT NULL,
 fin DATETIME NOT NULL, motif VARCHAR(500) NOT NULL, CHECK(fin>debut),
 FOREIGN KEY(ressource_id) REFERENCES ressource(id)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS regles (
 id INT PRIMARY KEY, duree_max INT NOT NULL CHECK(duree_max>0), delai_min INT NOT NULL CHECK(delai_min>=0)
) ENGINE=InnoDB;
INSERT IGNORE INTO regles VALUES(1,480,30);
INSERT IGNORE INTO utilisateur(id,nom,email,role) VALUES
 (1,'Ilyass Étudiant','amina@example.org','DEMANDEUR'),
 (2,'Youssef Gestionnaire','gestion@example.org','GESTIONNAIRE'),
 (3,'Ayman Administrateur','admin@example.org','ADMIN');
INSERT IGNORE INTO ressource(id,nom,type,capacite,localisation,etat) VALUES
 (1,'Salle Atlas','SALLE',35,'Bloc A · 101','DISPONIBLE'),
 (2,'Laboratoire Réseaux','LABORATOIRE',24,'Bloc B · 202','DISPONIBLE'),
 (3,'Vidéoprojecteur','MATERIEL',1,'Magasin A','DISPONIBLE');
INSERT IGNORE INTO equipement(id,ressource_id,designation,quantite) VALUES(1,1,'Écran',1);
