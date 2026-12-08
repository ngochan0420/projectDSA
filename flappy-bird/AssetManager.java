import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

/** Nạp ảnh trong thư mục images/ (chạy chương trình từ thư mục flappy-bird). */
public class AssetManager {
    final BufferedImage backgroundImg = load("bg.png");
    final BufferedImage birdImg = load("bird.png");
    final BufferedImage topPipeImg = load("pipe_top.png");
    final BufferedImage bottomPipeImg = load("pipe_bottom.png");

    private static BufferedImage load(String name) {
        File file = new File("images", name);
        try {
            return ImageIO.read(file);
        } catch (IOException e) {
            throw new IllegalStateException("Không đọc được ảnh " + file.getAbsolutePath()
                    + " (hãy chạy từ thư mục flappy-bird)", e);
        }
    }
}
