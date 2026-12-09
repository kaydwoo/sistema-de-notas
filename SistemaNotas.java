import java.awt.GraphicsEnvironment;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.security.*;
import java.text.Normalizer;
import java.util.Arrays;
import java.util.Locale;
import java.util.concurrent.CancellationException;
import javax.crypto.*;
import javax.crypto.spec.*;
import javax.swing.*;

public class SistemaNotas {
    static final int LIMITE = 10_000;
    static final Locale BR = Locale.forLanguageTag("pt-BR");
    static String[] nomes = new String[LIMITE];
    static double[][] notas = new double[LIMITE][];
    static int total = 0;
    static int previstos;
    static boolean usarJanela, alterado;

    public static void main(String[] args) throws IOException {
        usarJanela = !GraphicsEnvironment.isHeadless() && !Arrays.asList(args).contains("--terminal");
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
        nomes[posicao] = nome;
        notas[posicao] = tresNotas;
        if (novo) total++;
        alterado = true;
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

    static double lerNota(String pergunta, String anterior) throws IOException {
        while (true) {
            String texto = pedir(pergunta, anterior).replace(',', '.');
            if (texto.matches("[0-9]{1,2}(\\.[0-9]{1,2})?")) {
                double nota = Double.parseDouble(texto);
                if (nota >= 0 && nota <= 10) return nota;
            }
            mostrar("Digite uma nota entre 0 e 10 com até duas casas decimais.");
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
                resposta = JOptionPane.showInputDialog(null, pergunta, padrao);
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
        } else if (texto.contains("\n")) {
            JTextArea area = new JTextArea(texto, Math.min(total + 1, 15), 54);
            area.setEditable(false);
            area.setCaretPosition(0);
            JOptionPane.showMessageDialog(null, new JScrollPane(area), "Boletim", JOptionPane.PLAIN_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(null, texto, "Sistema de notas", JOptionPane.PLAIN_MESSAGE);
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
            mostrar("Turma salva.");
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
            listar("");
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
            if (JOptionPane.showConfirmDialog(null, campo, titulo, JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) throw new CancellationException();
            char[] senha = campo.getPassword();
            campo.setText("");
            return senha;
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
            if (senha.length > 128) throw new IllegalArgumentException("A senha pode ter até 128 caracteres.");
            if (nova) {
                if (Character.codePointCount(senha, 0, senha.length) < 15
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
            int escolha = salvar ? seletor.showSaveDialog(null) : seletor.showOpenDialog(null);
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
            canal.lock();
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
}
