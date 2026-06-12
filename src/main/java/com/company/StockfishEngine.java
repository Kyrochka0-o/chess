package com.company;

import java.io.*;
import java.util.concurrent.*;

/**
 * Wrapper around the Stockfish UCI engine process.
 * Sends positions and retrieves evaluations asynchronously.
 */
public class StockfishEngine {
    private Process process;
    private BufferedReader reader;
    private BufferedWriter writer;
    private final String enginePath;
    private final int searchDepth;
    private double evalPawns = 0;
    private int whiteWidth = 300;
    private int blackWidth = 300;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private volatile String lastEvaluation = "0.00 (равная позиция)";
    private volatile String evalString = "0.00";

    private int boardSize = 600;

    /**
     * @param enginePath absolute path to stockfish executable
     * @param searchDepth UCI search depth (10-15 is good for quick analysis)
     */
    public StockfishEngine(String enginePath, int searchDepth) {
        this(enginePath, searchDepth, 600);
    }

    public StockfishEngine(String enginePath, int searchDepth, int boardSize) {
        this.enginePath = enginePath;
        this.searchDepth = searchDepth;
        this.boardSize = boardSize;
        this.whiteWidth = boardSize / 2;
        this.blackWidth = boardSize / 2;
    }

    /**
     * Starts the Stockfish process and initialises UCI.
     */
    public boolean start() {
        try {
            ProcessBuilder pb = new ProcessBuilder(enginePath);
            pb.redirectErrorStream(true);
            process = pb.start();
            reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            writer = new BufferedWriter(new OutputStreamWriter(process.getOutputStream()));

            sendCommand("uci");
            waitForResponse("uciok");
            sendCommand("isready");
            waitForResponse("readyok");
            System.out.println("[Stockfish] Движок запущен успешно");
            return true;
        } catch (Exception e) {
            System.err.println("[Stockfish] Ошибка запуска: " + e.getMessage());
            System.err.println("[Stockfish] Путь: " + enginePath);
            return false;
        }
    }

    /**
     * Sends a FEN position to Stockfish and evaluates it asynchronously.
     * The result is printed to System.out and stored in lastEvaluation.
     */
    public void evaluatePositionAsync(String fen, Runnable onComplete) {
        executor.submit(() -> {
            try {
                String eval = evaluatePosition(fen);
                lastEvaluation = eval;
                System.out.println("[Stockfish] " + eval);
                if (onComplete != null) {
                    onComplete.run();
                }
            } catch (Exception e) {
                System.err.println("[Stockfish] Ошибка оценки: " + e.getMessage());
            }
        });
    }

    /**
     * Synchronously evaluates a FEN position.
     * @return human-readable evaluation string
     */
    private synchronized String evaluatePosition(String fen) throws IOException {
        sendCommand("position fen " + fen);
        sendCommand("go depth " + searchDepth);

        String line;
        int scoreCp = 0;
        int scoreMate = 0;
        boolean isMate = false;
        String bestMove = "";

        while ((line = reader.readLine()) != null) {
            if (line.startsWith("bestmove")) {
                String[] parts = line.split(" ");
                if (parts.length >= 2) {
                    bestMove = parts[1];
                }
                break;
            }
            // Parse the last "info depth ... score ..." line
            if (line.contains("score cp")) {
                int idx = line.indexOf("score cp") + 9;
                String rest = line.substring(idx).trim();
                String[] tokens = rest.split(" ");
                scoreCp = Integer.parseInt(tokens[0]);
                isMate = false;
            } else if (line.contains("score mate")) {
                int idx = line.indexOf("score mate") + 11;
                String rest = line.substring(idx).trim();
                String[] tokens = rest.split(" ");
                scoreMate = Integer.parseInt(tokens[0]);
                isMate = true;
            }
        }

        return formatEvaluation(scoreCp, scoreMate, isMate, bestMove, fen);
    }

    /**
     * Formats the engine score into a readable string.
     * Stockfish score is always from the perspective of the side to move.
     * We convert it to always be from White's perspective.
     */
    private String formatEvaluation(int scoreCp, int scoreMate, boolean isMate, String bestMove, String fen) {
        // Determine who is to move from the FEN
        boolean whiteToMove = fen.contains(" w ");

        if (isMate) {
            // Convert mate score to White's perspective
            int mateFromWhite = whiteToMove ? scoreMate : -scoreMate;
            if (mateFromWhite > 0) {
                whiteWidth = boardSize;
                blackWidth = 0;
                evalString = "M" + mateFromWhite;
                return String.format("♔ Белые ставят мат в %d ходов | Лучший ход: %s", mateFromWhite, bestMove);
            } else {
                whiteWidth = 0;
                blackWidth = boardSize;
                evalString = "-M" + Math.abs(mateFromWhite);
                return String.format("♚ Чёрные ставят мат в %d ходов | Лучший ход: %s", Math.abs(mateFromWhite), bestMove);
            }
        }

        // Convert centipawns to White's perspective
        int evalFromWhite = whiteToMove ? scoreCp : -scoreCp;
        evalPawns = evalFromWhite / 100.0;

        // Update evalString
        if (evalPawns >= 0) {
            evalString = String.format(java.util.Locale.US, "+%.2f", evalPawns);
        } else {
            evalString = String.format(java.util.Locale.US, "%.2f", evalPawns);
        }

        String bar = createEvalBar(evalPawns);
        String advantage;

        if (Math.abs(evalFromWhite) < 25) {
            advantage = "≈ Равная позиция";
        } else if (evalFromWhite > 0) {
            advantage = String.format("♔ Белые: +%.2f", evalPawns);
        } else {
            advantage = String.format("♚ Чёрные: %.2f", evalPawns);
        }

        return String.format("%s %s | Лучший ход: %s", bar, advantage, bestMove);
    }

    public double getEvalPawns () {
        return evalPawns;
    }

    public String getEvalString() {
        return evalString;
    }

    /**
     * Creates a simple text-based evaluation bar.
     */
    private String createEvalBar(double evalPawns) {
        int totalWidth = boardSize;
        // Clamp eval to [-5, 5] for bar display
        double clamped = Math.max(-5.0, Math.min(5.0, evalPawns));
        // Map [-5, 5] -> [0, totalWidth]
        whiteWidth = (int) ((clamped + 5.0) / 10.0 * totalWidth);
        whiteWidth = Math.max(0, Math.min(totalWidth, whiteWidth));
        blackWidth = totalWidth - whiteWidth;

        return "[" + "█".repeat(10) + "░".repeat(10) + "]";
    }

    public int getWhiteWidth() {
        return whiteWidth;
    }

    public int getBlackWidth() {
        return blackWidth;
    }

    public String getLastEvaluation() {
        return lastEvaluation;
    }

    private void sendCommand(String command) throws IOException {
        writer.write(command);
        writer.newLine();
        writer.flush();
    }

    private void waitForResponse(String expected) throws IOException {
        String line;
        while ((line = reader.readLine()) != null) {
            if (line.contains(expected)) {
                return;
            }
        }
    }

    /**
     * Shuts down the engine gracefully.
     */
    public void shutdown() {
        try {
            if (writer != null) {
                sendCommand("quit");
            }
            if (process != null) {
                process.waitFor(3, TimeUnit.SECONDS);
                process.destroyForcibly();
            }
            executor.shutdownNow();
            System.out.println("[Stockfish] Движок остановлен");
        } catch (Exception e) {
            System.err.println("[Stockfish] Ошибка остановки: " + e.getMessage());
        }
    }

    // =====================================================
    //  FEN generation from the board array
    // =====================================================

    /**
     * Generates a FEN string from the current board state.
     *
     * @param pieces       8x8 board array (pieces[col][row], row 0 = top of screen = rank 8)
     * @param currentColor the colour whose turn it is to move NEXT
     * @param subsequence  the move history list (used to determine castling rights & en passant)
     * @param moveNumber   full-move counter (increments after Black's move)
     * @return FEN string
     */
    public static String boardToFen(Piece[][] pieces, PieceColor currentColor,
                                     java.util.List<String> subsequence, int moveNumber) {
        StringBuilder fen = new StringBuilder();

        // 1. Piece placement (rank 8 down to rank 1)
        for (int row = 0; row < 8; row++) {
            int emptyCount = 0;
            for (int col = 0; col < 8; col++) {
                Piece p = pieces[col][row];
                if (p == null) {
                    emptyCount++;
                } else {
                    if (emptyCount > 0) {
                        fen.append(emptyCount);
                        emptyCount = 0;
                    }
                    fen.append(pieceToFenChar(p));
                }
            }
            if (emptyCount > 0) {
                fen.append(emptyCount);
            }
            if (row < 7) fen.append('/');
        }

        // 2. Active colour
        fen.append(currentColor == PieceColor.WHITE ? " w " : " b ");

        // 3. Castling availability
        String castling = buildCastlingRights(subsequence);
        fen.append(castling.isEmpty() ? "-" : castling);

        // 4. En passant target square
        fen.append(' ').append(getEnPassantSquare(subsequence, pieces));

        // 5. Half-move clock (simplified – always 0)
        fen.append(" 0");

        // 6. Full-move number
        fen.append(' ').append(Math.max(1, moveNumber));

        return fen.toString();
    }

    private static char pieceToFenChar(Piece p) {
        return switch (p) {
            case WHITE_KING   -> 'K';
            case WHITE_QUEEN  -> 'Q';
            case WHITE_ROOK   -> 'R';
            case WHITE_BISHOP -> 'B';
            case WHITE_KNIGHT -> 'N';
            case WHITE_PAWN   -> 'P';
            case BLACK_KING   -> 'k';
            case BLACK_QUEEN  -> 'q';
            case BLACK_ROOK   -> 'r';
            case BLACK_BISHOP -> 'b';
            case BLACK_KNIGHT -> 'n';
            case BLACK_PAWN   -> 'p';
        };
    }

    /**
     * Determines castling rights from the move history.
     */
    private static String buildCastlingRights(java.util.List<String> subsequence) {
        StringBuilder whiteMoves = new StringBuilder();
        StringBuilder blackMoves = new StringBuilder();

        for (int i = 0; i < subsequence.size(); i++) {
            if (i % 2 == 0) {
                whiteMoves.append(subsequence.get(i));
            } else {
                blackMoves.append(subsequence.get(i));
            }
        }

        String w = whiteMoves.toString();
        String b = blackMoves.toString();

        StringBuilder rights = new StringBuilder();
        // White king-side
        if (!w.contains("K") && !w.contains("Rh") && !w.contains("Rxh") && !w.contains("0-0")) {
            rights.append('K');
        }
        // White queen-side
        if (!w.contains("K") && !w.contains("Ra") && !w.contains("Rxa") && !w.contains("0-0-0")) {
            rights.append('Q');
        }
        // Black king-side
        if (!b.contains("K") && !b.contains("Rh") && !b.contains("Rxh") && !b.contains("0-0")) {
            rights.append('k');
        }
        // Black queen-side
        if (!b.contains("K") && !b.contains("Ra") && !b.contains("Rxa") && !b.contains("0-0-0")) {
            rights.append('q');
        }

        return rights.toString();
    }

    /**
     * Determines the en passant target square from the last move.
     */
    private static String getEnPassantSquare(java.util.List<String> subsequence, Piece[][] pieces) {
        if (subsequence.isEmpty()) return "-";
        String lastMove = subsequence.getLast().replace("+", "");

        // A pawn move is one that has no piece letter prefix and is 2 chars (like "e4", "d5")
        if (lastMove.length() == 2 && lastMove.charAt(0) >= 'a' && lastMove.charAt(0) <= 'h') {
            char file = lastMove.charAt(0);
            int rank = lastMove.charAt(1) - '0';

            // White pawn double push: rank 4, means en passant square is rank 3
            if (rank == 4) {
                int col = file - 'a';
                // Verify the pawn is actually on rank 4 (row index 4 in our array => row=4 means rank 4 -> 8-4=4)
                if (col >= 0 && col < 8 && pieces[col][4] == Piece.WHITE_PAWN) {
                    return "" + file + "3";
                }
            }
            // Black pawn double push: rank 5, means en passant square is rank 6
            if (rank == 5) {
                int col = file - 'a';
                if (col >= 0 && col < 8 && pieces[col][3] == Piece.BLACK_PAWN) {
                    return "" + file + "6";
                }
            }
        }

        return "-";
    }
}
