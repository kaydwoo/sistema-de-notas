# Sistema de notas

O professor registra três notas por aluno. O boletim calcula a média, permite corrigir um lançamento e guarda a turma em um arquivo local protegido por senha.

[Baixar o programa para computador](https://github.com/kaydwoo/sistema-de-notas/raw/refs/heads/main/SistemaNotas.jar) · [Tutorial do professor em PDF](Tutorial-do-professor.pdf) · [Explicação do código para o aluno](ENTENDA-O-CODIGO.md)

## Abrir pela primeira vez

1. Baixe **SistemaNotas.jar** pelo link acima. No Windows, no Linux ou no macOS, use Java 17 ou mais recente. Para conferir a versão instalada, abra o terminal e digite `java -version`. Se o comando não aparecer ou a versão for anterior a 17, instale o JDK correspondente ao seu sistema e abra um novo terminal. [Baixar o JDK](https://adoptium.net/temurin/releases/?version=17)
2. Abra a pasta onde salvou o arquivo. Se o computador já associa arquivos JAR ao Java, dê dois cliques em **SistemaNotas.jar**. Também é possível iniciar pelo terminal nessa pasta, com o comando abaixo.

```
java -jar SistemaNotas.jar
```

No Linux Mint, clique com o botão direito em um espaço vazio da pasta e escolha **Abrir no terminal**. No Windows, abra a pasta no Explorador de Arquivos, digite `powershell` na barra de endereço e pressione **Enter**. No macOS, digite `cd ` no Terminal, arraste a pasta para a janela e pressione **Return** antes de executar o comando.

## Cadastrar uma turma de exemplo

1. Clique em **Nova turma**, digite **2** e confirme. Para lançar as notas de um único aluno, use **1**. O limite é de 10.000 alunos por turma.
2. Na primeira ficha, escreva **Ana Lima** no campo **Nome do aluno**. Digite **7**, **8** e **9** nos campos **Nota 1**, **Nota 2** e **Nota 3**. Clique em **Cadastrar**.
3. A segunda ficha abre em seguida. Digite **Bruno Reis**, preencha **6,5**, **7,5** e **8,5** e clique em **Cadastrar**. Use vírgula ou ponto e até duas casas decimais. Notas válidas vão de 0 a 10.
4. Confira a tabela. Se interromper uma ficha com **Cancelar**, os alunos já confirmados continuam na turma. Clique em **Cadastrar aluno** para retomar ou incluir mais alguém.

| Nº | Aluno | Nota 1 | Nota 2 | Nota 3 | Média |
|---:|---|---:|---:|---:|---:|
| 1 | Ana Lima | 7,00 | 8,00 | 9,00 | **8,00** |
| 2 | Bruno Reis | 6,50 | 7,50 | 8,50 | **7,50** |

![Boletim com Ana Lima e Bruno Reis, as três notas e a média de cada um](Boletim.png)

## Encontrar um aluno e corrigir uma nota

1. Digite **Ana** em **Buscar por nome**. A busca também aceita parte do sobrenome, ignora acentos e mantém o número de chamada. Apague o texto para voltar à lista inteira.
2. Clique na linha de Ana e depois em **Editar aluno**. Se houver nomes iguais, confira o número da primeira coluna.
3. Troque a **Nota 1** de **7** para **10** e clique em **Aplicar correção**. A média de Ana passa para **9,00**, pois `(10 + 8 + 9) / 3 = 9`. A de Bruno continua **7,50**. Se uma nota estiver inválida, a ficha indica qual campo corrigir e preserva o lançamento anterior.
4. O rodapé agora mostra **Alterações por salvar**. Clique em **Salvar turma** para gravar a correção no disco.

## Salvar hoje e continuar em outro dia

- **Primeiro salvamento.** Clique em **Salvar turma**, escolha uma pasta que você reconheça e digite um nome, como `Turma-A.notas`. A extensão é acrescentada se você escrever apenas `Turma-A`. Crie uma senha de 15 a 128 caracteres e repita-a. Quando o rodapé mostrar **Turma salva**, você pode sair.
- **Reabrir.** Inicie o programa, clique em **Abrir turma**, selecione o arquivo `.notas` e informe a mesma senha. No exemplo, a média de Ana deve aparecer como **9,00**. Você pode continuar editando e usar **Salvar turma** para atualizar esse arquivo.
- **Fazer uma cópia.** Use **Salvar cópia**, escolha outro nome e defina a senha da cópia. Ela passa a ser o arquivo em uso. Confira o nome no rodapé antes de continuar editando.
- **Sair com alterações.** Ao sair ou trocar de turma, **Salvar e continuar** grava antes de prosseguir, **Voltar à turma** mantém a tela aberta e **Descartar alterações** abandona o que foi modificado desde o último salvamento.

O GitHub distribui o programa e os materiais de estudo. As notas ficam no computador em que o professor salvar o arquivo. Guarde a senha e uma cópia do `.notas` em local de acesso restrito. A senha é necessária para recuperar as notas da cópia.

## Se algo der errado

| O que aparece | Como resolver |
|---|---|
| O terminal diz que não encontrou o JAR | Abra o terminal na pasta que contém `SistemaNotas.jar` e confira o nome do arquivo. |
| A ficha recusa uma nota | Confira o campo indicado. Por exemplo, `8,25` é válido. Para uma digitação como `82,5`, corrija o valor antes de confirmar. |
| O botão Editar aluno está desativado | Clique uma vez na linha desejada. Se a lista estiver vazia, apague a busca ou cadastre o primeiro aluno. |
| “Senha incorreta ou arquivo danificado.” | Confira o arquivo, a senha e a tecla Caps Lock. Se o arquivo foi danificado, abra uma cópia. O programa não guarda uma senha de recuperação. |
| “O arquivo foi alterado fora do programa.” | Outra sessão pode ter gravado novas notas. Use **Salvar cópia** com outro nome e compare as duas versões antes de escolher qual usar. |

## Usar somente o terminal

Execute `java -jar SistemaNotas.jar --terminal`. Na primeira pergunta, informe a quantidade de alunos ou digite **A** para abrir uma turma salva. O cadastro pede o nome e, em seguida, cada uma das três notas. O boletim de cada aluno aparece assim que você termina o lançamento.

| Digite | O que acontece |
|---:|---|
| 1 | Mostra o boletim inteiro. |
| 2 | Pede o número do aluno para editar. Pressione Enter nos campos que deseja manter. |
| 3 | Pergunta quantos alunos acrescentar. |
| 4 | Salva a turma. No primeiro salvamento, pede caminho e senha. |
| 5 | Salva uma cópia com outro nome e senha. |
| 6 | Busca pelo nome ou sobrenome. |
| 0 | Sai. Se houver alterações, responda **N** para voltar e salvar ou **S** para descartá-las. |

A senha é digitada em um terminal interativo. Os caracteres ficam ocultos enquanto você digita.

## Abrir pelo código-fonte

Na página principal do GitHub, use **Code → Download ZIP**, extraia a pasta e abra o terminal onde está `SistemaNotas.java`. Com o JDK 17 ou superior, execute `java SistemaNotas.java`. Para acompanhar o cálculo, estudar a gravação com senha e rodar os testes, use o [guia do código](ENTENDA-O-CODIGO.md).
