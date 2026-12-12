package emu.grasscutter.game.leyline;

public final class StygianRounds {

    public enum Phase {
        PREPARE,
        BATTLE,
        COMPLETE,
        EXITED
    }

    private final boolean[] clearedRounds;
    private Phase phase = Phase.PREPARE;
    private int cleared;
    private int activeRound = 1;
    private int bossEntityId;

    public StygianRounds(int roundCount) {
        this.clearedRounds = new boolean[Math.max(1, roundCount)];
    }

    public synchronized Phase getPhase() {
        return this.phase;
    }

    public synchronized int getClearedCount() {
        return this.cleared;
    }

    public synchronized int getActiveRound() {
        return this.activeRound;
    }

    public synchronized int getBossEntityId() {
        return this.bossEntityId;
    }

    public int getRoundCount() {
        return this.clearedRounds.length;
    }

    public synchronized boolean isRoundCleared(int round) {
        return this.inRange(round) && this.clearedRounds[round - 1];
    }

    public synchronized boolean selectRound(int round) {
        if (this.phase != Phase.PREPARE || !this.inRange(round) || this.clearedRounds[round - 1]) {
            return false;
        }
        this.activeRound = round;
        return true;
    }

    public synchronized boolean startBattle(int bossEntityId) {
        if (this.phase != Phase.PREPARE
                || bossEntityId <= 0
                || this.clearedRounds[this.activeRound - 1]) {
            return false;
        }
        this.bossEntityId = bossEntityId;
        this.phase = Phase.BATTLE;
        return true;
    }

    public synchronized boolean onBossDefeated(int entityId) {
        if (this.phase != Phase.BATTLE || entityId != this.bossEntityId) {
            return false;
        }
        this.bossEntityId = 0;
        if (!this.clearedRounds[this.activeRound - 1]) {
            this.clearedRounds[this.activeRound - 1] = true;
            this.cleared++;
        }
        if (this.cleared >= this.clearedRounds.length) {
            this.phase = Phase.COMPLETE;
        } else {
            this.phase = Phase.PREPARE;
            this.activeRound = this.nextUnfinishedRound();
        }
        return true;
    }

    public synchronized boolean abortBattle() {
        if (this.phase != Phase.BATTLE) {
            return false;
        }
        this.bossEntityId = 0;
        this.phase = Phase.PREPARE;
        return true;
    }

    public synchronized void exit() {
        this.phase = Phase.EXITED;
        this.bossEntityId = 0;
    }

    private boolean inRange(int round) {
        return round >= 1 && round <= this.clearedRounds.length;
    }

    private int nextUnfinishedRound() {
        for (int i = 0; i < this.clearedRounds.length; i++) {
            if (!this.clearedRounds[i]) {
                return i + 1;
            }
        }
        return this.clearedRounds.length;
    }
}
