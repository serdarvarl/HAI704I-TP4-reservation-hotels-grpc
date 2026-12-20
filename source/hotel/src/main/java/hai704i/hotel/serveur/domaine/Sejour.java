package hai704i.hotel.serveur.domaine;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Un séjour demandé : deux dates civiles et un nombre de personnes. */
public record Sejour(LocalDate arrivee, LocalDate depart, int personnes) {

    public long nuits() {
        return ChronoUnit.DAYS.between(arrivee, depart);
    }
}
