package hai704i.hotel.serveur.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Pannes et lenteur simulées, réglées par la configuration (comme au TP 3) :
 * hotel.latence-ms ralentit chaque appel, hotel.panne=true le rend indisponible.
 * C'est ce qui permet de lancer un hôtel « lent » sans toucher au code.
 */
@Component
public class Simulation {

    private final long latenceMs;
    private final boolean panne;

    Simulation(@Value("${hotel.latence-ms}") long latenceMs, @Value("${hotel.panne}") boolean panne) {
        this.latenceMs = latenceMs;
        this.panne = panne;
    }

    public void appliquer() {
        if (panne) {
            throw new RefusMetier(RefusMetier.Motif.INDISPONIBLE, "hôtel en panne");
        }
        if (latenceMs > 0) {
            try {
                Thread.sleep(latenceMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
