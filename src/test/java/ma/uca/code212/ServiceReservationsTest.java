package ma.uca.code212;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ServiceReservationsTest {
    private final ServiceReservations service = new ServiceReservations();
    private final LocalDateTime debut = LocalDateTime.of(2026, 12, 15, 9, 0);

    @Test
    void reservationValideApparaitDansLaListe() {
        var r = service.reserver("CAM-01", "Equipe A", debut, debut.plusHours(1));
        assertEquals(1, service.lister().size());
        assertEquals(r, service.lister().get(0));
    }

    @Test
    void chevauchementPourLeMemeMaterielEstRefuse() {
        service.reserver("CAM-01", "Equipe A", debut, debut.plusHours(1));
        assertThrows(IllegalStateException.class, () ->
            service.reserver("CAM-01", "Equipe B", debut.plusMinutes(30), debut.plusHours(2)));
    }

    @Test
    void creneauxAdjacentsSontAutorises() {
        service.reserver("CAM-01", "Equipe A", debut, debut.plusHours(1));
        service.reserver("CAM-01", "Equipe B", debut.plusHours(1), debut.plusHours(2));
        assertEquals(2, service.lister().size());
    }

    @Test
    void materielsDistinctsPeuventEtreReservesEnMemeTemps() {
        service.reserver("CAM-01", "Equipe A", debut, debut.plusHours(1));
        service.reserver("VR-01", "Equipe B", debut, debut.plusHours(1));
        assertEquals(2, service.lister().size());
    }

    @Test
    void annulerLibereLeCreneau() {
        var r = service.reserver("CAM-01", "Equipe A", debut, debut.plusHours(1));
        assertTrue(service.annuler(r.id()));
        assertFalse(service.annuler(r.id()));
        assertDoesNotThrow(() -> service.reserver("CAM-01", "Equipe B", debut, debut.plusHours(1)));
    }

    @Test
    void refuseUnMaterielInconnu() {
        assertThrows(IllegalArgumentException.class, () ->
            service.reserver("INCONNU", "Equipe A", debut, debut.plusHours(1)));
    }

    @Test
    void refuseUnCreneauSansDuree() {
        assertThrows(IllegalArgumentException.class, () ->
            service.reserver("CAM-01", "Equipe A", debut, debut));
    }

    @Test
    void refuseUnDemandeurVide() {
        assertThrows(IllegalArgumentException.class, () ->
            service.reserver("CAM-01", " ", debut, debut.plusHours(1)));
    }

    // Tests listerParMateriel (couverture JaCoCo)
    @Test
    void listerParMaterielRetourneSeulementCeMateriel() {
        service.reserver("CAM-01", "Equipe A", debut, debut.plusHours(1));
        service.reserver("VR-01", "Equipe B", debut, debut.plusHours(1));
        var cam = service.listerParMateriel("CAM-01");
        assertEquals(1, cam.size());
        assertEquals("CAM-01", cam.get(0).materiel());
    }

    @Test
    void listerParMaterielRetourneVideSiAucuneReservation() {
        assertTrue(service.listerParMateriel("3D-01").isEmpty());
    }

    @Test
    void listerParMaterielExclutAutresMateriel() {
        service.reserver("CAM-01", "Equipe A", debut, debut.plusHours(1));
        var vr = service.listerParMateriel("VR-01");
        assertTrue(vr.isEmpty(), "VR-01 ne doit pas apparaître dans les réservations CAM-01");
    }
}
