package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.UnitTargetPathFinder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class UnitTargetPathFinderImpl implements UnitTargetPathFinder {
    private static final int WIDTH = 27;
    private static final int HEIGHT = 21;
    private static final int CELL_COUNT = WIDTH * HEIGHT;
    private static final int UNVISITED = -1;

    @Override
    public List<Edge> getTargetPath(Unit attackUnit, Unit targetUnit, List<Unit> existingUnitList) {
        if (attackUnit == null || targetUnit == null) {
            return List.of();
        }

        int start = cellOf(attackUnit);
        int target = cellOf(targetUnit);
        if (start == UNVISITED || target == UNVISITED) {
            return List.of();
        }

        boolean[] occupied = new boolean[CELL_COUNT];
        for (Unit unit : existingUnitList) {
            if (unit == null || !unit.isAlive() || unit.getHealth() <= 0) {
                continue;
            }
            int position = cellOf(unit);
            if (position != UNVISITED) {
                occupied[position] = true;
            }
        }
        occupied[target] = false;

        int[] previous = new int[CELL_COUNT];
        Arrays.fill(previous, UNVISITED);
        previous[start] = start;

        int[] queue = new int[CELL_COUNT];
        queue[0] = start;
        int tail = 1;
        for (int head = 0; head < tail; head++) {
            int cell = queue[head];
            if (cell == target) {
                return reconstruct(previous, start, target);
            }

            int x = cell % WIDTH;
            int y = cell / WIDTH;
            for (int nextY = Math.max(0, y - 1); nextY <= Math.min(HEIGHT - 1, y + 1); nextY++) {
                for (int nextX = Math.max(0, x - 1); nextX <= Math.min(WIDTH - 1, x + 1); nextX++) {
                    int next = nextY * WIDTH + nextX;
                    if (previous[next] == UNVISITED && !occupied[next]) {
                        previous[next] = cell;
                        queue[tail++] = next;
                    }
                }
            }
        }
        return List.of();
    }

    private static int cellOf(Unit unit) {
        int x = unit.getxCoordinate();
        int y = unit.getyCoordinate();
        return x >= 0 && x < WIDTH && y >= 0 && y < HEIGHT ? y * WIDTH + x : UNVISITED;
    }

    private static List<Edge> reconstruct(int[] previous, int start, int target) {
        List<Edge> path = new ArrayList<>();
        for (int cell = target; cell != start; cell = previous[cell]) {
            path.add(new Edge(cell % WIDTH, cell / WIDTH));
        }
        path.add(new Edge(start % WIDTH, start / WIDTH));
        Collections.reverse(path);
        return path;
    }
}
