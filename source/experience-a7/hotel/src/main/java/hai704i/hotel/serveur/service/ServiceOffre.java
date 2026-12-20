package hai704i.hotel.serveur.service;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import hai704i.hotel.serveur.depot.ChambreDepot;
import hai704i.hotel.serveur.depot.ReservationDepot;
import hai704i.hotel.serveur.domaine.Agence;
import hai704i.hotel.serveur.domaine.Chambre;
import hai704i.hotel.serveur.domaine.Offre;
import hai704i.hotel.serveur.domaine.Photo;
import hai704i.hotel.serveur.domaine.Sejour;
import hai704i.hotel.serveur.service.RefusMetier.Motif;

/** Rechercher et consulter des offres, et montrer la chambre. Aucune notion de gRPC ici. */
@Service
public class ServiceOffre {

    private final ChambreDepot chambres;
    private final ReservationDepot reservations;
    private final Simulation simulation;

    ServiceOffre(ChambreDepot chambres, ReservationDepot reservations, Simulation simulation) {
        this.chambres = chambres;
        this.reservations = reservations;
        this.simulation = simulation;
    }

    /** Les chambres libres et assez grandes, au prix de l'agence. Aucune offre : liste vide, pas une erreur. */
    public List<Offre> rechercher(Agence agence, Sejour sejour, Long prixMaxCentimes) {
        simulation.appliquer();
        verifier(sejour);
        List<Offre> offres = new ArrayList<>();
        for (Chambre c : chambres.toutes()) {
            if (c.lits() < sejour.personnes() || reservations.chambrePrise(c.id(), sejour.arrivee(), sejour.depart())) {
                continue;
            }
            Offre o = offre(c, sejour, agence);
            if (prixMaxCentimes == null || o.prixSejourCentimes() <= prixMaxCentimes) {
                offres.add(o);
            }
        }
        return offres;
    }

    /** Le détail d'une offre, ou INTROUVABLE si la chambre n'existe pas. */
    public Offre consulter(Agence agence, String idOffre, Sejour sejour) {
        simulation.appliquer();
        verifier(sejour);
        Chambre c = chambres.parId(idOffre)
                .orElseThrow(() -> new RefusMetier(Motif.INTROUVABLE, "offre inconnue : " + idOffre));
        return offre(c, sejour, agence);
    }

    /** La photo de la chambre : un fichier du classpath, ici le même pour toutes les chambres. */
    public Photo photo(String idOffre) {
        simulation.appliquer();
        chambres.parId(idOffre)
                .orElseThrow(() -> new RefusMetier(Motif.INTROUVABLE, "offre inconnue : " + idOffre));
        try (InputStream in = new ClassPathResource("photos/chambre.jpg").getInputStream()) {
            return new Photo(in.readAllBytes(), "image/jpeg");
        } catch (IOException e) {
            throw new IllegalStateException("photo illisible", e);
        }
    }

    /** Prix du séjour : base × nuits × pourcentage de l'agence / 100, en centimes entiers. */
    static long prixSejour(Chambre c, Sejour s, Agence a) {
        return c.prixBaseCentimes() * s.nuits() * a.pourcentage() / 100;
    }

    private static Offre offre(Chambre c, Sejour s, Agence a) {
        return new Offre(c.id(), c.type(), c.lits(), prixSejour(c, s, a), petitDejeunerInclus(c));
    }

    /** A7 : règle de démonstration de l'hôtel : le petit déjeuner est inclus dans les chambres Double et les Suites. */
    static boolean petitDejeunerInclus(Chambre c) {
        return c.type().equals("Double") || c.type().equals("Suite");
    }

    /** Dates cohérentes et au moins une personne, sinon REQUETE_INVALIDE. */
    static void verifier(Sejour s) {
        if (!s.arrivee().isBefore(s.depart())) {
            throw new RefusMetier(Motif.REQUETE_INVALIDE, "l'arrivée doit précéder le départ");
        }
        if (s.personnes() < 1) {
            throw new RefusMetier(Motif.REQUETE_INVALIDE, "au moins une personne");
        }
    }
}
