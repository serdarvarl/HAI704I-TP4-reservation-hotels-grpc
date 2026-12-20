package hai704i.hotel.serveur.depot.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data fournit l'implémentation : rien à écrire. */
public interface ChambreJpa extends JpaRepository<ChambreEntite, String> {
}
