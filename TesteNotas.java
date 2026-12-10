import javax.swing.SwingUtilities;

public class TesteNotas {
    public static void main(String[] args) throws Exception {
        conferir(SistemaNotas.calcularMedia(7, 8, 9) == 8, "Média das três notas");
        conferir(SistemaNotas.converterNota("8,25") == 8.25, "Nota com vírgula");
        conferir(SistemaNotas.converterNota("10.00") == 10, "Nota máxima");
        SwingUtilities.invokeAndWait(TesteNotas::testarBoletim);
        System.out.println("Todos os testes passaram.");
    }

    static void testarBoletim() {
        SistemaNotas.previstos = 2;
        SistemaNotas.TelaProfessor tela = new SistemaNotas.TelaProfessor();
        SistemaNotas.FichaAluno ana = new SistemaNotas.FichaAluno(0);
        ana.nome.setText("Ana Lima");
        ana.camposNotas[0].setText("7");
        ana.camposNotas[1].setText("8");
        ana.camposNotas[2].setText("11");
        conferir(!ana.confirmar() && SistemaNotas.total == 0, "Nota inválida impede o cadastro");
        conferir(ana.aviso.getText().startsWith("Nota 3"), "A ficha indica o campo a corrigir");
        ana.camposNotas[2].setText("9");
        conferir(ana.confirmar(), "Cadastro de Ana");

        SistemaNotas.FichaAluno bruno = new SistemaNotas.FichaAluno(1);
        bruno.nome.setText("Bruno Reis");
        bruno.camposNotas[0].setText("6,5");
        bruno.camposNotas[1].setText("7,5");
        bruno.camposNotas[2].setText("8,5");
        conferir(bruno.confirmar(), "Cadastro de Bruno");
        tela.atualizar();
        conferir(tela.modelo.getValueAt(0, 5).equals("8,00"), "Média de Ana na tabela");
        conferir(tela.modelo.getValueAt(1, 5).equals("7,50"), "Média de Bruno na tabela");

        tela.busca.setText("BRÚNO");
        conferir(tela.tabela.getRowCount() == 1 && tela.modelo.getValueAt(0, 0).equals(2),
                "A busca mantém o número de chamada");
        tela.tabela.setRowSelectionInterval(0, 0);
        conferir(tela.editar.isEnabled(), "A seleção habilita a edição");
        SistemaNotas.FichaAluno correcao = new SistemaNotas.FichaAluno(0);
        correcao.camposNotas[0].setText("10");
        correcao.camposNotas[1].setText("-1");
        conferir(!correcao.confirmar() && SistemaNotas.notas[0][0] == 7, "Correção inválida preserva a nota anterior");
        correcao.camposNotas[1].setText("8");
        conferir(correcao.confirmar(), "Correção da primeira nota de Ana");
        tela.busca.setText("");
        conferir(tela.modelo.getValueAt(0, 5).equals("9,00"), "A média passa para 9,00");
        conferir(tela.modelo.getValueAt(1, 5).equals("7,50"), "A nota de Bruno continua igual");
    }

    static void conferir(boolean passou, String caso) {
        if (!passou) throw new AssertionError(caso);
        System.out.println("OK - " + caso);
    }
}
