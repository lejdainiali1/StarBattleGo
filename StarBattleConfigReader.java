package com.nauroth;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.File;
import java.util.List;

public class StarBattleConfigReader {
    public static void main(String[] args) {
        String path = (args.length > 0) ? args[0] : "src/main/resources/config_starbattle.json";

        try {
            ObjectMapper mapper = new ObjectMapper();
            BoardConfig cfg = mapper.readValue(new File(path), BoardConfig.class);
            List<Cell> cells = cfg.board;

            if (cells == null || cells.isEmpty()) {
                System.out.println("No cells found in config.");
                return;
            }

            // find board size
            int maxR = 0, maxC = 0;
            for (Cell cell : cells) {
                if (cell.r > maxR) maxR = cell.r;
                if (cell.c > maxC) maxC = cell.c;
            }
            int rows = maxR + 1, cols = maxC + 1;
            int[][] regions = new int[rows][cols];

            for (int r = 0; r < rows; r++)
                for (int c = 0; c < cols; c++)
                    regions[r][c] = -1;

            for (Cell cell : cells)
                regions[cell.r][cell.c] = cell.f;

            System.out.println("Region map:");
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++)
                    System.out.printf("%2d ", regions[r][c]);
                System.out.println();
            }

        } catch (Exception e) {
            System.err.println("Failed to read config: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
