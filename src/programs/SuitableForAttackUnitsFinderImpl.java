package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.SuitableForAttackUnitsFinder;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SuitableForAttackUnitsFinderImpl implements SuitableForAttackUnitsFinder {
    @Override
    public List<Unit> getSuitableUnits(List<List<Unit>> unitsByRow, boolean isLeftArmyTarget) {
        int coveringOffset = isLeftArmyTarget ? -1 : 1;
        List<Unit> targets = new ArrayList<>();
        for (List<Unit> row : unitsByRow) {
            if (row == null) {
                continue;
            }

            Set<Integer> occupied = new HashSet<>();
            for (Unit unit : row) {
                if (isAlive(unit)) {
                    occupied.add(unit.getyCoordinate());
                }
            }

            for (Unit unit : row) {
                if (isAlive(unit) && !occupied.contains(unit.getyCoordinate() + coveringOffset)) {
                    targets.add(unit);
                }
            }
        }
        return targets;
    }

    private static boolean isAlive(Unit unit) {
        return unit != null && unit.isAlive() && unit.getHealth() > 0;
    }
}
