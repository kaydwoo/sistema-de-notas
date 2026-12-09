package notas;

import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.math.BigDecimal;
import java.nio.file.*;
import java.text.Normalizer;
import java.util.Arrays;
import java.util.Locale;
import javax.swing.*;
import javax.swing.border.MatteBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.*;
import static notas.Componentes.*;
import static notas.Turma.MAX_ALUNOS;
import static notas.ArquivoTurma.comExtensao;
import static notas.ArquivoTurma.mensagem;
import static notas.Validacao.*;

final class Janela {
    JFrame janela;
    ArquivoTurma doc;
    int editando = -1;
    final JPanel raiz = new JPanel(new BorderLayout()), corpo = painel(new BorderLayout());
    final JTextField qtd = campo(7), nome = campo(120), busca = campo(120);
    final JTextField[] notas = {campo(12), campo(12), campo(12)};
    final JLabel titulo = texto("", 19, true, TEXTO), total = texto("", 14, false, CINZA);
    final JLabel previa = texto("—", 19, true, VERDE), aviso = texto(" ", 13, false, CINZA);
    final JLabel estado = texto("", 13, true, CINZA), retorno = texto("", 13, false, CINZA);
    final JLabel avisoInicio = texto(" ", 13, false, ALERTA);
    final JButton nova = botao("Nova turma", false, this::novaTurma);
    final JButton abrir = botao("Abrir turma", false, this::abrirArquivo);
    final JButton salvar = botao("Salvar turma", true, () -> salvarArquivo(false));
    final JButton copia = botao("Salvar cópia", false, () -> salvarArquivo(true));
    final JButton confirmar = botao("Cadastrar", true, this::registrar);
    final JButton cancelar = botao("Cancelar edição", false, this::cancelarEdicao);
    final JButton iniciar = botao("Começar", true, this::iniciarTurma);
    final Modelo modelo = new Modelo();
    final JTable tabela = new JTable(modelo) {
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getRowCount() != 0 || getHeight() < 50) return;
            Graphics2D d = grafico(g);
            d.setFont(fonte(14, false));
            d.setColor(CINZA);
            String s = busca.getText().isBlank() ? "Os alunos cadastrados aparecerão aqui."
                    : "Nenhum aluno encontrado. Confira o nome da busca.";
            int x = (getWidth() - d.getFontMetrics().stringWidth(s)) / 2;
            d.drawString(s, Math.max(4, x), getHeight() / 2 + 4);
            d.dispose();
        }
    };
    final TableRowSorter<Modelo> filtro = new TableRowSorter<>(modelo);
    final JPanel inicio, trabalho;

    static void configurar() {
        UIManager.put("OptionPane.yesButtonText", "Sim");
        UIManager.put("OptionPane.noButtonText", "Não");
        UIManager.put("OptionPane.cancelButtonText", "Cancelar");
        UIManager.put("OptionPane.okButtonText", "OK");
        UIManager.put("FileChooser.openButtonText", "Abrir");
        UIManager.put("FileChooser.saveButtonText", "Salvar");
        UIManager.put("FileChooser.cancelButtonText", "Cancelar");
        UIManager.put("FileChooser.fileNameLabelText", "Nome do arquivo");
        UIManager.put("FileChooser.filesOfTypeLabelText", "Tipo");
        UIManager.put("OptionPane.messageFont", fonte(14, false));
    }

    Janela() {
        raiz.setBackground(FUNDO);
        JPanel topo = new JPanel(new BorderLayout(12, 0));
        topo.setBackground(MARINHO);
        topo.setBorder(margem(15, 28, 15, 28));
        JLabel marca = texto("Caderno de notas", 21, true, BRANCO);
        marca.setIcon(new Livro());
        marca.setIconTextGap(13);
        topo.add(marca, BorderLayout.WEST);
        JPanel acoes = painel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        for (JButton b : new JButton[]{nova, abrir, copia}) {
            b.setBackground(new Color(0x29475C));
            b.setForeground(BRANCO);
            acoes.add(b);
        }
        salvar.setBackground(MENTA);
        salvar.setForeground(MARINHO);
        acoes.add(salvar);
        topo.add(acoes, BorderLayout.EAST);
        raiz.add(topo, BorderLayout.NORTH);
        raiz.add(corpo, BorderLayout.CENTER);
        inicio = criarInicio();
        trabalho = criarBoletim();
        qtd.addActionListener(e -> iniciarTurma());
        nome.addActionListener(e -> focar(notas[0]));
        for (int i = 0; i < 3; i++) {
            int pos = i;
            notas[i].setHorizontalAlignment(JTextField.CENTER);
            notas[i].addActionListener(e -> {
                if (pos < 2) focar(notas[pos + 1]);
                else registrar();
            });
            aoDigitar(notas[i], this::atualizarPrevia);
        }
        aoDigitar(nome, this::atualizarPrevia);
        aoDigitar(busca, this::filtrar);
        exibirInicio();
    }

    void mostrar() {
        janela = new JFrame("Caderno de notas");
        janela.setIconImage(icone());
        janela.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        janela.addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) {
                if (!autorizarSaida()) return;
                if (doc != null) doc.close();
                janela.dispose();
            }
        });
        janela.setContentPane(raiz);
        janela.setMinimumSize(new Dimension(930, 540));
        Rectangle tela = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        janela.setSize(Math.min(1100, tela.width), Math.min(720, tela.height));
        janela.setLocationRelativeTo(null);
        raiz.registerKeyboardAction(e -> salvarArquivo(false),
                KeyStroke.getKeyStroke(KeyEvent.VK_S, InputEvent.CTRL_DOWN_MASK),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        janela.setVisible(true);
        focar(qtd);
    }

    JPanel criarInicio() {
        JPanel centro = painel(new GridBagLayout());
        JPanel cartao = cartao(new BorderLayout(0, 20), 32, 36);
        JPanel linhas = painel(new BorderLayout(0, 8));
        linhas.add(texto("Nova turma", 26, true, TEXTO), BorderLayout.NORTH);
        linhas.add(texto("Quantos alunos você vai cadastrar?", 16, false, TEXTO), BorderLayout.SOUTH);
        cartao.add(linhas, BorderLayout.NORTH);
        JPanel linha = painel(new BorderLayout(12, 0));
        qtd.setHorizontalAlignment(JTextField.CENTER);
        qtd.setFont(fonte(19, true));
        qtd.getAccessibleContext().setAccessibleName("Quantidade de alunos");
        linha.add(qtd, BorderLayout.CENTER);
        iniciar.setPreferredSize(new Dimension(165, 46));
        linha.add(iniciar, BorderLayout.EAST);
        cartao.add(linha, BorderLayout.CENTER);
        JPanel dicas = painel(new GridLayout(0, 1, 0, 3));
        dicas.add(texto("Você pode incluir mais alunos depois.", 14, false, CINZA));
        dicas.add(avisoInicio);
        cartao.add(dicas, BorderLayout.SOUTH);
        cartao.setPreferredSize(new Dimension(480, 282));
        centro.add(cartao);
        return centro;
    }

    JPanel criarBoletim() {
        JPanel pagina = painel(new BorderLayout(0, 16));
        pagina.setBorder(margem(22, 28, 15, 28));
        JPanel form = cartao(new BorderLayout(0, 12), 16, 20);
        JPanel topo = painel(new BorderLayout(12, 0));
        topo.add(titulo, BorderLayout.WEST);
        aviso.setHorizontalAlignment(SwingConstants.RIGHT);
        topo.add(aviso, BorderLayout.CENTER);
        cancelar.setPreferredSize(new Dimension(158, 32));
        topo.add(cancelar, BorderLayout.EAST);
        topo.setPreferredSize(new Dimension(1, 32));
        form.add(topo, BorderLayout.NORTH);
        JPanel linha = painel(new GridBagLayout());
        previa.setOpaque(true);
        previa.setBackground(GELO);
        previa.setHorizontalAlignment(SwingConstants.CENTER);
        String[] rotulos = {"Nome do aluno", "Nota 1", "Nota 2", "Nota 3", "Média", ""};
        JComponent[] campos = {nome, notas[0], notas[1], notas[2], previa, confirmar};
        int[] larguras = {150, 80, 80, 80, 94, 150};
        for (int i = 0; i < campos.length; i++) {
            GridBagConstraints c = new GridBagConstraints();
            c.gridx = i;
            c.gridy = 0;
            c.fill = GridBagConstraints.HORIZONTAL;
            c.anchor = GridBagConstraints.WEST;
            c.weightx = i == 0 ? 1 : 0;
            c.insets = new Insets(0, i == 0 ? 0 : 12, 7, 0);
            JLabel rotulo = texto(rotulos[i], 13, true, i == 4 ? VERDE : CINZA);
            if (i > 0) rotulo.setHorizontalAlignment(SwingConstants.CENTER);
            rotulo.setLabelFor(campos[i]);
            linha.add(rotulo, c);
            c.gridy = 1;
            c.insets.bottom = 0;
            campos[i].setPreferredSize(new Dimension(larguras[i], 42));
            linha.add(campos[i], c);
        }
        form.add(linha, BorderLayout.CENTER);
        pagina.add(form, BorderLayout.NORTH);

        JPanel lista = cartao(new BorderLayout(0, 13), 16, 20);
        JPanel cab = painel(new BorderLayout(12, 0));
        cab.add(texto("Boletim", 19, true, TEXTO), BorderLayout.WEST);
        cab.add(total, BorderLayout.CENTER);
        JPanel consulta = painel(new BorderLayout(10, 0));
        JLabel buscar = texto("Buscar por nome", 13, false, CINZA);
        buscar.setLabelFor(busca);
        busca.setPreferredSize(new Dimension(195, 34));
        consulta.add(buscar, BorderLayout.WEST);
        consulta.add(busca, BorderLayout.CENTER);
        cab.add(consulta, BorderLayout.EAST);
        lista.add(cab, BorderLayout.NORTH);
        configurarTabela();
        JScrollPane scroll = new JScrollPane(tabela);
        scroll.setColumnHeaderView(tabela.getTableHeader());
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(BRANCO);
        lista.add(scroll, BorderLayout.CENTER);
        pagina.add(lista, BorderLayout.CENTER);
        JPanel rodape = painel(new BorderLayout(12, 0));
        rodape.add(estado, BorderLayout.WEST);
        retorno.setHorizontalAlignment(SwingConstants.RIGHT);
        rodape.add(retorno, BorderLayout.CENTER);
        pagina.add(rodape, BorderLayout.SOUTH);
        return pagina;
    }

    @SuppressWarnings("serial")
    final class Modelo extends AbstractTableModel {
        final String[] nomes = {"Nº", "Aluno", "Nota 1", "Nota 2", "Nota 3", "Média", ""};
        @Override public int getRowCount() { return doc == null ? 0 : doc.turma.tamanho(); }
        @Override public int getColumnCount() { return nomes.length; }
        @Override public String getColumnName(int col) { return nomes[col]; }
        @Override public Object getValueAt(int i, int col) {
            Aluno a = doc.turma.obter(i);
            return switch (col) {
                case 0 -> i + 1;
                case 1 -> a.nome();
                case 2 -> exibir(a.nota1());
                case 3 -> exibir(a.nota2());
                case 4 -> exibir(a.nota3());
                case 5 -> exibir(a.media());
                default -> "Editar";
            };
        }
    }

    void configurarTabela() {
        tabela.setRowHeight(44);
        tabela.setShowGrid(false);
        tabela.setIntercellSpacing(new Dimension(0, 0));
        tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabela.setFillsViewportHeight(true);
        tabela.setBackground(BRANCO);
        tabela.setRowSorter(filtro);
        filtro.setSortsOnUpdates(true);
        JTableHeader cab = tabela.getTableHeader();
        cab.setReorderingAllowed(false);
        cab.setPreferredSize(new Dimension(1, 36));
        int[] larguras = {56, 310, 88, 88, 88, 100, 86};
        for (int i = 0; i < larguras.length; i++) {
            filtro.setSortable(i, false);
            TableColumn coluna = tabela.getColumnModel().getColumn(i);
            coluna.setPreferredWidth(larguras[i]);
            if (i != 1) { coluna.setMinWidth(larguras[i] - 8); coluna.setMaxWidth(larguras[i] + 10); }
        }
        cab.setDefaultRenderer((table, valor, sel, foco, linha, col) -> {
            JLabel l = texto(String.valueOf(valor), 13, true, CINZA);
            l.setOpaque(true);
            l.setBackground(FUNDO);
            l.setHorizontalAlignment(col == 1 ? SwingConstants.LEFT : SwingConstants.CENTER);
            l.setBorder(margem(0, 6, 0, 6));
            return l;
        });
        tabela.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object valor,
                    boolean sel, boolean foco, int linha, int col) {
                super.getTableCellRendererComponent(t, valor, sel, foco, linha, col);
                setForeground(col >= 5 ? VERDE : col == 0 ? CINZA : TEXTO);
                setBackground(sel ? GELO : BRANCO);
                setFont(fonte(col == 6 ? 13 : 14, col == 5 || col == 6));
                setHorizontalAlignment(col == 1 ? SwingConstants.LEFT : SwingConstants.CENTER);
                setBorder(BorderFactory.createCompoundBorder(new MatteBorder(0, 0, 1, 0, LINHA),
                        margem(0, 6, 0, 6)));
                setToolTipText(col == 1 ? valor.toString() : null);
                return this;
            }
        });
        tabela.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                int linha = tabela.rowAtPoint(e.getPoint()), col = tabela.columnAtPoint(e.getPoint());
                if (linha >= 0 && SwingUtilities.isLeftMouseButton(e) &&
                        ((col == 6 && e.getClickCount() == 1) || e.getClickCount() == 2))
                    editar(tabela.convertRowIndexToModel(linha));
            }
        });
        tabela.addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                boolean link = tabela.rowAtPoint(e.getPoint()) >= 0 && tabela.columnAtPoint(e.getPoint()) == 6;
                tabela.setCursor(Cursor.getPredefinedCursor(link ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            }
        });
        tabela.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "editar");
        tabela.getActionMap().put("editar", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                int linha = tabela.getSelectedRow();
                if (linha >= 0) editar(tabela.convertRowIndexToModel(linha));
            }
        });
    }

    void exibirInicio() {
        if (doc != null) doc.close();
        doc = null;
        editando = -1;
        busca.setText("");
        nome.setText("");
        for (JTextField n : notas) n.setText("");
        modelo.fireTableDataChanged();
        nova.setVisible(false);
        salvar.setVisible(false);
        copia.setVisible(false);
        qtd.setText("1");
        avisoInicio.setText(" ");
        corpo.removeAll();
        corpo.add(inicio, BorderLayout.CENTER);
        corpo.revalidate();
        corpo.repaint();
        focar(qtd);
    }

    void iniciarTurma() {
        try { mostrarTurma(new ArquivoTurma(new Turma(quantidade(qtd.getText(), MAX_ALUNOS)))); }
        catch (IllegalArgumentException e) { avisoInicio.setText(e.getMessage()); focar(qtd); }
    }

    void mostrarTurma(ArquivoTurma novo) {
        if (doc != null) doc.close();
        doc = novo;
        nova.setVisible(true);
        salvar.setVisible(true);
        corpo.removeAll();
        corpo.add(trabalho, BorderLayout.CENTER);
        modelo.fireTableDataChanged();
        busca.setText("");
        limparFormulario();
        retorno.setText(doc.emDisco() ? "Turma aberta." : "Digite o nome e as três notas. Enter avança para o próximo campo.");
        corpo.revalidate();
        corpo.repaint();
    }

    void limparFormulario() {
        editando = -1;
        nome.setText("");
        for (JTextField n : notas) n.setText("");
        atualizarPrevia();
        situacao();
        focar(nome);
    }

    void situacao() {
        Turma t = doc.turma;
        int n = t.tamanho();
        boolean edit = editando >= 0;
        boolean cheio = n >= MAX_ALUNOS && !edit;
        titulo.setText(edit ? "Editar aluno nº " + (editando + 1)
                : cheio ? "Turma completa" : n < t.previstos() ? "Aluno " + (n + 1) + " de " + t.previstos()
                : "Adicionar aluno");
        confirmar.setText(edit ? "Atualizar" : "Cadastrar");
        confirmar.setEnabled(!cheio);
        nome.setEnabled(!cheio);
        for (JTextField campo : notas) campo.setEnabled(!cheio);
        cancelar.setVisible(edit);
        salvar.setEnabled(n > 0);
        copia.setVisible(doc.emDisco());
        estado.setText(doc.alterado ? "Alterações não salvas" : doc.emDisco()
                ? "Turma salva com senha" : "Turma em memória");
        estado.setForeground(doc.alterado ? new Color(0x955108) : VERDE);
        if (janela != null) janela.setTitle("Caderno de notas" +
                (doc.emDisco() ? "  |  " + doc.nomeArquivo() : ""));
        atualizarTotal();
    }

    void atualizarTotal() {
        if (doc == null) return;
        int n = doc.turma.tamanho();
        String contagem = n < doc.turma.previstos() ? n + " de " + doc.turma.previstos() + " cadastrados"
                : n + (n == 1 ? " aluno" : " alunos");
        total.setText(busca.getText().isBlank() ? contagem : tabela.getRowCount() + " de " + n + " na busca");
    }

    static String simplificar(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT);
    }

    void filtrar() {
        String parte = simplificar(busca.getText().strip());
        filtro.setRowFilter(parte.isEmpty() ? null : new RowFilter<Modelo, Integer>() {
            @Override public boolean include(Entry<? extends Modelo, ? extends Integer> linha) {
                return simplificar(linha.getStringValue(1)).contains(parte);
            }
        });
        atualizarTotal();
    }

    void atualizarPrevia() {
        aviso.setText("Notas de 0 a 10. Pode usar vírgula ou ponto.");
        aviso.setForeground(CINZA);
        try {
            Aluno a = new Aluno(nome.getText(), nota(notas[0].getText()),
                    nota(notas[1].getText()), nota(notas[2].getText()));
            previa.setText(exibir(a.media()));
        } catch (IllegalArgumentException e) { previa.setText("—"); }
    }

    String[] conteudo() {
        return new String[]{nome.getText(), notas[0].getText(), notas[1].getText(), notas[2].getText()};
    }

    boolean pendente() {
        if (doc == null) return false;
        if (editando >= 0) return !Arrays.equals(conteudo(), doc.turma.obter(editando).campos());
        return Arrays.stream(conteudo()).anyMatch(s -> !s.isBlank());
    }

    boolean registrar() {
        if (!confirmar.isEnabled()) return false;
        JTextField atual = nome;
        try {
            String aluno = validarNome(nome.getText());
            BigDecimal[] valores = new BigDecimal[3];
            for (int i = 0; i < 3; i++) {
                atual = notas[i];
                valores[i] = nota(atual.getText());
            }
            Aluno a = new Aluno(aluno, valores[0], valores[1], valores[2]);
            boolean edit = editando >= 0;
            int indice = edit ? editando : doc.turma.tamanho();
            if (edit) {
                doc.turma.corrigir(indice, a);
                modelo.fireTableRowsUpdated(indice, indice);
            } else {
                doc.turma.incluir(a);
                modelo.fireTableRowsInserted(indice, indice);
            }
            doc.alterado = true;
            busca.setText("");
            limparFormulario();
            int linha = tabela.convertRowIndexToView(indice);
            tabela.setRowSelectionInterval(linha, linha);
            tabela.scrollRectToVisible(tabela.getCellRect(linha, 0, true));
            retorno.setText("Aluno nº " + (indice + 1) + (edit ? " atualizado" : " cadastrado")
                    + " | Média " + exibir(a.media()));
            return true;
        } catch (IllegalArgumentException e) {
            aviso.setForeground(ALERTA);
            aviso.setText(e.getMessage());
            focar(atual);
            return false;
        }
    }

    boolean descartarCampos() {
        return !pendente() || perguntar("Descartar os dados que ainda estão nos campos?", "Descartar", "Voltar") == 0;
    }

    void editar(int indice) {
        if (indice == editando || !descartarCampos()) return;
        editando = indice;
        String[] dados = doc.turma.obter(indice).campos();
        nome.setText(dados[0]);
        for (int i = 0; i < 3; i++) notas[i].setText(dados[i + 1]);
        situacao();
        retorno.setText("Confira os dados e clique em Atualizar.");
        focar(nome);
    }

    void cancelarEdicao() {
        if (descartarCampos()) {
            limparFormulario();
            retorno.setText("Edição cancelada. As notas anteriores foram mantidas.");
        }
    }

    int perguntar(String texto, String... opcoes) {
        return JOptionPane.showOptionDialog(raiz, texto, "Caderno de notas",
                JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, opcoes, opcoes[opcoes.length - 1]);
    }

    boolean autorizarSaida() {
        if (doc == null || (!doc.alterado && !pendente())) return true;
        int op = perguntar("Há dados que ainda não foram salvos. O que deseja fazer?",
                "Salvar turma", "Descartar", "Voltar");
        return op == 1 || (op == 0 && salvarArquivo(false));
    }

    void novaTurma() {
        if (autorizarSaida()) {
            exibirInicio();
            if (janela != null) janela.setTitle("Caderno de notas");
        }
    }

    Path escolherArquivo(boolean gravar) {
        JFileChooser seletor = new JFileChooser();
        seletor.setDialogTitle(gravar ? "Salvar turma com senha" : "Abrir turma salva");
        seletor.setFileFilter(new FileNameExtensionFilter("Turmas protegidas (*.notas)", "notas"));
        seletor.setAcceptAllFileFilterUsed(false);
        if (gravar) seletor.setSelectedFile(new File("Turma.notas"));
        int escolha = gravar ? seletor.showSaveDialog(raiz) : seletor.showOpenDialog(raiz);
        if (escolha != JFileChooser.APPROVE_OPTION) return null;
        Path p = seletor.getSelectedFile().toPath();
        return gravar ? comExtensao(p) : p;
    }

    char[] pedirSenha(boolean criar) {
        JPasswordField primeira = new JPasswordField(24), segunda = new JPasswordField(24);
        limitar(primeira, 128);
        limitar(segunda, 128);
        JPanel campos = painel(new GridLayout(0, 1, 0, 5));
        campos.add(texto(criar ? "Crie uma senha de 15 a 128 caracteres." : "Digite a senha da turma.", 14, true, TEXTO));
        campos.add(primeira);
        if (criar) {
            campos.add(texto("Repita a senha.", 14, false, TEXTO));
            campos.add(segunda);
            campos.add(texto("Guarde a senha. Não há como recuperá-la.", 13, false, ALERTA));
        }
        while (true) {
            int op = JOptionPane.showConfirmDialog(raiz, campos, criar ? "Proteger a turma" : "Abrir turma",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            char[] s = primeira.getPassword(), rep = segunda.getPassword();
            primeira.setText("");
            segunda.setText("");
            try {
                if (op != JOptionPane.OK_OPTION) { Arrays.fill(s, '\0'); return null; }
                if (criar) ArquivoTurma.conferirSenha(s, rep);
                else if (s.length < 1 || s.length > 128) throw new IllegalArgumentException("Informe a senha da turma.");
                return s;
            } catch (IllegalArgumentException e) {
                Arrays.fill(s, '\0');
                informar(e.getMessage());
            } finally { Arrays.fill(rep, '\0'); }
        }
    }

    void informar(String mensagem) {
        JOptionPane.showMessageDialog(raiz, mensagem, "Caderno de notas", JOptionPane.WARNING_MESSAGE);
    }

    <T> T aguardar(String titulo, java.util.concurrent.Callable<T> tarefa) throws Exception {
        JDialog progresso = new JDialog(janela, titulo, true);
        progresso.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        JProgressBar barra = new JProgressBar();
        barra.setIndeterminate(true);
        barra.setPreferredSize(new Dimension(300, 18));
        JPanel painel = painel(new BorderLayout());
        painel.setBorder(margem(20, 24, 20, 24));
        painel.add(barra);
        progresso.setContentPane(painel);
        progresso.pack();
        progresso.setLocationRelativeTo(janela);
        SwingWorker<T, Void> worker = new SwingWorker<>() {
            @Override protected T doInBackground() throws Exception { return tarefa.call(); }
            @Override protected void done() { progresso.dispose(); }
        };
        worker.execute();
        progresso.setVisible(true);
        try { return worker.get(); }
        catch (java.util.concurrent.ExecutionException e) {
            if (e.getCause() instanceof Exception causa) throw causa;
            throw e;
        }
    }

    boolean salvarArquivo(boolean novaCopia) {
        if (doc == null) return false;
        if (pendente()) {
            if (perguntar("Aplicar os dados dos campos antes de salvar?", "Aplicar e salvar", "Voltar") != 0
                    || !registrar()) return false;
        }
        if (doc.turma.tamanho() == 0) { informar("Cadastre pelo menos um aluno."); return false; }
        try {
            if (!doc.emDisco() || novaCopia) {
                Path p = escolherArquivo(true);
                if (p == null) return false;
                if (Files.exists(p, LinkOption.NOFOLLOW_LINKS)) throw new FileAlreadyExistsException(p.toString());
                char[] s = pedirSenha(true);
                if (s == null) return false;
                try { aguardar("Salvando a turma…", () -> { doc.salvarComo(p, s); return true; }); }
                finally { Arrays.fill(s, '\0'); }
            } else {
                aguardar("Salvando a turma…", () -> { doc.salvar(); return true; });
            }
            situacao();
            retorno.setText("Arquivo salvo.");
            return true;
        } catch (Exception e) { informar(mensagem(e)); return false; }
    }

    void abrirArquivo() {
        if (!autorizarSaida()) return;
        try {
            Path p = escolherArquivo(false);
            if (p == null) return;
            char[] s = pedirSenha(false);
            if (s == null) return;
            try { mostrarTurma(aguardar("Abrindo a turma…", () -> ArquivoTurma.abrir(p, s))); }
            finally { Arrays.fill(s, '\0'); }
        } catch (Exception e) { informar(mensagem(e)); }
    }
}
