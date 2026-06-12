package com.company;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.Area;
import java.awt.geom.Line2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

public class Controller {
    private static final int BOARD_SIZE = 799;
    private static final int BUTTON_DISPLACEMENT = 100;
    private static final int EVALUATION_BAR = 100;
    private static final int CELL_AMOUNT = 8;
    private static final int SQUARE_SIZE = BOARD_SIZE / CELL_AMOUNT;
    private static final int SCREEN_WIDTH = BOARD_SIZE + EVALUATION_BAR;
    private static final int SCREEN_HEIGHT = BOARD_SIZE + BUTTON_DISPLACEMENT;
    private static final Color WHITE = new Color(0xA2B5E1);
    private static final Color BLACK = new Color(0xFF264E57, true);

    private View view;
    private Graphics2D graphics;
    private Point mouseCords;
    private Point startMouseCords;
    private Point moveTo;
    private List<String> allPositions = new ArrayList<>();
    private final Set<Line> lineList = new HashSet<>();
    private final List<Point> legalMoves = new ArrayList<>();
    private final Piece[][] pieces = new Piece[CELL_AMOUNT][CELL_AMOUNT];
    private final Map<Piece, BufferedImage> cachedImages = new HashMap<>();
    private final Movement movement = new Movement();
    private boolean isSelected = false;
    private final List<String> subsequence = new ArrayList<>();
    private PieceColor currentColor = PieceColor.WHITE;
    private StockfishEngine stockfish;
    private int fullMoveNumber = 1;
    private boolean isPromoting = false;
    private int promoX1, promoY1, promoX2, promoY2;

    public void start() {
        view.create(SCREEN_WIDTH, SCREEN_HEIGHT);
        fillPieces();
        arrayToString(pieces);
        cacheImages();
        initStockfish();
        requestStockfishEval();
        render();
    }

    private void initStockfish() {
        // 1. Если явно задан путь через -Dstockfish.path=... — используем его
        // 2. Иначе пробуем stockfish.exe рядом с проектом
        // 3. Иначе ищем "stockfish" в PATH
        String path;
        if (System.getProperty("stockfish.path") != null) {
            path = System.getProperty("stockfish.path");
        } else {
            // Путь к exe рядом с рабочей директорией запуска
            java.io.File exeLocal = new java.io.File("stockfish.exe");
            java.io.File exeDesktop = new java.io.File(
                System.getProperty("user.home") + "/OneDrive/Desktop/chess/stockfish.exe");
            if (exeLocal.exists()) {
                path = exeLocal.getAbsolutePath();
            } else if (exeDesktop.exists()) {
                path = exeDesktop.getAbsolutePath();
            } else {
                path = "stockfish"; // надеемся что есть в PATH
            }
        }
        System.out.println("[Stockfish] Путь к движку: " + path);
        stockfish = new StockfishEngine(path, 12, BOARD_SIZE);
        if (!stockfish.start()) {
            System.err.println("[Stockfish] Не удалось запустить движок.");
            System.err.println("[Stockfish] Укажите путь через -Dstockfish.path=<путь к stockfish.exe>");
            stockfish = null;
        } else {
            // Завершить движок при выходе из приложения
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                if (stockfish != null) stockfish.shutdown();
            }));
        }
    }

    private void render() {
        BufferedImage bufferedImage = new BufferedImage(SCREEN_WIDTH, SCREEN_HEIGHT, BufferedImage.TYPE_INT_RGB);
        graphics = bufferedImage.createGraphics();
        graphics.drawImage(createBoard(), EVALUATION_BAR, 0, null);
        placePieces();
        drawCords();
        if (startMouseCords != null && mouseCords != null) {
            drawArrow(startMouseCords, mouseCords);
        }
        for (Line line : lineList) {
            drawArrow(line.getStartPoint(), line.getEndPoint());
        }
        for (Point move : legalMoves) {
            drawLegalMove(move);
        }
        drawEvaluation();
        view.setImage(bufferedImage);
    }

    private BufferedImage createBoard() {
        BufferedImage boardImage = new BufferedImage(BOARD_SIZE, BOARD_SIZE, BufferedImage.TYPE_INT_RGB);
        Graphics2D boardGraphics = boardImage.createGraphics();

        for (int x = 0; x < CELL_AMOUNT; x++) {
            int startX = (x * BOARD_SIZE) / CELL_AMOUNT;
            int endX = ((x + 1) * BOARD_SIZE) / CELL_AMOUNT;
            int width = endX - startX;

            for (int y = 0; y < CELL_AMOUNT; y++) {
                int startY = (y * BOARD_SIZE) / CELL_AMOUNT;
                int endY = ((y + 1) * BOARD_SIZE) / CELL_AMOUNT;
                int height = endY - startY;

                boardGraphics.setColor((x + y) % 2 == 0 ? WHITE : BLACK);
                boardGraphics.fillRect(startX, startY, width, height);
            }
        }

        return boardImage;
    }

    private void fillPieces() {
        // ---- Black pieces on the top (rows 0 and 1) ----
        // Back rank
        pieces[0][0] = Piece.BLACK_ROOK;
        pieces[1][0] = Piece.BLACK_KNIGHT;
        pieces[2][0] = Piece.BLACK_BISHOP;
        pieces[3][0] = Piece.BLACK_QUEEN;
        pieces[4][0] = Piece.BLACK_KING;
        pieces[5][0] = Piece.BLACK_BISHOP;
        pieces[6][0] = Piece.BLACK_KNIGHT;
        pieces[7][0] = Piece.BLACK_ROOK;
        // Pawns
        for (int col = 0; col < CELL_AMOUNT; col++) {
            pieces[col][1] = Piece.BLACK_PAWN;
        }

        // ---- White pieces on the bottom (rows 6 and 7) ----
        // Back rank
        pieces[0][7] = Piece.WHITE_ROOK;
        pieces[1][7] = Piece.WHITE_KNIGHT;
        pieces[2][7] = Piece.WHITE_BISHOP;
        pieces[3][7] = Piece.WHITE_QUEEN; // queen on d8 (column 3)
        pieces[4][7] = Piece.WHITE_KING; // king on e8 (column 4)
        pieces[5][7] = Piece.WHITE_BISHOP;
        pieces[6][7] = Piece.WHITE_KNIGHT;
        pieces[7][7] = Piece.WHITE_ROOK;
        // Pawns
        for (int col = 0; col < CELL_AMOUNT; col++) {
            pieces[col][6] = Piece.WHITE_PAWN;
        }
    }

    private void placePieces() {
        for (int i = 0; i < pieces.length; i++) {
            for (int j = 0; j < pieces[i].length; j++) {
                if (pieces[i][j] != null) {
                    graphics.drawImage(cachedImages.get(pieces[i][j]), i * SQUARE_SIZE + EVALUATION_BAR,
                            j * SQUARE_SIZE, null);
                }
            }
        }
    }

    private String cordsToString(int x) {
        String[] letters = {"", "a", "b", "c", "d", "e", "f", "g", "h"};

        return letters[x];
    }

    private BufferedImage loadImage(Piece piece) {
        try {
            return ImageIO.read(new File("." + piece.getImagePath()));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private BufferedImage scaleImage(BufferedImage image) {
        Image scaledInstance = image.getScaledInstance(SQUARE_SIZE, SQUARE_SIZE, Image.SCALE_SMOOTH);
        BufferedImage bufferedImage = new BufferedImage(SQUARE_SIZE, SQUARE_SIZE, BufferedImage.TYPE_INT_ARGB);
        bufferedImage.getGraphics().drawImage(scaledInstance, 0, 0, null);
        return bufferedImage;
    }

    private void cacheImages() {
        Piece[] values = Piece.values();
        for (Piece value : values) {
            cachedImages.put(value, scaleImage(loadImage(value)));
        }
    }

    private void drawLegalMoves(Piece pieceType, Point cords) {
        legalMoves.clear();
        legalMoves.addAll(movement.getMoves(pieceType, cords, pieces, subsequence));
    }

    private void drawLegalMove(Point cords) {
        graphics.setColor(new Color(136, 96, 34, 80));
        int radius = SQUARE_SIZE / 4;
        graphics.fillOval(
                cords.x * SQUARE_SIZE + EVALUATION_BAR + (SQUARE_SIZE / 2 - radius),
                cords.y * SQUARE_SIZE + (SQUARE_SIZE / 2 - radius),
                radius * 2,
                radius * 2);
    }

    public void handleMouseClick(int mouseX, int mouseY, int mouseCode) {
        if (mouseX - EVALUATION_BAR <= 0 || mouseY + BUTTON_DISPLACEMENT >= SCREEN_HEIGHT) {
            return;
        }
        int x = (mouseX - EVALUATION_BAR) * CELL_AMOUNT / BOARD_SIZE;
        int y = mouseY * CELL_AMOUNT / BOARD_SIZE;
        if (mouseCode == 3 || mouseCode == 2) {
            startMouseCords = new Point(x, y);
            mouseCords = startMouseCords;
        } else {
            if (isSelected) {
                move(moveTo.x, moveTo.y, x, y);
                legalMoves.clear();
                isSelected = false;
                render();
            } else if (pieces[x][y] != null && pieces[x][y].isCurrentColor(currentColor)) {
                moveTo = new Point(x, y);
                drawLegalMoves(pieces[x][y], new Point(x + 1, y + 1));
                lineList.clear();
                isSelected = true;
                render();
            }
            lineList.clear();
            render();
        }
    }

    private void changeCurrentColor() {
        currentColor = currentColor == PieceColor.BLACK ? PieceColor.WHITE : PieceColor.BLACK;
    }

    public void handleMouseReleased(int mouseX, int mouseY, int mouseCode) {
        if (mouseCode == 3 || mouseCode == 2) {
            if (startMouseCords != null && mouseCords != null) {
                Line line = new Line(startMouseCords, mouseCords);
                if (!lineList.add(line)) {
                    lineList.remove(line);
                }
            }
            startMouseCords = null;
            mouseCords = null;
            render();
        }
    }

    public void handleMouseDrag(int mouseX, int mouseY, int mouseCode) {
        mouseCords = new Point(
                (mouseX - EVALUATION_BAR) / SQUARE_SIZE,
                mouseY / SQUARE_SIZE);
        render();
    }

    private void move(int x1, int y1, int x2, int y2) {
        int captured = 0;
        String x = "";
        String check = "";


        if (legalMoves.contains(new Point(x2, y2))) {
            boolean isPawnPromotion = (pieces[x1][y1] == Piece.WHITE_PAWN && y2 == 0)
                    || (pieces[x1][y1] == Piece.BLACK_PAWN && y2 == 7);

            if (isPawnPromotion) {
                isPromoting = true;
                promoX1 = x1;
                promoY1 = y1;
                promoX2 = x2;
                promoY2 = y2;
                legalMoves.clear();
                isSelected = false;
                render();
                return;
            }

            changeCurrentColor();
            if (castle(x1, x2, y1, y2)) {
                return;
            }

            boolean isEnPassant = (pieces[x1][y1] == Piece.WHITE_PAWN || pieces[x1][y1] == Piece.BLACK_PAWN)
                    && x1 != x2 && pieces[x2][y2] == null;

            if (pieces[x2][y2] != null) {
                if (pieces[x1][y1] == Piece.BLACK_PAWN || pieces[x1][y1] == Piece.WHITE_PAWN) {
                    captured = x1 + 1;
                }
                x = "x";
            }

            if (isEnPassant) {
                captured = x1 + 1;
                x = "x";
                pieces[x2][y1] = null;
            }

            Piece piece = pieces[x1][y1];
            pieces[x1][y1] = null;
            pieces[x2][y2] = piece;

            if (isCheck()) {
                check = "+";
            }

            subsequence.add(cordsToString(captured) + pieces[x2][y2].getLetter() + x + cordsToString(x2 + 1) + (8 - y2) + check);
            arrayToString(pieces);

            // Обновить номер хода (увеличивается после хода чёрных)
            if (currentColor == PieceColor.WHITE) {
                fullMoveNumber++;
            }

            // Отправить позицию в Stockfish для оценки
            requestStockfishEval();

            if (win()) {
                System.out.println(currentColor.getOppositeColor() + " WON");
            }
            if (freeMoveDraw()) {
                System.out.println("draw");
            }
            render();
        }
    }

    private boolean freeMoveDraw() {
        Map<String, Long> collect = allPositions.stream().collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
        return collect.values().stream().anyMatch(l -> l == 3);
    }

    private boolean win() {
        Piece piece = currentColor == PieceColor.WHITE ? Piece.WHITE_KING : Piece.BLACK_KING;
        Set<Point> legalMovesIfCheck = new HashSet<>();


        if (isCheck()) {
            for (int x = 0; x < pieces.length; x++) {
                for (int y = 0; y < pieces[x].length; y++) {
                    if (pieces[x][y] != null && pieces[x][y].isSameColor(piece)) {
                        legalMovesIfCheck.addAll(movement.getMoves(pieces[x][y], new Point(x + 1, y + 1), pieces, subsequence));
                    }
                }
            }
        } else {
            return false;
        }
        return legalMovesIfCheck.isEmpty();
    }

    private boolean isCheck() {
        Set<Point> moves = new HashSet<>();
        Point kingsLocation = new Point();

        for (int x = 0; x < pieces.length; x++) {
            for (int y = 0; y < pieces[x].length; y++) {
                if (pieces[x][y] != null) {
                    if (!pieces[x][y].isCurrentColor(currentColor)) {
                        moves.addAll(movement.getMoves(pieces[x][y], new Point(x + 1, y + 1), pieces, subsequence));
                    }
                    if (pieces[x][y].isCurrentColor(currentColor) && (pieces[x][y] == Piece.WHITE_KING || pieces[x][y] == Piece.BLACK_KING)) {
                        kingsLocation = new Point(x, y);
                    }
                }
            }
        }
        return moves.contains(kingsLocation);
    }

    private void drawCords() {
        for (int i = 0; i <= CELL_AMOUNT; i++) {
            if (i % 2 != 0) {
                graphics.setColor(BLACK);
            } else {
                graphics.setColor(WHITE);
            }
            graphics.drawString(String.valueOf(8 - i + 1), SQUARE_SIZE/20+ EVALUATION_BAR, SQUARE_SIZE * i - SQUARE_SIZE/3);
        }
        for (int i = 0; i <= CELL_AMOUNT; i++) {
            if (i % 2 == 0) {
                graphics.setColor(BLACK);
            } else {
                graphics.setColor(WHITE);
            }
            graphics.drawString(cordsToString(i), SQUARE_SIZE * (i-1) + SQUARE_SIZE - SQUARE_SIZE/8 + EVALUATION_BAR, -SQUARE_SIZE/20 + CELL_AMOUNT * SQUARE_SIZE);
        }
    }

    private boolean castle(int x1, int x2, int y1, int y2) {
        if (pieces[x1][y1] == Piece.WHITE_KING && x2 == 6 && y2 == 7 && x1 == 4 && y1 == 7) {
            pieces[4][7] = null;
            pieces[7][7] = null;
            pieces[5][7] = Piece.WHITE_ROOK;
            pieces[6][7] = Piece.WHITE_KING;
            subsequence.add("0-0");
            if (currentColor == PieceColor.WHITE) fullMoveNumber++;
            requestStockfishEval();
            return true;
        }
        if (pieces[x1][y1] == Piece.WHITE_KING && x2 == 2 && y2 == 7 && x1 == 4 && y1 == 7) {
            pieces[4][7] = null;
            pieces[0][7] = null;
            pieces[3][7] = Piece.WHITE_ROOK;
            pieces[2][7] = Piece.WHITE_KING;
            subsequence.add("0-0-0");
            if (currentColor == PieceColor.WHITE) fullMoveNumber++;
            requestStockfishEval();
            return true;
        }
        if (pieces[x1][y1] == Piece.BLACK_KING && x2 == 6 && y2 == 0 && x1 == 4 && y1 == 0) {
            pieces[4][0] = null;
            pieces[7][0] = null;
            pieces[5][0] = Piece.BLACK_ROOK;
            pieces[6][0] = Piece.BLACK_KING;
            subsequence.add("0-0");
            if (currentColor == PieceColor.WHITE) fullMoveNumber++;
            requestStockfishEval();
            return true;
        }
        if (pieces[x1][y1] == Piece.BLACK_KING && x2 == 2 && y2 == 0 && x1 == 4 && y1 == 0) {
            pieces[4][0] = null;
            pieces[0][0] = null;
            pieces[3][0] = Piece.BLACK_ROOK;
            pieces[2][0] = Piece.BLACK_KING;
            subsequence.add("0-0-0");
            if (currentColor == PieceColor.WHITE) fullMoveNumber++;
            requestStockfishEval();
            return true;
        }
        return false;
    }

    private void fillSquare(Point cords) {
        graphics.setColor(new Color(231, 82, 82, 120));
        graphics.fillOval(cords.x * SQUARE_SIZE + EVALUATION_BAR, cords.y * SQUARE_SIZE, SQUARE_SIZE, SQUARE_SIZE);
    }

    private void drawArrow(Point startPoint, Point endPoint) {
        if (startPoint.x >= CELL_AMOUNT ||
                startPoint.y >= CELL_AMOUNT ||
                startPoint.x < 0 ||
                startPoint.y < 0 ||
                endPoint.x >= CELL_AMOUNT ||
                endPoint.y >= CELL_AMOUNT ||
                endPoint.x < 0 ||
                endPoint.y < 0) {
            return;
        } else if (startPoint.x == endPoint.x && startPoint.y == endPoint.y) {
            fillSquare(startPoint);
            return;
        }
        int shift = BOARD_SIZE / CELL_AMOUNT / 2;

        int x1 = startPoint.x * BOARD_SIZE / CELL_AMOUNT + EVALUATION_BAR + shift;
        int y1 = startPoint.y * BOARD_SIZE / CELL_AMOUNT + shift;
        int x2 = endPoint.x * BOARD_SIZE / CELL_AMOUNT + EVALUATION_BAR + shift;
        int y2 = endPoint.y * BOARD_SIZE / CELL_AMOUNT + shift;

        Color yellow = new Color(255, 211, 0, 128);

        Graphics2D g2 = graphics;

        Area arrowArea = new Area();

        Shape lineShape = new BasicStroke(
                5,
                BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND).createStrokedShape(new Line2D.Double(x1, y1, x2, y2));

        arrowArea.add(new Area(lineShape));

        double angle = Math.atan2(y2 - y1, x2 - x1);

        Polygon triangle = createTriangle(endPoint, angle);
        arrowArea.add(new Area(triangle));

        Composite oldComposite = g2.getComposite();

        g2.setComposite(AlphaComposite.SrcOver);
        g2.setColor(yellow);
        g2.fill(arrowArea);

        g2.setComposite(oldComposite);
    }

    private void arrayToString(Piece[][] pieces) {
        StringBuilder string = new StringBuilder();

        for (Piece[] piece : pieces) {
            for (Piece value : piece) {
                if (value == null) {
                    string.append(" ");
                } else {
                    string.append(value);
                }
            }
        }

        allPositions.add(string.toString());
    }

    private Polygon createTriangle(Point cords, double angle) {
        int centerX = (int) ((cords.x + 0.5) * SQUARE_SIZE + EVALUATION_BAR);
        int centerY = (int) ((cords.y + 0.5) * SQUARE_SIZE);

        int radius = SQUARE_SIZE / 5;

        int[] xPoints = new int[3];
        int[] yPoints = new int[3];

        for (int i = 0; i < 3; i++) {
            double currentAngle = angle + Math.toRadians(i * 120);

            xPoints[i] = (int) (Math.cos(currentAngle) * radius + centerX);
            yPoints[i] = (int) (Math.sin(currentAngle) * radius + centerY);
        }

        return new Polygon(xPoints, yPoints, 3);
    }

    public void setView(View view) {
        this.view = view;
    }

    private void drawEvaluation() {
        int blackHeight = BOARD_SIZE / 2;
        int whiteHeight = BOARD_SIZE / 2;
        if (stockfish != null) {
            blackHeight = stockfish.getBlackWidth();
            whiteHeight = stockfish.getWhiteWidth();
        }
        System.out.println(blackHeight);
        
        graphics.setColor(new Color(25, 43, 68));
        graphics.fillRect(0, 0, EVALUATION_BAR, blackHeight);
        graphics.setColor(new Color(201, 215, 229));
        graphics.fillRect(0, blackHeight, EVALUATION_BAR, whiteHeight);

        graphics.setFont(new Font("Arial", Font.BOLD, 15));
        String evalStr = (stockfish != null) ? stockfish.getEvalString() : "0.00";
        FontMetrics fm = graphics.getFontMetrics();
        int textWidth = fm.stringWidth(evalStr);
        int textX = (EVALUATION_BAR - textWidth) / 2;

        boolean isBlackAdvantage = evalStr.startsWith("-");
        int textY;
        if (isBlackAdvantage) {
            graphics.setColor(new Color(201, 215, 229));
            textY = 35;
        } else {
            graphics.setColor(new Color(25, 43, 68));
            textY = BOARD_SIZE - 20;
        }
        graphics.drawString(evalStr, textX, textY);
    }

    private void requestStockfishEval() {
        if (stockfish == null) return;
        String fen = StockfishEngine.boardToFen(pieces, currentColor, subsequence, fullMoveNumber);
        System.out.println("[FEN] " + fen);
        stockfish.evaluatePositionAsync(fen, () -> javax.swing.SwingUtilities.invokeLater(this::render));
    }

    public Graphics2D getGraphics() {
        return graphics;
    }

    public boolean isGameEnded() {
        return win() || freeMoveDraw();
    }

    public String getGameResultText() {
        if (win()) {
            return currentColor.getOppositeColor() == PieceColor.WHITE ? "БЕЛЫЕ ПОБЕДИЛИ!" : "ЧЕРНЫЕ ПОБЕДИЛИ!";
        }
        if (freeMoveDraw()) {
            return "НИЧЬЯ!";
        }
        return "";
    }

    public void resetGame() {
        if (view != null) {
            view.clearHistory();
        }
        for (int i = 0; i < CELL_AMOUNT; i++) {
            for (int j = 0; j < CELL_AMOUNT; j++) {
                pieces[i][j] = null;
            }
        }
        fillPieces();
        allPositions.clear();
        lineList.clear();
        legalMoves.clear();
        subsequence.clear();
        isSelected = false;
        currentColor = PieceColor.WHITE;
        fullMoveNumber = 1;
        moveTo = null;
        startMouseCords = null;
        mouseCords = null;
        arrayToString(pieces);
        requestStockfishEval();
        render();
    }

    public Piece[][] getPieces() {
        return pieces;
    }

    public PieceColor getCurrentColor() {
        return currentColor;
    }

    public List<String> getSubsequence() {
        return subsequence;
    }

    public int getFullMoveNumber() {
        return fullMoveNumber;
    }

    public void restoreState(Piece[][] sourcePieces, PieceColor color, List<String> sub, int moveNum) {
        for (int i = 0; i < CELL_AMOUNT; i++) {
            System.arraycopy(sourcePieces[i], 0, this.pieces[i], 0, CELL_AMOUNT);
        }
        this.currentColor = color;
        this.subsequence.clear();
        this.subsequence.addAll(sub);
        this.fullMoveNumber = moveNum;

        this.isSelected = false;
        this.legalMoves.clear();
        this.lineList.clear();
        this.startMouseCords = null;
        this.mouseCords = null;

        requestStockfishEval();
        render();
    }

    public boolean isPromoting() {
        return isPromoting;
    }

    public PieceColor getPromotionColor() {
        return (pieces[promoX1][promoY1] == Piece.WHITE_PAWN) ? PieceColor.WHITE : PieceColor.BLACK;
    }

    public BufferedImage getPieceImage(Piece piece) {
        return cachedImages.get(piece);
    }

    public void selectPromotion(Piece promotedPiece) {
        if (!isPromoting) return;

        changeCurrentColor();

        int captured = 0;
        String x = "";
        String check = "";

        if (pieces[promoX2][promoY2] != null) {
            captured = promoX1 + 1;
            x = "x";
        }

        Piece pawn = pieces[promoX1][promoY1];
        pieces[promoX1][promoY1] = null;
        pieces[promoX2][promoY2] = promotedPiece;

        if (isCheck()) {
            check = "+";
        }

        String promoLetter = promotedPiece.getLetter();
        String moveNotation = cordsToString(captured) + pawn.getLetter() + x + cordsToString(promoX2 + 1) + (8 - promoY2) + "=" + promoLetter + check;
        subsequence.add(moveNotation);

        System.out.println(subsequence);
        arrayToString(pieces);

        if (currentColor == PieceColor.WHITE) {
            fullMoveNumber++;
        }

        requestStockfishEval();

        if (win()) {
            System.out.println(currentColor.getOppositeColor() + " WON");
        }
        if (freeMoveDraw()) {
            System.out.println("draw");
        }

        isPromoting = false;
        render();
    }

    public int getBoardSize() {
        return BOARD_SIZE;
    }

    public int getButtonDisplacement() {
        return BUTTON_DISPLACEMENT;
    }

    public int getEvaluationBarWidth() {
        return EVALUATION_BAR;
    }
}
