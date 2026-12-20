package hai704i.comparateur;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

/** La configuration du comparateur : un fichier .properties (la liste des agences, les deadlines). */
public class Configuration {

    /** Une adresse d'agence. */
    public record AdresseAgence(String id, String adresse, int port) {
    }

    private final Properties p = new Properties();

    public Configuration(String chemin) throws IOException {
        InputStream in = chemin != null ? Files.newInputStream(Path.of(chemin))
                : Configuration.class.getResourceAsStream("/comparateur.properties");
        try (InputStreamReader lecteur = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            p.load(lecteur);
        }
    }

    public long deadlineRechercheMs() {
        return Long.parseLong(p.getProperty("comparateur.deadline-recherche-ms", "6000"));
    }

    public long deadlineAppelMs() {
        return Long.parseLong(p.getProperty("comparateur.deadline-appel-ms", "3000"));
    }

    /** « agence-a=localhost:9201,agence-b=localhost:9202 » → liste ordonnée d'adresses. */
    public Map<String, AdresseAgence> agences() {
        Map<String, AdresseAgence> res = new LinkedHashMap<>();
        for (String element : p.getProperty("comparateur.agences", "").split(",")) {
            if (element.isBlank()) {
                continue;
            }
            String[] nomEtAdresse = element.trim().split("=");
            String[] hotePort = nomEtAdresse[1].split(":");
            res.put(nomEtAdresse[0],
                    new AdresseAgence(nomEtAdresse[0], hotePort[0], Integer.parseInt(hotePort[1])));
        }
        return res;
    }
}
