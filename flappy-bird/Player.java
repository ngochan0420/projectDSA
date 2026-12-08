public class Player {
    private static final double GRAVITY = 0.8;
    private static final double JUMP_VELOCITY = -9;
    static final int GROUND_Y = 580;        // mép trên mặt đất trong ảnh nền

    private int x = 70;
    private double y = 300;                 // double để cộng 0.8 không bị cắt mất phần lẻ
    private int width = 34;
    private int height = 24;
    private double velocity = 0;

    public void update() {
        velocity += GRAVITY;
        y += velocity;

        if (y < 0) {                        // không bay ra khỏi trần
            y = 0;
            velocity = 0;
        }
        if (y + height > GROUND_Y) {
            y = GROUND_Y - height;
            velocity = 0;
        }
    }

    public void jump() {
        velocity = JUMP_VELOCITY;
    }

    public void reset() {
        y = 300;
        velocity = 0;
    }

    public boolean isOnGround() {
        return (y + height) >= GROUND_Y;
    }

    public int getX() { return x; }
    public int getY() { return (int) y; }
    public int getWidth() { return width; }
    public int getHeight() { return height; }
}
