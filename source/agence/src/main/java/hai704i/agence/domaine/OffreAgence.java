package hai704i.agence.domaine;

/**
 * Une offre vue par l'agence. Deux hôtels peuvent employer le même identifiant de chambre
 * (C-1 ici et là) : l'offre de l'agence est donc identifiée par le COUPLE hôtel + chambre.
 */
public record OffreAgence(String hotelId, String hotelNom, String idOffreHotel,
                          String typeChambre, int lits, long prixSejourCentimes) {

    /** Identifiant unique côté agence : « hotel1/C-2 ». */
    public String identifiant() {
        return hotelId + "/" + idOffreHotel;
    }
}
