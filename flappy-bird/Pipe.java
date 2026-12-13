import java.awt.*;
import java.util.Random;

public class Pipe {
    private static final int IMAGE_HEIGHT = 512;
    private static final int MARGIN = 50;
    static final int MAX_GAP = 150;
    static final int MIN_GAP = 100;
    private static final int SPEED_Y = 1;
    private static final int GAP_SPEED = 1;
    

    int x;
    int width = 64;
    int speed = 3;

    int gap = MAX_GAP;
    int topHeight;

    int speedY = SPEED_Y;
    int gapSpeed = -GAP_SPEED;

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

    private int maxTopHeight() {
        return Player.GROUND_Y - gap - MARGIN;
    }

    public void randomHeight() {
        int min = MARGIN;
        int max = maxTopHeight();
        topHeight = rand.nextInt(max - min) + min;
    }

    public void reset() {
        x = startX;
        passed = false;
        gap = MAX_GAP;
        gapSpeed = -GAP_SPEED;
        speedY = rand.nextBoolean() ? SPEED_Y : -SPEED_Y;
        randomHeight();
    }

    public void update() {
        x -= speed;
        changeGap();
        moveVertically();
        if (isOffScreen()) {
            reset();
        }
    }

    private void changeGap() {
        gap += gapSpeed;
        if (gap <= MIN_GAP) {
            gap = MIN_GAP;
            gapSpeed = GAP_SPEED;
        }
        if (gap >= MAX_GAP) {
            gap = MAX_GAP;
            gapSpeed = -GAP_SPEED;
        }
    }

    private void moveVertically() {
        topHeight += speedY;
        int max = maxTopHeight();
        if (topHeight < MARGIN) {
            topHeight = MARGIN;
            speedY = -speedY;
        }
        if (topHeight > max) {
            topHeight = max;
            speedY = -speedY;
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
