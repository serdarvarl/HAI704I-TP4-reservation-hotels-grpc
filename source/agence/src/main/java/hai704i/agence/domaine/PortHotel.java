package hai704i.agence.domaine;

import java.util.List;

/**
 * Ce que le métier de l'agence attend d'un hôtel. Aucune classe gRPC ici :
 * le métier ne connaît ni canal, ni stub, ni statut. Cela permet de le tester sans réseau.
 * Les identifiants d'offre sont ceux de l'HÔTEL (« C-2 ») ; l'agence les préfixe elle-même.
 */
public interface PortHotel {

    String id();

    List<OffreAgence> rechercher(Sejour sejour, Long prixMaxCentimes) throws ErreurHotel;

    DetailOffre consulter(String idOffreHotel, Sejour sejour) throws ErreurHotel;

    PhotoOffre photo(String idOffreHotel) throws ErreurHotel;

    /** idDemande : la clé de rejeu, transmise telle quelle à l'hôtel. */
    Reservation reserver(String idDemande, String idOffreHotel, Sejour sejour,
                         String nom, String prenom) throws ErreurHotel;
}
