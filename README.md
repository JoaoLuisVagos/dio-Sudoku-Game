# Sudoku Console Game

Projeto de Sudoku em Java, rodando no console, com suporte a tabuleiro padrão ou aleatório. O usuário pode inserir, remover números e visualizar o status do jogo.

## Funcionalidades

* Iniciar um novo jogo (com tabuleiro padrão ou aleatório)
* Inserir um número em uma célula
* Remover um número inserido pelo usuário
* Visualizar o tabuleiro atual
* Verificar status do jogo (incompleto, completo, não iniciado)
* Limpar o tabuleiro (apaga apenas números inseridos, não os fixos)
* Finalizar o jogo
* Encerrar o programa

## Como rodar

1. Compile o projeto:

```bash
javac -d bin src/br/com/dio/Main.java src/br/com/dio/model/*.java
```

2. Execute o programa:

```bash
java -cp bin br.com.dio.Main
```

3. Siga o menu interativo no console para jogar.

## Estrutura do projeto

```
src/
 └─ br/com/dio/
     ├─ Main.java
     └─ model/
         ├─ Board.java
         └─ Space.java
         └─ GameStatusEnum.java
     └─ model/
         ├─ util/
             ├─ BoardTemplate.java
```

* `Main.java` → classe principal que gerencia a execução do jogo e interações com o usuário.
* `Board.java` → representa o tabuleiro de Sudoku e suas regras.
* `Space.java` → representa cada célula do tabuleiro.
* `GameStatusEnum.java` → representa o status do tabuleiro e numeros.
* `BoardTemplate.java` → template do tabuleiro de Sudoku.

## Melhorias implementadas

* Tabuleiro inicial pré-definido ou aleatório
* Validação de entradas do usuário
* Respeita regras de Sudoku ao inserir números
* Mensagens claras para o usuário sobre status e erros

## Próximos passos

* Melhorar a visualização do tabuleiro no console, destacando blocos 3x3
* Implementar geração automática de Sudoku válido completo
* Adicionar níveis de dificuldade (fácil, médio, difícil)
* Possibilidade de salvar e carregar jogos
