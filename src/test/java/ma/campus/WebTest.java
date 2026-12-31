package ma.campus;
import org.junit.jupiter.api.Test;
import java.net.*;
import java.net.http.*;
import java.time.*;
import ma.campus.Model.*;
import static org.junit.jupiter.api.Assertions.*;
class WebTest {
 @Test void staticPageAndInvalidOperation()throws Exception{
  var server=WebMain.start(0);
  try(var client=HttpClient.newHttpClient()){
   String base="http://127.0.0.1:"+server.getAddress().getPort();
   var page=client.send(HttpRequest.newBuilder(URI.create(base+"/")).GET().build(),HttpResponse.BodyHandlers.ofString());
   assertEquals(200,page.statusCode());assertTrue(page.body().contains("Planning"));
   var req=HttpRequest.newBuilder(URI.create(base+"/api")).POST(HttpRequest.BodyPublishers.ofString("{\"op\":\"inconnue\",\"args\":[]}")).build();
   var response=client.send(req,HttpResponse.BodyHandlers.ofString());
   assertEquals(400,response.statusCode());assertTrue(response.body().contains("Opération inconnue"));
  }finally{server.stop(0);((java.util.concurrent.ExecutorService)server.getExecutor()).shutdownNow();}
 }
 @Test void jsonDatesRoundTrip()throws Exception{
  var r=new Reservation(1,2,3,LocalDateTime.of(2030,1,1,9,0),LocalDateTime.of(2030,1,1,10,0),"Cours",Statut.EN_ATTENTE);
  assertEquals(r,Rpc.JSON.readValue(Rpc.JSON.writeValueAsBytes(r),Reservation.class));
 }
}
