package com.nauroth;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.InputStream;
import java.io.File;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

public class StarBattleCLI {

    public static void main(String[] args) {
        try {
            // 1) Load config (classpath first, then file arg)
            BoardConfig cfg = loadConfig(args);
            if (cfg == null || cfg.board == null || cfg.board.isEmpty()) {
                System.err.println("Config loading failed or board is empty.");
                return;
            }
            int K = (cfg.k != null) ? cfg.k : 2; // default if missing

            // 2) Build region grid from flat cell list
            int maxR = 0, maxC = 0, maxReg = 0;
            for (Cell cell : cfg.board) {
                if (cell.r > maxR) maxR = cell.r;
                if (cell.c > maxC) maxC = cell.c;
                if (cell.f > maxReg) maxReg = cell.f;
            }
            int rows = maxR + 1, cols = maxC + 1;
            int[][] regions = new int[rows][cols];
            for (int r = 0; r < rows; r++)
                for (int c = 0; c < cols; c++)
                    regions[r][c] = -1;
            for (Cell cell : cfg.board)
                regions[cell.r][cell.c] = cell.f;

            // 3) Create Board and start CLI
            Board board = new Board(regions, K);
            System.out.println("Star Battle CLI ready. Grid: " + rows + "x" + cols + ", K=" + K);
            printHelp();
            board.printBoard();

            // 4) Command loop
            Scanner sc = new Scanner(System.in);
            while (true) {
            	
                System.out.print("\n> ");
                String line = sc.nextLine();
                if (line == null) break;
                line = line.trim();
                if (line.isEmpty()) continue;

                String[] parts = line.toLowerCase(Locale.ROOT).split("\\s+");
                String cmd = parts[0];

                if (cmd.equals("quit") || cmd.equals("exit")) {
                    System.out.println("Bye!");
                    break;
                } else if (cmd.equals("help")) {
                    printHelp();
                } else if (cmd.equals("print")) {
                    board.printBoard();
                } else if (cmd.equals("check") || cmd.equals("validate")) {
                    if (board.isSolved()) {
                        System.out.println("Puzzle solved!");
                    } else {
                        System.out.println("Incorrect solution.");
                    } } else if (cmd.equals("solve")) {
                        boolean ok = board.solveWithBacktracking();
                        if (ok) {
                            System.out.println("Solved!");
                        } else {
                            System.out.println("No solution found.");
                        }
                        board.printBoard();
}
                else if (cmd.equals("place")) {
                    if (parts.length != 3) {
                        System.out.println("Usage: place <row> <col>");
                        continue;
                    }
                    int r = parseInt(parts[1], -1);
                    int c = parseInt(parts[2], -1);
                    if (!board.inBounds(r,c)) {
                        System.out.println("Invalid move: out of bounds.");
                        continue;
                    }
                    if (board.place(r,c)) {
                        System.out.println("OK: placed star at (" + r + "," + c + ").");
                    } else {
                        // explain why (basic reasons)
                        if (!board.inBounds(r,c)) {
                            System.out.println("Invalid: out of bounds.");
                        } else if (board.star[r][c]) {
                            System.out.println("Invalid: cell already has a star.");
                        } else if (wouldTouch(board, r, c)) {
                            System.out.println("Invalid: stars cannot touch (even diagonally).");
                        } else {
                            System.out.println("Invalid: row/column/region already has K stars.");
                        }
                    }
                    board.printBoard();
                } else if (cmd.equals("remove")) {
                    if (parts.length != 3) {
                        System.out.println("Usage: remove <row> <col>");
                        continue;
                    }
                    int r = parseInt(parts[1], -1);
                    int c = parseInt(parts[2], -1);
                    if (board.remove(r,c)) {
                        System.out.println("OK: removed star at (" + r + "," + c + ").");
                    } else {
                        System.out.println("Nothing to remove at (" + r + "," + c + ").");
                    }
                    board.printBoard();
                }
                else {
                    System.out.println("Unknown command. Type 'help' for commands.");
                }
                
            }

        } catch (Exception e) {
            System.err.println("Fatal error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static BoardConfig loadConfig(String[] args) throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        // Try classpath resource
        InputStream in = StarBattleCLI.class.getResourceAsStream("/config_starbattle.json");
        if (in != null) {
            return mapper.readValue(in, BoardConfig.class);
        }
        // Fallback to file path via program arg
        if (args != null && args.length > 0) {
            return mapper.readValue(new File(args[0]), BoardConfig.class);
        }
        System.err.println("No config found. Put config_starbattle.json on classpath or pass a file path as argument.");
        return null;
    }

    private static void printHelp() {
        System.out.println("Commands:");
        System.out.println("  place <row> <col>   - place a star if valid");
        System.out.println("  remove <row> <col>  - remove a star");
        System.out.println("  print               - show board and counts");
        System.out.println("  help                - show this help");
        System.out.println("  quit                - exit");
        System.out.println("Notes: rows/cols are 0-based; rules: K stars per row, column, region; no touching diagonally or orthogonally.");
        System.out.println("  solve               - attempt to solve automatically");

    }

    private static int parseInt(String s, int fallback) {
        try { return Integer.parseInt(s); } catch (Exception e) { return fallback; }
    }

    private static boolean wouldTouch(Board b, int r, int c) {
        for (int dr=-1; dr<=1; dr++)
            for (int dc=-1; dc<=1; dc++) {
                if (dr==0 && dc==0) continue;
                int nr = r+dr, nc = c+dc;
                if (b.inBounds(nr,nc) && b.star[nr][nc]) return true;
            }
        return false;
    }
}
