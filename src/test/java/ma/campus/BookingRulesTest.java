package ma.campus;
import org.junit.jupiter.api.Test;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;
class BookingRulesTest {
 final LocalDateTime t=LocalDateTime.of(2030,1,1,9,0);
 @Test void overlappingAndAdjacent(){
  assertTrue(BookingRules.overlaps(t,t.plusHours(2),t.plusHours(1),t.plusHours(3)));
  assertFalse(BookingRules.overlaps(t,t.plusHours(1),t.plusHours(1),t.plusHours(2)));
 }
 @Test void invalidOrderAndRules(){
  assertThrows(IllegalArgumentException.class,()->BookingRules.validate(t,t.minusMinutes(1),"Cours",60,0,t));
  assertThrows(IllegalArgumentException.class,()->BookingRules.validate(t,t.plusHours(2),"Cours",60,0,t));
  assertThrows(IllegalArgumentException.class,()->BookingRules.validate(t,t.plusHours(1),"Cours",60,30,t));
  assertThrows(IllegalArgumentException.class,()->BookingRules.validate(t,t.plusHours(1)," ",60,0,t));
  assertDoesNotThrow(()->BookingRules.validate(t,t.plusHours(1),"Cours",60,0,t));
 }
 @Test void csvQuotes(){
  assertEquals(java.util.List.of("a;b","c\"d"),Csv.parse("\"a;b\";\"c\"\"d\""));
  assertThrows(IllegalArgumentException.class,()->Csv.parse("\"incomplet"));
 }
}
