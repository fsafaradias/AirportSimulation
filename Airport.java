/**
 * Nº Aluno: 22408773 , 22407223
 * Nome Aluno: Francisco Dias , Gonçalo Ruão
 * Curso: Engenharia Informática e Aplicações
 * Disciplina: Programação Concorrente e Distribuída
 * Trabalho: Trabalho Prático 1 - Simulação de um Aeroporto
 * Data: 2026/2027
 * Descrição: Controlador central do aeroporto que gere pistas, filas FIFO com prioridade e estatísticas.
 */
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;

public class Airport {
    private final List<Runway> allRunways;
    private final BlockingQueue<Runway> availableRunways;
    private final Queue<Flight> arrivalsQueue;
    private final Queue<Flight> departuresQueue;
    private final int maxArrivalsCapacity;
    private final int maxDeparturesCapacity;

    private final ReentrantLock dispatchLock = new ReentrantLock(true);

    private final AtomicInteger totalFlights = new AtomicInteger(0);
    private final AtomicInteger acceptedFlights = new AtomicInteger(0);
    private final AtomicInteger divertedFlights = new AtomicInteger(0);
    private final AtomicInteger canceledFlights = new AtomicInteger(0);
    private final AtomicInteger currentSimulationMinute = new AtomicInteger(0);

    public Airport(int numRunways, int maxArrivalsCapacity, int maxDeparturesCapacity) {
        this.maxArrivalsCapacity = maxArrivalsCapacity;
        this.maxDeparturesCapacity = maxDeparturesCapacity;
        this.allRunways = new ArrayList<>(numRunways);
        this.availableRunways = new LinkedBlockingQueue<>(numRunways);
        this.arrivalsQueue = new LinkedList<>();
        this.departuresQueue = new LinkedList<>();

        for (int i = 1; i <= numRunways; i++) {
            Runway runway = new Runway(i);
            allRunways.add(runway);
            availableRunways.offer(runway);
        }
    }

    public void setCurrentMinute(int minute) {
        currentSimulationMinute.set(minute);
    }

    public static String currentTime(int timeUnit) {
        return String.format("%02d:%02d", (timeUnit / 60) % 24, timeUnit % 60);
    }

    public void log(Flight flight, String message) {
        String timeStr = currentTime(currentSimulationMinute.get());
        System.out.printf("%s: [%s %s] %s%n",
                timeStr, flight.getFlightId(), flight.getType(), message);
    }

    public boolean enqueueFlight(Flight flight) {
        totalFlights.incrementAndGet();
        dispatchLock.lock();
        try {
            if (flight.getType() == FlightType.ARRIVAL) {
                if (arrivalsQueue.size() >= maxArrivalsCapacity) {
                    divertedFlights.incrementAndGet();
                    log(flight, "diverted to another airport (arrivals queue full).");
                    return false;
                }
                arrivalsQueue.offer(flight);
                acceptedFlights.incrementAndGet();
                log(flight, "queued for landing.");
            } else {
                if (departuresQueue.size() >= maxDeparturesCapacity) {
                    canceledFlights.incrementAndGet();
                    log(flight, "canceled (departures queue full).");
                    return false;
                }
                departuresQueue.offer(flight);
                acceptedFlights.incrementAndGet();
                log(flight, "queued for takeoff.");
            }
            dispatchNextIfPossible();
            return true;
        } finally {
            dispatchLock.unlock();
        }
    }

    public void releaseRunway(Runway runway) {
        dispatchLock.lock();
        try {
            runway.release();
            availableRunways.offer(runway);
            dispatchNextIfPossible();
        } finally {
            dispatchLock.unlock();
        }
    }

    private void dispatchNextIfPossible() {
        while (!availableRunways.isEmpty() && (!arrivalsQueue.isEmpty() || !departuresQueue.isEmpty())) {
            Flight nextFlight;
            // Prioridade às chegadas quando ambas as filas têm voos
            if (!arrivalsQueue.isEmpty()) {
                nextFlight = arrivalsQueue.poll();
            } else {
                nextFlight = departuresQueue.poll();
            }

            Runway runway = availableRunways.poll();
            if (runway != null && nextFlight != null) {
                runway.occupy();
                nextFlight.assignRunway(runway);
            }
        }
    }

    public void printStatistics() {
        System.out.println("\n================ ESTATÍSTICAS DA SIMULAÇÃO ================");
        System.out.println("Número total de voos (incluindo cancelados e redirecionados): " + totalFlights.get());
        System.out.println("Número de voos aceites: " + acceptedFlights.get());
        System.out.println("Número de voos cancelados: " + canceledFlights.get());
        System.out.println("Número de voos redirecionados para outro aeroporto: " + divertedFlights.get());
        System.out.println("-----------------------------------------------------------");

        int totalGlobalMovements = 0;
        for (Runway runway : allRunways) {
            int landings = runway.getLandings();
            int takeoffs = runway.getTakeoffs();
            int movements = runway.getTotalMovements();
            totalGlobalMovements += movements;

            System.out.printf("Pista %d teve um total de %d aterragens.%n", runway.getId(), landings);
            System.out.printf("Pista %d teve um total de %d descolagens.%n", runway.getId(), takeoffs);
            System.out.printf("Pista %d teve um total combinado de %d movimentos.%n", runway.getId(), movements);
            System.out.println("-----------------------------------------------------------");
        }
        System.out.println("Total combinado de movimentos no aeroporto: " + totalGlobalMovements);
        System.out.println("===========================================================");
    }
}