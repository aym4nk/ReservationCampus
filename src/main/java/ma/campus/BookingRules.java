package ma.campus;
import java.time.*;
public final class BookingRules {
 private BookingRules(){}
 public static boolean overlaps(LocalDateTime a,LocalDateTime b,LocalDateTime c,LocalDateTime d){
  return a.isBefore(d)&&b.isAfter(c);
 }
 public static void validate(LocalDateTime start,LocalDateTime end,String motif,int max,int delay,LocalDateTime now){
  if(start==null||end==null||!end.isAfter(start))throw new IllegalArgumentException("La fin doit suivre le début");
  if(motif==null||motif.isBlank()||motif.length()>500)throw new IllegalArgumentException("Motif requis (500 caractères maximum)");
  if(Duration.between(start,end).compareTo(Duration.ofMinutes(max))>0)throw new IllegalArgumentException("Durée maximale dépassée");
  if(start.isBefore(now.plusMinutes(delay)))throw new IllegalArgumentException("Délai minimal non respecté");
 }
}
