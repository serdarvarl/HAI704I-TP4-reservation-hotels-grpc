package hai704i.hotel.serveur.domaine;

/**
 * Une chambre de l'hôtel : type du métier, il ne circule pas sur le réseau.
 * Le prix de base (par nuit, en centimes) ne sort jamais de l'hôtel.
 */
public record Chambre(String id, String type, int lits, long prixBaseCentimes) {
}
