package br.com.dio;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;
import java.util.Random;
import java.util.Scanner;
import static java.util.stream.Collectors.toMap;
import java.util.stream.Stream;

import br.com.dio.model.Board;
import br.com.dio.model.Space;
import static br.com.dio.util.BoardTemplate.BOARD_TEMPLATE;

public class Main {

    private final static Scanner scanner = new Scanner(System.in);

    private static Board board;

    private final static int BOARD_LIMIT = 9;

    public static void main(String[] args) {
        final var positions = (args.length == 0)
            ? loadRandomSudoku()
            : Stream.of(args).collect(toMap(
                k -> k.split(";")[0],
                v -> v.split(";")[1]
            ));
        while (true) {
            printMenu();
            int option = scanner.nextInt();
            handleOption(option, positions);
        }
    }

    private static void startGame(final Map<String, String> positions) {
        if (nonNull(board)){
            System.out.println("O jogo já foi iniciado");
            return;
        }

        List<List<Space>> spaces = new ArrayList<>();
        for (int i = 0; i < BOARD_LIMIT; i++) {
            spaces.add(new ArrayList<>());
            for (int j = 0; j < BOARD_LIMIT; j++) {
                var positionConfig = positions.get("%s,%s".formatted(i, j));
                var expected = Integer.parseInt(positionConfig.split(",")[0]);
                var fixed = Boolean.parseBoolean(positionConfig.split(",")[1]);
                var currentSpace = new Space(expected, fixed);
                spaces.get(i).add(currentSpace);
            }
        }

        board = new Board(spaces);
        System.out.println("O jogo está pronto para começar");
        showCurrentGame();
    }

    private static void inputNumber() {
        if (isNull(board)){
            System.out.println("O jogo ainda não foi iniciado iniciado");
            return;
        }

        System.out.println("Informe a coluna que em que o número será inserido");
        var col = runUntilGetValidNumber(0, 8);
        System.out.println("Informe a linha que em que o número será inserido");
        var row = runUntilGetValidNumber(0, 8);
        System.out.printf("Informe o número que vai entrar na posição [%s,%s]\n", col, row);
        var value = runUntilGetValidNumber(1, 9);
        if (!board.changeValue(col, row, value)){
            System.out.printf("A posição [%s,%s] tem um valor fixo\n", col, row);
        }
    }

    private static void removeNumber() {
        if (isNull(board)){
            System.out.println("O jogo ainda não foi iniciado iniciado");
            return;
        }

        System.out.println("Informe a coluna que em que o número será inserido");
        var col = runUntilGetValidNumber(0, 8);
        System.out.println("Informe a linha que em que o número será inserido");
        var row = runUntilGetValidNumber(0, 8);
        if (!board.clearValue(col, row)){
            System.out.printf("A posição [%s,%s] tem um valor fixo\n", col, row);
        }
    }

    private static void showCurrentGame() {
        if (isNull(board)){
            System.out.println("O jogo ainda não foi iniciado iniciado");
            return;
        }

        var args = new Object[81];
        var argPos = 0;
        for (int i = 0; i < BOARD_LIMIT; i++) {
            for (var col: board.getSpaces()){
                args[argPos ++] = " " + ((isNull(col.get(i).getActual())) ? " " : col.get(i).getActual());
            }
        }
        System.out.println("Seu jogo se encontra da seguinte forma");
        System.out.printf((BOARD_TEMPLATE) + "\n", args);
    }

    private static void showGameStatus() {
        if (isNull(board)){
            System.out.println("O jogo ainda não foi iniciado iniciado");
            return;
        }

        System.out.printf("O jogo atualmente se encontra no status %s\n", board.getStatus().getLabel());
        if(board.hasErrors()){
            System.out.println("O jogo contém erros");
        } else {
            System.out.println("O jogo não contém erros");
        }
    }

    private static void clearGame() {
        if (isNull(board)){
            System.out.println("O jogo ainda não foi iniciado iniciado");
            return;
        }

        System.out.println("Tem certeza que deseja limpar seu jogo e perder todo seu progresso?");
        var confirm = scanner.next();
        while (!confirm.equalsIgnoreCase("sim") && !confirm.equalsIgnoreCase("não")){
            System.out.println("Informe 'sim' ou 'não'");
            confirm = scanner.next();
        }

        if(confirm.equalsIgnoreCase("sim")){
            board.reset();
        }
    }

    private static void finishGame() {
        if (isNull(board)){
            System.out.println("O jogo ainda não foi iniciado iniciado");
            return;
        }

        if (board.gameIsFinished()){
            System.out.println("Parabéns você concluiu o jogo");
            showCurrentGame();
            board = null;
        } else if (board.hasErrors()) {
            System.out.println("Seu jogo conté, erros, verifique seu board e ajuste-o");
        } else {
            System.out.println("Você ainda precisa preenhcer algum espaço");
        }
    }

    private static int runUntilGetValidNumber(final int min, final int max){
        var current = scanner.nextInt();
        while (current < min || current > max){
            System.out.printf("Informe um número entre %s e %s\n", min, max);
            current = scanner.nextInt();
        }
        return current;
    }

    private static void printMenu() {
        System.out.println("Selecione uma das opções a seguir");
        System.out.println("1 - Iniciar um novo Jogo");
        System.out.println("2 - Colocar um novo número");
        System.out.println("3 - Remover um número");
        System.out.println("4 - Visualizar jogo atual");
        System.out.println("5 - Verificar status do jogo");
        System.out.println("6 - Limpar jogo");
        System.out.println("7 - Finalizar jogo");
        System.out.println("8 - Sair");
    }

    private static void handleOption(int option, Map<String, String> positions) {
        switch (option) {
            case 1 -> startGame(positions);
            case 2 -> inputNumber();
            case 3 -> removeNumber();
            case 4 -> showCurrentGame();
            case 5 -> showGameStatus();
            case 6 -> clearGame();
            case 7 -> finishGame();
            case 8 -> System.exit(0);
            default -> System.out.println("Opção inválida, selecione uma das opções do menu");
        }
    }

    private static Map<String, String> loadRandomSudoku() {
        List<Map<String, String>> puzzles = new ArrayList<>();

        // Puzzle 1
        Map<String, String> puzzle1 = new HashMap<>();
        puzzle1.put("0,0", "5,true"); puzzle1.put("0,1", "3,true"); puzzle1.put("0,4", "7,true");
        puzzle1.put("1,0", "6,true"); puzzle1.put("1,3", "1,true"); puzzle1.put("1,4", "9,true"); puzzle1.put("1,5", "5,true");
        puzzle1.put("2,1", "9,true"); puzzle1.put("2,2", "8,true"); puzzle1.put("2,7", "6,true");
        puzzle1.put("3,0", "8,true"); puzzle1.put("3,4", "6,true"); puzzle1.put("3,8", "3,true");
        puzzle1.put("4,0", "4,true"); puzzle1.put("4,3", "8,true"); puzzle1.put("4,5", "3,true"); puzzle1.put("4,8", "1,true");
        puzzle1.put("5,0", "7,true"); puzzle1.put("5,4", "2,true"); puzzle1.put("5,8", "6,true");
        puzzle1.put("6,1", "6,true"); puzzle1.put("6,6", "2,true"); puzzle1.put("6,7", "8,true");
        puzzle1.put("7,3", "4,true"); puzzle1.put("7,4", "1,true"); puzzle1.put("7,5", "9,true"); puzzle1.put("7,8", "5,true");
        puzzle1.put("8,4", "8,true"); puzzle1.put("8,7", "7,true"); puzzle1.put("8,8", "9,true");
        fillEmpty(puzzle1);
        puzzles.add(puzzle1);

        // Puzzle 2
        Map<String, String> puzzle2 = new HashMap<>();
        puzzle2.put("0,0", "8,true"); puzzle2.put("0,5", "9,true"); puzzle2.put("0,6", "6,true");
        puzzle2.put("1,0", "4,true"); puzzle2.put("1,4", "8,true"); puzzle2.put("1,8", "1,true");
        puzzle2.put("2,3", "3,true"); puzzle2.put("2,5", "6,true"); puzzle2.put("2,7", "4,true");
        puzzle2.put("3,2", "2,true"); puzzle2.put("3,6", "1,true"); puzzle2.put("3,7", "9,true");
        puzzle2.put("4,1", "8,true"); puzzle2.put("4,7", "6,true");
        puzzle2.put("5,1", "3,true"); puzzle2.put("5,2", "9,true"); puzzle2.put("5,6", "7,true");
        puzzle2.put("6,1", "9,true"); puzzle2.put("6,3", "7,true"); puzzle2.put("6,5", "2,true");
        puzzle2.put("7,0", "7,true"); puzzle2.put("7,4", "6,true"); puzzle2.put("7,8", "8,true");
        puzzle2.put("8,2", "6,true"); puzzle2.put("8,3", "9,true"); puzzle2.put("8,8", "4,true");
        fillEmpty(puzzle2);
        puzzles.add(puzzle2);

        Random random = new Random();
        return puzzles.get(random.nextInt(puzzles.size()));
    }

    private static void fillEmpty(Map<String, String> positions) {
        for (int i = 0; i < 9; i++) {
            for (int j = 0; j < 9; j++) {
                positions.putIfAbsent(i + "," + j, "0,false");
            }
        }
    }

}
