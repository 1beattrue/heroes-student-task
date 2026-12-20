import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.Program;
import programs.GeneratePresetImpl;
import programs.SimulateBattleImpl;
import programs.SuitableForAttackUnitsFinderImpl;
import programs.UnitTargetPathFinderImpl;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class ProjectTest {
    public static void main(String[] args) throws Exception {
        checksBudgetAndFormation();
        checksTargetsOnBothSides();
        checksShortestPaths();
        checksTurnOrderAndCasualties();
        checksBattleEndsWhenNobodyCanAct();
        System.out.println("Все проверки пройдены");
    }

    private static void checksBudgetAndFormation() {
        Unit sturdy = unit("sturdy", 30, 20, 10, 12, 12);
        Unit fragile = unit("fragile", 20, 20, 10, 10, 10);
        Unit cheap = unit("cheap", 10, 4, 3, 10, 10);
        var generator = new GeneratePresetImpl();
        Army army = generator.generate(List.of(cheap, fragile, sturdy), 114);

        Map<String, Integer> counts = new LinkedHashMap<>();
        long cells = army.getUnits().stream()
                .map(u -> u.getxCoordinate() + ":" + u.getyCoordinate())
                .distinct().count();
        for (Unit unit : army.getUnits()) {
            counts.merge(unit.getUnitType(), 1, Integer::sum);
            check(unit.getxCoordinate() >= 0 && unit.getxCoordinate() < 3, "левая зона");
        }
        check(army.getPoints() == 113, "точки армии");
        check(cells == army.getUnits().size(), "у каждого юнита своя клетка");
        check(counts.get("sturdy") == 11 && counts.get("cheap") == 1, "лимит типа и остаток бюджета");
        check(army.getUnits().get(0) != sturdy && sturdy.getxCoordinate() == 12, "шаблон не меняется");
        check(generator.generate(List.of(cheap), 2).getUnits().isEmpty(), "недостаточный бюджет");
    }

    private static void checksTargetsOnBothSides() {
        Unit low = unit("low", 1, 1, 1, 0, 0);
        Unit middle = unit("middle", 1, 1, 1, 0, 1);
        Unit high = unit("high", 1, 1, 1, 0, 2);
        Unit otherRow = unit("other", 1, 1, 1, 1, 1);
        var finder = new SuitableForAttackUnitsFinderImpl();
        var rows = List.of(List.of(high, low, middle), List.of(otherRow), List.<Unit>of());
        check(finder.getSuitableUnits(rows, true).equals(List.of(low, otherRow)), "сосед слева");
        check(finder.getSuitableUnits(rows, false).equals(List.of(high, otherRow)), "сосед справа");
        middle.setAlive(false);
        check(finder.getSuitableUnits(rows, true).equals(List.of(high, low, otherRow)),
                "погибший юнит освобождает соседние клетки");
    }

    private static void checksShortestPaths() {
        Unit start = unit("start", 1, 1, 1, 0, 0);
        Unit end = unit("end", 1, 1, 1, 3, 3);
        Unit blocker = unit("blocker", 1, 1, 1, 1, 1);
        var pathFinder = new UnitTargetPathFinderImpl();
        List<Edge> direct = pathFinder.getTargetPath(start, end, List.of(start, end));
        check(direct.size() == 4 && at(direct.get(0), 0, 0) && at(direct.get(3), 3, 3),
                "кратчайший путь по диагонали включает оба конца");

        List<Edge> detour = pathFinder.getTargetPath(start, end, List.of(start, end, blocker));
        check(detour.size() == 5 && detour.stream().noneMatch(edge -> at(edge, 1, 1)), "обход препятствия");

        Unit blockerX = unit("blockerX", 1, 1, 1, 1, 0);
        Unit blockerY = unit("blockerY", 1, 1, 1, 0, 1);
        check(pathFinder.getTargetPath(start, end, List.of(blocker, blockerX, blockerY)).isEmpty(),
                "изолированная клетка");
        blocker.setAlive(false);
        check(pathFinder.getTargetPath(start, end, List.of(blocker, blockerX, blockerY)).size() == 4,
                "погибший юнит не препятствие");
        check(pathFinder.getTargetPath(start, start, List.of(start)).size() == 1, "путь в свою клетку");
    }

    private static void checksTurnOrderAndCasualties() throws Exception {
        Unit playerFast = unit("playerFast", 10, 9, 1, 25, 0);
        Unit playerSlow = unit("playerSlow", 10, 2, 1, 25, 1);
        Unit computerFast = unit("computerFast", 10, 8, 1, 0, 0);
        Unit computerSlow = unit("computerSlow", 10, 3, 1, 0, 1);
        List<String> log = new ArrayList<>();
        playerFast.setProgram(action(playerFast, () -> {
            computerFast.setHealth(0);
            return computerFast;
        }));
        computerFast.setProgram(action(computerFast, () -> {
            throw new AssertionError("Погибший юнит получил ход");
        }));
        computerSlow.setProgram(action(computerSlow, () -> null));
        playerSlow.setProgram(action(playerSlow, () -> {
            computerSlow.setHealth(0);
            return computerSlow;
        }));

        SimulateBattleImpl battle = withLog(log);
        battle.simulate(new Army(List.of(playerSlow, playerFast)), new Army(List.of(computerSlow, computerFast)));
        check(log.equals(List.of("playerFast→computerFast", "computerSlow→—", "playerSlow→computerSlow")),
                "сортировка, пропуск погибшего, чередование и запись атаки без цели");
        check(!computerFast.isAlive() && !computerSlow.isAlive(), "ноль здоровья выключает юнита");
    }

    private static void checksBattleEndsWhenNobodyCanAct() throws Exception {
        Unit left = unit("left", 10, 1, 1, 25, 0);
        Unit right = unit("right", 10, 1, 1, 0, 0);
        List<String> log = new ArrayList<>();
        left.setProgram(action(left, () -> null));
        right.setProgram(action(right, () -> null));
        withLog(log).simulate(new Army(List.of(left)), new Army(List.of(right)));
        check(log.equals(List.of("left→—", "right→—")), "остановка после раунда без изменений");

        log.clear();
        left.setProgram(action(left, () -> {
            left.setHealth(0);
            right.setHealth(0);
            return right;
        }));
        withLog(log).simulate(new Army(List.of(left)), new Army(List.of(right)));
        check(log.equals(List.of("left→right")) && !left.isAlive() && !right.isAlive(),
                "обе стороны потеряли последних юнитов в одном ходе");

        log.clear();
        withLog(log).simulate(new Army(), new Army(List.of(right)));
        check(log.isEmpty(), "пустая армия не запускает раунд");
    }

    private static SimulateBattleImpl withLog(List<String> log) throws ReflectiveOperationException {
        SimulateBattleImpl battle = new SimulateBattleImpl();
        Field field = SimulateBattleImpl.class.getDeclaredField("printBattleLog");
        field.setAccessible(true);
        field.set(battle, (PrintBattleLog) (unit, target) ->
                log.add(unit.getName() + "→" + (target == null ? "—" : target.getName())));
        return battle;
    }

    private static Program action(Unit unit, Supplier<Unit> attack) {
        return new Program(unit, null, null, null) {
            @Override
            public Unit attack() {
                return attack.get();
            }
        };
    }

    private static Unit unit(String name, int health, int attack, int cost, int x, int y) {
        return new Unit(name, name, health, attack, cost, "test", Map.of(), Map.of(), x, y);
    }

    private static boolean at(Edge edge, int x, int y) {
        return edge.getX() == x && edge.getY() == y;
    }

    private static void check(boolean condition, String reason) {
        if (!condition) {
            throw new AssertionError(reason);
        }
    }
}
