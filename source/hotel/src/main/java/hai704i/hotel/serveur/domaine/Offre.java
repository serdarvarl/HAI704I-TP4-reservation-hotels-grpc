package hai704i.hotel.serveur.domaine;

/** Une offre : une chambre libre pour un séjour, au prix du tarif de l'agence qui demande. */
public record Offre(String idOffre, String typeChambre, int lits, long prixSejourCentimes,
                    boolean petitDejeunerInclus) {
}
