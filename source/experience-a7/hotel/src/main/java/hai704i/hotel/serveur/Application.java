package hai704i.hotel.serveur;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Le processus hôtel.
 * Spring Boot démarre le serveur gRPC (le port se règle au lancement)
 * et y enregistre le service de l'hôtel, la réflexion et le service de santé.
 */
@SpringBootApplication
public class Application {

    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
