package notas;

import java.io.*;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.function.Function;
import static notas.Turma.MAX_ALUNOS;
import static notas.Validacao.quantidade;
import static notas.ArquivoTurma.comExtensao;
import static notas.ArquivoTurma.mensagem;

final class Terminal {
    final Reader entrada;
    final PrintWriter saida;
    final Console console;
    ArquivoTurma doc;
    boolean ignorarLF;

    Terminal(Reader entrada, PrintWriter saida, Console console) {
        this.entrada = entrada;
        this.saida = saida;
        this.console = console;
    }

    String ler(String pergunta) throws IOException {
        for (;;) {
            saida.print(pergunta);
            saida.flush();
            StringBuilder s = new StringBuilder();
            boolean excesso = false;
            while (true) {
                int c = entrada.read();
                if (ignorarLF) {
                    ignorarLF = false;
                    if (c == '\n') continue;
                }
                if (c < 0 && s.isEmpty()) throw new EOFException();
                if (c < 0 || c == '\n' || c == '\r') {
                    ignorarLF = c == '\r';
                    break;
                }
                if (s.length() < 256) s.append((char) c);
                else excesso = true;
            }
            if (!excesso) return s.toString().strip();
            saida.println("Entrada longa demais. Tente novamente.");
        }
    }

    <T> T perguntar(String rotulo, String anterior, Function<String, T> converter) throws IOException {
        String dica = anterior == null ? "" : " [" + anterior + "]";
        while (true) {
            String s = ler(rotulo + dica + ": ");
            try { return converter.apply(s.isEmpty() && anterior != null ? anterior : s); }
            catch (IllegalArgumentException e) { saida.println(e.getMessage()); }
        }
    }

    void aluno(int indice) throws IOException {
        Turma turma = doc.turma;
        boolean editar = indice < turma.tamanho();
        String[] anterior = editar ? turma.obter(indice).campos() : new String[4];
        if (editar) saida.println("Aluno nº " + (indice + 1) + ". Pressione Enter para manter um campo.");
        else saida.println("Aluno " + (indice + 1) + " de " + turma.previstos());
        String nome = perguntar("Nome do aluno", anterior[0], Validacao::validarNome);
        BigDecimal n1 = perguntar("Nota 1", anterior[1], Validacao::nota);
        BigDecimal n2 = perguntar("Nota 2", anterior[2], Validacao::nota);
        BigDecimal n3 = perguntar("Nota 3", anterior[3], Validacao::nota);
        Aluno novo = new Aluno(nome, n1, n2, n3);
        if (editar) turma.corrigir(indice, novo);
        else turma.incluir(novo);
        doc.alterado = true;
        saida.println("Nº " + (indice + 1) + "   " + novo.resumo());
    }

    void listar() {
        saida.println("\nNº   Aluno | Nota 1 | Nota 2 | Nota 3 | Média");
        for (int i = 0; i < doc.turma.tamanho(); i++)
            saida.println((i + 1) + "   " + doc.turma.obter(i).resumo());
    }

    Path arquivo() throws IOException {
        String s = ler("Nome ou caminho do arquivo .notas: ");
        if (s.isBlank() || s.chars().anyMatch(Character::isISOControl)) throw new IllegalArgumentException("Informe um nome de arquivo válido.");
        return comExtensao(Path.of(s));
    }

    char[] senha(String pergunta) throws EOFException {
        char[] s = console.readPassword("%s", pergunta);
        if (s == null) throw new EOFException();
        return s;
    }

    void abrir() throws IOException, GeneralSecurityException {
        Path p = arquivo();
        char[] s = senha("Senha da turma: ");
        try { doc = ArquivoTurma.abrir(p, s); }
        finally { Arrays.fill(s, '\0'); }
        listar();
    }

    void salvar(boolean copia) throws IOException, GeneralSecurityException {
        if (console == null) {
            saida.println("Para digitar a senha de forma privada, use um terminal interativo ou a janela.");
            return;
        }
        if (!doc.emDisco() || copia) {
            Path p = arquivo();
            saida.println("Use de 15 a 128 caracteres. Não há recuperação de senha.");
            char[] s = senha("Crie uma senha: ");
            char[] rep = null;
            try {
                rep = senha("Repita a senha: ");
                ArquivoTurma.conferirSenha(s, rep);
                doc.salvarComo(p, s);
            } finally {
                Arrays.fill(s, '\0');
                if (rep != null) Arrays.fill(rep, '\0');
            }
        } else doc.salvar();
        saida.println("Turma salva com criptografia.");
    }

    void executar() {
        saida.println("Caderno de notas (3 notas de 0 a 10)");
        if (console == null) saida.println("Nesta sessão, os dados ficam só na memória.");
        try {
            while (doc == null) {
                String s = ler("Quantos alunos deseja cadastrar?" +
                        (console == null ? " " : " (A para abrir uma turma salva) "));
                try {
                    if (console != null && "A".equalsIgnoreCase(s)) abrir();
                    else doc = new ArquivoTurma(new Turma(quantidade(s, MAX_ALUNOS)));
                } catch (EOFException e) { throw e; }
                catch (GeneralSecurityException | IOException | IllegalArgumentException e) {
                    saida.println(mensagem(e));
                }
            }
            Turma t = doc.turma;
            while (true) {
                while (t.tamanho() < t.previstos()) aluno(t.tamanho());
                saida.println("\n1 Listar   2 Editar   3 Adicionar" +
                        (console == null ? "" : "   4 Salvar   5 Salvar cópia") + "   0 Sair");
                try {
                    switch (ler("Escolha: ")) {
                        case "1" -> listar();
                        case "2" -> {
                            int numero = perguntar("Nº do aluno", null, s -> quantidade(s, t.tamanho()));
                            aluno(numero - 1);
                        }
                        case "3" -> {
                            if (t.tamanho() == MAX_ALUNOS) saida.println("Turma cheia.");
                            else t.adicionarVagas(perguntar("Quantos alunos deseja acrescentar?", null,
                                    s -> quantidade(s, MAX_ALUNOS - t.tamanho())));
                        }
                        case "4" -> salvar(false);
                        case "5" -> salvar(true);
                        case "0" -> {
                            if (console != null && doc.alterado &&
                                    !"s".equalsIgnoreCase(ler("Sair sem salvar as alterações? [s/N] "))) continue;
                            return;
                        }
                        default -> saida.println("Opção inválida.");
                    }
                } catch (EOFException e) { throw e; }
                catch (GeneralSecurityException | IOException | IllegalArgumentException e) {
                    saida.println(mensagem(e));
                }
            }
        } catch (EOFException e) {
            saida.println("\nEntrada encerrada. Alterações não salvas foram descartadas.");
        } catch (IOException e) {
            saida.println("O terminal parou de responder.");
        } finally {
            if (doc != null) doc.close();
            saida.flush();
        }
    }
}
