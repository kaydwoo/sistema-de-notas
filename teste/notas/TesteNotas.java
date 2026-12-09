package notas;

import java.io.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Arrays;
import javax.swing.SwingUtilities;

public final class TesteNotas {
    static int verificacoes;

    static void conferir(boolean ok, String caso) {
        if (!ok) throw new AssertionError(caso);
        verificacoes++;
    }

    interface Acao { void executar() throws Exception; }

    static void recusar(Class<? extends Exception> tipo, Acao tarefa, String caso) throws Exception {
        try { tarefa.executar(); }
        catch (Exception e) {
            if (!tipo.isInstance(e)) throw new AssertionError("Falha inesperada em " + caso, e);
            verificacoes++;
            return;
        }
        throw new AssertionError("Aceitou " + caso);
    }

    static Aluno aluno(String nome, String n1, String n2, String n3) {
        return new Aluno(nome, Validacao.nota(n1), Validacao.nota(n2), Validacao.nota(n3));
    }

    static void regras() throws Exception {
        conferir(aluno("Ana", "7", "8", "9").media().toPlainString().equals("8.00"), "média inteira");
        conferir(aluno("João", "7,5", "8.25", "10").media().toPlainString().equals("8.58"), "decimais mistos");
        conferir(aluno("Ana", "0", "0", "0,01").media().toPlainString().equals("0.00"), "arredondar para baixo");
        conferir(aluno("Ana", "0", "0", "0.02").media().toPlainString().equals("0.01"), "arredondar para cima");
        conferir(aluno("Ana", "10,00", "10", "10.0").media().toPlainString().equals("10.00"), "limite 10");
        conferir(aluno("Ana", "0", "0", "0").media().signum() == 0, "limite zero");
        conferir(Validacao.validarNome("  Joa\u0303o   D’Ávila-Sá  ").equals("João D’Ávila-Sá"), "Unicode");
        conferir(Validacao.quantidade("1", 10000) == 1, "um aluno");
        conferir(Validacao.quantidade("10", 10000) == 10, "dez alunos");
        conferir(Validacao.quantidade("10000", 10000) == 10000, "quantidade máxima");
        for (String s : new String[]{"", "-", "0", "10001", "-1", "NaN", "1.5", "3,5", "9".repeat(2000)})
            recusar(IllegalArgumentException.class, () -> Validacao.quantidade(s, 10000), "quantidade inválida");
        for (String s : new String[]{"", " ", "1234", "x\nY", "A\u0000B", "<html>Oi", "A".repeat(121)})
            recusar(IllegalArgumentException.class, () -> Validacao.validarNome(s), "nome inválido");
        for (String s : new String[]{"", " ", "x", "NaN", "-1", "11", "10.01", "8,042", "1e1", "1.2,3", "Infinity",
                "5.", "0x0", "9".repeat(3000)})
            recusar(IllegalArgumentException.class, () -> Validacao.nota(s), "nota inválida");
        recusar(IllegalArgumentException.class, () -> new Aluno("Ana", BigDecimal.TEN,
                new BigDecimal("10.01"), BigDecimal.ZERO), "nota inválida no construtor");
        var turma = new Turma(2);
        var primeira = aluno("Ana", "7", "8", "9");
        turma.incluir(primeira);
        turma.incluir(aluno("Ana", "0", "10", "10"));
        turma.corrigir(1, aluno("Ana", "1", "10", "10"));
        conferir(turma.obter(0).equals(primeira) && turma.obter(1).media().toPlainString().equals("7.00"), "homônimos");
        recusar(IllegalArgumentException.class, () -> turma.corrigir(2, primeira), "índice inexistente");
        System.out.println("OK  Cálculo, nomes, notas, quantidades e homônimos");
    }

    static String terminal(String linhas) {
        StringWriter saida = new StringWriter();
        new Terminal(new StringReader(linhas), new PrintWriter(saida, true), null).executar();
        return saida.toString();
    }

    static void testarTerminal() {
        String uma = terminal("0\r\n1\r\n\r\nLuísa\r\nx\r\n7,5\r\n8,5\r\n9\r\n1\r\n0\r\n");
        conferir(uma.contains("Luísa") && uma.contains("Média: 8,33"), "uma aluna e CRLF");
        StringBuilder dados = new StringBuilder("10\n");
        for (int i = 1; i <= 10; i++) dados.append("Aluno ").append(i).append("\n7\n8\n9\n");
        dados.append("2\n0\n11\n10\nJoana\n10\n\n\n3\n1\nLia\n10\n10\n10\n1\n0\n");
        String lote = terminal(dados.toString());
        conferir(lote.contains("Aluno 10 de 10") && lote.contains("Nº 10   Joana | 10,00 | 8,00 | 9,00 | Média: 9,00"), "corrigir aluno 10");
        conferir(lote.contains("Nº 11   Lia") && lote.contains("Média: 10,00"), "acrescentar aluno");
        conferir(terminal("1\n" + "a".repeat(100000) + "\nAna\n0\n0\n0\n0\n").contains("Média: 0,00"), "linha excessiva");
        conferir(terminal("1\nJoão\n7\n").contains("Entrada encerrada"), "entrada incompleta");
        System.out.println("OK  Terminal com 1, 10 e 11 alunos, correção e entradas inválidas");
    }

    static void formulario() {
        Janela.configurar();
        var j = new Janela();
        j.qtd.setText("0");
        j.iniciar.doClick(0);
        conferir(j.doc == null && !j.avisoInicio.getText().isBlank(), "impedir turma vazia");
        j.qtd.setText("10");
        j.iniciar.doClick(0);
        j.confirmar.doClick(0);
        conferir(j.doc.turma.tamanho() == 0, "impedir cadastro vazio");
        for (int i = 1; i <= 10; i++) {
            j.nome.setText(i == 8 ? "Érica" : "Aluno " + i);
            j.notas[0].setText("7");
            j.notas[1].setText("8,00");
            j.notas[2].setText("9.0");
            if (!j.previa.getText().equals("8,00")) throw new AssertionError("prévia da média");
            j.confirmar.doClick(0);
        }
        conferir(j.tabela.getRowCount() == 10 && j.doc.turma.tamanho() == 10, "dez cadastros na tabela");
        j.busca.setText("erica");
        conferir(j.tabela.getRowCount() == 1 && j.tabela.convertRowIndexToModel(0) == 7, "busca sem acento");
        j.tabela.setRowSelectionInterval(0, 0);
        j.tabela.getActionMap().get("editar").actionPerformed(null);
        conferir(j.editando == 7 && j.nome.getText().equals("Érica"), "editar linha filtrada");
        j.notas[0].setText("11");
        j.confirmar.doClick(0);
        conferir(j.doc.turma.obter(7).nota1().toPlainString().equals("7.00") && j.previa.getText().equals("—"),
                "rejeitar edição e preservar valor anterior");
        j.notas[0].setText("10");
        j.nome.setText("Maria");
        conferir(j.previa.getText().equals("9,00"), "recalcular antes de gravar");
        j.confirmar.doClick(0);
        conferir(j.tabela.getRowCount() == 10 && j.tabela.getValueAt(7, 5).equals("9,00")
                && j.tabela.getValueAt(7, 1).equals("Maria") && j.tabela.getValueAt(0, 5).equals("8,00"),
                "alterar apenas o aluno pesquisado");
        j.editar(9);
        j.cancelar.doClick(0);
        conferir(j.editando == -1 && !j.pendente(), "cancelar edição");
        j.busca.setText("inexistente");
        conferir(j.tabela.getRowCount() == 0, "busca vazia");
        j.exibirInicio();
        conferir(j.doc == null && j.tabela.getRowCount() == 0 && j.nome.getText().isEmpty(), "fechar a turma");
        System.out.println("OK  Formulário, edição, filtro e prévia da tabela Swing");
    }

    static void arquivos() throws Exception {
        Path pasta = Files.createTempDirectory("teste-caderno-");
        Path arq = pasta.resolve("teste.notas"), copia = pasta.resolve("copia.notas");
        char[] s = "Frase temporária usada apenas pelo teste".toCharArray();
        try (var d = new ArquivoTurma(new Turma(10))) {
            recusar(IllegalArgumentException.class, () -> d.salvarComo(arq, "curta".toCharArray()), "senha curta");
            recusar(IllegalArgumentException.class, () -> ArquivoTurma.conferirSenha(s, "diferente".toCharArray()), "senhas diferentes");
            recusar(IOException.class, () -> d.salvarComo(arq, s), "turma sem cadastros");
            var a = aluno("Helena", "8,75", "7", "10");
            d.turma.incluir(a);
            d.salvarComo(arq, s);
            byte[] v1 = Files.readAllBytes(arq);
            String conteudo = new String(v1, StandardCharsets.ISO_8859_1);
            conferir(!conteudo.contains("Helena") && !conteudo.contains("temporária"), "dados ausentes em texto claro");
            d.salvar();
            byte[] v2 = Files.readAllBytes(arq);
            conferir(!Arrays.equals(v1, v2), "novo IV a cada gravação");
            recusar(FileAlreadyExistsException.class, () -> d.salvarComo(arq, s), "sobrescrever uma turma com Salvar como");
            conferir(Arrays.equals(v2, Files.readAllBytes(arq)), "preservar arquivo existente");
            recusar(IOException.class, () -> ArquivoTurma.abrir(arq, "senha propositalmente incorreta".toCharArray()), "senha incorreta");
            try (var outra = ArquivoTurma.abrir(arq, s)) {
                conferir(outra.turma.obter(0).equals(a) && outra.turma.previstos() == 10, "reabrir turma parcial");
                d.turma.corrigir(0, aluno("Helena", "10", "10", "10"));
                d.salvar();
                recusar(IOException.class, outra::salvar, "perder alteração de outra sessão");
                outra.salvarComo(copia, s);
                conferir(Files.exists(copia), "salvar cópia após conflito");
            }
            try (var nova = ArquivoTurma.abrir(arq, s)) {
                conferir(nova.turma.obter(0).media().toPlainString().equals("10.00"), "reabrir registro atualizado");
            }
            byte[] original = Files.readAllBytes(arq);
            for (int i : new int[]{0, 9, ArquivoTurma.CABECALHO, original.length - 1}) {
                byte[] modificado = original.clone();
                modificado[i] ^= 1;
                Files.write(arq, modificado);
                recusar(IOException.class, () -> ArquivoTurma.abrir(arq, s), "arquivo adulterado na posição " + i);
            }
            Files.write(arq, Arrays.copyOf(original, 10));
            recusar(IOException.class, () -> ArquivoTurma.abrir(arq, s), "arquivo incompleto");
            Files.write(arq, new byte[ArquivoTurma.LIMITE + 1]);
            recusar(IOException.class, () -> ArquivoTurma.abrir(arq, s), "arquivo grande demais");
            Files.delete(arq);
            var maior = new Turma(Turma.MAX_ALUNOS);
            var longo = aluno("龍".repeat(120), "0", "10", "10");
            for (int i = 0; i < Turma.MAX_ALUNOS; i++) maior.incluir(longo);
            recusar(IllegalArgumentException.class, () -> maior.incluir(a), "ultrapassar limite técnico");
            try (var grande = new ArquivoTurma(maior)) { grande.salvarComo(arq, s); }
            try (var volta = ArquivoTurma.abrir(arq, s)) {
                conferir(volta.turma.tamanho() == 10000 && volta.turma.obter(9999).equals(longo),
                        "capacidade de 10.000 alunos com nomes no comprimento máximo");
            }
        } finally {
            Arrays.fill(s, '\0');
            Files.deleteIfExists(arq);
            Files.deleteIfExists(copia);
            Files.deleteIfExists(pasta);
        }
        System.out.println("OK  Senha, integridade, cópia, conflitos e arquivo com 10.000 alunos");
    }

    public static void main(String[] args) throws Exception {
        regras();
        testarTerminal();
        SwingUtilities.invokeAndWait(TesteNotas::formulario);
        arquivos();
        System.out.println(verificacoes + " verificações concluídas com sucesso.");
    }
}
