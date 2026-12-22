package gg.rago.bedwars;

import org.bukkit.configuration.ConfigurationSection;

/**
 * protect-our-base: the settings of Protect Our Base ({@link ProtectOurBaseGame}), in seconds,
 * minutes and points of a Core. Choices of Claude, to set in game with Abel. Each one missing takes
 * its value in {@link #DEFAULT}; one out of its bounds makes config.yml invalid.
 */
final class ProtectOurBaseRules {

    /** The keys of the six timed events, in minutes, as those of a game (evenements:). */
    static final String[] EVENT_KEYS = {"diamant-2", "emeraude-2", "diamant-3", "emeraude-3", "fin-des-lits", "fin-de-partie"};

    static final ProtectOurBaseRules DEFAULT = new ProtectOurBaseRules(90, 2, 2, 1, 2, 45, 20, 4, 30 * 60, 60,
            new int[] {7 * 60, 12 * 60, 17 * 60, 22 * 60, 40 * 60, 50 * 60});

    /** The fortification at the start, the Veils up and no fight (fortification-secondes; 0: none). */
    final int fortifySeconds;
    /** How many times faster the forges go during the fortification (forge-fortification). */
    final int fortifyForge;
    /** The points of a Core: so many (coeur-pv-base)... */
    final int coreBase;
    /** ...and so many more for each player of its team (coeur-pv-par-joueur): 3 in 1v1, 6 in 4v4 by default. */
    final int corePerPlayer;
    /** The points each tier of Core Plating adds (blindage-pv). */
    final int platingPoints;
    /** Core Mending gives a point back every so many seconds (reparation-secondes)... */
    final int mendSeconds;
    /** ...once no enemy has hit the Core for so many seconds (reparation-calme-secondes). */
    final int mendQuietSeconds;
    /** At least so many seconds between two "Core under attack" titles of a team (alerte-secondes). */
    final int alertSeconds;
    /** When the Core Decay starts, in seconds of game (usure-minutes, in minutes)... */
    final int decayAt;
    /** ...a point less for every Core every so many seconds from then (usure-secondes). */
    final int decayEverySeconds;
    /**
     * The six timed events, in seconds of game (evenements:, in minutes): the tiers of the
     * generators, the collapse of every Core (fin-des-lits), the end in a draw.
     */
    private final int[] events;

    ProtectOurBaseRules(int fortifySeconds, int fortifyForge, int coreBase, int corePerPlayer, int platingPoints,
            int mendSeconds, int mendQuietSeconds, int alertSeconds, int decayAt, int decayEverySeconds, int[] events) {
        this.fortifySeconds = fortifySeconds;
        this.fortifyForge = fortifyForge;
        this.coreBase = coreBase;
        this.corePerPlayer = corePerPlayer;
        this.platingPoints = platingPoints;
        this.mendSeconds = mendSeconds;
        this.mendQuietSeconds = mendQuietSeconds;
        this.alertSeconds = alertSeconds;
        this.decayAt = decayAt;
        this.decayEverySeconds = decayEverySeconds;
        this.events = events.clone();
    }

    /** The six timed events, in seconds of game. */
    int[] events() {
        return events.clone();
    }

    /** The points of the Core of a team of so many players at the start. */
    int corePoints(int players) {
        return coreBase + corePerPlayer * Math.max(1, players);
    }

    /** protect-our-base: see the fields ({@link #DEFAULT} for each one missing). */
    static ProtectOurBaseRules read(ConfigurationSection config) {
        ProtectOurBaseRules base = DEFAULT;
        String at = "protect-our-base";
        int[] events = new int[EVENT_KEYS.length];
        int previous = 0;
        for (int i = 0; i < EVENT_KEYS.length; i++) {
            String path = at + ".evenements." + EVENT_KEYS[i];
            double minutes = config.getDouble(path, base.events[i] / 60.0);
            events[i] = (int) Math.round(minutes * 60);
            if (events[i] <= previous || minutes > 180) {
                throw new IllegalArgumentException(path + ": in minutes of game, after the event above and 180 at most");
            }
            previous = events[i];
        }
        String decayPath = at + ".usure-minutes";
        double decayMinutes = config.getDouble(decayPath, base.decayAt / 60.0);
        int decayAt = (int) Math.round(decayMinutes * 60);
        if (decayAt <= 0 || decayAt >= events[4]) {
            throw new IllegalArgumentException(decayPath + ": in minutes of game, before the collapse of the Cores (fin-des-lits)");
        }
        int fortify = BedwarsSettings.bounded(config, at + ".fortification-secondes", base.fortifySeconds, 0, 300);
        if (fortify >= events[0]) {
            throw new IllegalArgumentException(at + ".fortification-secondes: over before the first event (diamant-2)");
        }
        return new ProtectOurBaseRules(
                fortify,
                BedwarsSettings.bounded(config, at + ".forge-fortification", base.fortifyForge, 1, 4),
                BedwarsSettings.bounded(config, at + ".coeur-pv-base", base.coreBase, 1, 20),
                BedwarsSettings.bounded(config, at + ".coeur-pv-par-joueur", base.corePerPlayer, 0, 5),
                BedwarsSettings.bounded(config, at + ".blindage-pv", base.platingPoints, 1, 5),
                BedwarsSettings.bounded(config, at + ".reparation-secondes", base.mendSeconds, 10, 300),
                BedwarsSettings.bounded(config, at + ".reparation-calme-secondes", base.mendQuietSeconds, 5, 120),
                BedwarsSettings.bounded(config, at + ".alerte-secondes", base.alertSeconds, 1, 30),
                decayAt,
                BedwarsSettings.bounded(config, at + ".usure-secondes", base.decayEverySeconds, 10, 600),
                events);
    }
}
