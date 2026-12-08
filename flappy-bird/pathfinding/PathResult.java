import java.util.ArrayList;
import java.util.List;

class PathResult {
    boolean found;
    List<Cell> path = new ArrayList<>();
    int totalCost = -1;
    int expanded;
    long nanos;
    List<Cell> explored = new ArrayList<>();
}
