package br.com.dio.model;

public enum Difficulty {
    EASY("Fácil", 46),
    MEDIUM("Médio", 36),
    HARD("Difícil", 30),
    EXPERT("Especialista", 25);

    private final String label;
    private final int clues;

    Difficulty(final String label, final int clues) {
        this.label = label;
        this.clues = clues;
    }

    public String getLabel() {
        return label;
    }

    public int getClues() {
        return clues;
    }

    @Override
    public String toString() {
        return label;
    }
}