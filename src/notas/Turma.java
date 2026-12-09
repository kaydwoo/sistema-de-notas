package notas;

import java.util.ArrayList;
import java.util.Objects;

final class Turma {
    static final int MAX_ALUNOS = 10_000;
    private final ArrayList<Aluno> alunos = new ArrayList<>();
    private int previstos;

    Turma(int previstos) {
        if (previstos < 1 || previstos > MAX_ALUNOS) throw new IllegalArgumentException("Quantidade de alunos inválida.");
        this.previstos = previstos;
    }

    int tamanho() { return alunos.size(); }
    int previstos() { return previstos; }
    Aluno obter(int indice) { return alunos.get(indice); }

    void adicionarVagas(int vagas) {
        if (vagas < 1 || vagas > MAX_ALUNOS - previstos) {
            throw new IllegalArgumentException("Quantidade de vagas inválida.");
        }
        previstos += vagas;
    }

    void incluir(Aluno aluno) {
        if (tamanho() >= MAX_ALUNOS) throw new IllegalArgumentException("A turma atingiu o limite de alunos.");
        alunos.add(Objects.requireNonNull(aluno));
        previstos = Math.max(previstos, tamanho());
    }

    void corrigir(int indice, Aluno novo) {
        if (indice < 0 || indice >= tamanho()) throw new IllegalArgumentException("Aluno não encontrado.");
        alunos.set(indice, Objects.requireNonNull(novo));
    }
}
