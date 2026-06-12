package com.company;

import java.awt.*;
import java.util.*;
import java.util.List;

public class Movement {
    boolean isCheck = false;
    List<String> subsequence = new ArrayList<>();

    public Set<Point> getMoves(Piece pieceType, Point cords, Piece[][] pieces, List<String> subsequence) {
        return getMoves(pieceType, cords, pieces, subsequence, true, true);
    }

    public Set<Point> getMoves(Piece pieceType, Point cords, Piece[][] pieces, List<String> subsequence, boolean checkCastle, boolean resolveCheck) {
        this.subsequence = subsequence;
        if (pieceType == Piece.BLACK_KNIGHT || pieceType == Piece.WHITE_KNIGHT) {
            return knightMoves(pieceType, cords, pieces, resolveCheck);
        } else if (pieceType == Piece.BLACK_BISHOP || pieceType == Piece.WHITE_BISHOP) {
            return bishopMoves(pieceType, cords, pieces, resolveCheck);
        } else if (pieceType == Piece.BLACK_KING || pieceType == Piece.WHITE_KING) {
            return kingMove(pieceType, cords, pieces, subsequence, checkCastle, resolveCheck);
        } else if (pieceType == Piece.BLACK_PAWN) {
            return pawnMoves(cords, pieceType, pieces, resolveCheck);
        } else if (pieceType == Piece.WHITE_PAWN) {
            return pawnMoves(cords, pieceType, pieces, resolveCheck);
        } else if (pieceType == Piece.WHITE_ROOK || pieceType == Piece.BLACK_ROOK) {
            return rookMoves(pieceType, cords, pieces, resolveCheck);
        } else if (pieceType == Piece.BLACK_QUEEN || pieceType == Piece.WHITE_QUEEN) {
            return queenMoves(pieceType, cords, pieces, resolveCheck);
        }
        return new HashSet<>();
    }

    public Set<Point> pawnMoves(Point cords, Piece pieceType, Piece[][] pieces, boolean resolveCheck) {
        Set<Point> pawnMoves = new HashSet<>(enPassant(cords, pieces, pieceType));

        if (pieceType == Piece.BLACK_PAWN) {
            if (cords.x - 2 >= 0 && Piece.WHITE_PAWN.isSameColor(pieces[cords.x - 2][cords.y])) {
                pawnMoves.add(new Point(cords.x - 2, cords.y));
            }
            if (cords.x <= 7 && Piece.WHITE_PAWN.isSameColor(pieces[cords.x][cords.y])) {
                pawnMoves.add(new Point(cords.x, cords.y));
            }
            if (cords.y == 2 && pieces[cords.x - 1][3] == null && pieces[cords.x - 1][2] == null) {
                pawnMoves.add(new Point(cords.x - 1, 3));
                pawnMoves.add(new Point(cords.x - 1, 2));
            } else {
                if (pieces[cords.x - 1][cords.y] == null) {
                    pawnMoves.add(new Point(cords.x - 1, cords.y));
                }
            }
        } else {
            if (cords.x - 2 >= 0 && Piece.BLACK_PAWN.isSameColor(pieces[cords.x - 2][cords.y - 2])) {
                pawnMoves.add(new Point(cords.x - 2, cords.y - 2));
            }
            if (cords.x <= 7 && Piece.BLACK_PAWN.isSameColor(pieces[cords.x][cords.y - 2])) {
                pawnMoves.add(new Point(cords.x, cords.y - 2));
            }
            if (cords.y == 7 && pieces[cords.x - 1][4] == null && pieces[cords.x - 1][5] == null) {
                pawnMoves.add(new Point(cords.x - 1, 6 - 1));
                pawnMoves.add(new Point(cords.x - 1, 5 - 1));
            } else {
                if (pieces[cords.x - 1][cords.y - 2] == null) {
                    pawnMoves.add(new Point(cords.x - 1, cords.y - 2));
                }
            }
        }

        isCheck();
        if (resolveCheck) {
            return checkForPossibleMoves(new ArrayList<>(pawnMoves), pieces, cords, pieceType);
        }
        return pawnMoves;
    }

    public Set<Point> knightMoves(Piece pieceType, Point cords, Piece[][] pieces, boolean resolveCheck) {
        Set<Point> knightMoves = new HashSet<>();
        int[][] moves = {{1, 2}, {2, 1}, {-1, 2}, {-2, 1}, {1, -2}, {2, -1}, {-1, -2}, {-2, -1}};

        for (int[] move : moves) {
            int x = cords.x + move[0];
            int y = cords.y + move[1];

            if (x > 0 && x <= 8 && y > 0 && y <= 8) {
                Piece targetPiece = pieces[x - 1][y - 1];
                if (!pieceType.isSameColor(targetPiece)) {
                    knightMoves.add(new Point(x - 1, y - 1));
                }
            }
        }
        isCheck();
        if (resolveCheck) {
            return checkForPossibleMoves(new ArrayList<>(knightMoves), pieces, cords, pieceType);
        }

        return knightMoves;
    }

    public Set<Point> bishopMoves(Piece pieceType, Point cords, Piece[][] pieces, boolean resolveCheck) {
        Set<Point> bishopMoves = new HashSet<>();
        int[][] directions = {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

        for (int[] dir : directions) {
            int x = cords.x;
            int y = cords.y;
            while (true) {
                x += dir[0];
                y += dir[1];
                if (x <= 0 || x > 8 || y <= 0 || y > 8) break;

                Piece targetPiece = pieces[x - 1][y - 1];
                if (targetPiece != null) {
                    if (!pieceType.isSameColor(targetPiece)) {
                        bishopMoves.add(new Point(x - 1, y - 1));
                    }
                    break;
                }
                bishopMoves.add(new Point(x - 1, y - 1));
            }
        }
        isCheck();
        if (resolveCheck) {
            return checkForPossibleMoves(new ArrayList<>(bishopMoves), pieces, cords, pieceType);
        }

        return bishopMoves;
    }

    public Set<Point> rookMoves(Piece pieceType, Point cords, Piece[][] pieces, boolean resolveCheck) {
        Set<Point> rookMoves = new HashSet<>();
        int[][] directions = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}};

        for (int[] dir : directions) {
            int x = cords.x;
            int y = cords.y;
            while (true) {
                x += dir[0];
                y += dir[1];
                if (x <= 0 || x > 8 || y <= 0 || y > 8) break;

                Piece targetPiece = pieces[x - 1][y - 1];
                if (targetPiece != null) {
                    if (!pieceType.isSameColor(targetPiece)) {
                        rookMoves.add(new Point(x - 1, y - 1));
                    }
                    break;
                }
                rookMoves.add(new Point(x - 1, y - 1));
            }
        }
        isCheck();
        if (resolveCheck) {
            return checkForPossibleMoves(new ArrayList<>(rookMoves), pieces, cords, pieceType);
        }
        return rookMoves;
    }

    private Set<Point> queenMoves(Piece pieceType, Point cords, Piece[][] pieces, boolean resolveCheck) {
        Set<Point> queenMoves = new HashSet<>();

        queenMoves.addAll(bishopMoves(pieceType, cords, pieces, false));
        queenMoves.addAll(rookMoves(pieceType, cords, pieces, false));

        isCheck();
        if (resolveCheck) {
            return checkForPossibleMoves(new ArrayList<>(queenMoves), pieces, cords, pieceType);
        }

        return queenMoves;
    }

    public Set<Point> kingMove(Piece pieceType, Point cords, Piece[][] pieces, List<String> subsequence, boolean checkCastle, boolean resolveCheck) {

        Set<Point> kingMoves = new HashSet<>();
        if (checkCastle) {
            kingMoves.addAll(castle(pieceType, cords, pieces, subsequence));
        }

        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {

                if (dx == 0 && dy == 0) {
                    continue;
                }

                int x = cords.x + dx;
                int y = cords.y + dy;

                if (x > 0 && x <= 8 && y > 0 && y <= 8) {
                    Piece targetPiece = pieces[x - 1][y - 1];
                    if (!pieceType.isSameColor(targetPiece)) {
                        kingMoves.add(new Point(x - 1, y - 1));
                    }
                }
            }
        }

        isCheck();
        if (resolveCheck) {
            return checkForPossibleMoves(new ArrayList<>(kingMoves), pieces, cords, pieceType);
        }

        return kingMoves;
    }

    private List<Point> castle(Piece pieceType, Point cords, Piece[][] pieces, List<String> subsequence) {
        StringBuilder whiteMoves = new StringBuilder();
        StringBuilder blackMoves = new StringBuilder();
        List<Point> castleMoves = new ArrayList<>();

        if (pieceType == Piece.WHITE_KING) {
            for (int i = 0; i < subsequence.size(); i += 2) {
                String string = subsequence.get(i);
                whiteMoves.append(string);
            }

            boolean canShortCastleIfWhite = !whiteMoves.toString().contains("K") && !whiteMoves.toString().contains("Rh") && !whiteMoves.toString().contains("Rxh");
            boolean canLongCastleIfWhite = !whiteMoves.toString().contains("K") && !whiteMoves.toString().contains("Ra") && !whiteMoves.toString().contains("Rxa");

            if (canLongCastleIfWhite && canLongCastle(pieces, Piece.WHITE_KING)) {
                castleMoves.add(new Point(2, cords.y - 1));
            }
            if (canShortCastleIfWhite && canShortCastle(pieces, Piece.WHITE_KING)) {
                castleMoves.add(new Point(6, cords.y - 1));
            }
        } else {
            for (int i = 1; i < subsequence.size(); i += 2) {
                String string = subsequence.get(i);
                blackMoves.append(string);
            }

            boolean canShortCastleIfBlack = !blackMoves.toString().contains("K") && !blackMoves.toString().contains("Rh") && !blackMoves.toString().contains("Rxh");
            boolean canLongCastleIfBlack = !blackMoves.toString().contains("K") && !blackMoves.toString().contains("Ra") && !blackMoves.toString().contains("Rxa");

            if (canLongCastleIfBlack && canLongCastle(pieces, Piece.BLACK_KING)) {
                castleMoves.add(new Point(2, cords.y - 1));
            }
            if (canShortCastleIfBlack && canShortCastle(pieces, Piece.BLACK_KING)) {
                castleMoves.add(new Point(6, cords.y - 1));
            }
        }
        return castleMoves;
    }

    private boolean canShortCastle(Piece[][] pieces, Piece pieceType) {
        List<Point> possibleWhiteMoves = new ArrayList<>();
        List<Point> possibleBlackMoves = new ArrayList<>();

        for (int x = 0; x < pieces.length; x++) {
            for (int y = 0; y < pieces[x].length; y++) {
                if (pieces[x][y] != null) {
                    if (pieces[x][y].isSameColor(Piece.WHITE_PAWN)) {
                        possibleWhiteMoves.addAll(getMoves(pieces[x][y], new Point(x + 1, y + 1), pieces, subsequence, false, false));
                    } else {
                        possibleBlackMoves.addAll(getMoves(pieces[x][y], new Point(x + 1, y + 1), pieces, subsequence, false, false));
                    }
                }
            }
        }

        boolean pathClear;
        boolean notAttacked;
        if (pieceType == Piece.WHITE_KING) {
            pathClear = pieces[5][7] == null && pieces[6][7] == null;
            notAttacked = !possibleBlackMoves.contains(new Point(4, 7)) &&
                    !possibleBlackMoves.contains(new Point(5, 7)) &&
                    !possibleBlackMoves.contains(new Point(6, 7));
        } else {
            pathClear = pieces[5][0] == null && pieces[6][0] == null;
            notAttacked = !possibleWhiteMoves.contains(new Point(4, 0)) &&
                    !possibleWhiteMoves.contains(new Point(5, 0)) &&
                    !possibleWhiteMoves.contains(new Point(6, 0));
        }
        return pathClear && notAttacked;
    }

    private boolean canLongCastle(Piece[][] pieces, Piece pieceType) {
        List<Point> possibleWhiteMoves = new ArrayList<>();
        List<Point> possibleBlackMoves = new ArrayList<>();

        for (int x = 0; x < pieces.length; x++) {
            for (int y = 0; y < pieces[x].length; y++) {
                if (pieces[x][y] != null) {
                    if (pieces[x][y].isSameColor(Piece.WHITE_PAWN)) {
                        possibleWhiteMoves.addAll(getMoves(pieces[x][y], new Point(x + 1, y + 1), pieces, subsequence, false, false));
                    } else {
                        possibleBlackMoves.addAll(getMoves(pieces[x][y], new Point(x + 1, y + 1), pieces, subsequence, false, false));
                    }
                }
            }
        }

        boolean pathClear;
        boolean notAttacked;
        if (pieceType == Piece.WHITE_KING) {
            pathClear = pieces[3][7] == null && pieces[2][7] == null && pieces[1][7] == null;
            notAttacked = !possibleBlackMoves.contains(new Point(4, 7)) &&
                    !possibleBlackMoves.contains(new Point(3, 7)) &&
                    !possibleBlackMoves.contains(new Point(2, 7));
        } else {
            pathClear = pieces[3][0] == null && pieces[2][0] == null && pieces[1][0] == null;
            notAttacked = !possibleWhiteMoves.contains(new Point(4, 0)) &&
                    !possibleWhiteMoves.contains(new Point(3, 0)) &&
                    !possibleWhiteMoves.contains(new Point(2, 0));
        }
        return pathClear && notAttacked;
    }

    private Set<Point> checkForPossibleMoves(List<Point> moves, Piece[][] pieces, Point cords, Piece pieceType) {
        Piece[][] copy = new Piece[8][];
        List<Point> possibleMoves = new ArrayList<>();

        for (Point point : moves) {
            Set<Point> possibleMovesForOppositeSide = new HashSet<>();
            Point kingsLocation = new Point();

            for (int j = 0; j < pieces.length; j++) {
                copy[j] = pieces[j].clone();
            }

            Piece piece = copy[cords.x - 1][cords.y - 1];
            copy[cords.x - 1][cords.y - 1] = null;

            if ((piece == Piece.WHITE_PAWN || piece == Piece.BLACK_PAWN)
                    && (cords.x - 1) != point.x && copy[point.x][point.y] == null) {
                copy[point.x][cords.y - 1] = null;
            }

            copy[point.x][point.y] = piece;

            for (int x = 0; x < copy.length; x++) {
                for (int y = 0; y < copy[x].length; y++) {
                    if (copy[x][y] != null) {
                        if (!copy[x][y].isSameColor(pieceType)) {
                            possibleMovesForOppositeSide.addAll(getMoves(copy[x][y], new Point(x + 1, y + 1), copy, subsequence, false, false));
                        }
                        if (copy[x][y].isSameColor(pieceType) && (copy[x][y] == Piece.WHITE_KING || copy[x][y] == Piece.BLACK_KING)) {
                            kingsLocation = new Point(x, y);
                        }
                    }
                }
            }

            if (!possibleMovesForOppositeSide.contains(kingsLocation)) {
                possibleMoves.add(point);
            }
        }

        return new HashSet<>(possibleMoves);
    }

    private void isCheck() {
        if (subsequence.isEmpty()) {
            isCheck = false;
            return;
        }
        isCheck = subsequence.getLast().contains("+");
    }

    private Set<Point> enPassant(Point cords, Piece[][] pieces, Piece pieceType) {
        Set<Point> passantMoves = new HashSet<>();
        if (subsequence.isEmpty()) {
            return passantMoves;
        }
        String lastMove = subsequence.getLast().replace("+", "");

        if (pieceType == Piece.WHITE_PAWN && cords.y == 4) {
            if (cords.x - 1 >= 1) {
                if (pieces[cords.x - 2][cords.y - 1] == Piece.BLACK_PAWN
                        && lastMove.equals(cordsToString(cords.x - 1) + "5")) {
                    passantMoves.add(new Point(cords.x - 2, cords.y - 2));
                }
            }
            if (cords.x + 1 <= 8) {
                if (pieces[cords.x][cords.y - 1] == Piece.BLACK_PAWN
                        && lastMove.equals(cordsToString(cords.x + 1) + "5")) {
                    passantMoves.add(new Point(cords.x, cords.y - 2));
                }
            }
        }

        if (pieceType == Piece.BLACK_PAWN && cords.y == 5) {
            if (cords.x - 1 >= 1) {
                if (pieces[cords.x - 2][cords.y - 1] == Piece.WHITE_PAWN
                        && lastMove.equals(cordsToString(cords.x - 1) + "4")) {
                    passantMoves.add(new Point(cords.x - 2, cords.y));
                }
            }
            if (cords.x + 1 <= 8) {
                if (pieces[cords.x][cords.y - 1] == Piece.WHITE_PAWN
                        && lastMove.equals(cordsToString(cords.x + 1) + "4")) {
                    passantMoves.add(new Point(cords.x, cords.y));
                }
            }
        }

        return passantMoves;
    }

    private String cordsToString(int x) {
        String[] letters = {"", "a", "b", "c", "d", "e", "f", "g", "h"};

        return letters[x];
    }
}