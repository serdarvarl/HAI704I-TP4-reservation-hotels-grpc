package hai704i.comparateur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.BlockingQueue;

import org.junit.jupiter.api.Test;

import hai704i.comparateur.domaine.Cause;
import hai704i.comparateur.domaine.Classement;
import hai704i.comparateur.domaine.DetailOffre;
import hai704i.comparateur.domaine.ErreurAgence;
import hai704i.comparateur.domaine.Offre;
import hai704i.comparateur.domaine.PhotoOffre;
import hai704i.comparateur.domaine.PortAgence;
import hai704i.comparateur.domaine.Reservation;
import hai704i.comparateur.domaine.ResultatSource;
import hai704i.comparateur.domaine.Sejour;
import hai704i.comparateur.service.Comparateur;
import hai704i.comparateur.service.Recherche;

/** Tests du comparateur SANS réseau : de fausses agences à la place des vraies. */
public class ComparateurTest {

    /** Fausse agence : soit elle envoie une offre au prix donné, soit elle est absente. */
    static class AgenceBidon implements PortAgence {
        private final String id;
        private final long prix;
        private final boolean absente;

        AgenceBidon(String id, long prix, boolean absente) {
            this.id = id;
            this.prix = prix;
            this.absente = absente;
        }

        @Override
        public String id() {
            return id;
        }

        @Override
        public void rechercher(Sejour sejour, Long prixMaxCentimes, BlockingQueue<ResultatSource> boite)
                throws ErreurAgence {
            if (absente) {
                throw new ErreurAgence(Cause.INDISPONIBLE, "agence injoignable");
            }
            Offre offre = new Offre(id, "hotel1/C-2", "hotel1", "Hotel Antigone", "Double", 2, prix);
            boite.add(ResultatSource.offres(id, "hotel1", List.of(offre)));
        }

        @Override
        public DetailOffre consulter(Offre offre, Sejour sejour) throws ErreurAgence {
            throw new ErreurAgence(Cause.INATTENDU, "pas utilisé");
        }

        @Override
        public PhotoOffre photo(Offre offre) throws ErreurAgence {
            throw new ErreurAgence(Cause.INATTENDU, "pas utilisé");
        }

        @Override
        public Reservation reserver(String idDemande, Offre offre, Sejour sejour, String nom, String prenom) {
            return new Reservation("R-" + id, offre.prixSejourCentimes());
        }
    }

    private final Sejour sejour = new Sejour("2027-02-10", "2027-02-13", 2);

    @Test
    void classeParPrixEtNommeLAgenceAbsente() throws Exception {
        List<PortAgence> agences = List.of(
                new AgenceBidon("agence-a", 24300, false),
                new AgenceBidon("agence-b", 28350, false),
                new AgenceBidon("agence-c", 0, true));
        Comparateur comparateur = new Comparateur(agences);

        Recherche recherche = comparateur.lancerRecherche(sejour, null);
        while (!recherche.terminee()) {
            recherche.attendreSuivant(50);
        }
        Classement classement = recherche.classement();

        assertEquals(2, classement.offres().size());
        assertEquals("agence-a", classement.offres().get(0).agenceId()); // le moins cher d'abord
        assertEquals(1, classement.echecs().size());
        assertEquals("agence-c", classement.echecs().get(0).agenceId());
        assertEquals(Cause.INDISPONIBLE, classement.echecs().get(0).cause());
    }

    @Test
    void reserverPasseParLAgenceDeLOffre() throws Exception {
        Comparateur comparateur = new Comparateur(
                List.of(new AgenceBidon("agence-a", 24300, false), new AgenceBidon("agence-b", 28350, false)));
        Offre offre = new Offre("agence-b", "hotel1/C-2", "hotel1", "Hotel Antigone", "Double", 2, 28350);
        Reservation r = comparateur.reserver("cmp-1", offre, sejour, "Dupont", "Jean");
        assertEquals("R-agence-b", r.reference());
    }

    @Test
    void agenceInconnueDonneIntrouvable() {
        Comparateur comparateur = new Comparateur(List.of(new AgenceBidon("agence-a", 24300, false)));
        Offre offre = new Offre("agence-z", "hotel1/C-2", "hotel1", "Hotel Antigone", "Double", 2, 1000);
        ErreurAgence e = assertThrows(ErreurAgence.class,
                () -> comparateur.reserver("cmp-1", offre, sejour, "Dupont", "Jean"));
        assertEquals(Cause.INTROUVABLE, e.getCauseAgence());
        assertTrue(e.getMessage().contains("agence-z"));
    }
}
