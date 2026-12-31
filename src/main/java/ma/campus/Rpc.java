package ma.campus;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.io.*;
public final class Rpc {
 private Rpc(){}
 static final ObjectMapper JSON=new ObjectMapper().registerModule(new JavaTimeModule())
  .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
 static JsonNode read(InputStream in)throws IOException{
  var data=new DataInputStream(in);int n=data.readInt();
  if(n<1||n>8_000_000)throw new IOException("Taille de message invalide");
  byte[] b=new byte[n];data.readFully(b);return JSON.readTree(b);
 }
 static void write(OutputStream out,Object value)throws IOException{
  byte[] b=JSON.writeValueAsBytes(value);if(b.length>8_000_000)throw new IOException("Message trop volumineux");
  var data=new DataOutputStream(out);data.writeInt(b.length);data.write(b);data.flush();
 }
}
