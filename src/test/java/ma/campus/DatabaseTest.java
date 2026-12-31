package ma.campus;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import ma.campus.Model.*;
import static org.junit.jupiter.api.Assertions.*;
@EnabledIfEnvironmentVariable(named="CAMPUS_DB_TEST",matches="true")
class DatabaseTest {
 @Test void concurrentConfirmationCancellationAndRoles()throws Exception{
  var db=new Db();var repo=new Repository(db);
  int admin=repo.users().stream().filter(u->u.role()==Role.ADMIN).findFirst().orElseThrow().id();
  int manager=repo.users().stream().filter(u->u.role()==Role.GESTIONNAIRE).findFirst().orElseThrow().id();
  int requester=repo.users().stream().filter(u->u.role()==Role.DEMANDEUR).findFirst().orElseThrow().id();
  String name="Test-"+UUID.randomUUID();
  repo.saveResource(admin,new Ressource(0,name,Type.SALLE,10,"Test",Etat.DISPONIBLE));
  int rid=repo.resources().stream().filter(r->r.nom().equals(name)).findFirst().orElseThrow().id();
  try{
   var start=LocalDateTime.now().plusDays(2).plusMinutes(repo.rules().delaiMinMinutes()).withNano(0);
   var end=start.plusMinutes(Math.min(10,repo.rules().dureeMaxMinutes()));
   assertThrows(IllegalArgumentException.class,()->repo.request(requester,rid,end,start,"Erreur"));
   repo.request(requester,rid,start,end,"A");repo.request(requester,rid,start,end,"B");
   var ids=repo.reservations().stream().filter(r->r.ressourceId()==rid).map(Reservation::id).toList();
   assertEquals(2,ids.size());
   assertThrows(IllegalArgumentException.class,()->repo.change(requester,ids.getFirst(),Statut.CONFIRMEE));
   var gate=new CountDownLatch(1);
   try(var pool=Executors.newFixedThreadPool(2)){
    var futures=ids.stream().map(id->pool.submit(()->{gate.await();try{repo.change(manager,id,Statut.CONFIRMEE);return true;}catch(IllegalArgumentException e){return false;}})).toList();
    gate.countDown();int accepted=0;for(var f:futures)if(f.get())accepted++;
    assertEquals(1,accepted);
   }
   int confirmed=repo.reservations().stream().filter(r->r.ressourceId()==rid&&r.statut()==Statut.CONFIRMEE).findFirst().orElseThrow().id();
   repo.change(manager,confirmed,Statut.ANNULEE);
   assertTrue(repo.search(Type.SALLE,1,start,end).stream().anyMatch(r->r.id()==rid));
  }finally{
   try(var c=db.open();var p=c.prepareStatement("DELETE FROM reservation WHERE ressource_id=?");var q=c.prepareStatement("DELETE FROM ressource WHERE id=?")){
    c.setAutoCommit(false);try{p.setInt(1,rid);p.executeUpdate();q.setInt(1,rid);q.executeUpdate();c.commit();}catch(Exception e){c.rollback();throw e;}
   }
  }
 }
}
