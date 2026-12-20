package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.GeneratePreset;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class GeneratePresetImpl implements GeneratePreset {
    private static final int TYPE_LIMIT = 11;
    private static final int SPAWN_COLUMNS = 3;
    private static final int FIELD_HEIGHT = 21;

    @Override
    public Army generate(List<Unit> unitList, int maxPoints) {
        List<Unit> templates = new ArrayList<>();
        for (Unit unit : unitList) {
            if (unit != null && unit.getCost() > 0) {
                templates.add(unit);
            }
        }
        templates.sort(GeneratePresetImpl::compareEfficiency);

        List<Unit> units = new ArrayList<>();
        Set<String> usedTypes = new HashSet<>();
        int remaining = Math.max(0, maxPoints);
        for (Unit template : templates) {
            int cost = template.getCost();
            int availableCells = SPAWN_COLUMNS * FIELD_HEIGHT - units.size();
            int count = Math.min(TYPE_LIMIT, Math.min(availableCells, remaining / cost));
            if (count == 0 || !usedTypes.add(template.getUnitType())) {
                continue;
            }

            for (int number = 1; number <= count; number++) {
                int position = units.size();
                units.add(new Unit(
                        template.getName() + " " + number, template.getUnitType(),
                        template.getHealth(), template.getBaseAttack(), cost,
                        template.getAttackType(), template.getAttackBonuses(), template.getDefenceBonuses(),
                        position % SPAWN_COLUMNS, position / SPAWN_COLUMNS));
            }
            remaining -= count * cost;
        }

        Army army = new Army(units);
        army.setPoints(Math.max(0, maxPoints) - remaining);
        return army;
    }

    private static int compareEfficiency(Unit first, Unit second) {
        int attackOrder = Long.compare(
                (long) second.getBaseAttack() * first.getCost(),
                (long) first.getBaseAttack() * second.getCost());
        if (attackOrder != 0) {
            return attackOrder;
        }

        int healthOrder = Long.compare(
                (long) second.getHealth() * first.getCost(),
                (long) first.getHealth() * second.getCost());
        return healthOrder != 0 ? healthOrder : Integer.compare(first.getCost(), second.getCost());
    }
}
