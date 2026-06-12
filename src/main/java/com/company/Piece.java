package com.company;

public enum Piece {

    BLACK_ROOK("/figures/basic/black_rook.png"),
    BLACK_KNIGHT("/figures/basic/black_knight.png"),
    BLACK_BISHOP("/figures/basic/black_bishop.png"),
    BLACK_KING("/figures/basic/black_king.png"),
    BLACK_QUEEN("/figures/basic/black_queen.png"),
    BLACK_PAWN("/figures/basic/black_pawn.png"),

    WHITE_ROOK("/figures/basic/white_rook.png"),
    WHITE_KNIGHT("/figures/basic/white_knight.png"),
    WHITE_BISHOP("/figures/basic/white_bishop.png"),
    WHITE_KING("/figures/basic/white_king.png"),
    WHITE_QUEEN("/figures/basic/white_queen.png"),
    WHITE_PAWN("/figures/basic/white_pawn.png");

    private final String imagePath;

    Piece(String imagePath) {
        this.imagePath = imagePath;
    }

    public boolean isSameColor(Piece piece) {
        return piece != null && ordinal() / 6 == piece.ordinal() / 6;
    }

    public boolean isCurrentColor(PieceColor pieceColor) {
        return pieceColor == PieceColor.BLACK && ordinal() < 6 || pieceColor == PieceColor.WHITE && ordinal() >= 6;
    }

    public String getImagePath() {
        return imagePath;
    }

    public String getLetter() {
        return switch (this) {
            case BLACK_ROOK, WHITE_ROOK -> "R";
            case BLACK_KNIGHT, WHITE_KNIGHT -> "N";
            case BLACK_BISHOP, WHITE_BISHOP -> "B";
            case BLACK_KING, WHITE_KING -> "K";
            case BLACK_QUEEN, WHITE_QUEEN -> "Q";
            case BLACK_PAWN, WHITE_PAWN -> "";
        };
    }
}
