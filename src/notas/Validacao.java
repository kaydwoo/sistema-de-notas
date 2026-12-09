package notas;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.util.regex.Pattern;

final class Validacao {
    private Validacao() {}

    static String exibir(BigDecimal valor) {
        return valor.setScale(2, RoundingMode.UNNECESSARY).toPlainString().replace('.', ',');
    }

    private static final Pattern NOME = Pattern.compile(
        "[\\p{L}][\\p{L}\\p{M}\\p{Nd} .’'‐‑-]*");
    private static final Pattern NOTA = Pattern.compile("[0-9]{1,2}([.,][0-9]{1,2})?");

    static String validarNome(String texto) {
        if (texto == null || texto.length() > 256) throw new IllegalArgumentException("Informe um nome com até 120 caracteres.");
        String nome = Normalizer.normalize(texto, Normalizer.Form.NFC)
                .replaceAll("\\p{Zs}+", " ").strip();
        if (nome.isEmpty() || nome.length() > 120 || !NOME.matcher(nome).matches()) {
            throw new IllegalArgumentException("Digite um nome de até 120 caracteres, começando por uma letra.");
        }
        return nome;
    }

    static BigDecimal validarNota(BigDecimal valor) {
        if (valor == null || valor.signum() < 0 || valor.compareTo(BigDecimal.TEN) > 0
                || valor.scale() > 2) throw new IllegalArgumentException("Use uma nota de 0 a 10 com até duas casas decimais.");
        return valor.setScale(2);
    }

    static BigDecimal nota(String texto) {
        String s = texto == null ? "" : texto.strip();
        if (!NOTA.matcher(s).matches()) throw new IllegalArgumentException("Use um número de 0 a 10, como 7,5 ou 8.25.");
        return validarNota(new BigDecimal(s.replace(',', '.')));
    }

    static int quantidade(String texto, int maximo) {
        String s = texto == null ? "" : texto.strip();
        if (s.matches("[0-9]{1,5}")) {
            int n = Integer.parseInt(s);
            if (n >= 1 && n <= maximo) return n;
        }
        throw new IllegalArgumentException("Informe um número inteiro de 1 a " + maximo + ".");
    }
}
