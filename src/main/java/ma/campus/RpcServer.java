package ma.campus;
import com.fasterxml.jackson.databind.*;
import java.net.*;
import java.io.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import ma.campus.Model.*;
public class RpcServer {
 private final Repository repo=new Repository(new Db());
 private final ExecutorService pool=Executors.newFixedThreadPool(8);
 private <T>T arg(JsonNode a,int i,Class<T> type)throws IOException{return Rpc.JSON.treeToValue(a.get(i),type);}
 private int num(JsonNode a,int i){return a.get(i).intValue();}
 Object dispatch(String op,JsonNode a)throws IOException{
  switch(op){
   case "users":return repo.users();
   case "resources":return repo.resources();
   case "reservations":return repo.reservations();
   case "rules":return repo.rules();
   case "search":return repo.search(arg(a,0,Type.class),num(a,1),arg(a,2,LocalDateTime.class),arg(a,3,LocalDateTime.class));
   case "request":repo.request(num(a,0),num(a,1),arg(a,2,LocalDateTime.class),arg(a,3,LocalDateTime.class),arg(a,4,String.class));break;
   case "change":repo.change(num(a,0),num(a,1),arg(a,2,Statut.class));break;
   case "edit":repo.edit(num(a,0),num(a,1),arg(a,2,LocalDateTime.class),arg(a,3,LocalDateTime.class),arg(a,4,String.class));break;
   case "saveResource":repo.saveResource(num(a,0),arg(a,1,Ressource.class));break;
   case "setRules":repo.rules(num(a,0),num(a,1),num(a,2));break;
   case "block":repo.block(num(a,0),num(a,1),arg(a,2,LocalDateTime.class),arg(a,3,LocalDateTime.class),arg(a,4,String.class));break;
   case "equipment":repo.equipment(num(a,0),num(a,1),arg(a,2,String.class),num(a,3));break;
   case "import":
    var list=new ArrayList<Ressource>();for(var item:a.get(1))list.add(Rpc.JSON.treeToValue(item,Ressource.class));
    repo.importResources(num(a,0),list);break;
   default:throw new IllegalArgumentException("Opération inconnue");
  }return true;
 }
 private void handle(Socket socket){
  try(socket){socket.setSoTimeout(15000);var req=Rpc.read(socket.getInputStream());
   Map<String,Object> reply=new HashMap<>();
   try{reply.put("value",dispatch(req.path("op").asText(),req.path("args")));}
   catch(RuntimeException|IOException e){reply.put("error",Objects.toString(e.getMessage(),"Erreur"));}
   Rpc.write(socket.getOutputStream(),reply);
  }catch(IOException|RuntimeException e){System.err.println("Client : "+e.getMessage());}
 }
 public void serve(int port)throws IOException{
  try(var server=new ServerSocket(port)){System.out.println("Serveur Campus · port "+port);
   while(!server.isClosed()){var s=server.accept();pool.submit(()->handle(s));}
  }finally{pool.shutdown();}
 }
 public static void main(String[] args)throws IOException{new RpcServer().serve(args.length==0?5051:Integer.parseInt(args[0]));}
}
