package hai704i.hotel.serveur.domaine;

/** Les informations de l'hôtel que l'agence reçoit avec les offres. */
public record InfoHotel(String nom, String pays, String ville, String rue, String numero, int etoiles) {
}
