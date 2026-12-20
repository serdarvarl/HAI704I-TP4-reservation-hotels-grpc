package hai704i.hotel.serveur.configuration;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import hai704i.hotel.serveur.domaine.Agence;

/**
 * Les agences partenaires viennent de la propriété hotel.agences, au format
 * id:secret:pourcentage:droits, séparées par des virgules ; droits vaut R
 * (consulter) ou RW (consulter et réserver). Aucun secret n'est dans le code.
 */
@Component
public class Agences {

    private final Map<String, Agence> parId = new HashMap<>();

    Agences(@Value("${hotel.agences}") String liste) {
        for (String ligne : liste.split(",")) {
            String[] p = ligne.trim().split(":");
            Agence a = new Agence(p[0], p[1], Integer.parseInt(p[2]), p[3].equals("RW"));
            parId.put(a.id(), a);
        }
    }

    public Optional<Agence> parId(String id) {
        return Optional.ofNullable(parId.get(id));
    }
}
