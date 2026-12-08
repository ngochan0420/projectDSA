import java.util.ArrayList;
import java.util.List;

/** Kết quả một lần tìm đường. Mọi thuật toán dùng chung quy ước này. */
class PathResult {
    boolean found;                              // false = NO PATH
    List<Cell> path = new ArrayList<>();        // start -> goal (rỗng nếu NO PATH)
    int totalCost = -1;                         // tổng chi phí các ô bước vào, không tính ô start
    int expanded;                               // số ô đã lấy ra khỏi hàng đợi để xét (kể cả goal)
    long nanos;                                 // thời gian chạy
    List<Cell> explored = new ArrayList<>();    // thứ tự các ô đã xét (rỗng nếu tắt ghi vết)
}
