package hai704i.comparateur.domaine;

import java.util.List;

/** Le résultat final d'une recherche : les offres triées par prix et la liste nommée des échecs. */
public record Classement(List<Offre> offres, List<EchecSource> echecs) {
}
