import java.awt.*;
import java.util.Random;

public class Pipe {
    private static final int IMAGE_HEIGHT = 512;

    int x;
    int width = 64;
    int speed = 3;

    int gap = 150;
    int topHeight;

    Image topImg;
    Image bottomImg;

    int boardHeight;
    private final int startX;

    boolean passed = false;

    Random rand = new Random();

    public Pipe(int startX, int boardHeight, Image topImg, Image bottomImg) {
        this.startX = startX;
        this.x = startX;
        this.boardHeight = boardHeight;
        this.topImg = topImg;
        this.bottomImg = bottomImg;

        randomHeight();
    }

    public void randomHeight() {
        int min = 50;
        int max = Player.GROUND_Y - gap - 50;
        topHeight = rand.nextInt(max - min) + min;
    }

    public void reset() {
        x = startX;
        passed = false;
        randomHeight();
    }

    public void update() {
        x -= speed;
        if (isOffScreen()) {
            reset();
        }
    }

    public void draw(Graphics g) {
        g.drawImage(topImg, x, topHeight - IMAGE_HEIGHT, width, IMAGE_HEIGHT, null);
        g.drawImage(bottomImg, x, topHeight + gap, width, IMAGE_HEIGHT, null);
    }

    public boolean isOffScreen() {
        return x + width < 0;
    }

    public boolean collidesWith(Player p) {
        Rectangle birdRectangle = new Rectangle(p.getX(), p.getY(), p.getWidth(), p.getHeight());

        Rectangle topPipe = new Rectangle(x, 0, width, topHeight);
        Rectangle bottomPipe = new Rectangle(x, topHeight + gap, width, boardHeight);

        return birdRectangle.intersects(topPipe) || birdRectangle.intersects(bottomPipe);
    }

    public boolean checkAndMarkPassed(Player p) {
        if (!passed && p.getX() > x + width) {
            passed = true;
            return true;
        }
        return false;
    }
}
