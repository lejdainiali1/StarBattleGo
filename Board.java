package com.nauroth;

import java.util.Arrays;

class Board {
    final int rows, cols, K;
    final int[][] region;       // region[r][c] = region id
    final boolean[][] star;     // star[r][c] = true if star placed
    final int[] rowCount, colCount, regionCount;
    final int regionCountSize;

    Board(int[][] region, int K) {
        this.rows = region.length;
        this.cols = region[0].length;
        this.K = K;
        this.region = region;
        this.star = new boolean[rows][cols];
        this.rowCount = new int[rows];
        this.colCount = new int[cols];

        int maxId = 0;
        for (int r = 0; r < rows; r++)
            for (int c = 0; c < cols; c++)
                if (region[r][c] > maxId) maxId = region[r][c];
        this.regionCountSize = maxId + 1;
        this.regionCount = new int[regionCountSize];
    }

    boolean inBounds(int r, int c) { return r >= 0 && r < rows && c >= 0 && c < cols; }

    boolean canPlace(int r, int c) {
        if (!inBounds(r,c)) return false;
        if (star[r][c]) return false;
        for (int dr=-1; dr<=1; dr++)
            for (int dc=-1; dc<=1; dc++) {
                if (dr==0 && dc==0) continue;
                int nr=r+dr, nc=c+dc;
                if (inBounds(nr,nc) && star[nr][nc]) return false;
            }
        int reg = region[r][c];
        if (rowCount[r] >= K) return false;
        if (colCount[c] >= K) return false;
        if (reg >= 0 && reg < regionCount.length && regionCount[reg] >= K) return false;
        return true;
    }

    boolean place(int r, int c) {
        if (!canPlace(r,c)) return false;
        star[r][c] = true;
        rowCount[r]++; colCount[c]++;
        int reg = region[r][c];
        if (reg >= 0 && reg < regionCount.length) regionCount[reg]++;
        return true;
    }

    boolean remove(int r, int c) {
        if (!inBounds(r,c) || !star[r][c]) return false;
        star[r][c] = false;
        rowCount[r]--; colCount[c]--;
        int reg = region[r][c];
        if (reg >= 0 && reg < regionCount.length) regionCount[reg]--;
        return true;
    }

    void printBoard() {
        System.out.println("Board (K=" + K + "):  . = empty, * = star  [rowCount/K]");
        for (int r = 0; r < rows; r++) {
            StringBuilder sb = new StringBuilder();
            for (int c = 0; c < cols; c++) sb.append(star[r][c] ? "* " : ". ");
            sb.append("  [").append(rowCount[r]).append("/").append(K).append("]");
            System.out.println(sb);
        }
        StringBuilder colLine = new StringBuilder();
        for (int c = 0; c < cols; c++) colLine.append(colCount[c]).append(" ");
        System.out.println("Col counts: " + colLine + "(each ≤ " + K + ")");
        System.out.println("Region counts: " + Arrays.toString(regionCount) + " (each ≤ " + K + ")");
    } 
    // ===== Deliverable 4: Solver =====

boolean solveWithBacktracking() {
    System.out.println("Solver started...");

    // Quick sanity: if any count already exceeds K, fail early (shouldn't happen if using place())
    for (int r = 0; r < rows; r++) if (rowCount[r] > K) return false;
    for (int c = 0; c < cols; c++) if (colCount[c] > K) return false;
    for (int reg = 0; reg < regionCount.length; reg++) if (regionCount[reg] > K) return false;

    return backtrackNextCell();
}

private boolean backtrackNextCell() {
    // If solved (exactly K everywhere), we are done
    if (isSolved()) {
        System.out.println("Solver: solution found!");
        return true;
    }

    // Pick the next cell to decide on (simple strategy: first empty cell)
    int[] pos = findNextEmptyCell();
    if (pos == null) {
        // No empty cells but not solved -> fail
        return false;
    }
    int r = pos[0], c = pos[1];

    // Reasoning: if row/col/region already full, we should NOT place here
    if (rowCount[r] == K) System.out.println("Reason: Row " + r + " already has required stars (" + K + ").");
    if (colCount[c] == K) System.out.println("Reason: Col " + c + " already has required stars (" + K + ").");
    int reg = region[r][c];
    if (reg >= 0 && reg < regionCount.length && regionCount[reg] == K)
        System.out.println("Reason: Region " + reg + " already has required stars (" + K + ").");

    // Branch 1: Try placing a star here (only if legal)
    if (canPlace(r, c)) {
        System.out.println("Try: place star at (" + r + "," + c + ")");
        place(r, c);

        if (backtrackNextCell()) return true;

        // Backtrack
        System.out.println("Backtrack: remove star at (" + r + "," + c + ")");
        remove(r, c);
    }

    // Branch 2: Try leaving it empty (move on)
    // (Important: this is needed, otherwise solver only tries stars everywhere.)
    System.out.println("Try: leave empty at (" + r + "," + c + ")");
    return backtrackSkipCell(r, c);
}

private boolean backtrackSkipCell(int rSkipped, int cSkipped) {
    // We need a way to "skip" a cell without placing a star.
    // Easiest beginner approach: temporarily mark it as blocked in a separate structure.
    // But we don't have that now, so we use a simple trick:
    // Find next empty cell AFTER this one and continue recursion.

    // Continue from next empty cell after (rSkipped,cSkipped)
    int[] next = findNextEmptyCellAfter(rSkipped, cSkipped);
    if (next == null) {
        // No more empty cells -> check solved
        return isSolved();
    }

    // Recurse with that next cell by calling a helper that starts from a given position
    return backtrackFrom(next[0], next[1]);
}

private boolean backtrackFrom(int startR, int startC) {
    if (isSolved()) {
        System.out.println("Solver: solution found!");
        return true;
    }

    int[] pos = findNextEmptyCellFrom(startR, startC);
    if (pos == null) return isSolved();

    int r = pos[0], c = pos[1];

    // Try place
    if (canPlace(r, c)) {
        System.out.println("Try: place star at (" + r + "," + c + ")");
        place(r, c);
        if (backtrackFrom(r, c)) return true;
        System.out.println("Backtrack: remove star at (" + r + "," + c + ")");
        remove(r, c);
    }

    // Try skip
    System.out.println("Try: leave empty at (" + r + "," + c + ")");
    int[] next = findNextEmptyCellAfter(r, c);
    if (next == null) return isSolved();
    return backtrackFrom(next[0], next[1]);
}

private int[] findNextEmptyCell() {
    return findNextEmptyCellFrom(0, 0);
}

private int[] findNextEmptyCellFrom(int startR, int startC) {
    for (int r = startR; r < rows; r++) {
        int c0 = (r == startR) ? startC : 0;
        for (int c = c0; c < cols; c++) {
            if (!star[r][c]) return new int[]{r, c};
        }
    }
    return null;
}

private int[] findNextEmptyCellAfter(int r, int c) {
    // next position in row-major order
    int nr = r, nc = c + 1;
    if (nc >= cols) { nr = r + 1; nc = 0; }
    if (nr >= rows) return null;
    return findNextEmptyCellFrom(nr, nc);
}

    boolean isSolved() {
        // 1) Exactly K stars in each row
        for (int r = 0; r < rows; r++) {
            if (rowCount[r] != K) return false;
        }

        // 2) Exactly K stars in each column
        for (int c = 0; c < cols; c++) {
            if (colCount[c] != K) return false;
        }

        // 3) Exactly K stars in each region
        for (int reg = 0; reg < regionCount.length; reg++) {
            if (regionCount[reg] != K) return false;
        }

        // 4) Verify no touching (safety check)
        if (!noTouchingHolds()) return false;

        return true;
    }

    private boolean noTouchingHolds() {
        // Check every star; ensure no neighboring star exists
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (!star[r][c]) continue;

                for (int dr = -1; dr <= 1; dr++) {
                    for (int dc = -1; dc <= 1; dc++) {
                        if (dr == 0 && dc == 0) continue;
                        int nr = r + dr, nc = c + dc;
                        if (inBounds(nr, nc) && star[nr][nc]) return false;
                    }
                }
            }
        }
        return true;
    }

}
