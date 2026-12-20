package hai704i.agence.domaine;

/** Un séjour demandé. Les dates restent au format ISO (AAAA-MM-JJ), comme dans le contrat. */
public record Sejour(String arrivee, String depart, int personnes) {
}
