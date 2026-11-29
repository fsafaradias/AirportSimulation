/**
 * Nº Aluno: 22408773 , 22407223
 * Nome Aluno: Francisco Dias , Gonçalo Ruão
 * Curso: Engenharia Informática e Aplicações
 * Disciplina: Programação Concorrente e Distribuída
 * Trabalho: Trabalho Prático 1 - Simulação de um Aeroporto
 * Data: 2026/2027
 * Descrição: Classe principal com as constantes de configuração, ciclo de 24h e testes de concorrência.
 */
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class AirportSimulation {
    // Constantes configuráveis da simulação
    public static final int NUM_RUNWAYS = 2;
    public static final int MIN_TAKEOFF_DURATION = 1;
    public static final int MAX_TAKEOFF_DURATION = 3;
    public static final int MIN_LANDING_DURATION = 2;
    public static final int MAX_LANDING_DURATION = 4;
    public static final int MAX_DEPARTURES_QUEUE = 5 * NUM_RUNWAYS;
    public static final int MAX_ARRIVALS_QUEUE = 5 * NUM_RUNWAYS;
    public static final double ARRIVAL_MEAN = 0.25;   // 1 avião a cada 4 minutos
    public static final double DEPARTURE_MEAN = 0.25; // 1 avião a cada 4 minutos
    public static final int TIME_UNIT_MS = 10;        // 1 minuto simulado = 10ms
    public static final int SIMULATION_TIME_IN_MINUTES = 1440; // 24 horas = 1440 minutos

    private static final AtomicInteger arrivalCounter = new AtomicInteger(10000);
    private static final AtomicInteger departureCounter = new AtomicInteger(20000);

    public static void main(String[] args) throws InterruptedException {
        System.out.println(">>> INÍCIO DA SIMULAÇÃO DE 24 HORAS <<<");
        runNormalSimulation();

        System.out.println("\n>>> TESTE 1: CONCORRÊNCIA (2 Pistas, Múltiplos Voos) <<<");
        runConcurrencyTest();

        System.out.println("\n>>> TESTE 2: EXCLUSÃO MÚTUA (1 Pista, Múltiplos Voos) <<<");
        runMutualExclusionTest();

        System.out.println("\n>>> TESTE 3: CAPACIDADE DAS FILAS (Filas Reduzidas) <<<");
        runQueueCapacityTest();
    }

    private static void runNormalSimulation() throws InterruptedException {
        Airport airport = new Airport(NUM_RUNWAYS, MAX_ARRIVALS_QUEUE, MAX_DEPARTURES_QUEUE);
        List<Thread> flightThreads = new ArrayList<>();

        for (int minute = 0; minute < SIMULATION_TIME_IN_MINUTES; minute++) {
            airport.setCurrentMinute(minute);

            int arrivals = Poisson.getRandom(ARRIVAL_MEAN);
            for (int i = 0; i < arrivals; i++) {
                String id = "LIS-" + arrivalCounter.incrementAndGet();
                Flight flight = new Flight(id, FlightType.ARRIVAL, airport,
                        MIN_LANDING_DURATION, MAX_LANDING_DURATION, TIME_UNIT_MS);
                Thread t = new Thread(flight, id);
                flightThreads.add(t);
                t.start();
            }

            int departures = Poisson.getRandom(DEPARTURE_MEAN);
            for (int i = 0; i < departures; i++) {
                String id = "LIS-" + departureCounter.incrementAndGet();
                Flight flight = new Flight(id, FlightType.DEPARTURE, airport,
                        MIN_TAKEOFF_DURATION, MAX_TAKEOFF_DURATION, TIME_UNIT_MS);
                Thread t = new Thread(flight, id);
                flightThreads.add(t);
                t.start();
            }

            Thread.sleep(TIME_UNIT_MS);
        }

        waitForAllFlights(flightThreads);
        airport.printStatistics();
    }

    private static void runConcurrencyTest() throws InterruptedException {
        Airport airport = new Airport(2, 10, 10);
        airport.setCurrentMinute(614); // 10:14
        List<Thread> threads = new ArrayList<>();

        Flight f1 = new Flight("Flight-1", FlightType.ARRIVAL, airport, 3, 3, 50);
        Flight f2 = new Flight("Flight-2", FlightType.DEPARTURE, airport, 3, 3, 50);
        Flight f3 = new Flight("Flight-3", FlightType.ARRIVAL, airport, 2, 2, 50);

        threads.add(new Thread(f1));
        threads.add(new Thread(f2));
        threads.add(new Thread(f3));

        for (Thread t : threads) {
            t.start();
        }

        Thread.sleep(100);
        airport.setCurrentMinute(617); // 10:17
        waitForAllFlights(threads);
        airport.printStatistics();
    }

    private static void runMutualExclusionTest() throws InterruptedException {
        Airport airport = new Airport(1, 10, 10);
        airport.setCurrentMinute(720); // 12:00
        List<Thread> threads = new ArrayList<>();

        for (int i = 1; i <= 4; i++) {
            FlightType type = (i % 2 == 1) ? FlightType.ARRIVAL : FlightType.DEPARTURE;
            Flight f = new Flight("MutexFlight-" + i, type, airport, 2, 2, 30);
            threads.add(new Thread(f));
        }

        for (Thread t : threads) {
            t.start();
        }

        waitForAllFlights(threads);
        airport.printStatistics();
    }

    private static void runQueueCapacityTest() throws InterruptedException {
        // 1 pista longa (duração 10 unidades) e filas com capacidade máxima de 1
        Airport airport = new Airport(1, 1, 1);
        airport.setCurrentMinute(840); // 14:00
        List<Thread> threads = new ArrayList<>();

        // Ocupa a pista e enche as filas (1 chegada + 1 partida em fila, os restantes são desviados/cancelados)
        for (int i = 1; i <= 4; i++) {
            Flight arr = new Flight("CapArr-" + i, FlightType.ARRIVAL, airport, 10, 10, 20);
            Thread tArr = new Thread(arr);
            threads.add(tArr);
            tArr.start();
            Thread.sleep(5);

            Flight dep = new Flight("CapDep-" + i, FlightType.DEPARTURE, airport, 10, 10, 20);
            Thread tDep = new Thread(dep);
            threads.add(tDep);
            tDep.start();
            Thread.sleep(5);
        }

        waitForAllFlights(threads);
        airport.printStatistics();
    }

    private static void waitForAllFlights(List<Thread> threads) throws InterruptedException {
        for (Thread t : threads) {
            t.join();
        }
    }
}