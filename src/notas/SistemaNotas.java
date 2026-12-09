package notas;

import java.awt.GraphicsEnvironment;
import java.io.*;
import java.util.Locale;
import javax.swing.SwingUtilities;

public class SistemaNotas {
    public static void main(String[] args) {
        if (args.length > 1 || (args.length == 1 && !"--terminal".equals(args[0]))) {
            System.err.println("Use o programa sem argumentos ou com --terminal.");
            return;
        }
        if (args.length == 1 || GraphicsEnvironment.isHeadless()) {
            Console console = System.console();
            Reader entrada = console == null ? new InputStreamReader(System.in) : console.reader();
            PrintWriter saida = console == null ? new PrintWriter(System.out, true) : console.writer();
            new Terminal(entrada, saida, console).executar();
        } else {
            SwingUtilities.invokeLater(() -> {
                Locale.setDefault(Locale.forLanguageTag("pt-BR"));
                Janela.configurar();
                new Janela().mostrar();
            });
        }
    }
}
