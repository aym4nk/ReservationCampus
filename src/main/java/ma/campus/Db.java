package ma.campus;
import java.sql.*;
import java.util.Properties;
public class Db {
 public Connection open() throws SQLException {
  try {
   Class.forName("com.mysql.cj.jdbc.Driver");
  } catch (ClassNotFoundException e) {
   throw new SQLException("Pilote MySQL JDBC introuvable",e);
  }
  Properties p=new Properties();
  try(var in=Db.class.getResourceAsStream("/db.properties")) { if(in!=null)p.load(in); }
  catch(java.io.IOException e){throw new SQLException(e);}
  String url=value("CAMPUS_DB_URL","db.url",p);
  String user=value("CAMPUS_DB_USER","db.user",p);
  String password=value("CAMPUS_DB_PASSWORD","db.password",p);
  try {
   return DriverManager.getConnection(url,user,password);
  } catch (SQLException e) {
   if (e.getErrorCode()==1045 && password.isBlank()) {
    throw new SQLException("MySQL refuse root sans mot de passe. Configurez CAMPUS_DB_PASSWORD avec le mot de passe utilisé dans Workbench.",e);
   }
   throw e;
  }
 }

 private static String value(String environment,String property,Properties defaults) {
  String system=System.getProperty(environment);
  if(system!=null)return system;
  String env=System.getenv(environment);
  if(env!=null)return env;
  return defaults.getProperty(property,"");
 }
}
