package com.company;

public enum PieceColor {
    BLACK,
    WHITE;

    public PieceColor getOppositeColor() {
        return this == BLACK ? WHITE : BLACK;
    }
}
