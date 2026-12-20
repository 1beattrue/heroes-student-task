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
        occupied[start] = false;
        occupied[target] = false;

        Search fromStart = new Search(start);
        Search fromTarget = new Search(target);
        while (fromStart.hasFrontier() && fromTarget.hasFrontier()) {
            int meeting = fromStart.frontierSize() <= fromTarget.frontierSize()
                    ? fromStart.expandLayer(fromTarget, occupied)
                    : fromTarget.expandLayer(fromStart, occupied);
            if (meeting != UNVISITED) {
                return reconstruct(fromStart, fromTarget, meeting);
            }
        }
        return List.of();
    }

    private static int cellOf(Unit unit) {
        int x = unit.getxCoordinate();
        int y = unit.getyCoordinate();
        return x >= 0 && x < WIDTH && y >= 0 && y < HEIGHT ? y * WIDTH + x : UNVISITED;
    }

    private static List<Edge> reconstruct(Search fromStart, Search fromTarget, int meeting) {
        List<Edge> path = new ArrayList<>();
        for (int cell = meeting; ; cell = fromStart.previous[cell]) {
            path.add(edgeAt(cell));
            if (cell == fromStart.origin) {
                break;
            }
        }
        Collections.reverse(path);

        int cell = meeting;
        while (cell != fromTarget.origin) {
            cell = fromTarget.previous[cell];
            path.add(edgeAt(cell));
        }
        return path;
    }

    private static Edge edgeAt(int cell) {
        return new Edge(cell % WIDTH, cell / WIDTH);
    }

    private static final class Search {
        private final int origin;
        private final int[] previous = new int[CELL_COUNT];
        private final int[] queue = new int[CELL_COUNT];
        private int head;
        private int tail = 1;

        Search(int origin) {
            this.origin = origin;
            Arrays.fill(previous, UNVISITED);
            previous[origin] = origin;
            queue[0] = origin;
        }

        boolean hasFrontier() {
            return head < tail;
        }

        int frontierSize() {
            return tail - head;
        }

        int expandLayer(Search other, boolean[] occupied) {
            int layerEnd = tail;
            while (head < layerEnd) {
                int cell = queue[head++];
                if (other.previous[cell] != UNVISITED) {
                    return cell;
                }

                int x = cell % WIDTH;
                int y = cell / WIDTH;
                for (int nextY = Math.max(0, y - 1); nextY <= Math.min(HEIGHT - 1, y + 1); nextY++) {
                    for (int nextX = Math.max(0, x - 1); nextX <= Math.min(WIDTH - 1, x + 1); nextX++) {
                        int next = nextY * WIDTH + nextX;
                        if (occupied[next] || previous[next] != UNVISITED) {
                            continue;
                        }

                        previous[next] = cell;
                        if (other.previous[next] != UNVISITED) {
                            return next;
                        }
                        queue[tail++] = next;
                    }
                }
            }
            return UNVISITED;
        }
    }
}
