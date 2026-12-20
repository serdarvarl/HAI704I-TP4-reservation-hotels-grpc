package hai704i.agence.domaine;

import java.util.List;

/** Le résultat d'UN hôtel : soit des offres, soit un échec (jamais les deux). */
public record ResultatHotel(String hotelId, List<OffreAgence> offres, EchecHotel echec) {

    public static ResultatHotel succes(String hotelId, List<OffreAgence> offres) {
        return new ResultatHotel(hotelId, offres, null);
    }

    public static ResultatHotel echec(EchecHotel echec) {
        return new ResultatHotel(echec.hotelId(), List.of(), echec);
    }

    public boolean aEchoue() {
        return echec != null;
    }
}
