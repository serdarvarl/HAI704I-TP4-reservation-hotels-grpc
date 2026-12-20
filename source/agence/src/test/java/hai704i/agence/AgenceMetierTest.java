package hai704i.agence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import hai704i.agence.domaine.Cause;
import hai704i.agence.domaine.ErreurHotel;
import hai704i.agence.domaine.PortHotel;
import hai704i.agence.domaine.Reservation;
import hai704i.agence.domaine.ResultatHotel;
import hai704i.agence.domaine.Sejour;
import hai704i.agence.service.AgenceMetier;
import hai704i.agence.service.RechercheAgence;

/** Tests du métier de l'agence SANS réseau (avec de faux hôtels). */
public class AgenceMetierTest {

    private final Sejour sejour = new Sejour("2027-02-10", "2027-02-13", 2);

    @Test
    void unHotelEnPanneNeBloquePasLesAutres() throws Exception {
        List<PortHotel> hotels = List.of(new HotelBidon("hotel1", false), new HotelBidon("hotel2", true));
        AgenceMetier metier = new AgenceMetier(hotels);

        RechercheAgence recherche = metier.lancerRecherche(sejour, null);
        ResultatHotel premier = recherche.attendreSuivant(2000);
        ResultatHotel deuxieme = recherche.attendreSuivant(2000);
        assertNotNull(premier);
        assertNotNull(deuxieme);

        // un résultat avec des offres, un résultat avec un échec nommé
        int echecs = 0;
        int succes = 0;
        for (ResultatHotel r : List.of(premier, deuxieme)) {
            if (r.aEchoue()) {
                echecs++;
                assertEquals("hotel2", r.hotelId());
                assertEquals(Cause.INDISPONIBLE, r.echec().cause());
            } else {
                succes++;
                assertEquals("hotel1", r.hotelId());
                assertEquals(1, r.offres().size());
            }
        }
        assertEquals(1, echecs);
        assertEquals(1, succes);
    }

    @Test
    void reserverEnvoieALHotelIndiqueDansLIdentifiant() throws Exception {
        AgenceMetier metier = new AgenceMetier(List.of(new HotelBidon("hotel1", false)));
        Reservation r = metier.reserver("cmp-1", "hotel1/C-1", sejour, "Dupont", "Jean");
        assertEquals("R-TEST", r.reference());
    }

    @Test
    void hotelInconnuDonneIntrouvable() {
        AgenceMetier metier = new AgenceMetier(List.of(new HotelBidon("hotel1", false)));
        ErreurHotel e = assertThrows(ErreurHotel.class,
                () -> metier.reserver("cmp-1", "hotel9/C-1", sejour, "Dupont", "Jean"));
        assertEquals(Cause.INTROUVABLE, e.getCauseHotel());
    }

    @Test
    void identifiantMalFormeDonneRequeteInvalide() {
        AgenceMetier metier = new AgenceMetier(List.of(new HotelBidon("hotel1", false)));
        ErreurHotel e = assertThrows(ErreurHotel.class, () -> metier.photo("sans-barre"));
        assertEquals(Cause.REQUETE_INVALIDE, e.getCauseHotel());
        assertTrue(e.getMessage().contains("sans-barre"));
    }
}
