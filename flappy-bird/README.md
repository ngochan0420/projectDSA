# flappy-bird

Đồ án DSA A09: Flappy Bird có diều hâu truy đuổi bằng tìm đường trên lưới.

## Chạy (PowerShell, đứng trong thư mục `flappy-bird`, cần JDK 17 trở lên)

```powershell
javac -encoding UTF-8 -d out *.java pathfinding/*.java
```

```powershell
java -cp out App
```

Nhấn Space để bắt đầu và để chim nhảy.

## Cấu trúc

- `pathfinding/`: thuật toán, không phụ thuộc GUI
- `maps/`: bản đồ mẫu ASCII và CSV
- thư mục gốc: game Swing, `GameGrid` là lưới ô ngầm nối game với thuật toán
