package hai704i.hotel.serveur.depot.jpa;

import hai704i.hotel.serveur.domaine.Chambre;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Entité de persistance d'une chambre : elle reste dans ce paquetage. */
@Entity
@Table(name = "chambre")
public class ChambreEntite {

    @Id
    private String id;
    private String type;
    private int lits;
    private long prixBaseCentimes;

    /** Exigé par JPA. */
    protected ChambreEntite() {
    }

    public ChambreEntite(Chambre c) {
        this.id = c.id();
        this.type = c.type();
        this.lits = c.lits();
        this.prixBaseCentimes = c.prixBaseCentimes();
    }

    public Chambre versDomaine() {
        return new Chambre(id, type, lits, prixBaseCentimes);
    }
}
