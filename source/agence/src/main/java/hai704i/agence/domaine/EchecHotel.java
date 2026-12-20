package hai704i.agence.domaine;

/** Un hôtel qui n'a pas répondu : son nom, la cause, le statut reçu et le détail. */
public record EchecHotel(String hotelId, Cause cause, String statut, String detail) {
}
