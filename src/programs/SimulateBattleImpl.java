package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.SimulateBattle;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class SimulateBattleImpl implements SimulateBattle {
    private static final Comparator<Unit> TURN_ORDER =
            Comparator.comparingInt(Unit::getBaseAttack).reversed();

    // Стенд подставляет свой журнал при загрузке этого класса.
    private PrintBattleLog printBattleLog = (unit, target) -> {};

    @Override
    public void simulate(Army playerArmy, Army computerArmy) throws InterruptedException {
        Set<Unit> player = livingUnits(playerArmy);
        Set<Unit> computer = livingUnits(computerArmy);
        while (!player.isEmpty() && !computer.isEmpty()) {
            List<UnitState> startOfRound = snapshot(player, computer);
            Deque<Unit> playerTurns = roundTurns(player);
            Deque<Unit> computerTurns = roundTurns(computer);
            while (!playerTurns.isEmpty() || !computerTurns.isEmpty()) {
                takeTurn(playerTurns, player, computer);
                if (player.isEmpty() || computer.isEmpty()) {
                    return;
                }
                takeTurn(computerTurns, computer, player);
                if (player.isEmpty() || computer.isEmpty()) {
                    return;
                }
            }
            if (startOfRound.equals(snapshot(player, computer))) {
                return;
            }
        }
    }

    private void takeTurn(Deque<Unit> turns, Set<Unit> allies, Set<Unit> opponents)
            throws InterruptedException {
        while (!turns.isEmpty()) {
            Unit unit = turns.removeFirst();
            if (!allies.contains(unit)) {
                continue;
            }
            if (!canAct(unit)) {
                allies.remove(unit);
                continue;
            }
            if (Thread.currentThread().isInterrupted()) {
                throw new InterruptedException("Battle interrupted");
            }

            Unit target = unit.getProgram().attack();
            printBattleLog.printBattleLog(unit, target);
            removeDefeated(unit, allies);
            if (target != null && target != unit) {
                removeDefeated(target, opponents);
            }
            return;
        }
    }

    private static void removeDefeated(Unit unit, Set<Unit> army) {
        if (!canAct(unit)) {
            if (unit.getHealth() <= 0) {
                unit.setAlive(false);
            }
            army.remove(unit);
        }
    }

    private static Set<Unit> livingUnits(Army army) {
        Set<Unit> living = new LinkedHashSet<>();
        for (Unit unit : army.getUnits()) {
            if (canAct(unit)) {
                living.add(unit);
            }
        }
        return living;
    }

    private static boolean canAct(Unit unit) {
        return unit != null && unit.isAlive() && unit.getHealth() > 0 && unit.getProgram() != null;
    }

    private static Deque<Unit> roundTurns(Set<Unit> living) {
        List<Unit> order = new ArrayList<>(living);
        order.sort(TURN_ORDER);
        return new ArrayDeque<>(order);
    }

    private static List<UnitState> snapshot(Set<Unit> player, Set<Unit> computer) {
        List<UnitState> snapshot = new ArrayList<>(player.size() + computer.size());
        for (Unit unit : player) {
            snapshot.add(new UnitState(unit));
        }
        for (Unit unit : computer) {
            snapshot.add(new UnitState(unit));
        }
        return snapshot;
    }

    private record UnitState(Unit unit, int health, int x, int y) {
        UnitState(Unit unit) {
            this(unit, unit.getHealth(), unit.getxCoordinate(), unit.getyCoordinate());
        }
    }
}
