public class Player {
    private int x = 50; 
    private int y = 300; 
    private int width = 34;
    private int height = 24;
    private int velocity = 0;
    
    private final int GRAVITY = 1;       
    private final int GROUND_Y = 512;    

    public void update() {
        velocity += GRAVITY;
        y += velocity;

        if (y + height > GROUND_Y) {
            y = GROUND_Y - height;
            velocity = 0;
        }
    }

    public void reset() {
        y = 300;
        velocity = 0;
    }

    public boolean isOnGround() {
        return (y + height) >= GROUND_Y;
    }

    public int getX() { return x; }
    public int getY() { return y; }
    public int getWidth() { return width; }
    public int getHeight() { return height; }
}