import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.security.*;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Locale;
import java.util.concurrent.CancellationException;
import javax.crypto.*;
import javax.crypto.spec.*;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;

public class SistemaNotas {
    static final int LIMITE = 10_000;
    static final Locale BR = Locale.forLanguageTag("pt-BR");
    static String[] nomes = new String[LIMITE];
    static double[][] notas = new double[LIMITE][];
    static int total = 0;
    static int previstos;
    static boolean usarJanela, alterado;
    static JFrame janela;

    public static void main(String[] args) throws IOException {
        if (Arrays.asList(args).contains("--ajuda")) {
            System.out.println("java SistemaNotas.java              Abrir a janela do professor");
            System.out.println("java SistemaNotas.java --terminal   Usar o menu de texto");
            return;
        }
        usarJanela = !GraphicsEnvironment.isHeadless() && !Arrays.asList(args).contains("--terminal");
        if (usarJanela) {
            SwingUtilities.invokeLater(() -> new TelaProfessor().abrirJanela());
            return;
        }
        try {
            if (iniciarTurma()) menu();
        } catch (EOFException e) {
            System.out.println("Entrada encerrada.");
        } finally {
            if (chaveAtual != null) Arrays.fill(chaveAtual, (byte) 0);
        }
    }

    static double calcularMedia(double nota1, double nota2, double nota3) {
        return (nota1 + nota2 + nota3) / 3.0;
    }

    static void registrarAluno(int posicao, String nome, double[] tresNotas) {
        if (posicao == total) {
            total++;
            previstos = Math.max(previstos, total);
        } else if (nome.equals(nomes[posicao]) && Arrays.equals(tresNotas, notas[posicao])) {
            return;
        }
        nomes[posicao] = nome;
        notas[posicao] = tresNotas;
        alterado = true;
    }

    static void completarCadastro(int ate) throws IOException {
        previstos = Math.max(previstos, ate);
        while (total < ate) preencherAluno(total);
    }

    static void preencherAluno(int posicao) throws IOException {
        boolean novo = posicao == total;
        String nome;
        while (true) {
            nome = normalizarNome(pedir("Nome do aluno nº " + (posicao + 1), novo ? "" : nomes[posicao]));
            if (nomeValido(nome)) break;
            mostrar("Digite um nome de até 120 caracteres, começando por uma letra.");
        }
        double[] tresNotas = new double[3];
        for (int i = 0; i < tresNotas.length; i++) {
            String anterior = novo ? "" : formatar(notas[posicao][i]);
            tresNotas[i] = lerNota("Nota " + (i + 1) + " de " + nome, anterior);
        }
        registrarAluno(posicao, nome, tresNotas);
        mostrar(boletim(posicao));
    }

    static String boletim(int posicao) {
        double[] n = notas[posicao];
        double media = calcularMedia(n[0], n[1], n[2]);
        return String.format(BR, "%d. %s   |   %.2f   %.2f   %.2f   |   Média: %.2f",
                posicao + 1, nomes[posicao], n[0], n[1], n[2], media);
    }

    static void listar(String parteDoNome) {
        String busca = paraBusca(parteDoNome);
        StringBuilder lista = new StringBuilder();
        for (int i = 0; i < total; i++) {
            if (paraBusca(nomes[i]).contains(busca)) lista.append(boletim(i)).append('\n');
        }
        mostrar(lista.isEmpty() ? "Nenhum aluno encontrado." : lista.toString().stripTrailing());
    }

    static boolean iniciarTurma() throws IOException {
        while (true) {
            try {
                String resposta = pedir("Quantos alunos deseja cadastrar? Digite A para abrir uma turma salva.", "1");
                if (resposta.equalsIgnoreCase("A")) {
                    abrir();
                } else {
                    previstos = inteiro(resposta, LIMITE);
                }
                completarCadastro(previstos);
                return true;
            } catch (CancellationException e) {
                return total > 0;
            } catch (EOFException e) {
                throw e;
            } catch (IllegalArgumentException | IOException | GeneralSecurityException e) {
                mostrar(mensagemErro(e));
            }
        }
    }

    static void menu() throws IOException {
        String opcoes = "1 - Listar alunos\n2 - Editar aluno\n3 - Adicionar alunos\n"
                + "4 - Salvar turma\n5 - Salvar cópia\n6 - Buscar por nome\n0 - Sair";
        while (true) {
            try {
                String opcao;
                try { opcao = pedir(opcoes, ""); }
                catch (CancellationException e) { opcao = "0"; }
                switch (opcao) {
                    case "1" -> listar("");
                    case "2" -> {
                        int numero = lerInteiro("Número do aluno", total);
                        preencherAluno(numero - 1);
                    }
                    case "3" -> {
                        int quantidade = lerInteiro("Quantos alunos quer adicionar?", LIMITE - total);
                        completarCadastro(total + quantidade);
                    }
                    case "4" -> salvar(false);
                    case "5" -> salvar(true);
                    case "6" -> listar(pedir("Nome ou parte do nome", ""));
                    case "0" -> {
                        if (!alterado || pedir("Sair sem salvar? (S/N)", "N").equalsIgnoreCase("S")) return;
                    }
                    default -> mostrar("Escolha uma das opções do menu.");
                }
            } catch (CancellationException e) {
                mostrar("Operação cancelada.");
            } catch (EOFException e) {
                throw e;
            } catch (IllegalArgumentException | IOException | GeneralSecurityException e) {
                mostrar(mensagemErro(e));
            }
        }
    }

    static String normalizarNome(String nome) {
        return Normalizer.normalize(nome, Normalizer.Form.NFC).replaceAll("\\p{Zs}+", " ").strip();
    }

    static boolean nomeValido(String nome) {
        return nome.length() <= 120 && nome.matches("[\\p{L}][\\p{L}\\p{M}\\p{Nd} .’'‐‑-]*");
    }

    static String paraBusca(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}+", "").toLowerCase(BR);
    }

    static String formatar(double nota) {
        return String.format(BR, "%.2f", nota);
    }

    static double converterNota(String entrada) {
        String texto = entrada.strip().replace(',', '.');
        if (texto.matches("[0-9]{1,2}(\\.[0-9]{1,2})?")) {
            double nota = Double.parseDouble(texto);
            if (nota >= 0 && nota <= 10) return nota;
        }
        throw new IllegalArgumentException("Digite uma nota entre 0 e 10 com até duas casas decimais.");
    }

    static double lerNota(String pergunta, String anterior) throws IOException {
        while (true) {
            try {
                return converterNota(pedir(pergunta, anterior));
            } catch (IllegalArgumentException e) {
                mostrar(e.getMessage());
            }
        }
    }

    static int inteiro(String texto, int maximo) {
        if (texto.matches("[0-9]{1,5}")) {
            int numero = Integer.parseInt(texto);
            if (numero >= 1 && numero <= maximo) return numero;
        }
        throw new IllegalArgumentException("Digite um número inteiro entre 1 e " + maximo + ".");
    }

    static int lerInteiro(String pergunta, int maximo) throws IOException {
        if (maximo < 1) throw new IllegalArgumentException("Esta turma atingiu o limite de alunos.");
        while (true) {
            try { return inteiro(pedir(pergunta, ""), maximo); }
            catch (IllegalArgumentException e) { mostrar(e.getMessage()); }
        }
    }

    static final BufferedReader ENTRADA = new BufferedReader(new InputStreamReader(System.in));

    static String pedir(String pergunta, String padrao) throws IOException {
        while (true) {
            String resposta;
            if (usarJanela) {
                resposta = (String) JOptionPane.showInputDialog(janela, pergunta, "Sistema de notas",
                        JOptionPane.PLAIN_MESSAGE, null, null, padrao);
                if (resposta == null) throw new CancellationException();
            } else {
                System.out.print(pergunta + (padrao.isEmpty() ? "" : " [" + padrao + "]") + "\n> ");
                System.out.flush();
                resposta = linhaDoTerminal();
            }
            if (resposta.length() <= 512) return resposta.isBlank() ? padrao : resposta.strip();
            mostrar("Entrada longa demais. Tente novamente.");
        }
    }

    static String linhaDoTerminal() throws IOException {
        if (System.console() != null) {
            String linha = System.console().readLine();
            if (linha == null) throw new EOFException();
            return linha;
        }
        StringBuilder linha = new StringBuilder();
        int c;
        while ((c = ENTRADA.read()) != -1 && c != '\n') {
            if (linha.length() < 513) linha.append((char) c);
        }
        if (c == -1 && linha.isEmpty()) throw new EOFException();
        return linha.toString();
    }

    static void mostrar(String texto) {
        if (!usarJanela) {
            System.out.println(texto);
        } else {
            JOptionPane.showMessageDialog(janela, texto, "Sistema de notas", JOptionPane.PLAIN_MESSAGE);
        }
    }

    static final byte[] MARCA = {'N', 'O', 'T', 'A', 'S', 1};
    static final int TAM_CABECALHO = MARCA.length + 16 + 12;
    static final int TAM_MAXIMO = 4 * 1024 * 1024;
    static final SecureRandom SORTEIO = new SecureRandom();
    static Path arquivoAtual;
    static byte[] salAtual, chaveAtual, ultimaGravacao;

    static void salvar(boolean copia) throws IOException, GeneralSecurityException {
        boolean novo = copia || arquivoAtual == null;
        Path destino = novo ? escolherArquivo(true) : arquivoAtual;
        if (novo && Files.exists(destino, LinkOption.NOFOLLOW_LINKS)) throw new FileAlreadyExistsException("");
        byte[] sal = novo ? aleatorio(16) : salAtual;
        byte[] chave = novo ? pedirChave(sal, true) : chaveAtual;
        try {
            ByteArrayOutputStream memoria = new ByteArrayOutputStream();
            try (DataOutputStream dados = new DataOutputStream(memoria)) {
                dados.writeInt(previstos);
                dados.writeInt(total);
                for (int i = 0; i < total; i++) {
                    dados.writeUTF(nomes[i]);
                    for (double nota : notas[i]) dados.writeShort((int) Math.round(nota * 100));
                }
            }
            byte[] cab = ByteBuffer.allocate(TAM_CABECALHO).put(MARCA).put(sal).put(aleatorio(12)).array();
            byte[] claro = memoria.toByteArray();
            byte[] cifrado;
            try { cifrado = aplicarCifra(Cipher.ENCRYPT_MODE, chave, cab, claro); }
            finally { Arrays.fill(claro, (byte) 0); }
            byte[] arquivo = ByteBuffer.allocate(cab.length + cifrado.length).put(cab).put(cifrado).array();
            gravar(destino, arquivo, novo);
            registrarArquivo(destino, sal, chave, arquivo);
            if (!usarJanela) mostrar("Turma salva.\nArquivo: " + destino);
        } finally {
            if (novo) Arrays.fill(chave, (byte) 0);
        }
    }

    static void abrir() throws IOException, GeneralSecurityException {
        Path caminho = escolherArquivo(false);
        byte[] arquivo = lerArquivo(caminho);
        if (!Arrays.equals(MARCA, Arrays.copyOf(arquivo, MARCA.length))) throw new IOException("Arquivo inválido.");
        byte[] cab = Arrays.copyOf(arquivo, TAM_CABECALHO);
        byte[] sal = Arrays.copyOfRange(cab, MARCA.length, MARCA.length + 16);
        byte[] chave = pedirChave(sal, false);
        try {
            byte[] claro = aplicarCifra(Cipher.DECRYPT_MODE, chave, cab,
                    Arrays.copyOfRange(arquivo, TAM_CABECALHO, arquivo.length));
            try { carregarAlunos(claro); }
            finally { Arrays.fill(claro, (byte) 0); }
            registrarArquivo(caminho, sal, chave, arquivo);
            if (!usarJanela) listar("");
        } finally { Arrays.fill(chave, (byte) 0); }
    }

    static void carregarAlunos(byte[] claro) throws IOException {
        try (DataInputStream dados = new DataInputStream(new ByteArrayInputStream(claro))) {
            int meta = dados.readInt();
            int quantidade = dados.readInt();
            if (quantidade < 1 || meta < quantidade || meta > LIMITE) throw new IOException("Turma inválida.");
            String[] novosNomes = new String[LIMITE];
            double[][] novasNotas = new double[LIMITE][];
            for (int i = 0; i < quantidade; i++) {
                novosNomes[i] = normalizarNome(dados.readUTF());
                if (!nomeValido(novosNomes[i])) throw new IOException("Nome inválido no arquivo.");
                novasNotas[i] = new double[3];
                for (int j = 0; j < 3; j++) {
                    int centesimos = dados.readUnsignedShort();
                    if (centesimos > 1000) throw new IOException("Nota inválida no arquivo.");
                    novasNotas[i][j] = centesimos / 100.0;
                }
            }
            if (dados.read() != -1) throw new IOException("Arquivo inválido.");
            nomes = novosNomes;
            notas = novasNotas;
            previstos = meta;
            total = quantidade;
        } catch (EOFException e) { throw new IOException("Arquivo de turma incompleto."); }
    }

    static void registrarArquivo(Path caminho, byte[] sal, byte[] chave, byte[] arquivo) {
        byte[] novaChave = chave.clone();
        if (chaveAtual != null) Arrays.fill(chaveAtual, (byte) 0);
        arquivoAtual = caminho;
        chaveAtual = novaChave;
        salAtual = sal;
        ultimaGravacao = arquivo;
        alterado = false;
    }

    static byte[] aleatorio(int tamanho) {
        byte[] bytes = new byte[tamanho];
        SORTEIO.nextBytes(bytes);
        return bytes;
    }

    static byte[] aplicarCifra(int modo, byte[] chave, byte[] cab, byte[] dados) throws GeneralSecurityException {
        byte[] iv = Arrays.copyOfRange(cab, cab.length - 12, cab.length);
        Cipher aes = Cipher.getInstance("AES/GCM/NoPadding");
        aes.init(modo, new SecretKeySpec(chave, "AES"), new GCMParameterSpec(128, iv));
        aes.updateAAD(cab);
        return aes.doFinal(dados);
    }

    static char[] pedirSenha(String titulo) throws IOException {
        if (usarJanela) {
            JPasswordField campo = new JPasswordField(24);
            campo.getAccessibleContext().setAccessibleName(titulo);
            try {
                if (JOptionPane.showConfirmDialog(janela, campo, titulo, JOptionPane.OK_CANCEL_OPTION,
                        JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) throw new CancellationException();
                return campo.getPassword();
            } finally {
                campo.setText("");
            }
        }
        Console console = System.console();
        if (console == null) throw new IOException("Abra em uma janela ou em um terminal interativo para digitar a senha.");
        char[] senha = console.readPassword("%s: ", titulo);
        if (senha == null) throw new EOFException();
        return senha;
    }

    static byte[] pedirChave(byte[] sal, boolean nova) throws IOException, GeneralSecurityException {
        char[] senha = pedirSenha(nova ? "Crie uma senha de 15 a 128 caracteres" : "Senha da turma");
        try {
            int tamanho = Character.codePointCount(senha, 0, senha.length);
            if (tamanho > 128) throw new IllegalArgumentException("A senha pode ter até 128 caracteres.");
            if (nova) {
                if (tamanho < 15
                        || java.nio.CharBuffer.wrap(senha).chars().allMatch(Character::isWhitespace))
                    throw new IllegalArgumentException("Use uma senha de 15 a 128 caracteres.");
                char[] repetida = pedirSenha("Repita a senha");
                try {
                    if (!Arrays.equals(senha, repetida)) throw new IllegalArgumentException("As senhas são diferentes.");
                } finally { Arrays.fill(repetida, '\0'); }
            }
            PBEKeySpec parametros = new PBEKeySpec(senha, sal, 600_000, 256);
            try { return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(parametros).getEncoded(); }
            finally { parametros.clearPassword(); }
        } finally { Arrays.fill(senha, '\0'); }
    }

    static Path escolherArquivo(boolean salvar) throws IOException {
        String nome;
        if (usarJanela) {
            JFileChooser seletor = new JFileChooser();
            seletor.setFileFilter(new FileNameExtensionFilter("Turmas (*.notas)", "notas"));
            seletor.setDialogTitle(salvar ? "Salvar turma" : "Abrir turma");
            if (arquivoAtual != null) seletor.setCurrentDirectory(arquivoAtual.getParent().toFile());
            if (salvar && arquivoAtual == null) seletor.setSelectedFile(new File("Turma.notas"));
            int escolha = salvar ? seletor.showSaveDialog(janela) : seletor.showOpenDialog(janela);
            if (escolha != JFileChooser.APPROVE_OPTION) throw new CancellationException();
            nome = seletor.getSelectedFile().toString();
        } else {
            nome = pedir("Caminho do arquivo .notas", "Turma.notas");
        }
        if (!nome.toLowerCase(Locale.ROOT).endsWith(".notas")) nome += ".notas";
        return Path.of(nome).toAbsolutePath().normalize();
    }

    static byte[] lerArquivo(Path caminho) throws IOException {
        if (!Files.isRegularFile(caminho, LinkOption.NOFOLLOW_LINKS) || Files.size(caminho) > TAM_MAXIMO)
            throw new IOException("Escolha um arquivo de turma de até 4 MB.");
        try (InputStream entrada = Files.newInputStream(caminho, LinkOption.NOFOLLOW_LINKS)) {
            byte[] bytes = entrada.readNBytes(TAM_MAXIMO + 1);
            if (bytes.length > TAM_MAXIMO || bytes.length < TAM_CABECALHO + 16 + 8) throw new IOException("Arquivo inválido.");
            return bytes;
        }
    }

    static void gravar(Path destino, byte[] bytes, boolean novo) throws IOException {
        Path caminhoTrava = destino.resolveSibling(destino.getFileName() + ".lock");
        try (FileChannel canal = FileChannel.open(caminhoTrava, StandardOpenOption.CREATE,
                StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS)) {
            if (canal.tryLock() == null)
                throw new IOException("Outra janela está salvando esta turma. Aguarde e tente de novo.");
            if (novo && Files.exists(destino, LinkOption.NOFOLLOW_LINKS)) throw new FileAlreadyExistsException("");
            Path temporario = Files.createTempFile(destino.getParent(), ".notas-", ".tmp");
            try {
                Files.write(temporario, bytes, StandardOpenOption.WRITE, StandardOpenOption.SYNC, LinkOption.NOFOLLOW_LINKS);
                if (novo) {
                    Files.move(temporario, destino);
                } else {
                    if (!Arrays.equals(ultimaGravacao, lerArquivo(destino)))
                        throw new IOException("O arquivo foi alterado fora do programa. Use Salvar cópia.");
                    Files.move(temporario, destino, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                }
            } finally { Files.deleteIfExists(temporario); }
        }
    }

    static String mensagemErro(Exception e) {
        if (e instanceof BadPaddingException) return "Senha incorreta ou arquivo danificado.";
        if (e instanceof FileAlreadyExistsException) return "Já existe um arquivo com esse nome. Escolha outro nome.";
        if (e instanceof AtomicMoveNotSupportedException) return "Este disco não permite atualizar o arquivo. Use Salvar cópia.";
        if (e instanceof FileSystemException || e instanceof InvalidPathException) return "Confira a pasta e a permissão de acesso ao arquivo.";
        if (e instanceof GeneralSecurityException) return "Não foi possível proteger ou abrir a turma.";
        return e.getMessage();
    }

    static class ModeloBoletim extends AbstractTableModel {
        private static final long serialVersionUID = 1L;
        final String[] colunas = {"Nº", "Nome", "Nota 1", "Nota 2", "Nota 3", "Média"};
        final ArrayList<Integer> posicoes = new ArrayList<>();

        void filtrar(String termo) {
            String busca = paraBusca(termo.strip());
            posicoes.clear();
            for (int i = 0; i < total; i++) {
                if (busca.isEmpty() || paraBusca(nomes[i]).contains(busca)) posicoes.add(i);
            }
            fireTableDataChanged();
        }

        @Override public int getRowCount() { return posicoes.size(); }
        @Override public int getColumnCount() { return colunas.length; }
        @Override public String getColumnName(int coluna) { return colunas[coluna]; }

        @Override public Object getValueAt(int linha, int coluna) {
            int posicao = posicoes.get(linha);
            double[] n = notas[posicao];
            return switch (coluna) {
                case 0 -> posicao + 1;
                case 1 -> nomes[posicao];
                case 5 -> formatar(calcularMedia(n[0], n[1], n[2]));
                default -> formatar(n[coluna - 2]);
            };
        }
    }

    static class FichaAluno {
        final int posicao;
        final JPanel painel = new JPanel(new BorderLayout(0, 12));
        final JPanel campos = new JPanel(new GridLayout(0, 2, 8, 8));
        final JLabel aviso = new JLabel("Notas de 0 a 10, com até duas casas decimais.");
        final JTextField nome;
        final JTextField[] camposNotas = new JTextField[3];
        JTextField foco;

        FichaAluno(int posicao) {
            this.posicao = posicao;
            boolean novo = posicao == total;
            nome = campo("Nome do aluno", novo ? "" : nomes[posicao]);
            for (int i = 0; i < 3; i++) {
                String valor = novo ? "" : formatar(notas[posicao][i]);
                camposNotas[i] = campo("Nota " + (i + 1), valor);
            }
            foco = nome;
            painel.add(campos, BorderLayout.CENTER);
            painel.add(aviso, BorderLayout.SOUTH);
        }

        JTextField campo(String rotulo, String valor) {
            JTextField campo = new JTextField(valor, 20);
            JLabel label = new JLabel(rotulo);
            label.setLabelFor(campo);
            campo.getAccessibleContext().setAccessibleName(rotulo);
            campos.add(label);
            campos.add(campo);
            return campo;
        }

        boolean confirmar() {
            String nomeAluno = normalizarNome(nome.getText());
            double[] tresNotas = new double[3];
            try {
                foco = nome;
                if (!nomeValido(nomeAluno)) throw new IllegalArgumentException("Informe um nome de até 120 caracteres, começando por letra.");
                for (int i = 0; i < 3; i++) {
                    foco = camposNotas[i];
                    tresNotas[i] = converterNota(foco.getText());
                }
                registrarAluno(posicao, nomeAluno, tresNotas);
                return true;
            } catch (IllegalArgumentException e) {
                String rotulo = foco.getAccessibleContext().getAccessibleName();
                aviso.setText(rotulo + " — " + e.getMessage());
                aviso.setForeground(new Color(145, 47, 39));
                return false;
            }
        }
    }

    static class TelaProfessor {
        final JPanel painel = new JPanel(new BorderLayout(10, 12));
        final ModeloBoletim modelo = new ModeloBoletim();
        final JTable tabela = new JTable(modelo);
        final JTextField busca = new JTextField(20);
        final JLabel contagem = new JLabel();
        final JLabel estado = new JLabel();
        final JButton cadastrar = botao("Cadastrar aluno", this::cadastrar);
        final JButton editar = botao("Editar aluno", this::editar);
        final JButton salvarTurma = botao("Salvar turma", () -> salvar(false));
        final JButton salvarCopia = botao("Salvar cópia", () -> salvar(true));

        interface Operacao { void executar() throws IOException, GeneralSecurityException; }

        TelaProfessor() {
            painel.setBorder(BorderFactory.createEmptyBorder(16, 20, 14, 20));
            JLabel titulo = new JLabel("Boletim da turma");
            titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 24f));
            titulo.setForeground(new Color(23, 67, 84));
            JPanel arquivos = new JPanel(new FlowLayout(FlowLayout.LEADING, 6, 0));
            arquivos.add(botao("Nova turma", this::novaTurma));
            arquivos.add(botao("Abrir turma", this::abrirTurma));
            arquivos.add(salvarTurma);
            arquivos.add(salvarCopia);
            JPanel topo = new JPanel(new BorderLayout(0, 10));
            topo.add(titulo, BorderLayout.NORTH);
            topo.add(arquivos, BorderLayout.CENTER);
            painel.add(topo, BorderLayout.NORTH);

            JLabel rotulo = new JLabel("Buscar por nome");
            rotulo.setLabelFor(busca);
            JPanel pesquisa = new JPanel(new BorderLayout(8, 0));
            pesquisa.add(rotulo, BorderLayout.WEST);
            pesquisa.add(busca, BorderLayout.CENTER);
            pesquisa.add(contagem, BorderLayout.EAST);
            JPanel boletim = new JPanel(new BorderLayout(0, 8));
            boletim.add(pesquisa, BorderLayout.NORTH);
            tabela.getAccessibleContext().setAccessibleName("Tabela de alunos");
            tabela.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            tabela.setRowHeight(27);
            tabela.setFillsViewportHeight(true);
            tabela.getTableHeader().setReorderingAllowed(false);
            int[] larguras = {42, 260, 70, 70, 70, 76};
            DefaultTableCellRenderer centralizado = new DefaultTableCellRenderer();
            centralizado.setHorizontalAlignment(SwingConstants.CENTER);
            for (int i = 0; i < larguras.length; i++) {
                var coluna = tabela.getColumnModel().getColumn(i);
                coluna.setPreferredWidth(larguras[i]);
                if (i != 1) coluna.setCellRenderer(centralizado);
            }
            boletim.add(new JScrollPane(tabela), BorderLayout.CENTER);
            painel.add(boletim, BorderLayout.CENTER);

            JPanel acoes = new JPanel(new FlowLayout(FlowLayout.LEADING, 6, 0));
            acoes.add(cadastrar);
            acoes.add(editar);
            acoes.add(botao("Sair", this::sair));
            JPanel rodape = new JPanel(new BorderLayout(0, 8));
            rodape.add(acoes, BorderLayout.NORTH);
            rodape.add(estado, BorderLayout.SOUTH);
            painel.add(rodape, BorderLayout.SOUTH);
            tabela.getSelectionModel().addListSelectionListener(e -> editar.setEnabled(tabela.getSelectedRow() >= 0));
            busca.getDocument().addDocumentListener(new DocumentListener() {
                public void insertUpdate(DocumentEvent e) { atualizar(); }
                public void removeUpdate(DocumentEvent e) { atualizar(); }
                public void changedUpdate(DocumentEvent e) { atualizar(); }
            });
            atualizar();
        }

        void abrirJanela() {
            UIManager.put("OptionPane.okButtonText", "OK");
            UIManager.put("OptionPane.cancelButtonText", "Cancelar");
            UIManager.put("FileChooser.openButtonText", "Abrir");
            UIManager.put("FileChooser.saveButtonText", "Salvar");
            UIManager.put("FileChooser.cancelButtonText", "Cancelar");
            janela = new JFrame("Sistema de notas");
            janela.setContentPane(painel);
            janela.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
            janela.addWindowListener(new WindowAdapter() {
                @Override public void windowClosing(WindowEvent e) { executar(TelaProfessor.this::sair); }
            });
            janela.setMinimumSize(new Dimension(570, 325));
            janela.setSize(760, 460);
            janela.setLocationRelativeTo(null);
            janela.setVisible(true);
        }

        JButton botao(String texto, Operacao acao) {
            JButton b = new JButton(texto);
            b.addActionListener(e -> executar(acao));
            return b;
        }

        void executar(Operacao acao) {
            try {
                acao.executar();
            } catch (CancellationException e) {
                return;
            } catch (IllegalArgumentException | IOException | GeneralSecurityException e) {
                mostrar(mensagemErro(e));
            } finally {
                atualizar();
            }
        }

        void atualizar() {
            int linha = tabela.getSelectedRow();
            int posicao = linha < 0 ? -1 : modelo.posicoes.get(linha);
            modelo.filtrar(busca.getText());
            int novaLinha = modelo.posicoes.indexOf(posicao);
            if (novaLinha >= 0) tabela.setRowSelectionInterval(novaLinha, novaLinha);
            contagem.setText(busca.getText().isBlank() ? total + " de " + previstos + " cadastrados"
                    : modelo.getRowCount() + " de " + total + " na busca");
            cadastrar.setEnabled(previstos > 0 && total < LIMITE);
            editar.setEnabled(tabela.getSelectedRow() >= 0);
            salvarTurma.setEnabled(total > 0);
            salvarCopia.setEnabled(total > 0);
            String arquivo = arquivoAtual == null ? "Turma sem arquivo" : arquivoAtual.getFileName().toString();
            String situacao = alterado ? "Alterações por salvar" : (arquivoAtual == null ? "Cadastro em andamento" : "Turma salva");
            estado.setText(previstos == 0 ? "Clique em Nova turma ou em Abrir turma." : situacao + "  ·  " + arquivo);
            estado.setToolTipText(arquivoAtual == null ? null : arquivoAtual.toString());
        }

        void novaTurma() throws IOException, GeneralSecurityException {
            int quantidade = lerInteiro("Quantos alunos deseja cadastrar?", LIMITE);
            if (!podeFecharTurma()) return;
            if (chaveAtual != null) Arrays.fill(chaveAtual, (byte) 0);
            arquivoAtual = null;
            chaveAtual = salAtual = ultimaGravacao = null;
            nomes = new String[LIMITE];
            notas = new double[LIMITE][];
            total = 0;
            previstos = quantidade;
            alterado = false;
            tabela.clearSelection();
            busca.setText("");
            atualizar();
            cadastrar();
        }

        void abrirTurma() throws IOException, GeneralSecurityException {
            if (!podeFecharTurma()) return;
            abrir();
            tabela.clearSelection();
            busca.setText("");
        }

        void cadastrar() {
            int meta = Math.max(previstos, total + 1);
            while (total < meta && total < LIMITE) {
                if (!ficha(total)) return;
                busca.setText("");
                atualizar();
                tabela.setRowSelectionInterval(total - 1, total - 1);
                tabela.scrollRectToVisible(tabela.getCellRect(total - 1, 0, true));
            }
        }

        void editar() {
            int linha = tabela.getSelectedRow();
            if (linha >= 0) ficha(modelo.posicoes.get(linha));
        }

        boolean ficha(int posicao) {
            FichaAluno ficha = new FichaAluno(posicao);
            String acao = posicao == total ? "Cadastrar" : "Aplicar correção";
            String titulo = (posicao == total ? "Cadastrar aluno" : "Editar aluno") + " nº " + (posicao + 1);
            do {
                SwingUtilities.invokeLater(() -> { ficha.foco.requestFocusInWindow(); ficha.foco.selectAll(); });
                int escolha = JOptionPane.showOptionDialog(janela, ficha.painel, titulo, JOptionPane.DEFAULT_OPTION,
                        JOptionPane.PLAIN_MESSAGE, null, new String[]{acao, "Cancelar"}, acao);
                if (escolha != 0) return false;
            } while (!ficha.confirmar());
            return true;
        }

        boolean podeFecharTurma() throws IOException, GeneralSecurityException {
            if (!alterado) return true;
            String[] opcoes = {"Salvar e continuar", "Descartar alterações", "Voltar à turma"};
            int escolha = JOptionPane.showOptionDialog(janela, "Há alterações por salvar.", "Sistema de notas",
                    JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, opcoes, opcoes[2]);
            if (escolha == 0) salvar(false);
            return escolha == 0 || escolha == 1;
        }

        void sair() throws IOException, GeneralSecurityException {
            if (!podeFecharTurma()) return;
            if (chaveAtual != null) Arrays.fill(chaveAtual, (byte) 0);
            janela.dispose();
        }
    }
}
