package gg.rago.bedwars;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What the teams of Sky Claim hold over the void, without a server: each block of wool a player
 * placed in their team's colour (a claim), and what the claims pay at a pulse.
 *
 * <p>What counts (the choice of Claude, to confirm with Abel): a square of the Field, the column
 * (x, z), is covered by a team when a block of its wool stands in it over the void
 * ({@link SkyClaimMap#counts}); each square covered pays its team once at each pulse, whatever the
 * blocks of the team's wool in it. So a pillar or a wall is worth one square, a bridge one square a
 * block: the bridge is the score. Both teams may cover the same square (on two heights): only
 * erasing (shears, fireballs, TNT) takes a square back. A second layer under a bridge costs wool and
 * pays nothing, but keeps the squares when the first one is blown up.
 */
final class SkyClaimTerritory {

    /** A block of wool a player placed in their team's colour. */
    static final class Claim {
        /** The index of the team in the game. */
        final int team;
        final UUID placer;

        Claim(int team, UUID placer) {
            this.team = team;
            this.placer = placer;
        }
    }

    /** True if the block at this place still stands in the wool of this team. */
    interface Stands {
        boolean stands(int x, int y, int z, int team);
    }

    /** What one pulse pays. */
    static final class Pulse {
        /** For each team: the squares it covers... */
        final int[] squares;
        /** ...and the points they pay now. */
        final long[] income;
        /** The points each player's blocks paid (a square goes to the player of its first block). */
        final Map<UUID, Long> earned = new HashMap<>();
        /** For each zone (the Crown, the Eyrie, the Hollow: {@link SkyClaimMap#CROWN} - 1...) and team, its squares there. */
        final int[][] zones;

        Pulse(int teams) {
            squares = new int[teams];
            income = new long[teams];
            zones = new int[3][teams];
        }
    }

    private final Map<Long, Claim> claims = new LinkedHashMap<>();

    /** A player placed a block of their team's wool here. */
    void claim(int x, int y, int z, int team, UUID placer) {
        claims.put(Instance.key(x, y, z), new Claim(team, placer));
    }

    /** The block here went (broken, blown up): its claim, or null when it was none. */
    Claim remove(int x, int y, int z) {
        return claims.remove(Instance.key(x, y, z));
    }

    Claim at(int x, int y, int z) {
        return claims.get(Instance.key(x, y, z));
    }

    int size() {
        return claims.size();
    }

    /** The claims whose block no longer stands in its team's wool go (whatever took it). */
    void check(Stands stands) {
        for (Iterator<Map.Entry<Long, Claim>> it = claims.entrySet().iterator(); it.hasNext();) {
            Map.Entry<Long, Claim> entry = it.next();
            long key = entry.getKey();
            if (!stands.stands(Instance.xOf(key), Instance.yOf(key), Instance.zOf(key), entry.getValue().team)) {
                it.remove();
            }
        }
    }

    /**
     * What the claims pay now, for this many teams: each square of the Field a team covers pays
     * its weight (the Crown crownWeight, the Eyrie and the Hollow sideWeight, any other 1) times
     * multiplier (the final minute).
     */
    Pulse pulse(int teams, int crownWeight, int sideWeight, int multiplier) {
        List<Map<Long, UUID>> covered = new ArrayList<>(teams);
        for (int team = 0; team < teams; team++) {
            covered.add(new LinkedHashMap<Long, UUID>());
        }
        for (Map.Entry<Long, Claim> entry : claims.entrySet()) {
            long key = entry.getKey();
            Claim claim = entry.getValue();
            int x = Instance.xOf(key);
            int z = Instance.zOf(key);
            if (claim.team < 0 || claim.team >= teams || !SkyClaimMap.counts(x, Instance.yOf(key), z)) {
                continue;
            }
            Map<Long, UUID> squares = covered.get(claim.team);
            long column = Instance.key(x, 0, z);
            if (!squares.containsKey(column)) {
                squares.put(column, claim.placer);
            }
        }
        Pulse pulse = new Pulse(teams);
        for (int team = 0; team < teams; team++) {
            for (Map.Entry<Long, UUID> square : covered.get(team).entrySet()) {
                int x = Instance.xOf(square.getKey());
                int z = Instance.zOf(square.getKey());
                long points = (long) SkyClaimMap.weight(x, z, crownWeight, sideWeight) * multiplier;
                pulse.squares[team]++;
                pulse.income[team] += points;
                UUID placer = square.getValue();
                if (placer != null) {
                    Long before = pulse.earned.get(placer);
                    pulse.earned.put(placer, before == null ? points : before + points);
                }
                int zone = SkyClaimMap.zoneOf(x, z);
                if (zone != SkyClaimMap.NONE) {
                    pulse.zones[zone - 1][team]++;
                }
            }
        }
        return pulse;
    }

    /** The team holding a zone with these squares of each team in it: the one with the most, or -1 (none there, or level). */
    static int holder(int[] squares) {
        int best = -1;
        boolean level = false;
        for (int team = 0; team < squares.length; team++) {
            if (squares[team] <= 0) {
                continue;
            }
            if (best < 0 || squares[team] > squares[best]) {
                best = team;
                level = false;
            } else if (squares[team] == squares[best]) {
                level = true;
            }
        }
        return level ? -1 : best;
    }
}
