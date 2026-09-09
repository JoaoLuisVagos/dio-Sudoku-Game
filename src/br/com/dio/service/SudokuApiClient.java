package br.com.dio.service;

import br.com.dio.model.Difficulty;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SudokuApiClient {

    private static final String API_URL = "https://sudoku-api.vercel.app/api/dosuku";
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    public SudokuPuzzle fetch(final Difficulty difficulty) throws IOException, InterruptedException {
        final var request = HttpRequest.newBuilder(URI.create(API_URL))
                .timeout(Duration.ofSeconds(8))
                .header("Accept", "application/json")
                .GET()
                .build();
        final var response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IOException("A API retornou HTTP " + response.statusCode());
        }

        final var grids = new ArrayList<int[][]>();
        grids.add(extractGrid(response.body(), "value"));
        grids.add(extractGrid(response.body(), "solution"));
        if (grids.size() < 2) {
            throw new IOException("Resposta da API sem tabuleiro completo");
        }
        return adjustDifficulty(grids.get(0), grids.get(1), difficulty);
    }

    private int[][] extractGrid(final String json, final String key) throws IOException {
        final int keyPosition = json.indexOf("\"" + key + "\"");
        final int start = json.indexOf('[', keyPosition);
        if (keyPosition < 0 || start < 0) {
            throw new IOException("Campo " + key + " ausente na resposta");
        }
        int depth = 0;
        int end = -1;
        for (int index = start; index < json.length(); index++) {
            if (json.charAt(index) == '[') depth++;
            if (json.charAt(index) == ']' && --depth == 0) {
                end = index;
                break;
            }
        }
        if (end < 0) throw new IOException("Campo " + key + " incompleto");
        return toGrid(json.substring(start, end + 1));
    }

    private int[][] toGrid(final String jsonGrid) throws IOException {
        final var numbers = new ArrayList<Integer>();
        final Matcher matcher = Pattern.compile("\\d+").matcher(jsonGrid);
        while (matcher.find()) {
            numbers.add(Integer.parseInt(matcher.group()));
        }
        if (numbers.size() != 81) {
            throw new IOException("Formato de tabuleiro inválido");
        }
        final var grid = new int[9][9];
        for (int index = 0; index < numbers.size(); index++) {
            grid[index / 9][index % 9] = numbers.get(index);
        }
        return grid;
    }

    private SudokuPuzzle adjustDifficulty(final int[][] values, final int[][] solution, final Difficulty difficulty) {
        final var adjusted = copy(values);
        final var removable = new ArrayList<Integer>();
        for (int row = 0; row < 9; row++) {
            for (int col = 0; col < 9; col++) {
                if (adjusted[row][col] != 0) {
                    removable.add(row * 9 + col);
                }
            }
        }
        Collections.shuffle(removable);
        while (removable.size() > difficulty.getClues()) {
            final int position = removable.remove(removable.size() - 1);
            adjusted[position / 9][position % 9] = 0;
        }
        return new SudokuPuzzle(adjusted, copy(solution));
    }

    public SudokuPuzzle fallback(final Difficulty difficulty) {
        final int[][] solution = {
                {5, 3, 4, 6, 7, 8, 9, 1, 2}, {6, 7, 2, 1, 9, 5, 3, 4, 8},
                {1, 9, 8, 3, 4, 2, 5, 6, 7}, {8, 5, 9, 7, 6, 1, 4, 2, 3},
                {4, 2, 6, 8, 5, 3, 7, 9, 1}, {7, 1, 3, 9, 2, 4, 8, 5, 6},
                {9, 6, 1, 5, 3, 7, 2, 8, 4}, {2, 8, 7, 4, 1, 9, 6, 3, 5},
                {3, 4, 5, 2, 8, 6, 1, 7, 9}
        };
        final var values = copy(solution);
        final var positions = new ArrayList<Integer>();
        for (int i = 0; i < 81; i++) positions.add(i);
        Collections.shuffle(positions);
        for (int i = difficulty.getClues(); i < positions.size(); i++) {
            values[positions.get(i) / 9][positions.get(i) % 9] = 0;
        }
        return new SudokuPuzzle(values, solution);
    }

    private int[][] copy(final int[][] original) {
        final var copy = new int[9][9];
        for (int row = 0; row < 9; row++) {
            System.arraycopy(original[row], 0, copy[row], 0, 9);
        }
        return copy;
    }
}