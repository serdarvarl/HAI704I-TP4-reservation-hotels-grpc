package hai704i.hotel.serveur.configuration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import hai704i.hotel.serveur.domaine.InfoHotel;

/** L'identité de l'hôtel vient de la configuration : elle change d'un hôtel à l'autre, sans recompiler. */
@Configuration
public class Identite {

    @Bean
    InfoHotel infoHotel(@Value("${hotel.nom}") String nom,
                        @Value("${hotel.pays}") String pays,
                        @Value("${hotel.ville}") String ville,
                        @Value("${hotel.rue}") String rue,
                        @Value("${hotel.numero}") String numero,
                        @Value("${hotel.etoiles}") int etoiles) {
        return new InfoHotel(nom, pays, ville, rue, numero, etoiles);
    }
}
