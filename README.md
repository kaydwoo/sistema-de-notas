Sistema de notas
================

O professor informa o tamanho da turma, digita o nome de cada aluno e lança três notas de 0 a 10. A média aparece assim que ele preenche a terceira nota.

O cálculo fica em [Aluno.java](src/notas/Aluno.java). Com as notas 7, 8 e 9, a média é (7 + 8 + 9) / 3 = 8. Se a primeira nota mudar para 10, a média passa para 9.

Para corrigir uma nota, clique em **Editar** na linha do aluno, mude o valor e clique em **Atualizar**. Em caso de nomes iguais, confira o número de chamada.

Como executar
-------------

Com o JDK 17 ou mais recente, abra o terminal na pasta do projeto e rode os dois comandos.

```bash
javac -encoding UTF-8 -d out src/notas/*.java
java -cp out notas.SistemaNotas
```

Para usar o menu no terminal, execute `java -cp out notas.SistemaNotas --terminal`.

Como salvar a turma
-------------------

Clique em **Salvar turma**, escolha o nome do arquivo e crie uma senha. O programa guarda os dados em um arquivo local com a extensão `.notas`. Para continuar depois, use **Abrir turma**. Guarde a senha, pois não há recuperação.

Testes
------

Depois de compilar o programa, rode os comandos abaixo. Os testes usam dados fictícios e arquivos temporários.

```bash
javac -encoding UTF-8 -cp out -d out teste/notas/TesteNotas.java
java -Djava.awt.headless=true -cp out notas.TesteNotas
```
