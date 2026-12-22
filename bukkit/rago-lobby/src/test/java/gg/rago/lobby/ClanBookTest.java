package gg.rago.lobby;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.ChatColor;
import org.junit.jupiter.api.Test;

/** The clans: made, invites, places, names, clans.yml, and the words of /clan. */
class ClanBookTest {

    private static final UUID ALICE = new UUID(0, 1);
    private static final UUID BOB = new UUID(0, 2);
    private static final UUID CAROL = new UUID(0, 3);
    private static final UUID DAVE = new UUID(0, 4);
    private static final long NOW = 1_000_000L;

    @Test
    void aClanHasAFreeNameAndTag() {
        assertTrue(ClanBook.validName("Sky Kings"));
        assertTrue(ClanBook.validName("abc"));
        assertFalse(ClanBook.validName("ab"), "too short");
        assertFalse(ClanBook.validName("Sixteen letters!"), "not a letter");
        assertFalse(ClanBook.validName("A name of seventeen"), "too long");
        assertFalse(ClanBook.validName("Sky  Kings"), "two spaces");
        assertFalse(ClanBook.validName(" Sky"), "a space first");
        assertTrue(ClanBook.validTag("SKY"));
        assertTrue(ClanBook.validTag("R4"));
        assertFalse(ClanBook.validTag("R"));
        assertFalse(ClanBook.validTag("RAGOS"));
        assertFalse(ClanBook.validTag("S K"));

        ClanBook book = new ClanBook();
        assertEquals(ClanBook.Result.NAME_INVALID, book.create(ALICE, "S", "SKY", NOW));
        assertEquals(ClanBook.Result.TAG_INVALID, book.create(ALICE, "Sky Kings", "S", NOW));
        assertEquals(ClanBook.Result.DONE, book.create(ALICE, "Sky Kings", "SKY", NOW));
        ClanBook.Clan sky = book.of(ALICE);
        assertNotNull(sky);
        assertEquals(ClanBook.Role.LEADER, sky.role(ALICE));
        assertEquals(ALICE, sky.leader());
        assertEquals(NOW, sky.created());
        assertEquals(ClanBook.Result.IN_A_CLAN, book.create(ALICE, "Other", "OTH", NOW), "one clan each");
        assertEquals(ClanBook.Result.NAME_TAKEN, book.create(BOB, "sky KINGS", "BOB", NOW), "the case aside");
        assertEquals(ClanBook.Result.TAG_TAKEN, book.create(BOB, "Bobs", "sky", NOW));
        assertSame(sky, book.find("SKY KINGS"));
        assertSame(sky, book.find("sky"), "by its tag");
        assertNull(book.find("nobody"));
        assertEquals(1, book.all().size());
    }

    @Test
    void theLeaderAndTheOfficersInviteForFiveMinutes() {
        ClanBook book = new ClanBook();
        book.create(ALICE, "Sky Kings", "SKY", NOW);
        ClanBook.Clan sky = book.of(ALICE);
        assertEquals(ClanBook.Result.NOT_IN_CLAN, book.invite(BOB, CAROL, NOW));
        assertEquals(ClanBook.Result.SELF, book.invite(ALICE, ALICE, NOW));
        assertEquals(ClanBook.Result.DONE, book.invite(ALICE, BOB, NOW));
        assertEquals(ClanBook.Result.ALREADY_INVITED, book.invite(ALICE, BOB, NOW + 1000));
        assertEquals(Collections.singletonList(sky), book.invitesOf(BOB, NOW));

        // another clan invites Bob too; he joins Sky Kings, the other invite goes
        book.create(DAVE, "Night Owls", "OWL", NOW);
        ClanBook.Clan owls = book.of(DAVE);
        assertEquals(ClanBook.Result.DONE, book.invite(DAVE, BOB, NOW));
        assertEquals(Arrays.asList(sky, owls), book.invitesOf(BOB, NOW));
        assertEquals(ClanBook.Result.DONE, book.accept(BOB, sky, NOW));
        assertEquals(ClanBook.Role.MEMBER, sky.role(BOB));
        assertTrue(book.invitesOf(BOB, NOW).isEmpty());
        assertEquals(ClanBook.Result.ALREADY_MEMBER, book.invite(ALICE, BOB, NOW));
        assertEquals(ClanBook.Result.IN_A_CLAN, book.invite(DAVE, BOB, NOW));
        assertEquals(ClanBook.Result.NOT_ALLOWED, book.invite(BOB, CAROL, NOW), "a member does not invite");

        // an officer invites; the invite ends after five minutes
        book.promote(ALICE, BOB);
        assertEquals(ClanBook.Result.DONE, book.invite(BOB, CAROL, NOW));
        long ended = NOW + ClanBook.INVITE_MILLIS;
        assertTrue(book.invitesOf(CAROL, ended).isEmpty());
        assertEquals(ClanBook.Result.NO_INVITE, book.accept(CAROL, sky, ended));
        List<ClanBook.Invite> told = book.expire(ended);
        assertEquals(1, told.size());
        assertEquals(BOB, told.get(0).from);
        assertEquals(CAROL, told.get(0).to);
        assertSame(sky, told.get(0).clan);
        assertTrue(book.expire(ended).isEmpty(), "told once");
        assertEquals(ClanBook.Result.DONE, book.invite(ALICE, CAROL, ended), "invited again");
        assertEquals(ClanBook.Result.DONE, book.deny(CAROL, sky, ended));
        assertEquals(ClanBook.Result.NO_INVITE, book.deny(CAROL, sky, ended));
        assertNull(book.of(CAROL));
    }

    @Test
    void aClanHasTwentyMembersAtMost() {
        ClanBook book = new ClanBook();
        book.create(ALICE, "Sky Kings", "SKY", NOW);
        ClanBook.Clan sky = book.of(ALICE);
        for (int i = 1; i < ClanBook.MAX_MEMBERS; i++) {
            UUID member = new UUID(1, i);
            assertEquals(ClanBook.Result.DONE, book.invite(ALICE, member, NOW));
            assertEquals(ClanBook.Result.DONE, book.accept(member, sky, NOW));
        }
        assertEquals(ClanBook.MAX_MEMBERS, sky.size());
        assertEquals(ClanBook.Result.FULL, book.invite(ALICE, BOB, NOW));

        // invited before it was full: still full when they answer
        ClanBook small = new ClanBook();
        small.create(ALICE, "Small", "SML", NOW);
        ClanBook.Clan clan = small.of(ALICE);
        small.invite(ALICE, BOB, NOW);
        for (int i = 1; i < ClanBook.MAX_MEMBERS; i++) {
            UUID member = new UUID(1, i);
            small.invite(ALICE, member, NOW);
            small.accept(member, clan, NOW);
        }
        assertEquals(ClanBook.Result.FULL, small.accept(BOB, clan, NOW));
    }

    @Test
    void thePlacesInTheClan() {
        ClanBook book = new ClanBook();
        book.create(ALICE, "Sky Kings", "SKY", NOW);
        ClanBook.Clan sky = book.of(ALICE);
        for (UUID member : Arrays.asList(BOB, CAROL, DAVE)) {
            book.invite(ALICE, member, NOW);
            book.accept(member, sky, NOW);
        }
        assertEquals(Arrays.asList(BOB, CAROL, DAVE), sky.members(ClanBook.Role.MEMBER), "in the order they joined");
        assertEquals(ClanBook.Result.NOT_ALLOWED, book.promote(BOB, CAROL), "the leader only");
        assertEquals(ClanBook.Result.DONE, book.promote(ALICE, BOB));
        assertEquals(ClanBook.Result.UNCHANGED, book.promote(ALICE, BOB), "already an officer");
        assertEquals(ClanBook.Result.UNCHANGED, book.demote(ALICE, CAROL), "not an officer");
        assertEquals(ClanBook.Result.NOT_MEMBER, book.promote(ALICE, new UUID(9, 9)));

        // an officer kicks a member, not another officer nor the leader; a member kicks nobody
        assertEquals(ClanBook.Result.NOT_ALLOWED, book.kick(CAROL, DAVE));
        assertEquals(ClanBook.Result.NOT_ALLOWED, book.kick(BOB, ALICE));
        assertEquals(ClanBook.Result.SELF, book.kick(BOB, BOB));
        assertEquals(ClanBook.Result.DONE, book.kick(BOB, DAVE));
        assertNull(book.of(DAVE));
        assertFalse(sky.has(DAVE));
        assertEquals(ClanBook.Result.DONE, book.kick(ALICE, BOB), "the leader kicks an officer");
        assertEquals(2, sky.size());

        // the leader leaves once they gave the clan away; the last one out disbands it
        assertEquals(ClanBook.Result.LEADER_LEAVES, book.leave(ALICE));
        assertEquals(ClanBook.Result.NOT_ALLOWED, book.transfer(CAROL, CAROL));
        assertEquals(ClanBook.Result.DONE, book.transfer(ALICE, CAROL));
        assertEquals(CAROL, sky.leader());
        assertEquals(ClanBook.Role.OFFICER, sky.role(ALICE));
        assertEquals(ClanBook.Result.DONE, book.leave(ALICE));
        assertEquals(ClanBook.Result.NOT_IN_CLAN, book.leave(ALICE));
        assertEquals(ClanBook.Result.DISBANDED, book.leave(CAROL));
        assertTrue(book.all().isEmpty());
        assertNull(book.find("SKY"));
    }

    @Test
    void theLeaderRenamesRetagsAndDisbands() {
        ClanBook book = new ClanBook();
        book.create(ALICE, "Sky Kings", "SKY", NOW);
        book.create(DAVE, "Night Owls", "OWL", NOW);
        ClanBook.Clan sky = book.of(ALICE);
        book.invite(ALICE, BOB, NOW);
        book.accept(BOB, sky, NOW);
        assertEquals(ClanBook.Result.NOT_ALLOWED, book.rename(BOB, "Bobs"));
        assertEquals(ClanBook.Result.NAME_TAKEN, book.rename(ALICE, "night owls"));
        assertEquals(ClanBook.Result.DONE, book.rename(ALICE, "SKY KINGS"), "its own name in other letters");
        assertEquals(ClanBook.Result.DONE, book.rename(ALICE, "Cloud Kings"));
        assertSame(sky, book.find("cloud kings"));
        assertNull(book.find("Sky Kings"));
        assertEquals(ClanBook.Result.TAG_TAKEN, book.retag(ALICE, "owl"));
        assertEquals(ClanBook.Result.TAG_INVALID, book.retag(ALICE, "CLOUDS"));
        assertEquals(ClanBook.Result.DONE, book.retag(ALICE, "CK"));
        assertSame(sky, book.find("ck"));

        // a disband takes its invites with it
        book.invite(ALICE, CAROL, NOW);
        assertEquals(ClanBook.Result.NOT_ALLOWED, book.disband(BOB));
        assertEquals(ClanBook.Result.DISBANDED, book.disband(ALICE));
        assertNull(book.of(ALICE));
        assertNull(book.of(BOB));
        assertTrue(book.invitesOf(CAROL, NOW).isEmpty());
        assertTrue(book.expire(NOW + ClanBook.INVITE_MILLIS).isEmpty(), "nothing left to tell");
        assertEquals(Collections.singletonList("Night Owls"), names(book));

        // the staff disband a clan (/clan forcedisband)
        book.remove(book.find("OWL"));
        assertTrue(book.all().isEmpty());
        assertNull(book.of(DAVE));
    }

    @Test
    void clansYmlWrittenAndReadAgain() throws Exception {
        ClanBook book = new ClanBook();
        book.create(ALICE, "Sky Kings", "SKY", NOW);
        ClanBook.Clan sky = book.of(ALICE);
        book.invite(ALICE, BOB, NOW);
        book.accept(BOB, sky, NOW);
        book.promote(ALICE, BOB);
        book.invite(ALICE, CAROL, NOW);
        book.accept(CAROL, sky, NOW);
        book.create(DAVE, "Night Owls", "OWL", NOW + 5);

        ClanBook read = ClanBook.fromYaml(book.toYaml());
        assertTrue(read.leftOut().isEmpty());
        assertEquals(Arrays.asList("Sky Kings", "Night Owls"), names(read));
        ClanBook.Clan again = read.find("SKY");
        assertEquals("Sky Kings", again.name());
        assertEquals(NOW, again.created());
        assertEquals(ALICE, again.leader());
        assertEquals(Collections.singletonList(BOB), again.members(ClanBook.Role.OFFICER));
        assertEquals(Collections.singletonList(CAROL), again.members(ClanBook.Role.MEMBER));
        assertSame(again, read.of(CAROL));
        assertEquals(book.toYaml(), read.toYaml(), "the same file again");
        assertTrue(ClanBook.fromYaml("").all().isEmpty(), "no file yet");
    }

    @Test
    void whatClansYmlHasThatCannotBeReadIsTold() throws Exception {
        String text = "clans:\n"
                + "  sky kings:\n"
                + "    nom: Sky Kings\n"
                + "    tag: SKY\n"
                + "    cree: 5\n"
                + "    membres:\n"
                + "      " + BOB + ": officier\n"
                + "      " + CAROL + ": chef\n"
                + "      " + DAVE + ": chef\n"
                + "      not-a-uuid: membre\n"
                + "  twice:\n"
                + "    nom: Twice\n"
                + "    tag: TWC\n"
                + "    membres:\n"
                + "      " + CAROL + ": chef\n"
                + "      " + ALICE + ": officier\n"
                + "  bad name:\n"
                + "    nom: B!\n"
                + "    tag: BAD\n"
                + "    membres:\n"
                + "      " + new UUID(5, 5) + ": chef\n";
        ClanBook book = ClanBook.fromYaml(text);
        ClanBook.Clan sky = book.find("Sky Kings");
        assertEquals(CAROL, sky.leader(), "the first leader");
        assertEquals(Arrays.asList(BOB, DAVE), sky.members(ClanBook.Role.OFFICER), "a second leader is an officer");
        ClanBook.Clan twice = book.find("TWC");
        assertEquals(ALICE, twice.leader(), "Carol already leads Sky Kings: the first officer leads");
        assertNull(book.find("BAD"));
        assertEquals(3, book.leftOut().size(), book.leftOut().toString());
        assertTrue(book.leftOut().get(0).contains("not-a-uuid"));
        assertTrue(book.leftOut().get(1).contains("already in another clan"));
        assertEquals("clan bad name", book.leftOut().get(2));
    }

    @Test
    void theWordsOfClan() {
        ClanBook book = new ClanBook();
        book.create(ALICE, "Sky Kings", "SKY", NOW);
        book.create(BOB, "Night Owls", "OWL", NOW);
        book.create(CAROL, "Apple Pie", "PIE", NOW);
        Map<String, Integer> wins = new HashMap<>();
        wins.put("Sky Kings", 10);
        wins.put("Night Owls", 50);
        wins.put("Apple Pie", 10);
        List<ClanBook.Clan> ranked = Clans.ranked(book.all(), clan -> wins.get(clan.name()));
        assertEquals("Night Owls", ranked.get(0).name(), "the most wins first");
        assertEquals("Apple Pie", ranked.get(1).name(), "a tie: by name");
        assertEquals("[SKY] Sky Kings", ChatColor.stripColor(Clans.title(book.find("SKY"))));
        assertEquals("[SKY]", ChatColor.stripColor(Clans.tag(book.find("SKY"))));
        for (ClanBook.Result result : ClanBook.Result.values()) {
            assertFalse(ChatColor.stripColor(Clans.why(result, null)).isEmpty(), result.name());
        }
        assertEquals("Bob is already in a clan.", ChatColor.stripColor(Clans.why(ClanBook.Result.IN_A_CLAN, ChatColor.GREEN + "Bob")));
        assertTrue(Clans.subcommands().containsAll(Arrays.asList("create", "invite", "accept", "leave", "info", "list", "chat")));
        assertTrue(Clans.subcommands().size() <= 16);
    }

    private static List<String> names(ClanBook book) {
        List<String> names = new java.util.ArrayList<>();
        for (ClanBook.Clan clan : book.all()) {
            names.add(clan.name());
        }
        return names;
    }
}
