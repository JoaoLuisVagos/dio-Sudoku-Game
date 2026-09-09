package br.com.dio;

import br.com.dio.model.Board;
import br.com.dio.model.Difficulty;
import br.com.dio.model.Space;
import br.com.dio.service.SudokuApiClient;
import br.com.dio.service.SudokuPuzzle;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.util.ArrayList;

public class SudokuApp extends JFrame {

    private static final long serialVersionUID = 1L;
    private static final Color INK = new Color(28, 39, 49);
    private static final Color MUTED = new Color(105, 119, 128);
    private static final Color TEAL = new Color(0, 137, 123);
    private static final Color PALE_TEAL = new Color(229, 246, 243);
    private static final Color BOARD_LINE = new Color(191, 204, 207);
    private static final Color FIXED = new Color(235, 241, 242);
    private static final Color ERROR = new Color(255, 230, 230);

    private final SudokuApiClient apiClient = new SudokuApiClient();
    private final JButton[][] cells = new JButton[9][9];
    private final JComboBox<Difficulty> difficultyBox = new JComboBox<>(Difficulty.values());
    private final JLabel statusLabel = new JLabel("Escolha um nível e comece uma partida");
    private final JLabel timerLabel = new JLabel("00:00");
    private final JPanel boardPanel = new JPanel(new GridLayout(3, 3));
    private Board board;
    private int selectedRow = -1;
    private int selectedCol = -1;
    private int elapsedSeconds;
    private Timer timer;

    public SudokuApp() {
        super("Sudoku | Concentração em cada casa");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(720, 780));
        setLocationByPlatform(true);
        buildLayout();
        loadGame();
    }

    private void buildLayout() {
        final var root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(Color.WHITE);
        root.setBorder(BorderFactory.createEmptyBorder(28, 34, 30, 34));
        root.add(createHeader(), BorderLayout.NORTH);
        root.add(createBoard(), BorderLayout.CENTER);
        root.add(createControls(), BorderLayout.SOUTH);
        setContentPane(root);
    }

    private JPanel createHeader() {
        final var header = new JPanel(new BorderLayout(12, 10));
        header.setOpaque(false);
        final var title = new JLabel("SUDOKU");
        title.setFont(new Font("SansSerif", Font.BOLD, 30));
        title.setForeground(INK);
        final var subtitle = new JLabel("um desafio calmo para a sua mente");
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 14));
        subtitle.setForeground(MUTED);
        final var titles = new JPanel(new BorderLayout(0, 2));
        titles.setOpaque(false);
        titles.add(title, BorderLayout.NORTH);
        titles.add(subtitle, BorderLayout.CENTER);
        header.add(titles, BorderLayout.WEST);

        final var options = new JPanel(new BorderLayout(7, 2));
        options.setOpaque(false);
        final var levelLabel = new JLabel("NÍVEL");
        levelLabel.setFont(new Font("SansSerif", Font.BOLD, 11));
        levelLabel.setForeground(MUTED);
        difficultyBox.setFont(new Font("SansSerif", Font.BOLD, 13));
        difficultyBox.setPreferredSize(new Dimension(135, 34));
        options.add(levelLabel, BorderLayout.NORTH);
        options.add(difficultyBox, BorderLayout.CENTER);
        header.add(options, BorderLayout.EAST);
        return header;
    }

    private JPanel createBoard() {
        boardPanel.setBackground(INK);
        boardPanel.setBorder(BorderFactory.createLineBorder(INK, 2));
        for (int block = 0; block < 9; block++) {
            final var blockPanel = new JPanel(new GridLayout(3, 3));
            blockPanel.setBorder(BorderFactory.createLineBorder(INK, 2));
            blockPanel.setBackground(INK);
            boardPanel.add(blockPanel);
            for (int cell = 0; cell < 9; cell++) {
                final int row = block / 3 * 3 + cell / 3;
                final int col = block % 3 * 3 + cell % 3;
                final var button = new JButton();
                button.setFont(new Font("SansSerif", Font.BOLD, 25));
                button.setMargin(new Insets(0, 0, 0, 0));
                button.setFocusPainted(false);
                button.setBorder(BorderFactory.createLineBorder(BOARD_LINE));
                button.addActionListener(event -> selectCell(row, col));
                cells[row][col] = button;
                blockPanel.add(button);
            }
        }
        return boardPanel;
    }

    private JPanel createControls() {
        final var controls = new JPanel(new BorderLayout(0, 12));
        controls.setOpaque(false);
        statusLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));
        statusLabel.setForeground(MUTED);
        timerLabel.setFont(new Font("Monospaced", Font.BOLD, 15));
        timerLabel.setForeground(INK);
        controls.add(statusLabel, BorderLayout.WEST);
        controls.add(timerLabel, BorderLayout.EAST);

        final var keypad = new JPanel(new GridLayout(1, 11, 6, 0));
        keypad.setOpaque(false);
        for (int value = 1; value <= 9; value++) {
            final int selectedValue = value;
            keypad.add(createKey(String.valueOf(value), event -> inputValue(selectedValue)));
        }
        keypad.add(createKey("Apagar", event -> clearSelected()));
        keypad.add(createKey("Novo jogo", event -> loadGame()));
        controls.add(keypad, BorderLayout.SOUTH);
        return controls;
    }

    private JButton createKey(final String text, final java.awt.event.ActionListener listener) {
        final var button = new JButton(text);
        button.setFont(new Font("SansSerif", Font.BOLD, text.length() > 1 ? 11 : 16));
        button.setForeground(text.equals("Novo jogo") ? Color.WHITE : TEAL);
        button.setBackground(text.equals("Novo jogo") ? TEAL : PALE_TEAL);
        button.setBorder(BorderFactory.createEmptyBorder(9, 5, 9, 5));
        button.setFocusPainted(false);
        button.addActionListener(listener);
        return button;
    }

    private void loadGame() {
        setControlsEnabled(false);
        statusLabel.setText("Buscando um tabuleiro...");
        final var difficulty = (Difficulty) difficultyBox.getSelectedItem();
        new SwingWorker<SudokuPuzzle, Void>() {
            @Override
            protected SudokuPuzzle doInBackground() {
                try {
                    return apiClient.fetch(difficulty);
                } catch (Exception ignored) {
                    return apiClient.fallback(difficulty);
                }
            }

            @Override
            protected void done() {
                try {
                    setupBoard(get());
                    statusLabel.setText("Selecione uma casa e use os números abaixo");
                } catch (Exception exception) {
                    statusLabel.setText("Não foi possível iniciar a partida");
                }
                setControlsEnabled(true);
            }
        }.execute();
    }

    private void setupBoard(final SudokuPuzzle puzzle) {
        final var spaces = new ArrayList<java.util.List<Space>>();
        for (int row = 0; row < 9; row++) {
            final var rowSpaces = new ArrayList<Space>();
            for (int col = 0; col < 9; col++) {
                final int value = puzzle.values()[row][col];
                rowSpaces.add(new Space(puzzle.solution()[row][col], value != 0));
                if (value != 0) rowSpaces.get(col).setActual(value);
            }
            spaces.add(rowSpaces);
        }
        board = new Board(spaces);
        selectedRow = -1;
        selectedCol = -1;
        elapsedSeconds = 0;
        if (timer != null) timer.stop();
        timer = new Timer(1000, event -> updateTimer());
        timer.start();
        refreshCells();
    }

    private void selectCell(final int row, final int col) {
        if (board == null) return;
        selectedRow = row;
        selectedCol = col;
        if (board.getSpaces().get(row).get(col).isFixed()) {
            statusLabel.setText("Essa casa faz parte do desafio");
        } else {
            statusLabel.setText("Casa " + (row + 1) + ", " + (col + 1) + " selecionada");
        }
        refreshCells();
    }

    private void inputValue(final int value) {
        if (board == null || selectedRow < 0) {
            statusLabel.setText("Selecione uma casa vazia primeiro");
            return;
        }
        if (!board.changeValue(selectedRow, selectedCol, value)) {
            statusLabel.setText("Esse número já existe na linha, coluna ou bloco");
        } else {
            statusLabel.setText(board.gameIsFinished() ? "Parabéns! Você resolveu o Sudoku" : "Boa escolha. Continue assim");
        }
        refreshCells();
    }

    private void clearSelected() {
        if (board == null || selectedRow < 0) return;
        board.clearValue(selectedCol, selectedRow);
        refreshCells();
    }

    private void refreshCells() {
        if (board == null) return;
        for (int row = 0; row < 9; row++) {
            for (int col = 0; col < 9; col++) {
                final var space = board.getSpaces().get(row).get(col);
                final var button = cells[row][col];
                button.setText(space.getActual() == null ? "" : String.valueOf(space.getActual()));
                button.setForeground(space.isFixed() ? INK : TEAL);
                button.setBackground(space.isFixed() ? FIXED : Color.WHITE);
                if (row == selectedRow && col == selectedCol) button.setBackground(new Color(204, 239, 234));
                if (!space.isFixed() && space.getActual() != null && space.getActual() != space.getExpected()) {
                    button.setBackground(ERROR);
                    button.setForeground(new Color(190, 48, 48));
                }
            }
        }
    }

    private void updateTimer() {
        elapsedSeconds++;
        timerLabel.setText(String.format("%02d:%02d", elapsedSeconds / 60, elapsedSeconds % 60));
    }

    private void setControlsEnabled(final boolean enabled) {
        difficultyBox.setEnabled(enabled);
    }

    public static void main(final String[] args) {
        javax.swing.SwingUtilities.invokeLater(() -> new SudokuApp().setVisible(true));
    }
}