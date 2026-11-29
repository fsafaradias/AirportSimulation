/**
 * Nº Aluno: 22408773 , 22407223
 * Nome Aluno: Francisco Dias , Gonçalo Ruão
 * Curso: Engenharia Informática e Aplicações
 * Disciplina: Programação Concorrente e Distribuída
 * Trabalho: Trabalho Prático 1 - Simulação de um Aeroporto
 * Data: 2026/2027
 * Descrição: Classe utilitária para geração de chegadas e partidas segundo uma distribuição de Poisson.
 */
import java.util.Random;

public class Poisson {
    private static final Random r = new Random();

    /**
     * Calcula o número de eventos (voos) numa unidade de tempo com base na média esperada.
     *
     * @param mean Frequência média de voos por unidade de tempo.
     * @return Número inteiro de voos (>= 0).
     */
    public static int getRandom(double mean) {
        double L = Math.exp(-mean);
        int x = 0;
        double p = 1.0;
        do {
            x++;
            p *= r.nextDouble();
        } while (p > L);
        return x - 1;
    }
}