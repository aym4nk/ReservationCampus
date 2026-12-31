package ma.campus;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.io.*;
import java.time.*;
import java.util.*;
import ma.campus.Model.*;
public class Csv {
 // Semicolon-separated CSV with quoted fields and escaped quotes.
 static List<String> parse(String line){
  var fields=new ArrayList<String>();var b=new StringBuilder();boolean q=false;
  for(int i=0;i<line.length();i++){char c=line.charAt(i);
   if(c=='"'){if(q&&i+1<line.length()&&line.charAt(i+1)=='"'){b.append('"');i++;}else q=!q;}
   else if(c==';'&&!q){fields.add(b.toString());b.setLength(0);}else b.append(c);
  }if(q)throw new IllegalArgumentException("Guillemets CSV incomplets");fields.add(b.toString());return fields;
 }
 static String quote(Object o){
  String q=Character.toString(34);
  return q+String.valueOf(o).replace(q,q+q).replace((char)10,' ').replace((char)13,' ')+q;
 }
 static List<List<String>> rows(Path p,String header)throws IOException{
  var lines=Files.readAllLines(p,StandardCharsets.UTF_8);
  if(lines.isEmpty()||!lines.getFirst().replace("﻿","").equals(header))throw new IllegalArgumentException("En-tête CSV invalide");
  return lines.stream().skip(1).filter(s->!s.isBlank()).map(Csv::parse).toList();
 }
 static int positive(String s){int n=Integer.parseInt(s);if(n<1)throw new IllegalArgumentException("Identifiant ou capacité invalide");return n;}
 public static List<Ressource> resources(Path p)throws IOException{
  var ids=new HashSet<Integer>();var out=new ArrayList<Ressource>();
  for(var a:rows(p,"id;nom;type;capacite;localisation;etat")){
   if(a.size()!=6)throw new IllegalArgumentException("Nombre de colonnes invalide");
   int id=positive(a.get(0));if(!ids.add(id))throw new IllegalArgumentException("Identifiant dupliqué");
   if(a.get(1).isBlank()||a.get(4).isBlank())throw new IllegalArgumentException("Nom et localisation requis");
   out.add(new Ressource(id,a.get(1),Type.valueOf(a.get(2)),positive(a.get(3)),a.get(4),Etat.valueOf(a.get(5))));
  }return out;
 }
 public static List<Utilisateur> users(Path p)throws IOException{
  var ids=new HashSet<Integer>();var emails=new HashSet<String>();var out=new ArrayList<Utilisateur>();
  for(var a:rows(p,"id;nom;email;role")){
   if(a.size()!=4)throw new IllegalArgumentException("Colonnes utilisateur invalides");
   int id=positive(a.get(0));if(!ids.add(id)||!emails.add(a.get(2).toLowerCase(Locale.ROOT))||!a.get(2).contains("@"))throw new IllegalArgumentException("Utilisateur invalide");
   out.add(new Utilisateur(id,a.get(1),a.get(2),Role.valueOf(a.get(3))));
  }return out;
 }
 public static List<Reservation> reservations(Path p,Set<Integer> resources,Set<Integer> users)throws IOException{
  var ids=new HashSet<Integer>();var out=new ArrayList<Reservation>();
  for(var a:rows(p,"id;ressourceId;utilisateurId;debut;fin;motif;statut")){
   if(a.size()!=7)throw new IllegalArgumentException("Colonnes réservation invalides");
   int id=positive(a.get(0)),rid=positive(a.get(1)),uid=positive(a.get(2));
   var start=LocalDateTime.parse(a.get(3));var end=LocalDateTime.parse(a.get(4));
   if(!ids.add(id)||!resources.contains(rid)||!users.contains(uid)||!end.isAfter(start)||a.get(5).isBlank())throw new IllegalArgumentException("Réservation invalide");
   out.add(new Reservation(id,rid,uid,start,end,a.get(5),Statut.valueOf(a.get(6))));
  }return out;
 }
 public static void export(Path path,List<Reservation> list)throws IOException{
  var lines=new ArrayList<String>();lines.add("id;ressourceId;utilisateurId;debut;fin;motif;statut");
  for(var r:list)lines.add(String.join(";",List.of(r.id(),r.ressourceId(),r.utilisateurId(),r.debut(),r.fin(),r.motif(),r.statut()).stream().map(Csv::quote).toList()));
  Files.write(path,lines,StandardCharsets.UTF_8);
 }
}
