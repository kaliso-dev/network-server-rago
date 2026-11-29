package gg.rago.game;

import java.util.List;

/**
 * Rounds where the teams change (Abel, 29/11: « des mods 2v2 a 3 »): the 1v2 in turn
 * ({@link LoneRotation}) and the 2v2 where each plays with each ({@link PairRotation}). Each
 * round has two teams; its winners score; after the last round, the most points win. What a game
 * needs to play them, whichever they are.
 */
public interface TeamRounds<T> {

    /** The players, in their order. */
    List<T> players();

    /** The round being played, from 1. */
    int round();

    int rounds();

    /** True once the last round has been played. */
    boolean over();

    /** The two teams of this round. */
    List<List<T>> teams();

    /** This round won by the team 0 or 1 of {@link #teams()}; null: nobody won it. Returns true if it was the last. */
    boolean wonBy(Integer team);

    /** The points of this player. */
    int points(T player);

    /** The players from the best. */
    List<T> top();

    /** Who wins the game among these players still in it: the best, all of them if they are level. */
    List<T> winners(List<T> among);

    /** True if these players (two or more) are level: nobody beat anyone. */
    boolean draw(List<T> among);
}
