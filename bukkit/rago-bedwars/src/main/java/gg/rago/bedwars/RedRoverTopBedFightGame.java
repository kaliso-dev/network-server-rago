package gg.rago.bedwars;

import gg.rago.game.RedRoverRotation;
import java.util.List;
import java.util.Random;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/**
 * Red Rover Top BedFight (Abel, 29/11: « des mods 2v2 a 3 »): the Red Rover of Top Bridge
 * ({@link RedRoverTopBridgeGame}: three players in 1v1 in turn, who waits watches), each 1v1
 * played as Top Bed Fight on the bridge of the owner's map ({@link TopBedFightGame}): the spawns
 * of the map at its ends, the bridge that breaks, nobody behind the block at either end, the
 * mode's kit in leather armour; rounds of one life, the first to
 * red-rover.points-par-1v1-top-bed-fight rounds won (RagoPractice's config.yml) wins the 1v1.
 * Main thread only.
 */
final class RedRoverTopBedFightGame extends RedRoverTopBridgeGame {

    /** The key of the rounds that win a 1v1, in red-rover of RagoPractice's config.yml. */
    static final String ROUNDS_KEY = "points-par-1v1-top-bed-fight";

    RedRoverTopBedFightGame(RagoBedwars plugin, BedwarsHost host, Instance instance, String modeId, String modeName,
            List<List<Player>> sides, RedRoverRotation.Settings rover, int roundsPer1v1, Random random) {
        super(plugin, host, instance, modeId, modeName, sides, rover, roundsPer1v1, random);
    }

    /** No platform: the map has its bridge. */
    @Override
    boolean hasTopBridge() {
        return false;
    }

    /** The countdown of Top Bed Fight before each round. */
    @Override
    int roundCountdown() {
        return ROUND_COUNTDOWN;
    }

    /** Nothing to build for a round: the rollback has made the map's bridge whole again. */
    @Override
    void buildFight() {
    }

    @Override
    void removeUnusedBeds() {
        TopBedFightGame.bedsStay(this);
    }

    @Override
    void giveKit(Player player, Gamer gamer) {
        TopBedFightGame.giveKit(this, player, gamer, null);
    }

    @Override
    String cannotBuildAt(Block block) {
        return TopBedFightGame.cannotBuildAt(this, block);
    }

    @Override
    boolean breaksMap(Block block) {
        return TopBedFightGame.breaksMap(this, block);
    }

    @Override
    Location keepIn(Player player, Location from, Location to) {
        return TopBedFightGame.keepIn(this, player, from, to);
    }

    /** The countdown before each round of a 1v1, as in Top Bed Fight. */
    static final int ROUND_COUNTDOWN = TopBedFightGame.ROUND_COUNTDOWN;
}
