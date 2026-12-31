package ma.campus;
import java.sql.*;
import java.time.*;
import java.util.*;
import ma.campus.Model.*;
public class Repository {
 private final Db db;
 public Repository(Db db){this.db=db;}
 @FunctionalInterface interface Work<T>{T run(Connection c)throws SQLException;}
 private <T>T read(Work<T>w){try(var c=db.open()){return w.run(c);}catch(SQLException e){throw new IllegalStateException("Base de données : "+e.getMessage(),e);}}
 private <T>T tx(Work<T>w){return read(c->{c.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);c.setAutoCommit(false);try{T v=w.run(c);c.commit();return v;}catch(SQLException|RuntimeException e){c.rollback();throw e;}finally{c.setAutoCommit(true);}});}
 private PreparedStatement stmt(Connection c,String sql,Object... args)throws SQLException {
  var p=c.prepareStatement(sql);
  for(int i=0;i<args.length;i++)p.setObject(i+1,args[i] instanceof Enum<?> e?e.name():args[i]);
  return p;
 }
 private int update(Connection c,String sql,Object... args)throws SQLException {try(var p=stmt(c,sql,args)){return p.executeUpdate();}}
 private int scalar(Connection c,String sql,Object... args)throws SQLException {try(var p=stmt(c,sql,args);var r=p.executeQuery()){if(!r.next())throw new IllegalArgumentException("Élément introuvable");return r.getInt(1);}}
 private void lock(Connection c,int id)throws SQLException {scalar(c,"SELECT id FROM ressource WHERE id=? FOR UPDATE",id);}
 private Utilisateur user(Connection c,int id)throws SQLException {
  try(var p=stmt(c,"SELECT * FROM utilisateur WHERE id=?",id);var r=p.executeQuery()){
   if(!r.next())throw new IllegalArgumentException("Utilisateur inconnu");
   return new Utilisateur(id,r.getString("nom"),r.getString("email"),Role.valueOf(r.getString("role")));
  }
 }
 public List<Utilisateur> users(){return read(c->{var a=new ArrayList<Utilisateur>();try(var p=stmt(c,"SELECT * FROM utilisateur ORDER BY nom");var r=p.executeQuery()){
  while(r.next())a.add(new Utilisateur(r.getInt("id"),r.getString("nom"),r.getString("email"),Role.valueOf(r.getString("role"))));}return a;});}
 public List<Ressource> resources(){return read(c->{var a=new ArrayList<Ressource>();try(var p=stmt(c,"SELECT * FROM ressource ORDER BY nom");var r=p.executeQuery()){
  while(r.next())a.add(new Ressource(r.getInt("id"),r.getString("nom"),Type.valueOf(r.getString("type")),r.getInt("capacite"),r.getString("localisation"),Etat.valueOf(r.getString("etat"))));}return a;});}
 private Reservation map(ResultSet r)throws SQLException{return new Reservation(r.getInt("id"),r.getInt("ressource_id"),r.getInt("utilisateur_id"),r.getTimestamp("debut").toLocalDateTime(),r.getTimestamp("fin").toLocalDateTime(),r.getString("motif"),Statut.valueOf(r.getString("statut")));}
 public List<Reservation> reservations(){return read(c->{var a=new ArrayList<Reservation>();try(var p=stmt(c,"SELECT * FROM reservation ORDER BY debut");var r=p.executeQuery()){while(r.next())a.add(map(r));}return a;});}
 private Reservation reservation(Connection c,int id)throws SQLException {
  try(var p=stmt(c,"SELECT * FROM reservation WHERE id=? FOR UPDATE",id);var r=p.executeQuery()){if(!r.next())throw new IllegalArgumentException("Réservation inconnue");return map(r);}
 }
 private void validate(Connection c,int rid,LocalDateTime debut,LocalDateTime fin,String motif,int exclude)throws SQLException {
  if(scalar(c,"SELECT COUNT(*) FROM ressource WHERE id=? AND etat='DISPONIBLE'",rid)==0)throw new IllegalArgumentException("Ressource indisponible");
  int max=scalar(c,"SELECT duree_max FROM regles WHERE id=1"), delay=scalar(c,"SELECT delai_min FROM regles WHERE id=1");
  BookingRules.validate(debut,fin,motif,max,delay,LocalDateTime.now());
  if(scalar(c,"SELECT COUNT(*) FROM indisponibilite WHERE ressource_id=? AND debut<? AND fin>?",rid,fin,debut)>0)throw new IllegalArgumentException("Période indisponible");
  if(scalar(c,"SELECT COUNT(*) FROM reservation WHERE ressource_id=? AND statut='CONFIRMEE' AND debut<? AND fin>? AND id<>?",rid,fin,debut,exclude)>0)throw new IllegalArgumentException("Conflit horaire");
 }
 public void request(int uid,int rid,LocalDateTime debut,LocalDateTime fin,String motif){
  tx(c->{user(c,uid);lock(c,rid);validate(c,rid,debut,fin,motif,0);
   update(c,"INSERT INTO reservation(ressource_id,utilisateur_id,debut,fin,motif,statut) VALUES(?,?,?,?,?,'EN_ATTENTE')",rid,uid,debut,fin,motif);return null;});
 }
 public void change(int uid,int id,Statut target){
  tx(c->{var u=user(c,uid);var r=reservation(c,id);
   if(target==Statut.ANNULEE){if(u.id()!=r.utilisateurId()&&u.role()==Role.DEMANDEUR)throw new IllegalArgumentException("Action non autorisée");
    if(r.statut()!=Statut.EN_ATTENTE&&r.statut()!=Statut.CONFIRMEE)throw new IllegalArgumentException("Statut terminal");
   }else if(target==Statut.CONFIRMEE||target==Statut.REFUSEE){
    if(u.role()==Role.DEMANDEUR)throw new IllegalArgumentException("Validation non autorisée");
    if(r.statut()!=Statut.EN_ATTENTE)throw new IllegalArgumentException("Demande déjà traitée");
    if(target==Statut.CONFIRMEE){lock(c,r.ressourceId());validate(c,r.ressourceId(),r.debut(),r.fin(),r.motif(),id);}
   }else throw new IllegalArgumentException("Transition invalide");
   update(c,"UPDATE reservation SET statut=? WHERE id=?",target,id);return null;});
 }
 public void edit(int uid,int id,LocalDateTime debut,LocalDateTime fin,String motif){
  tx(c->{var u=user(c,uid);var r=reservation(c,id);
   if(u.id()!=r.utilisateurId()||r.statut()!=Statut.EN_ATTENTE)throw new IllegalArgumentException("Seule une demande personnelle en attente est modifiable");
   lock(c,r.ressourceId());validate(c,r.ressourceId(),debut,fin,motif,id);
   update(c,"UPDATE reservation SET debut=?,fin=?,motif=? WHERE id=?",debut,fin,motif,id);return null;});
 }
 private void admin(Connection c,int uid)throws SQLException {if(user(c,uid).role()!=Role.ADMIN)throw new IllegalArgumentException("Accès administrateur requis");}
 public void saveResource(int uid,Ressource r){tx(c->{admin(c,uid);
  if(r.nom().isBlank()||r.localisation().isBlank()||r.capacite()<1)throw new IllegalArgumentException("Champs ressource invalides");
  if(r.id()==0)update(c,"INSERT INTO ressource(nom,type,capacite,localisation,etat) VALUES(?,?,?,?,?)",r.nom(),r.type(),r.capacite(),r.localisation(),r.etat());
  else {lock(c,r.id());update(c,"UPDATE ressource SET nom=?,type=?,capacite=?,localisation=?,etat=? WHERE id=?",r.nom(),r.type(),r.capacite(),r.localisation(),r.etat(),r.id());}return null;});}
 public Regles rules(){return read(c->new Regles(scalar(c,"SELECT duree_max FROM regles WHERE id=1"),scalar(c,"SELECT delai_min FROM regles WHERE id=1")));}
 public void rules(int uid,int max,int delay){tx(c->{admin(c,uid);if(max<1||delay<0)throw new IllegalArgumentException("Règles invalides");update(c,"UPDATE regles SET duree_max=?,delai_min=? WHERE id=1",max,delay);return null;});}
 public void block(int uid,int rid,LocalDateTime start,LocalDateTime end,String motif){tx(c->{admin(c,uid);lock(c,rid);
  if(!end.isAfter(start)||motif.isBlank())throw new IllegalArgumentException("Période invalide");
  if(scalar(c,"SELECT COUNT(*) FROM reservation WHERE ressource_id=? AND statut='CONFIRMEE' AND debut<? AND fin>?",rid,end,start)>0)throw new IllegalArgumentException("Réservation confirmée sur cette période");
  update(c,"INSERT INTO indisponibilite(ressource_id,debut,fin,motif) VALUES(?,?,?,?)",rid,start,end,motif);return null;});}
 public void equipment(int uid,int rid,String name,int qty){tx(c->{admin(c,uid);if(name.isBlank()||qty<1)throw new IllegalArgumentException("Équipement invalide");update(c,"INSERT INTO equipement(ressource_id,designation,quantite) VALUES(?,?,?)",rid,name,qty);return null;});}
 public void importResources(int uid,List<Ressource> list){tx(c->{admin(c,uid);
  for(var r:list){
   if(r.nom().isBlank()||r.localisation().isBlank()||r.capacite()<1)throw new IllegalArgumentException("Ressource invalide");
   if(scalar(c,"SELECT COUNT(*) FROM ressource WHERE id=?",r.id())>0){
    lock(c,r.id());update(c,"UPDATE ressource SET nom=?,type=?,capacite=?,localisation=?,etat=? WHERE id=?",r.nom(),r.type(),r.capacite(),r.localisation(),r.etat(),r.id());
   }else update(c,"INSERT INTO ressource(id,nom,type,capacite,localisation,etat) VALUES(?,?,?,?,?,?)",r.id(),r.nom(),r.type(),r.capacite(),r.localisation(),r.etat());
  }return null;});}
 public List<Ressource> search(Type type,int capacity,LocalDateTime start,LocalDateTime end){
  if(!end.isAfter(start))throw new IllegalArgumentException("Créneau invalide");
  return read(c->{var busy=new HashSet<Integer>();try(var p=stmt(c,"SELECT ressource_id FROM reservation WHERE statut='CONFIRMEE' AND debut<? AND fin>? UNION SELECT ressource_id FROM indisponibilite WHERE debut<? AND fin>?",end,start,end,start);var r=p.executeQuery()){while(r.next())busy.add(r.getInt(1));}
   return resources().stream().filter(r->r.etat()==Etat.DISPONIBLE && (type==null||r.type()==type)&&r.capacite()>=capacity&&!busy.contains(r.id())).sorted(Comparator.comparing(Ressource::nom)).toList();});
 }
}
