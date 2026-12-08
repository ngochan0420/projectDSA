import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Đọc bản đồ từ file.
 * ASCII (.txt): '.' = đường (1), '~' = đầm lầy (4), '1'..'9' = chi phí, '#' = tường.
 * CSV (.csv):   mỗi ô là một số: chi phí 1..MAX_COST, hoặc -1 = tường.
 * Dữ liệu sai thì ném IllegalArgumentException kèm số dòng, số cột.
 */
class MapLoader {
    static final int MAX_SIZE = 1000;   // cạnh lớn nhất của bản đồ
    static final int MAX_COST = 1000;   // giữ tổng chi phí không tràn kiểu int

    static Grid load(Path file) throws IOException {
        String name = file.getFileName().toString().toLowerCase();
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        if (name.endsWith(".csv")) {
            return parseCsv(lines);
        }
        if (name.endsWith(".txt")) {
            return parseAscii(lines);
        }
        throw new IllegalArgumentException("Chỉ đọc file .txt (ASCII) hoặc .csv: " + name);
    }

    static Grid parseAscii(List<String> input) {
        List<String> lines = clean(input);
        int width = lines.get(0).length();
        checkSize(width, lines.size());
        Grid g = new Grid(width, lines.size());

        for (int y = 0; y < g.height; y++) {
            String line = lines.get(y);
            checkRowWidth(line.length(), width, y);
            for (int x = 0; x < width; x++) {
                char c = line.charAt(x);
                if (c == '.') {
                    g.cost[y][x] = 1;
                } else if (c == '~') {
                    g.cost[y][x] = 4;
                } else if (c == '#') {
                    g.cost[y][x] = Grid.BLOCKED;
                } else if (c >= '1' && c <= '9') {
                    g.cost[y][x] = c - '0';
                } else {
                    throw error(y, x, "ký tự không hợp lệ '" + c + "'");
                }
            }
        }
        return g;
    }

    static Grid parseCsv(List<String> input) {
        List<String> lines = clean(input);
        int width = lines.get(0).split(",", -1).length;
        checkSize(width, lines.size());
        Grid g = new Grid(width, lines.size());

        for (int y = 0; y < g.height; y++) {
            String[] parts = lines.get(y).split(",", -1);   // -1: giữ cả ô rỗng ở cuối
            checkRowWidth(parts.length, width, y);
            for (int x = 0; x < width; x++) {
                int value;
                try {
                    value = Integer.parseInt(parts[x].trim());
                } catch (NumberFormatException e) {
                    throw error(y, x, "không phải số nguyên '" + parts[x] + "'");
                }
                if (value != Grid.BLOCKED && (value <= 0 || value > MAX_COST)) {
                    throw error(y, x, "chi phí phải là 1.." + MAX_COST + " hoặc -1, gặp " + value);
                }
                g.cost[y][x] = value;
            }
        }
        return g;
    }

    /** Bỏ BOM, khoảng trắng cuối dòng và các dòng trống ở cuối file. */
    private static List<String> clean(List<String> input) {
        List<String> lines = new ArrayList<>();
        for (String line : input) {
            lines.add(line.stripTrailing());
        }
        if (!lines.isEmpty() && lines.get(0).startsWith("﻿")) {
            lines.set(0, lines.get(0).substring(1));
        }
        while (!lines.isEmpty() && lines.get(lines.size() - 1).isEmpty()) {
            lines.remove(lines.size() - 1);
        }
        if (lines.isEmpty()) {
            throw new IllegalArgumentException("File bản đồ rỗng");
        }
        return lines;
    }

    private static void checkSize(int width, int height) {
        if (width < 1 || width > MAX_SIZE || height > MAX_SIZE) {
            throw new IllegalArgumentException("Kích thước bản đồ không hợp lệ: " + width + "x" + height);
        }
    }

    private static void checkRowWidth(int actual, int expected, int y) {
        if (actual != expected) {
            throw new IllegalArgumentException(
                    "Dòng " + (y + 1) + " có " + actual + " ô, dòng đầu có " + expected + " ô");
        }
    }

    private static IllegalArgumentException error(int y, int x, String message) {
        return new IllegalArgumentException("Dòng " + (y + 1) + ", cột " + (x + 1) + ": " + message);
    }
}
