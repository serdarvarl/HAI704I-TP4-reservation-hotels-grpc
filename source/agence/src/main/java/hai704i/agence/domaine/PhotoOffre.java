package hai704i.agence.domaine;

/** La photo d'une chambre : les octets et leur type (image/jpeg). */
public record PhotoOffre(byte[] contenu, String typeMedia) {
}
