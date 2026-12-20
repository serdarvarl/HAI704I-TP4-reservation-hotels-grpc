package hai704i.comparateur.domaine;

/** Qui n'a pas répondu : une agence entière (hotelId == null) ou un hôtel d'une agence. */
public record EchecSource(String agenceId, String hotelId, Cause cause, String detail) {
}
