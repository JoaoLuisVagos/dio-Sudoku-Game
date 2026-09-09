package br.com.dio.model;

import java.util.Collection;
import java.util.List;
import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;

import static br.com.dio.model.GameStatusEnum.COMPLETE;
import static br.com.dio.model.GameStatusEnum.INCOMPLETE;
import static br.com.dio.model.GameStatusEnum.NON_STARTED;

public class Board {

    private final List<List<Space>> spaces;

    public Board(final List<List<Space>> spaces) {
        this.spaces = spaces;
    }

    public List<List<Space>> getSpaces() {
        return spaces;
    }

    public GameStatusEnum getStatus(){
        if (spaces.stream().flatMap(Collection::stream).noneMatch(s -> !s.isFixed() && nonNull(s.getActual()))){
            return NON_STARTED;
        }

        return spaces.stream().flatMap(Collection::stream).anyMatch(s -> isNull(s.getActual())) ? INCOMPLETE : COMPLETE;
    }

    public boolean hasErrors(){
        if(getStatus() == NON_STARTED){
            return false;
        }

        return spaces.stream().flatMap(Collection::stream)
                .anyMatch(s -> nonNull(s.getActual()) && !s.getActual().equals(s.getExpected()));
    }

    public boolean changeValue(final int row, final int col, final int value){
        var space = getSpace(row, col);
        if (space.isFixed() || !isValidMove(row, col, value)){
            return false;
        }

        space.setActual(value);
        return true;
    }


    public boolean isValidMove(int row, int col, int value) {
        if (value < 1 || value > 9) {
            return false;
        }

        // Verifica linha
        for (int j = 0; j < 9; j++) {
            if (j != col && nonNull(getSpace(row, j).getActual()) && getSpace(row, j).getActual() == value) {
                return false;
            }
        }

        // Verifica coluna
        for (int i = 0; i < 9; i++) {
            if (i != row && nonNull(getSpace(i, col).getActual()) && getSpace(i, col).getActual() == value) {
                return false;
            }
        }

        // Verifica bloco 3x3
        int startRow = (row / 3) * 3;
        int startCol = (col / 3) * 3;
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                if ((startRow + i != row || startCol + j != col) &&
                    nonNull(getSpace(startRow + i, startCol + j).getActual()) &&
                    getSpace(startRow + i, startCol + j).getActual() == value) {
                    return false;
                }
            }
        }

        return true;
    }


    public boolean clearValue(final int col, final int row){
        var space = getSpace(row, col);
        if (space.isFixed()){
            return false;
        }

        space.clearSpace();
        return true;
    }

    public void reset(){
        spaces.forEach(row -> row.forEach(space -> {
            if (!space.isFixed()) {
                space.clearSpace();
            }
        }));
    }


    public boolean gameIsFinished(){
        return !hasErrors() && getStatus().equals(COMPLETE);
    }

    private Space getSpace(int row, int col) {
        return spaces.get(row).get(col);
    }


}
