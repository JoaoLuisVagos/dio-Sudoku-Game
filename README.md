# Sudoku

Aplicação de Sudoku feita com React e Vite. O jogo oferece tabuleiros 9x9 e 16x16, níveis de dificuldade, entrada pelo teclado, teclado na tela e dicas.

## Executar

Requisitos: Node.js 20 ou superior.

```bash
npm install
npm run dev
```

Para validar o build:

```bash
npm run build
```

## Fontes dos puzzles

- 9x9: Dosuku API, que retorna o puzzle, a solução e a dificuldade.
- 16x16: API Ninjas, usando caixas 4x4.

A API Ninjas exige uma chave gratuita. Copie `.env.example` para `.env` e preencha:

```env
VITE_API_NINJAS_KEY=sua_chave
```

Sem a chave, o modo 16x16 usa um gerador local para continuar disponível.

## Controles

- Clique em uma casa e escolha um número no teclado da tela.
- No 9x9, use as teclas `1` a `9`.
- No 16x16, digite valores de `1` a `16` em sequência.
- Use `Backspace` ou `Delete` para limpar uma casa editável.
- A dica preenche a casa selecionada com a solução correta.

As regras são verificadas em cada linha, coluna e região: 3x3 no tabuleiro 9x9 e 4x4 no tabuleiro 16x16.
