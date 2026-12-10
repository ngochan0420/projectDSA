public class GameManager {
    public enum GameState {
        MAIN_MENU,
        PLAYING,
        GAME_OVER}
    private static final int DANGER_FRAMES = 600;       
    private static final int INVULNERABLE_FRAMES = 100;   
    private static final double FAR_GAP = 150;          
    private static final double NEAR_GAP = 50;    

    private int dangerFrames;
    private int invulnerableFrames;
    private double hawkGap = FAR_GAP;
    
    private GameState currentState;
    private int score;
    private int highScore;
    private Player player;
    private Pipe pipe;
    public GameManager(Player player, Pipe pipe) {
        this.player = player;
        this.pipe = pipe;
        initGame();
    }
    public void initGame() {
        currentState = GameState.MAIN_MENU;
        score = 0;
        player.reset();
        pipe.reset();
        resetChase();
    }
    public void update() {
        if (currentState != GameState.PLAYING) return;
        player.update();
        pipe.update();

        if (player.isOnGround()) {          
            triggerGameOver();
            return;
        }

        if (invulnerableFrames > 0) invulnerableFrames--;
        if (dangerFrames > 0) dangerFrames--;

        if (invulnerableFrames == 0 && pipe.collidesWith(player)) {
            if (dangerFrames > 0) {         
                hawkGap = 0;
                triggerGameOver();
                return;
            }
            dangerFrames = DANGER_FRAMES;   
            invulnerableFrames = INVULNERABLE_FRAMES;
        }

        pipe.speed = invulnerableFrames > INVULNERABLE_FRAMES - 50 ? 2 : 3;  

        double target = dangerFrames > 0 ? NEAR_GAP : FAR_GAP;
        hawkGap += (target - hawkGap) * 0.06;          
        updateScore();
    }

    private void resetChase() {
    dangerFrames = 0;
    invulnerableFrames = 0;
    hawkGap = FAR_GAP;
    pipe.speed = 3;
    }
    
    public int getHawkGap() { return (int) hawkGap; }

    public int getDangerSeconds() { return (dangerFrames + 49) / 50; }

    private void updateScore() {
        if (pipe.checkAndMarkPassed(player)) {
            score++;}}
    public void startGame() {
        if (currentState == GameState.MAIN_MENU) {
            score = 0;
            player.reset();
            pipe.reset();
            resetChase();
            currentState = GameState.PLAYING;}}
    private void triggerGameOver() {
        currentState = GameState.GAME_OVER;
        if (score > highScore) {
            highScore = score;}}
    public void restartGame() {
        if (currentState == GameState.GAME_OVER) {
            score = 0;
            player.reset();
            pipe.reset();
            resetChase();
            currentState = GameState.PLAYING;}}
    public void returnToMenu() {
        initGame();}
    public GameState getCurrentState() {
        return currentState;}
    public int getScore() {
        return score;}
    public int getHighScore() {
        return highScore;}
    public boolean isPlaying() {
        return currentState == GameState.PLAYING;}
    public boolean isGameOver() {
        return currentState == GameState.GAME_OVER;}
    public boolean isInMenu() {
        return currentState == GameState.MAIN_MENU;}
    public boolean isBirdVisible() {
        return !isPlaying() || (invulnerableFrames / 5) % 2 == 0;
    }   
    }
}
