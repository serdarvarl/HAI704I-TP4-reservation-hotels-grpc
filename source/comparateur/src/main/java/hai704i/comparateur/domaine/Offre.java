package hai704i.comparateur.domaine;

/**
 * Une offre vue par le comparateur. La même chambre (hotel1/C-2) peut venir de deux agences
 * à deux prix : une offre est donc identifiée par le COUPLE agence + id_offre.
 * Les offres se comparent par prix (le moins cher d'abord), puis par nom d'agence : cela sert au classement.
 */
public record Offre(String agenceId, String idOffre, String hotelId, String hotelNom,
                    String typeChambre, int lits, long prixSejourCentimes) implements Comparable<Offre> {

    @Override
    public int compareTo(Offre autre) {
        int parPrix = Long.compare(prixSejourCentimes, autre.prixSejourCentimes);
        if (parPrix != 0) {
            return parPrix;
        }
        return agenceId.compareTo(autre.agenceId);
    }
}
