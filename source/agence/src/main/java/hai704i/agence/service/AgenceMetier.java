package hai704i.agence.service;

import java.util.ArrayList;
import java.util.List;

import hai704i.agence.domaine.Cause;
import hai704i.agence.domaine.DetailOffre;
import hai704i.agence.domaine.ErreurHotel;
import hai704i.agence.domaine.PhotoOffre;
import hai704i.agence.domaine.PortHotel;
import hai704i.agence.domaine.Reservation;
import hai704i.agence.domaine.Sejour;

/**
 * Tout ce que fait l'agence, sans gRPC : chercher, consulter, photo, réserver.
 *
 * <p>L'identifiant d'une offre côté agence est « hotel1/C-2 » (l'hôtel, puis la chambre) :
 * deux hôtels peuvent employer les mêmes identifiants de chambre, l'agence les distingue ainsi.
 */
public class AgenceMetier {

    private final List<PortHotel> hotels = new ArrayList<>();

    public AgenceMetier(List<PortHotel> liste) {
        hotels.addAll(liste);
    }

    /** Démarre une recherche chez tous les hôtels ; l'appelant lit les résultats dans la recherche. */
    public RechercheAgence lancerRecherche(Sejour sejour, Long prixMaxCentimes) {
        return new RechercheAgence(hotels, sejour, prixMaxCentimes);
    }

    public DetailOffre consulter(String idOffre, Sejour sejour) throws ErreurHotel {
        String[] parties = decouper(idOffre);
        return trouverHotel(parties[0]).consulter(parties[1], sejour);
    }

    public PhotoOffre photo(String idOffre) throws ErreurHotel {
        String[] parties = decouper(idOffre);
        return trouverHotel(parties[0]).photo(parties[1]);
    }

    /** idDemande part vers l'hôtel inchangé : c'est l'hôtel qui reconnaît un rejeu. */
    public Reservation reserver(String idDemande, String idOffre, Sejour sejour,
                                String nom, String prenom) throws ErreurHotel {
        String[] parties = decouper(idOffre);
        return trouverHotel(parties[0]).reserver(idDemande, parties[1], sejour, nom, prenom);
    }

    private PortHotel trouverHotel(String hotelId) throws ErreurHotel {
        for (PortHotel hotel : hotels) {
            if (hotel.id().equals(hotelId)) {
                return hotel;
            }
        }
        throw new ErreurHotel(Cause.INTROUVABLE, "NOT_FOUND", "hôtel inconnu de l'agence : " + hotelId);
    }

    /** « hotel1/C-2 » devient [« hotel1 », « C-2 »]. */
    private String[] decouper(String idOffre) throws ErreurHotel {
        int i = idOffre == null ? -1 : idOffre.indexOf('/');
        if (i <= 0 || i == idOffre.length() - 1) {
            throw new ErreurHotel(Cause.REQUETE_INVALIDE, "INVALID_ARGUMENT",
                    "identifiant d'offre invalide (attendu : hotel/chambre) : " + idOffre);
        }
        return new String[] {idOffre.substring(0, i), idOffre.substring(i + 1)};
    }
}
