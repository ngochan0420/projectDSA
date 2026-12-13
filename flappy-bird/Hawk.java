import java.util.ArrayList;
import java.util.List;

class Hawk {
    private Cell cell;
    private List<Cell> path = new ArrayList<>();
    private int index = 0;
    private int frameCount = 0;
    int stepFrames = 8;

    Hawk(Cell start) {
        cell = start;
    }

    void reset(Cell start) {
        cell = start;
        path = new ArrayList<>();
        index = 0;
        frameCount = 0;
    }

    void setPath(PathResult result) {
        if (!result.found || result.path.isEmpty()) {
            return;
        }
        if (!result.path.get(0).equals(cell)) {
            return;
        }
        path = result.path;
        index = 0;
    }

    void step() {
        frameCount++;
        if (frameCount < stepFrames) {
            return;
        }
        frameCount = 0;
        if (index + 1 < path.size()) {
            index++;
            cell = path.get(index);
        }
    }

    Cell getCell() {
        return cell;
    }

    List<Cell> getPath() {
        return path;
    }

    boolean isAt(Cell other) {
        return cell.equals(other);
    }
}
