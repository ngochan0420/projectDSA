# Reactive NPC Pathfinding Sandbox (Flappy Bird + Hawk)

Course project for **Algorithms & Data Structures** (International University, VNU-HCM), Group 04.
Topic **A09 - Reactive NPC Pathfinding Sandbox**.

A Flappy Bird game extended with a **hawk that chases the bird**. The hawk finds its way with
path-finding on a hidden grid that is kept in sync with the pipes (the hawk itself is part of the
planned work, see the project status). Pipes move, so the map changes
while the game runs and the routes have to be recomputed. The code compares route finders and
shows how a per-frame time budget is shared between many agents.

## Algorithms and data structures

| Part | What it does | File |
|---|---|---|
| Dijkstra | Baseline route finder and test oracle (exact minimum cost) | `pathfinding/DijkstraPathFinder.java` |
| FrameScheduler | Serves route queries of many agents first come, first served inside a per-frame time budget | `pathfinding/FrameScheduler.java` |
| Hidden grid | Converts pipe positions (pixels) into blocked / free cells and reports changed cells | `GameGrid.java`, `pathfinding/Grid.java` |
| Map loader | Reads ASCII (`.txt`) and cost (`.csv`) maps | `pathfinding/MapLoader.java` |

The report also covers A* with the Manhattan heuristic, a hand-written binary `MinHeap`, and the
re-planning strategies (Replan Full, Replan Check). See the project status below.

## Project layout

```
flappy-bird/
  App.java, GamePanel.java, GameManager.java   game window, loop and rules
  Player.java, Pipe.java, AssetManager.java    bird, pipes, images
  GameGrid.java                                hidden grid synchronised with the pipes
  pathfinding/                                 Cell, Grid, PathResult, PathFinder,
                                               DijkstraPathFinder, FrameScheduler, MapLoader
  maps/                                        test maps (simple, swamp, no_path, costs.csv)
  images/                                      game sprites
```

### Map format

- ASCII map (`.txt`): `.` free cell (cost 1), `~` expensive cell (cost 4), a digit `1`-`9` a cell with that cost, `#` blocked cell.
- Cost map (`.csv`): one integer per cell, `-1` = blocked, `1`-`1000` = movement cost.

## How to build and run

Requirements: **JDK 16 or newer** (the code uses records). The game loads sprites from the
`images/` folder, so run it from inside `flappy-bird/`.

```powershell
cd flappy-bird
javac -d out App.java AssetManager.java GameGrid.java GameManager.java GamePanel.java Pipe.java Player.java pathfinding/*.java
java -cp out App
```

Controls: **Space** makes the bird flap. The game ends when the bird hits a pipe or the ground.

The folder also contains a NetBeans project (`nbproject/`, `build.xml`); it can be opened and run
from NetBeans as well.

## Project status

Implemented in this repository: the repaired Flappy Bird game, the hidden grid synchronised with the pipes,
`Grid`/`Cell`/`PathResult`, `MapLoader`, Dijkstra, and the `FrameScheduler`.

Described in the report but not yet in this repository: the hawk and its simulation loop (chase and game over when
caught), A*, `MinHeap`, the re-planning strategies, `BenchmarkMain`, `MapGenerator` and `CorrectnessTest`.
Add them under `flappy-bird/pathfinding/` (or a `test/` folder) when they are pushed.

## Team

Group 04: Phan Thi Ngoc Han (leader), Thai Quang, Nguyen Minh Thanh, Nguyen Minh Tung,
Tran Nguyen Quoc Tuan. Instructor: MSc. Thai Trung Tin.

