package hai704i.agence.domaine;

/**
 * Le vocabulaire de l'agence pour dire pourquoi un hôtel n'a pas donné d'offres.
 * Un refus métier n'est pas une panne, et un hôtel injoignable n'est pas un hôtel lent.
 */
public enum Cause {
    /** Pas de réponse dans la deadline (DEADLINE_EXCEEDED) : l'hôtel est peut-être lent, pas forcément arrêté. */
    LENT,
    /** Impossible de joindre l'hôtel, ou hôtel indisponible (UNAVAILABLE). */
    INDISPONIBLE,
    /** L'hôtel ne reconnaît pas l'agence ou ne lui donne pas ce droit (UNAUTHENTICATED, PERMISSION_DENIED). */
    REFUSE,
    /** Requête invalide d'après l'hôtel (INVALID_ARGUMENT). */
    REQUETE_INVALIDE,
    /** Offre inconnue de l'hôtel (NOT_FOUND). */
    INTROUVABLE,
    /** Chambre déjà prise pour ces nuits (FAILED_PRECONDITION). */
    DEJA_PRISE,
    /** Tout le reste (INTERNAL, UNKNOWN...) : un bogue, pas un cas prévu. */
    INATTENDU
}
