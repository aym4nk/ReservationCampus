package ma.campus;
import java.net.*;
import java.io.*;
import java.time.*;
import java.util.*;
import ma.campus.Model.*;
public class RemoteRepository extends Repository {
 private final String host;private final int port;
 public RemoteRepository(String host,int port){super(new Db());this.host=host;this.port=port;}
 private <T>T call(Class<T> type,String op,Object... args){
  try(var s=new Socket()){s.connect(new InetSocketAddress(host,port),5000);s.setSoTimeout(15000);
   Rpc.write(s.getOutputStream(),Map.of("op",op,"args",Arrays.asList(args)));
   var reply=Rpc.read(s.getInputStream());
   if(reply.has("error"))throw new IllegalArgumentException(reply.get("error").asText());
   return Rpc.JSON.treeToValue(reply.get("value"),type);
  }catch(IOException e){throw new IllegalStateException("Serveur : "+e.getMessage(),e);}
 }
 @Override public List<Utilisateur> users(){return Arrays.asList(call(Utilisateur[].class,"users"));}
 @Override public List<Ressource> resources(){return Arrays.asList(call(Ressource[].class,"resources"));}
 @Override public List<Reservation> reservations(){return Arrays.asList(call(Reservation[].class,"reservations"));}
 @Override public Regles rules(){return call(Regles.class,"rules");}
 @Override public List<Ressource> search(Type t,int cap,LocalDateTime a,LocalDateTime b){return Arrays.asList(call(Ressource[].class,"search",t,cap,a,b));}
 @Override public void request(int u,int r,LocalDateTime a,LocalDateTime b,String m){call(Boolean.class,"request",u,r,a,b,m);}
 @Override public void change(int u,int id,Statut s){call(Boolean.class,"change",u,id,s);}
 @Override public void edit(int u,int id,LocalDateTime a,LocalDateTime b,String m){call(Boolean.class,"edit",u,id,a,b,m);}
 @Override public void saveResource(int u,Ressource r){call(Boolean.class,"saveResource",u,r);}
 @Override public void rules(int u,int max,int min){call(Boolean.class,"setRules",u,max,min);}
 @Override public void block(int u,int r,LocalDateTime a,LocalDateTime b,String m){call(Boolean.class,"block",u,r,a,b,m);}
 @Override public void equipment(int u,int r,String name,int qty){call(Boolean.class,"equipment",u,r,name,qty);}
 @Override public void importResources(int u,List<Ressource> list){call(Boolean.class,"import",u,list);}
}
