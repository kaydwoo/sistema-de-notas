# Como explicar o sistema de notas

Abra o método `calcularMedia` para começar a apresentação. Em seguida, acompanhe o cadastro de Ana Lima até o boletim. O professor usa o programa pronto em `SistemaNotas.jar`. Você pode estudar e alterar a implementação em [SistemaNotas.java](SistemaNotas.java).

## Onde ficam os dados

O vetor `nomes` guarda um nome por posição. A matriz `notas` usa a mesma posição para encontrar as três avaliações daquele aluno. O número da chamada começa em 1. O primeiro índice de um vetor em Java é 0.

| Número na chamada | Índice | Nome nesse índice | Linha da matriz |
|---:|---:|---|---|
| 1 | 0 | Ana Lima | `notas[0]` contém 7, 8 e 9 |
| 2 | 1 | Bruno Reis | `notas[1]` contém 6,5, 7,5 e 8,5 |

Leia `notas[0][1]` como “segunda nota da primeira aluna”. O valor é **8**. Se houver duas pessoas chamadas Ana, cada uma continua com seu próprio índice. Por isso, a edição usa o número ou a linha selecionada na tabela.

## Do teclado até a média

1. Na janela, `FichaAluno` reúne um nome e três campos de nota. No terminal, `preencherAluno` faz as perguntas uma de cada vez. Nos dois modos, um laço `for` percorre as três avaliações.
2. `converterNota` aceita vírgula e ponto, verifica a quantidade de casas decimais e o intervalo de 0 a 10. Se a segunda nota for 11, o cadastro espera a correção. A ficha só chama `registrarAluno` depois que o nome e as três notas são válidos.
3. `registrarAluno` guarda o nome e as notas no mesmo índice. No cadastro, aumenta o total de alunos. Na edição, atualiza a posição existente.
4. A tabela e o boletim do terminal usam a mesma função para obter a média.

```java
static double calcularMedia(double nota1, double nota2, double nota3) {
    return (nota1 + nota2 + nota3) / 3.0;
}
```

Os parênteses fazem a soma acontecer primeiro. O tipo `double` permite trabalhar com notas decimais. Para Bruno, `6,5 + 7,5 + 8,5 = 22,5`. Dividindo por três, a média é **7,50**. O programa formata o resultado com duas casas decimais na hora de mostrar.

## O que muda ao corrigir uma nota

Na ficha de Ana, substitua o 7 por 10. Ao confirmar, `notas[0]` passa a conter 10, 8 e 9. A tabela consulta esses valores e calcula `27 / 3 = 9`. Calcular a média a partir das notas evita manter uma média antiga depois da correção. Para conferir o que foi gravado no disco, salve, feche e reabra a turma.

## Como o arquivo é protegido

| Parte do código | Para que serve |
|---|---|
| `pedirChave` | Usa a senha e um valor aleatório chamado *sal* para derivar uma chave com PBKDF2. O sal fica no arquivo e diferencia arquivos novos, mesmo quando o professor escolhe a mesma senha. |
| `aplicarCifra` | Usa AES-GCM para cifrar os dados. A cada gravação o programa sorteia um novo valor de inicialização. Na leitura, verifica a autenticidade dos dados antes de carregar os alunos. |
| `gravar` | Escreve primeiro em um arquivo temporário. Para atualizar uma turma existente, confere se outra sessão modificou o original e só então faz a substituição. |
| `abrir` e `carregarAlunos` | Conferem o formato, pedem a senha, verificam a integridade e validam a quantidade de alunos, os nomes e as notas antes de trocar a turma em memória. |

A criptografia protege os dados no disco. Quando a turma está aberta, quem tem acesso à tela pode ler as notas. Perder o arquivo e todas as suas cópias também impede a recuperação. Para estudar o modo autenticado usado no projeto, consulte o [guia de armazenamento criptográfico da OWASP](https://cheatsheetseries.owasp.org/cheatsheets/Cryptographic_Storage_Cheat_Sheet.html).

## Demonstração para a aula

1. Abra uma turma com Ana e Bruno e mostre a tabela. Explique como o número da chamada corresponde ao índice usado no programa.
2. Faça a conta da média de Ana em voz alta. “Sete mais oito mais nove dá vinte e quatro. Dividindo por três, a média é oito.”
3. Mude a primeira nota de Ana para 10. Antes de confirmar, peça que a turma preveja a nova média. Confira **9,00** para Ana e **7,50** para Bruno.
4. Tente digitar 11 em uma das notas. Mostre o campo indicado, cancele a ficha e confira que a média continua igual.
5. Salve em um arquivo de exemplo. Feche, abra com a senha e mostre os mesmos dois resultados. Use nomes e notas fictícios na apresentação.

## Compilar e testar

Abra o terminal na pasta do projeto, com o JDK 17 ou superior instalado. Os testes usam dados fictícios e rodam mesmo em um computador sem interface gráfica.

```
javac --release 17 -encoding UTF-8 -d out/testes SistemaNotas.java TesteNotas.java
java -cp out/testes TesteNotas
```

A última linha deve ser `Todos os testes passaram.`. O arquivo [TesteNotas.java](TesteNotas.java) verifica a fórmula, o preenchimento da ficha, a busca e a correção de notas. Para reconstruir o executável depois de alterar o programa, rode os comandos abaixo na mesma pasta.

```
javac --release 17 -encoding UTF-8 -d out/app SistemaNotas.java
jar --create --file SistemaNotas.jar --main-class SistemaNotas -C out/app .
java -jar SistemaNotas.jar
```
