package hai704i.agence.service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import hai704i.agence.domaine.EchecHotel;
import hai704i.agence.domaine.ErreurHotel;
import hai704i.agence.domaine.PortHotel;
import hai704i.agence.domaine.Cause;
import hai704i.agence.domaine.ResultatHotel;
import hai704i.agence.domaine.Sejour;

/**
 * Une recherche en cours chez tous les hôtels.
 *
 * <p>Comment ça marche, simplement :
 * <ul>
 *   <li>on démarre UN fil (Thread) par hôtel : tous les hôtels sont donc interrogés en même temps ;</li>
 *   <li>chaque fil appelle son hôtel, puis dépose son résultat (des offres OU un échec) dans une
 *       « boîte aux lettres » (BlockingQueue) ;</li>
 *   <li>celui qui a lancé la recherche lit la boîte au fur et à mesure : il reçoit donc le résultat
 *       de chaque hôtel dès qu'il arrive, sans attendre le plus lent.</li>
 * </ul>
 * Aucune classe gRPC ici : on parle à des {@link PortHotel}.
 */
public class RechercheAgence {

    private final BlockingQueue<ResultatHotel> boite = new LinkedBlockingQueue<>();
    private final List<Thread> fils = new ArrayList<>();
    private final int nombreHotels;

    public RechercheAgence(List<PortHotel> hotels, Sejour sejour, Long prixMaxCentimes) {
        this.nombreHotels = hotels.size();
        for (PortHotel hotel : hotels) {
            Thread fil = new Thread(() -> interroger(hotel, sejour, prixMaxCentimes));
            fils.add(fil);
            fil.start();
        }
    }

    /** Ce que fait chaque fil : interroger un hôtel et déposer le résultat dans la boîte. */
    private void interroger(PortHotel hotel, Sejour sejour, Long prixMaxCentimes) {
        ResultatHotel resultat;
        try {
            resultat = ResultatHotel.succes(hotel.id(), hotel.rechercher(sejour, prixMaxCentimes));
        } catch (ErreurHotel e) {
            resultat = ResultatHotel.echec(
                    new EchecHotel(hotel.id(), e.getCauseHotel(), e.getStatut(), e.getMessage()));
        } catch (RuntimeException e) {
            // un bogue ne doit jamais laisser la recherche attendre pour rien
            resultat = ResultatHotel.echec(
                    new EchecHotel(hotel.id(), Cause.INATTENDU, "ERREUR", "erreur imprévue : " + e));
        }
        boite.add(resultat);
    }

    /** Combien d'hôtels sont interrogés (donc combien de résultats vont arriver en tout). */
    public int nombreHotels() {
        return nombreHotels;
    }

    /**
     * Attend au plus {@code attenteMs} millisecondes le prochain résultat.
     * Rend null si aucun hôtel n'a encore répondu : l'appelant peut alors regarder si le comparateur est parti.
     */
    public ResultatHotel attendreSuivant(long attenteMs) throws InterruptedException {
        return boite.poll(attenteMs, TimeUnit.MILLISECONDS);
    }

    /** Le comparateur a abandonné : on arrête de travailler pour rien. */
    public void arreter() {
        for (Thread fil : fils) {
            fil.interrupt();
        }
    }
}
