package hai704i.agence;

import java.util.List;

import hai704i.agence.domaine.Cause;
import hai704i.agence.domaine.DetailOffre;
import hai704i.agence.domaine.ErreurHotel;
import hai704i.agence.domaine.OffreAgence;
import hai704i.agence.domaine.PhotoOffre;
import hai704i.agence.domaine.PortHotel;
import hai704i.agence.domaine.Reservation;
import hai704i.agence.domaine.Sejour;

/**
 * Un faux hôtel pour les tests : aucun réseau, aucun gRPC.
 * Soit il répond avec une offre, soit il est « en panne » (il lève une erreur INDISPONIBLE).
 */
public class HotelBidon implements PortHotel {

    private final String id;
    private final boolean enPanne;

    public HotelBidon(String id, boolean enPanne) {
        this.id = id;
        this.enPanne = enPanne;
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public List<OffreAgence> rechercher(Sejour sejour, Long prixMaxCentimes) throws ErreurHotel {
        if (enPanne) {
            throw new ErreurHotel(Cause.INDISPONIBLE, "UNAVAILABLE", "hôtel injoignable");
        }
        return List.of(new OffreAgence(id, "Hotel " + id, "C-1", "Simple", 1, 19500));
    }

    @Override
    public DetailOffre consulter(String idOffreHotel, Sejour sejour) throws ErreurHotel {
        throw new ErreurHotel(Cause.INTROUVABLE, "NOT_FOUND", "pas utilisé dans ces tests");
    }

    @Override
    public PhotoOffre photo(String idOffreHotel) throws ErreurHotel {
        throw new ErreurHotel(Cause.INTROUVABLE, "NOT_FOUND", "pas utilisé dans ces tests");
    }

    @Override
    public Reservation reserver(String idDemande, String idOffreHotel, Sejour sejour,
                                String nom, String prenom) throws ErreurHotel {
        return new Reservation("R-TEST", 19500);
    }
}
