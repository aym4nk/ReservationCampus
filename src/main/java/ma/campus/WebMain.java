package ma.campus;
import com.sun.net.httpserver.*;
import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
public class WebMain {
 private final RpcServer service=new RpcServer();
 private void reply(HttpExchange e,int code,String type,byte[] data)throws IOException{
  e.getResponseHeaders().set("Content-Type",type);e.sendResponseHeaders(code,data.length);
  try(var out=e.getResponseBody()){out.write(data);}
 }
 private void api(HttpExchange e)throws IOException{
  if(!e.getRequestMethod().equals("POST")){reply(e,405,"text/plain",new byte[0]);return;}
  Map<String,Object> result=new HashMap<>();int code=200;
  try{
   byte[] bytes=e.getRequestBody().readNBytes(1_000_001);
   if(bytes.length>1_000_000)throw new IllegalArgumentException("Requête trop volumineuse");
   var req=Rpc.JSON.readTree(bytes);
   result.put("value",service.dispatch(req.path("op").asText(),req.path("args")));
  }catch(Exception ex){code=400;result.put("error",Objects.toString(ex.getMessage(),"Erreur"));}
  reply(e,code,"application/json; charset=utf-8",Rpc.JSON.writeValueAsBytes(result));
 }
 private void page(HttpExchange e)throws IOException{
  String path=e.getRequestURI().getPath();
  String file=switch(path){case "/"->"index.html";case "/app.js"->"app.js";case "/style.css"->"style.css";case "/calendar.css"->"calendar.css";default->null;};
  if(file==null){reply(e,404,"text/plain",new byte[0]);return;}
  try(var in=WebMain.class.getResourceAsStream("/web/"+file)){
   if(in==null){reply(e,404,"text/plain",new byte[0]);return;}
   String type=file.endsWith(".html")?"text/html":file.endsWith(".js")?"text/javascript":"text/css";
   reply(e,200,type+"; charset=utf-8",in.readAllBytes());
  }
 }
 static HttpServer start(int port)throws IOException{
  var app=new WebMain();
  var server=HttpServer.create(new InetSocketAddress("127.0.0.1",port),0);
  server.createContext("/api",app::api);server.createContext("/",app::page);
  server.setExecutor(Executors.newFixedThreadPool(8));server.start();
  return server;
 }
 public static void main(String[] args)throws IOException{
  int port=args.length==0?8080:Integer.parseInt(args[0]);start(port);
  System.out.println("Campus : http://localhost:"+port);
 }
}
