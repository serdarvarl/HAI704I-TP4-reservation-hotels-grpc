package hai704i.agence;

import java.util.ArrayList;
import java.util.List;

import hai704i.agence.domaine.OffreAgence;
import hai704i.agence.domaine.ResultatHotel;
import hai704i.agence.domaine.Sejour;
import hai704i.agence.service.AgenceMetier;
import hai704i.agence.service.RechercheAgence;

/**
 * A4 : une recherche sans serveur, pour voir l'agence cliente des hôtels.
 * Lancer : java -jar agence.jar [fichier.properties] --demo
 * Affiche les offres obtenues et la liste nommée de ce qui a échoué, avec la cause.
 */
public class Demonstration {

    static void lancer(AgenceMetier metier, Configuration config, int nbHotels) throws InterruptedException {
        Sejour sejour = new Sejour("2027-02-10", "2027-02-13", 2);
        System.out.println("Agence " + config.id() + " : recherche " + sejour.arrivee() + " -> "
                + sejour.depart() + ", " + sejour.personnes() + " personne(s), deadline "
                + config.deadlineMs() + " ms, " + nbHotels + " hôtel(s)");
        long debut = System.currentTimeMillis();

        RechercheAgence recherche = metier.lancerRecherche(sejour, null);
        List<ResultatHotel> resultats = new ArrayList<>();
        while (resultats.size() < recherche.nombreHotels()) {
            ResultatHotel r = recherche.attendreSuivant(100);
            if (r == null) {
                continue; // personne n'a encore répondu
            }
            resultats.add(r);
            // affiché dès qu'un hôtel répond : le lent arrive en dernier
            long t = System.currentTimeMillis() - debut;
            if (r.aEchoue()) {
                System.out.printf("  [%5d ms] %s : ECHEC %s (%s) %s%n", t, r.hotelId(),
                        r.echec().cause(), r.echec().statut(), r.echec().detail());
            } else {
                System.out.printf("  [%5d ms] %s : %d offre(s)%n", t, r.hotelId(), r.offres().size());
            }
        }

        System.out.println("Offres obtenues :");
        for (ResultatHotel r : resultats) {
            for (OffreAgence o : r.offres()) {
                System.out.printf("  %-10s %-9s %d lit(s)  %s  (%s)%n",
                        o.identifiant(), o.typeChambre(), o.lits(), euros(o.prixSejourCentimes()), o.hotelNom());
            }
        }
        System.out.println("Hôtels qui n'ont pas répondu :");
        for (ResultatHotel r : resultats) {
            if (r.aEchoue()) {
                System.out.println("  " + r.hotelId() + " : " + r.echec().cause() + " - " + r.echec().detail());
            }
        }
        System.out.println("Total : " + (System.currentTimeMillis() - debut) + " ms");
    }

    /** Sur le réseau le prix est en centimes (entier) ; on ne le met en euros que pour l'affichage. */
    static String euros(long centimes) {
        return String.format("%d,%02d EUR", centimes / 100, centimes % 100);
    }
}
