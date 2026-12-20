package hai704i.comparateur.domaine;

import java.util.List;

/** Ce qui arrive au fil de l'eau : les offres d'un hôtel d'une agence, OU un échec. */
public record ResultatSource(String agenceId, String hotelId, List<Offre> offres, EchecSource echec) {

    public static ResultatSource offres(String agenceId, String hotelId, List<Offre> offres) {
        return new ResultatSource(agenceId, hotelId, offres, null);
    }

    public static ResultatSource echec(EchecSource echec) {
        return new ResultatSource(echec.agenceId(), echec.hotelId(), List.of(), echec);
    }

    public boolean aEchoue() {
        return echec != null;
    }
}
