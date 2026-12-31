package ma.campus;
import java.time.LocalDateTime;
public final class Model {
 private Model() {}
 public enum Role { DEMANDEUR, GESTIONNAIRE, ADMIN }
 public enum Etat { DISPONIBLE, MAINTENANCE, HORS_SERVICE }
 public enum Statut { EN_ATTENTE, CONFIRMEE, REFUSEE, ANNULEE }
 public enum Type { SALLE, LABORATOIRE, MATERIEL }
 public record Ressource(int id,String nom,Type type,int capacite,String localisation,Etat etat) {
  public String toString(){return nom+" · "+type+" (#"+id+")";}
 }
 public record Utilisateur(int id,String nom,String email,Role role) {
  public String toString(){return nom+" · "+role;}
 }
 public record Reservation(int id,int ressourceId,int utilisateurId,LocalDateTime debut,LocalDateTime fin,String motif,Statut statut) {}
 public record Equipement(int id,int ressourceId,String designation,int quantite) {}
 public record Indisponibilite(int id,int ressourceId,LocalDateTime debut,LocalDateTime fin,String motif) {}
 public record Regles(int dureeMaxMinutes,int delaiMinMinutes) {}
}
