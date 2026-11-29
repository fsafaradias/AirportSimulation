/**
 * Nº Aluno: 22408773 , 22407223
 * Nome Aluno: Francisco Dias , Gonçalo Ruão
 * Curso: Engenharia Informática e Aplicações
 * Disciplina: Programação Concorrente e Distribuída
 * Trabalho: Trabalho Prático 1 - Simulação de um Aeroporto
 * Data: 2026/2027
 * Descrição: Representa um voo executado de forma autónoma numa Thread própria.
 */
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ThreadLocalRandom;

public class Flight implements Runnable {
    private final String flightId;
    private final FlightType type;
    private final Airport airport;
    private final int minDurationUnits;
    private final int maxDurationUnits;
    private final int timeUnitMs;
    private final CountDownLatch runwayAssignedLatch = new CountDownLatch(1);
    private Runway assignedRunway;

    public Flight(String flightId, FlightType type, Airport airport,
                  int minDurationUnits, int maxDurationUnits, int timeUnitMs) {
        this.flightId = flightId;
        this.type = type;
        this.airport = airport;
        this.minDurationUnits = minDurationUnits;
        this.maxDurationUnits = maxDurationUnits;
        this.timeUnitMs = timeUnitMs;
    }

    public String getFlightId() {
        return flightId;
    }

    public FlightType getType() {
        return type;
    }

    public void assignRunway(Runway runway) {
        this.assignedRunway = runway;
        this.runwayAssignedLatch.countDown();
    }

    @Override
    public void run() {
        try {
            if (!airport.enqueueFlight(this)) {
                return;
            }

            // Aguarda que o controlador atribua uma pista livre respeitando FIFO e prioridades
            runwayAssignedLatch.await();

            int durationUnits = (minDurationUnits == maxDurationUnits)
                    ? minDurationUnits
                    : ThreadLocalRandom.current().nextInt(minDurationUnits, maxDurationUnits + 1);

            if (type == FlightType.ARRIVAL) {
                airport.log(this, "is landing on " + assignedRunway.getName());
                Thread.sleep((long) durationUnits * timeUnitMs);
                assignedRunway.recordLanding();
                airport.log(this, "has landed and cleared " + assignedRunway.getName());
            } else {
                airport.log(this, "is taking off from " + assignedRunway.getName());
                Thread.sleep((long) durationUnits * timeUnitMs);
                assignedRunway.recordTakeoff();
                airport.log(this, "has departed and cleared " + assignedRunway.getName());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            if (assignedRunway != null) {
                airport.releaseRunway(assignedRunway);
            }
        }
    }
}