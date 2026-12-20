package hai704i.agence;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

/**
 * La configuration de l'agence : un fichier .properties.
 * Ajouter un hôtel = ajouter une entrée dans agence.hotels, sans recompiler.
 * Le secret de l'agence est ici, jamais dans le code.
 */
public class Configuration {

    /** Une adresse d'hôtel. */
    public record AdresseHotel(String id, String adresse, int port) {
    }

    private final Properties p = new Properties();

    /** Charge le fichier donné en argument, sinon agence.properties du JAR. */
    public Configuration(String chemin) throws IOException {
        if (chemin != null) {
            try (InputStream in = Files.newInputStream(Path.of(chemin))) {
                p.load(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
            }
        } else {
            try (InputStream in = Configuration.class.getResourceAsStream("/agence.properties")) {
                p.load(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
            }
        }
    }

    public String id() {
        return p.getProperty("agence.id");
    }

    public String secret() {
        return p.getProperty("agence.secret");
    }

    public int port() {
        return Integer.parseInt(p.getProperty("agence.port", "9201"));
    }

    public long deadlineMs() {
        return Long.parseLong(p.getProperty("agence.deadline-ms", "2000"));
    }

    /** « hotel1=localhost:9101,hotel2=localhost:9102 » → liste ordonnée d'adresses. */
    public Map<String, AdresseHotel> hotels() {
        Map<String, AdresseHotel> res = new LinkedHashMap<>();
        for (String element : p.getProperty("agence.hotels", "").split(",")) {
            if (element.isBlank()) {
                continue;
            }
            String[] nomEtAdresse = element.trim().split("=");
            String[] hoteEtPort = nomEtAdresse[1].split(":");
            res.put(nomEtAdresse[0],
                    new AdresseHotel(nomEtAdresse[0], hoteEtPort[0], Integer.parseInt(hoteEtPort[1])));
        }
        return res;
    }
}
