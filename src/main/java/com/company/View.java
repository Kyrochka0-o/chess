package com.company;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.awt.image.ConvolveOp;
import java.awt.image.Kernel;

public class View {
    private Controller controller;

    private JFrame frame;
    private JLabel imageLabel;

    // Game state history for traversal
    private static class BoardState {
        Piece[][] pieces;
        PieceColor currentColor;
        java.util.List<String> subsequence;
        int fullMoveNumber;

        BoardState(Piece[][] pieces, PieceColor currentColor, java.util.List<String> subsequence, int fullMoveNumber) {
            this.pieces = new Piece[8][8];
            for (int i = 0; i < 8; i++) {
                System.arraycopy(pieces[i], 0, this.pieces[i], 0, 8);
            }
            this.currentColor = currentColor;
            this.subsequence = new java.util.ArrayList<>(subsequence);
            this.fullMoveNumber = fullMoveNumber;
        }
    }

    private final java.util.List<BoardState> history = new java.util.ArrayList<>();
    private int historyIndex = -1;
    private boolean isNavigating = false;

    public void clearHistory() {
        history.clear();
        historyIndex = -1;
    }

    private void recordStateIfNeeded() {
        if (controller == null || isNavigating) return;

        // Do not record history when choosing promotion, since the board state is still in-progress
        if (controller.isPromoting()) return;

        Piece[][] currentPieces = controller.getPieces();
        PieceColor currentColor = controller.getCurrentColor();
        java.util.List<String> currentSub = controller.getSubsequence();
        int currentMoveNum = controller.getFullMoveNumber();

        // Check if current matches what we have at historyIndex
        if (historyIndex >= 0 && historyIndex < history.size()) {
            BoardState latest = history.get(historyIndex);
            if (isSameState(latest, currentPieces, currentColor, currentSub, currentMoveNum)) {
                return;
            }
        }

        // Truncate forward history if we were in the middle of backtracking
        while (history.size() > historyIndex + 1) {
            history.remove(history.size() - 1);
        }

        history.add(new BoardState(currentPieces, currentColor, currentSub, currentMoveNum));
        historyIndex = history.size() - 1;
    }

    private boolean isSameState(BoardState state, Piece[][] pieces, PieceColor color, java.util.List<String> sub, int moveNum) {
        if (state.currentColor != color || state.fullMoveNumber != moveNum || state.subsequence.size() != sub.size()) {
            return false;
        }
        for (int i = 0; i < 8; i++) {
            for (int j = 0; j < 8; j++) {
                if (state.pieces[i][j] != pieces[i][j]) {
                    return false;
                }
            }
        }
        return true;
    }

    private void goBackward() {
        if (historyIndex > 0) {
            isNavigating = true;
            historyIndex--;
            BoardState state = history.get(historyIndex);
            controller.restoreState(state.pieces, state.currentColor, state.subsequence, state.fullMoveNumber);
            isNavigating = false;
        }
    }

    private void goForward() {
        if (historyIndex < history.size() - 1) {
            isNavigating = true;
            historyIndex++;
            BoardState state = history.get(historyIndex);
            controller.restoreState(state.pieces, state.currentColor, state.subsequence, state.fullMoveNumber);
            isNavigating = false;
        }
    }

    public void create(int width, int height) {
        frame = new JFrame("MyChess");
        frame.setSize(width, height);
        frame.setUndecorated(true);
        frame.setLocationRelativeTo(null);
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.setLayout(null);
        imageLabel = new JLabel();
        imageLabel.setBounds(0, 0, width, height);

        frame.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                if (controller != null && e.getY() >= controller.getBoardSize()) {
                    return; // Ignore bottom panel clicks
                }
                if (controller != null && (controller.isGameEnded() || controller.isPromoting())) {
                    return;
                }
                super.mouseReleased(e);
                controller.handleMouseReleased(e.getX(), e.getY(), e.getButton());
            }

            @Override
            public void mousePressed(MouseEvent e) {
                int mouseX = e.getX();
                int mouseY = e.getY();

                // Check click in the bottom panel
                if (controller != null && mouseY >= controller.getBoardSize()) {
                    int btnW = 50;
                    int btnH = 40;
                    int btnBackX = (frame.getWidth() - 120) / 2; // 290
                    int btnFwdX = btnBackX + 70; // 360
                    int btnY = controller.getBoardSize() + (controller.getButtonDisplacement() - btnH) / 2;

                    if (mouseX >= btnBackX && mouseX <= btnBackX + btnW && mouseY >= btnY && mouseY <= btnY + btnH) {
                        goBackward();
                    } else if (mouseX >= btnFwdX && mouseX <= btnFwdX + btnW && mouseY >= btnY && mouseY <= btnY + btnH) {
                        goForward();
                    }
                    return;
                }

                if (controller != null && controller.isPromoting()) {
                    // Check if clicked one of the 4 promotion buttons
                    int cardW = 320;
                    int cardH = 140;
                    int cardX = (frame.getWidth() - cardW) / 2;
                    int cardY = (frame.getHeight() - cardH) / 2;
                    int btnSize = 50;
                    int spacing = 20;
                    int startX = cardX + 30;
                    int btnY = cardY + 65;

                    Piece[] options;
                    if (controller.getPromotionColor() == PieceColor.WHITE) {
                        options = new Piece[] { Piece.WHITE_QUEEN, Piece.WHITE_ROOK, Piece.WHITE_BISHOP, Piece.WHITE_KNIGHT };
                    } else {
                        options = new Piece[] { Piece.BLACK_QUEEN, Piece.BLACK_ROOK, Piece.BLACK_BISHOP, Piece.BLACK_KNIGHT };
                    }

                    for (int i = 0; i < 4; i++) {
                        int x = startX + i * (btnSize + spacing);
                        if (mouseX >= x && mouseX <= x + btnSize && mouseY >= btnY && mouseY <= btnY + btnSize) {
                            controller.selectPromotion(options[i]);
                            break;
                        }
                    }
                    return;
                }

                if (controller != null && controller.isGameEnded()) {
                    // Check if clicked the "Начать заново" button
                    int cardW = 320;
                    int cardH = 180;
                    int cardX = (frame.getWidth() - cardW) / 2;
                    int cardY = (frame.getHeight() - cardH) / 2;
                    int btnW = 180;
                    int btnH = 40;
                    int btnX = cardX + (cardW - btnW) / 2;
                    int btnY = cardY + 95;

                    if (mouseX >= btnX && mouseX <= btnX + btnW && mouseY >= btnY && mouseY <= btnY + btnH) {
                        controller.resetGame();
                    }
                    return;
                }
                controller.handleMouseClick(e.getX(), e.getY(), e.getButton());
            }
        });

        frame.addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                if (controller != null && e.getY() >= controller.getBoardSize()) {
                    return;
                }
                if (controller != null && (controller.isGameEnded() || controller.isPromoting())) {
                    return;
                }
                controller.handleMouseDrag(e.getX(), e.getY(), e.getButton());
            }
        });

        frame.add(imageLabel);
        frame.setVisible(true);
    }

    public void setImage(BufferedImage image) {
        // Automatically save game states
        recordStateIfNeeded();

        // Draw bottom panel on the image
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int boardSize = controller != null ? controller.getBoardSize() : 600;
        int displacement = controller != null ? controller.getButtonDisplacement() : 100;

        // Draw bottom panel background
        g.setColor(new Color(25, 43, 68));
        g.fillRect(0, boardSize, image.getWidth(), displacement);
        g.setColor(new Color(201, 215, 229, 50));
        g.drawLine(0, boardSize, image.getWidth(), boardSize);

        // Draw navigation buttons
        int btnW = 50;
        int btnH = 40;
        int btnBackX = (image.getWidth() - 120) / 2; // 290
        int btnFwdX = btnBackX + 70; // 360
        int btnY = boardSize + (displacement - btnH) / 2;

        boolean backEnabled = historyIndex > 0;
        boolean fwdEnabled = historyIndex < history.size() - 1;

        g.setFont(new Font("Arial", Font.BOLD, 20));
        FontMetrics fm = g.getFontMetrics();

        // Back button (<)
        g.setColor(backEnabled ? new Color(38, 166, 154) : new Color(35, 55, 85, 100));
        g.fillRoundRect(btnBackX, btnY, btnW, btnH, 10, 10);
        g.setColor(backEnabled ? Color.WHITE : new Color(255, 255, 255, 50));
        g.drawString("<", btnBackX + (btnW - fm.stringWidth("<")) / 2, btnY + (btnH - fm.getHeight()) / 2 + fm.getAscent());

        // Forward button (>)
        g.setColor(fwdEnabled ? new Color(38, 166, 154) : new Color(35, 55, 85, 100));
        g.fillRoundRect(btnFwdX, btnY, btnW, btnH, 10, 10);
        g.setColor(fwdEnabled ? Color.WHITE : new Color(255, 255, 255, 50));
        g.drawString(">", btnFwdX + (btnW - fm.stringWidth(">")) / 2, btnY + (btnH - fm.getHeight()) / 2 + fm.getAscent());

        g.dispose();

        // Apply promotion blur/overlay if needed
        if (controller != null && controller.isPromoting()) {
            BufferedImage blurred = blurImage(image);
            Graphics2D gPromo = blurred.createGraphics();
            gPromo.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int cardW = 320;
            int cardH = 140;
            int cardX = (frame.getWidth() - cardW) / 2;
            int cardY = (frame.getHeight() - cardH) / 2;

            // Draw card background
            gPromo.setColor(new Color(255, 255, 255, 200));
            gPromo.fillRoundRect(cardX, cardY, cardW, cardH, 20, 20);
            gPromo.setColor(new Color(0, 0, 0, 50));
            gPromo.setStroke(new BasicStroke(2));
            gPromo.drawRoundRect(cardX, cardY, cardW, cardH, 20, 20);

            // Draw title
            gPromo.setColor(new Color(25, 43, 68));
            gPromo.setFont(new Font("Arial", Font.BOLD, 18));
            FontMetrics fmOver = gPromo.getFontMetrics();
            String title = "Выберите фигуру:";
            int titleX = cardX + (cardW - fmOver.stringWidth(title)) / 2;
            int titleY = cardY + 35;
            gPromo.drawString(title, titleX, titleY);

            // Draw options
            int promoSize = 50;
            int spacing = 20;
            int startX = cardX + 30;
            int promoY = cardY + 65;

            Piece[] options;
            if (controller.getPromotionColor() == PieceColor.WHITE) {
                options = new Piece[] { Piece.WHITE_QUEEN, Piece.WHITE_ROOK, Piece.WHITE_BISHOP, Piece.WHITE_KNIGHT };
            } else {
                options = new Piece[] { Piece.BLACK_QUEEN, Piece.BLACK_ROOK, Piece.BLACK_BISHOP, Piece.BLACK_KNIGHT };
            }

            for (int i = 0; i < 4; i++) {
                int x = startX + i * (promoSize + spacing);
                gPromo.setColor(new Color(230, 235, 245));
                gPromo.fillRoundRect(x, promoY, promoSize, promoSize, 10, 10);
                gPromo.setColor(new Color(20, 30, 45, 40));
                gPromo.drawRoundRect(x, promoY, promoSize, promoSize, 10, 10);

                BufferedImage img = controller.getPieceImage(options[i]);
                if (img != null) {
                    gPromo.drawImage(img, x + 5, promoY + 5, 40, 40, null);
                }
            }

            gPromo.dispose();
            imageLabel.setIcon(new ImageIcon(blurred));
        } else if (controller != null && controller.isGameEnded()) {
            BufferedImage blurred = blurImage(image);
            Graphics2D gOver = blurred.createGraphics();
            gOver.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Draw game over card
            int cardW = 320;
            int cardH = 180;
            int cardX = (frame.getWidth() - cardW) / 2;
            int cardY = (frame.getHeight() - cardH) / 2;

            // Draw semi-transparent background card
            gOver.setColor(new Color(255, 255, 255, 200));
            gOver.fillRoundRect(cardX, cardY, cardW, cardH, 20, 20);
            gOver.setColor(new Color(0, 0, 0, 50));
            gOver.setStroke(new BasicStroke(2));
            gOver.drawRoundRect(cardX, cardY, cardW, cardH, 20, 20);

            // Draw Title Text
            gOver.setColor(new Color(25, 43, 68));
            gOver.setFont(new Font("Arial", Font.BOLD, 22));
            FontMetrics fmOver = gOver.getFontMetrics();
            String title = controller.getGameResultText();
            int titleX = cardX + (cardW - fmOver.stringWidth(title)) / 2;
            int titleY = cardY + 55;
            gOver.drawString(title, titleX, titleY);

            // Draw Play Again Button
            int btnPlayW = 180;
            int btnPlayH = 40;
            int btnPlayX = cardX + (cardW - btnPlayW) / 2;
            int btnPlayY = cardY + 95;

            gOver.setColor(new Color(25, 43, 68));
            gOver.fillRoundRect(btnPlayX, btnPlayY, btnPlayW, btnPlayH, 10, 10);

            gOver.setColor(Color.WHITE);
            gOver.setFont(new Font("Arial", Font.BOLD, 15));
            FontMetrics fmBtn = gOver.getFontMetrics();
            String btnText = "Начать заново";
            int btnTextX = btnPlayX + (btnPlayW - fmBtn.stringWidth(btnText)) / 2;
            int btnTextY = btnPlayY + (btnPlayH - fmBtn.getHeight()) / 2 + fmBtn.getAscent();
            gOver.drawString(btnText, btnTextX, btnTextY);
            gOver.dispose();

            imageLabel.setIcon(new ImageIcon(blurred));
        } else {
            imageLabel.setIcon(new ImageIcon(image));
        }
    }

    private BufferedImage blurImage(BufferedImage src) {
        int size = 9;
        float[] data = new float[size * size];
        for (int i = 0; i < data.length; i++) {
            data[i] = 1.0f / data.length;
        }
        Kernel kernel = new Kernel(size, size, data);
        ConvolveOp op = new ConvolveOp(kernel, ConvolveOp.EDGE_NO_OP, null);
        BufferedImage dest = new BufferedImage(src.getWidth(), src.getHeight(), src.getType());
        return op.filter(src, dest);
    }

    public void setController(Controller controller) {
        this.controller = controller;
    }
}
