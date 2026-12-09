Sistema de notas
================

O programa inteiro está em [SistemaNotas.java](SistemaNotas.java). O professor escolhe a quantidade de alunos, digita cada nome e informa três notas de 0 a 10. Pode usar vírgula ou ponto, como em 7,5 e 8.25.

O método `calcularMedia` soma as três notas e divide por três. Se Ana tirou 7, 8 e 9, a média é 8. Para corrigir a primeira nota, escolha **Editar aluno**, informe o número de Ana na lista, troque 7 por 10 e confirme os outros dois valores. A média passa para 9.

Como executar
-------------

Com o JDK 17 ou superior, abra o terminal na pasta do arquivo e rode o comando abaixo.

```bash
java SistemaNotas.java
```

O programa usa caixas de diálogo. Para responder às mesmas perguntas pelo terminal, execute `java SistemaNotas.java --terminal`.

Como os dados são guardados
--------------------------

O vetor `nomes` guarda os nomes na ordem de chamada. Cada linha da matriz `notas` guarda as três notas de um aluno. O programa pede um novo valor quando uma nota está fora do intervalo ou tem mais de duas casas decimais.

A opção **Salvar turma** cria um arquivo local `.notas` protegido com senha. Uma senha nova deve ter entre 15 e 128 caracteres. A chave é derivada com PBKDF2 e o arquivo é cifrado com AES-GCM. Guarde a senha para poder reabrir a turma.

Para continuar um lançamento, digite **A** na primeira pergunta e selecione o arquivo. No terminal, a senha é solicitada de forma oculta em uma sessão interativa.
