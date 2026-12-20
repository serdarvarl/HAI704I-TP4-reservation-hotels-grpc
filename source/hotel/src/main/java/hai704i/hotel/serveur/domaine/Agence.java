package hai704i.hotel.serveur.domaine;

/**
 * Une agence partenaire, telle que la configuration de l'hôtel la décrit.
 * pourcentage : son tarif, en % du prix de base (90 = 10 % moins cher).
 * peutReserver : droit de réserver ; sinon elle ne peut que consulter.
 */
public record Agence(String id, String secret, int pourcentage, boolean peutReserver) {
}
