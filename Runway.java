/**
 * Nº Aluno: 22408773 , 22407223
 * Nome Aluno: Francisco Dias , Gonçalo Ruão
 * Curso: Engenharia Informática e Aplicações
 * Disciplina: Programação Concorrente e Distribuída
 * Trabalho: Trabalho Prático 1 - Simulação de um Aeroporto
 * Data: 2026/2027
 * Descrição: Representa uma pista do aeroporto e mantém as estatísticas individuais de movimentos.
 */
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

public class Runway {
    private final int id;
    private final AtomicInteger landings = new AtomicInteger(0);
    private final AtomicInteger takeoffs = new AtomicInteger(0);
    private final AtomicBoolean occupied = new AtomicBoolean(false);

    public Runway(int id) {
        this.id = id;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return "Runway-" + id;
    }

    public void occupy() {
        occupied.set(true);
    }

    public void release() {
        occupied.set(false);
    }

    public boolean isOccupied() {
        return occupied.get();
    }

    public void recordLanding() {
        landings.incrementAndGet();
    }

    public void recordTakeoff() {
        takeoffs.incrementAndGet();
    }

    public int getLandings() {
        return landings.get();
    }

    public int getTakeoffs() {
        return takeoffs.get();
    }

    public int getTotalMovements() {
        return landings.get() + takeoffs.get();
    }
}