package hai704i.hotel.serveur.configuration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import hai704i.hotel.serveur.depot.ChambreDepot;
import hai704i.hotel.serveur.domaine.Chambre;

/**
 * Amorçage : les chambres viennent de la propriété hotel.chambres, au format
 * id:type:lits:prix_base_en_centimes, séparées par des virgules. Deux hôtels
 * ont donc des données différentes sans recompiler. Si la base contient déjà
 * des chambres (redémarrage), on n'y touche pas.
 */
@Configuration
public class DonneesInitiales {

    @Bean
    ApplicationRunner amorcer(ChambreDepot depot, @Value("${hotel.chambres}") String chambres) {
        return args -> {
            if (!depot.toutes().isEmpty()) {
                System.out.println("Base déjà peuplée : " + depot.toutes().size() + " chambre(s).");
                return;
            }
            for (String ligne : chambres.split(",")) {
                String[] p = ligne.trim().split(":");
                depot.enregistrer(new Chambre(p[0], p[1], Integer.parseInt(p[2]), Long.parseLong(p[3])));
            }
            System.out.println("Base initialisée : " + depot.toutes().size() + " chambre(s).");
        };
    }
}
