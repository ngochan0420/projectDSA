import java.util.ArrayList;
import java.util.List;

/**
 * Lưới ô ngầm phía sau game (game vẫn dùng tọa độ pixel).
 * Ô bị ống hoặc mặt đất đè lên (dù chỉ một phần) là bị chặn. Màn 360x640 -> 18x32 ô.
 */
class GameGrid {
    static final int CELL_SIZE = 20;

    final Grid grid;

    GameGrid(int boardWidth, int boardHeight) {
        grid = new Grid(boardWidth / CELL_SIZE, boardHeight / CELL_SIZE);
    }

    /**
     * Cập nhật lưới theo vị trí ống hiện tại, gọi mỗi frame.
     * Trả về các ô vừa đổi trạng thái (để báo cho PathFinder.onCellChanged).
     */
    List<Cell> sync(Pipe... pipes) {
        List<Cell> changed = new ArrayList<>();
        for (int y = 0; y < grid.height; y++) {
            for (int x = 0; x < grid.width; x++) {
                boolean blocked = isCovered(x, y, pipes);
                if (blocked == grid.isBlocked(x, y)) {
                    continue;
                }
                if (blocked) {
                    grid.block(x, y);
                } else {
                    grid.unblock(x, y, 1);
                }
                changed.add(new Cell(x, y));
            }
        }
        return changed;
    }

    private boolean isCovered(int x, int y, Pipe[] pipes) {
        int left = x * CELL_SIZE;
        int right = left + CELL_SIZE;
        int top = y * CELL_SIZE;
        int bottom = top + CELL_SIZE;

        if (bottom > Player.GROUND_Y) {
            return true;
        }
        for (Pipe p : pipes) {
            boolean sameColumn = left < p.x + p.width && right > p.x;
            boolean outsideGap = top < p.topHeight || bottom > p.topHeight + p.gap;
            if (sameColumn && outsideGap) {
                return true;
            }
        }
        return false;
    }

    /** Đổi tọa độ pixel thành ô (điểm ngoài màn hình được kéo về ô ở mép). */
    Cell cellAt(int pixelX, int pixelY) {
        int x = Math.max(0, Math.min(grid.width - 1, Math.floorDiv(pixelX, CELL_SIZE)));
        int y = Math.max(0, Math.min(grid.height - 1, Math.floorDiv(pixelY, CELL_SIZE)));
        return new Cell(x, y);
    }
}
