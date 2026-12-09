package notas;

import java.io.*;
import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.security.*;
import java.util.Arrays;
import java.util.Locale;
import javax.crypto.*;
import javax.crypto.spec.*;
import static notas.Turma.MAX_ALUNOS;

final class ArquivoTurma implements AutoCloseable {
    static final byte[] MARCA = {'N', 'O', 'T', 'A', 'S', 1};
    static final int SAL = 16, IV = 12, TAG = 16, LIMITE = 4 * 1024 * 1024;
    static final int CABECALHO = MARCA.length + SAL + IV;
    static final SecureRandom SORTEIO = new SecureRandom();
    static final String FALHA = "Senha incorreta ou arquivo danificado.";
    final Turma turma;
    private Path caminho;
    private byte[] sal, chave, versao;
    boolean alterado;

    ArquivoTurma(Turma turma) { this.turma = turma; }

    String nomeArquivo() { return caminho.getFileName().toString(); }
    boolean emDisco() { return caminho != null; }

    static void conferirSenha(char[] senha, char[] repeticao) {
        if (Character.codePointCount(senha, 0, senha.length) < 15 || senha.length > 128 ||
                java.nio.CharBuffer.wrap(senha).chars().allMatch(Character::isWhitespace)) {
            throw new IllegalArgumentException("Use uma senha de 15 a 128 caracteres.");
        }
        if (!Arrays.equals(senha, repeticao)) throw new IllegalArgumentException("As senhas não coincidem.");
    }

    static byte[] sortear(int n) {
        byte[] bytes = new byte[n];
        SORTEIO.nextBytes(bytes);
        return bytes;
    }

    static byte[] derivar(char[] senha, byte[] sal) throws GeneralSecurityException {
        PBEKeySpec parametros = new PBEKeySpec(senha, sal, 600_000, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(parametros).getEncoded();
        } finally { parametros.clearPassword(); }
    }

    private static Cipher cifra(int modo, byte[] chave, byte[] iv, byte[] cabecalho) throws GeneralSecurityException {
        Cipher aes = Cipher.getInstance("AES/GCM/NoPadding");
        aes.init(modo, new SecretKeySpec(chave, "AES"), new GCMParameterSpec(8 * TAG, iv));
        aes.updateAAD(cabecalho);
        return aes;
    }

    private static byte[] ler(Path p) throws IOException {
        if (!Files.isRegularFile(p, LinkOption.NOFOLLOW_LINKS) || Files.size(p) > LIMITE) {
            throw new IOException("Escolha um arquivo .notas regular de até 4 MB.");
        }
        try (InputStream in = Files.newInputStream(p, LinkOption.NOFOLLOW_LINKS)) {
            byte[] bytes = in.readNBytes(LIMITE + 1);
            if (bytes.length > LIMITE || bytes.length < CABECALHO + TAG + 8)
                throw new IOException(FALHA);
            return bytes;
        }
    }

    private static byte[] resumo(byte[] bytes) throws GeneralSecurityException {
        return MessageDigest.getInstance("SHA-256").digest(bytes);
    }

    private byte[] codificar() throws IOException, GeneralSecurityException {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(buf)) {
            out.writeInt(turma.previstos());
            out.writeInt(turma.tamanho());
            for (int i = 0; i < turma.tamanho(); i++) {
                Aluno a = turma.obter(i);
                out.writeUTF(a.nome());
                out.writeShort(a.nota1().movePointRight(2).intValueExact());
                out.writeShort(a.nota2().movePointRight(2).intValueExact());
                out.writeShort(a.nota3().movePointRight(2).intValueExact());
            }
        }
        byte[] iv = sortear(IV);
        byte[] cab = ByteBuffer.allocate(CABECALHO).put(MARCA).put(sal).put(iv).array();
        byte[] claro = buf.toByteArray();
        try {
            byte[] cifrado = cifra(Cipher.ENCRYPT_MODE, chave, iv, cab).doFinal(claro);
            return ByteBuffer.allocate(cab.length + cifrado.length).put(cab).put(cifrado).array();
        } finally { Arrays.fill(claro, (byte) 0); }
    }

    private static Turma decodificar(byte[] claro) throws IOException {
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(claro))) {
            int previstos = in.readInt(), total = in.readInt();
            if (total < 1 || total > previstos || previstos > MAX_ALUNOS) throw new IOException(FALHA);
            Turma t = new Turma(previstos);
            for (int i = 0; i < total; i++) {
                t.incluir(new Aluno(in.readUTF(), BigDecimal.valueOf(in.readUnsignedShort(), 2),
                        BigDecimal.valueOf(in.readUnsignedShort(), 2),
                        BigDecimal.valueOf(in.readUnsignedShort(), 2)));
            }
            if (in.read() != -1) throw new IOException(FALHA);
            return t;
        } catch (IllegalArgumentException | EOFException | UTFDataFormatException e) {
            throw new IOException(FALHA);
        } finally { Arrays.fill(claro, (byte) 0); }
    }

    static ArquivoTurma abrir(Path arquivo, char[] senha) throws IOException, GeneralSecurityException {
        Path p = arquivo.toAbsolutePath().normalize();
        byte[] bytes = ler(p);
        if (!Arrays.equals(MARCA, Arrays.copyOf(bytes, MARCA.length))) throw new IOException(FALHA);
        byte[] cab = Arrays.copyOf(bytes, CABECALHO);
        byte[] sal = Arrays.copyOfRange(cab, MARCA.length, MARCA.length + SAL);
        byte[] iv = Arrays.copyOfRange(cab, MARCA.length + SAL, CABECALHO);
        byte[] chave = derivar(senha, sal);
        try {
            Cipher aes = cifra(Cipher.DECRYPT_MODE, chave, iv, cab);
            byte[] claro = aes.doFinal(bytes, CABECALHO, bytes.length - CABECALHO);
            ArquivoTurma doc = new ArquivoTurma(decodificar(claro));
            doc.caminho = p;
            doc.sal = sal;
            doc.versao = resumo(bytes);
            doc.chave = chave.clone();
            return doc;
        } catch (BadPaddingException | IllegalBlockSizeException e) {
            throw new IOException(FALHA);
        } finally { Arrays.fill(chave, (byte) 0); }
    }

    void salvarComo(Path arquivo, char[] senha) throws IOException, GeneralSecurityException {
        conferirSenha(senha, senha);
        ArquivoTurma copia = new ArquivoTurma(turma);
        copia.sal = sortear(SAL);
        copia.chave = derivar(senha, copia.sal);
        copia.caminho = arquivo.toAbsolutePath().normalize();
        try {
            copia.salvar();
            close();
            caminho = copia.caminho;
            sal = copia.sal;
            versao = copia.versao;
            chave = copia.chave.clone();
            alterado = false;
        } finally { copia.close(); }
    }

    void salvar() throws IOException, GeneralSecurityException {
        if (turma.tamanho() == 0) throw new IOException("Cadastre pelo menos um aluno antes de salvar.");
        if (chave == null || caminho == null) throw new IOException("Escolha onde salvar a turma.");
        byte[] bytes = codificar();
        byte[] novaVersao = resumo(bytes);
        Path tmp = Files.createTempFile(caminho.getParent(), ".notas-", ".tmp");
        try {
            try (FileChannel canal = FileChannel.open(tmp, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS)) {
                ByteBuffer dados = ByteBuffer.wrap(bytes);
                while (dados.hasRemaining()) canal.write(dados);
                canal.force(true);
            }
            if (versao == null) {
                Files.move(tmp, caminho);
            } else {
                if (!MessageDigest.isEqual(versao, resumo(ler(caminho))))
                    throw new IOException("O arquivo mudou fora do programa. Salve uma cópia com outro nome.");
                Files.move(tmp, caminho, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            }
            versao = novaVersao;
            alterado = false;
        } finally { Files.deleteIfExists(tmp); }
    }

    @Override public void close() {
        if (chave != null) Arrays.fill(chave, (byte) 0);
        chave = null;
    }

    static Path comExtensao(Path p) {
        if (p.getFileName() == null) throw new IllegalArgumentException("Escolha um nome de arquivo.");
        return p.toString().toLowerCase(Locale.ROOT).endsWith(".notas")
                ? p : p.resolveSibling(p.getFileName() + ".notas");
    }

    static String mensagem(Exception e) {
        if (e instanceof FileAlreadyExistsException) return "Esse nome já existe. Escolha outro nome para a turma.";
        if (e instanceof AtomicMoveNotSupportedException) return "Este disco não permite a substituição segura. Salve uma cópia.";
        if (e instanceof FileSystemException || e instanceof InvalidPathException || e instanceof SecurityException) return "Confira o arquivo, a pasta e a permissão de acesso.";
        if (e instanceof GeneralSecurityException) return "Não foi possível abrir ou proteger o arquivo.";
        if (e instanceof IOException || e instanceof IllegalArgumentException) return e.getMessage();
        return "Não foi possível concluir a operação. Os dados da tela foram mantidos.";
    }
}
