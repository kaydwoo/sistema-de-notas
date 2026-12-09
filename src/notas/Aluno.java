package notas;

import java.math.BigDecimal;
import java.math.RoundingMode;
import static notas.Validacao.*;

record Aluno(String nome, BigDecimal nota1, BigDecimal nota2, BigDecimal nota3) {
    Aluno {
        nome = validarNome(nome);
        nota1 = validarNota(nota1);
        nota2 = validarNota(nota2);
        nota3 = validarNota(nota3);
    }

    BigDecimal media() {
        BigDecimal soma = nota1.add(nota2).add(nota3);
        return soma.divide(BigDecimal.valueOf(3), 2, RoundingMode.HALF_UP);
    }

    String[] campos() {
        return new String[]{nome, exibir(nota1), exibir(nota2), exibir(nota3)};
    }

    String resumo() {
        return nome + " | " + exibir(nota1) + " | " + exibir(nota2) +
               " | " + exibir(nota3) + " | Média: " + exibir(media());
    }
}
