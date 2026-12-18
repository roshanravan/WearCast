import com.wearcast.app.OfflineAstronomyKt;
import java.time.*;
public class AstronomyReference {
 public static void main(String[] args) {
  var zone=ZoneId.of(args[2]); var instant=LocalDate.parse(args[3]).atTime(12,0).atZone(zone).toInstant();
  long start=System.nanoTime(); var values=OfflineAstronomyKt.astronomyValues(Double.parseDouble(args[0]),Double.parseDouble(args[1]),zone,instant);
  values.forEach((k,v)->System.out.println(k+"="+v));System.out.println("elapsed_ms="+(System.nanoTime()-start)/1e6);
 }
}
