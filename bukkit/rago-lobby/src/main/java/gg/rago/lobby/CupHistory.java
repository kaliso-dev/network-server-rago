package gg.rago.lobby;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * coupe-rago.yml in the lobby's folder: what each player did in the Rago Cups (cups played, won,
 * podiums, rounds won, best total) and the last cups. Its own file, new keys only: the stats of the
 * players are not touched (their games of the cup count in the stats of the cup's own modes).
 */
final class CupHistory {

    static final String FILE_NAME = "coupe-rago.yml";
    /** The cups kept in the file, the last first. */
    static final int KEPT = 20;

    /** One player's record over the cups. */
    static final class Record {
        String name;
        int cups;
        int wins;
        int podiums;
        int roundWins;
        int bestTotal;
    }

    /** One cup over: when, its host, its players and its podium. */
    static final class Cup {
        final String date;
        final String host;
        final int players;
        final List<String> podium;

        Cup(String date, String host, int players, List<String> podium) {
            this.date = date;
            this.host = host;
            this.players = players;
            this.podium = podium;
        }
    }

    private final File file;
    private final BiConsumer<File, String> writer;
    private final Map<UUID, Record> records = new HashMap<>();
    private final List<Cup> cups = new ArrayList<>();
    /** The file did not parse: it is never written over (the records in it would be lost). */
    private boolean broken;

    CupHistory(File file, BiConsumer<File, String> writer) {
        this.file = file;
        this.writer = writer;
    }

    /** Reads the file (none yet: an empty history). Throws on a file that does not parse: it is kept as it is. */
    void load() throws InvalidConfigurationException, java.io.IOException {
        if (!file.isFile()) {
            return;
        }
        broken = true;
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.load(file);
        read(yaml);
        broken = false;
    }

    /** True if the file could not be read: the cups played are then not written in it. */
    boolean broken() {
        return broken;
    }

    void read(YamlConfiguration yaml) {
        records.clear();
        cups.clear();
        ConfigurationSection players = yaml.getConfigurationSection("joueurs");
        if (players != null) {
            for (String key : players.getKeys(false)) {
                UUID id;
                try {
                    id = UUID.fromString(key);
                } catch (IllegalArgumentException e) {
                    continue;
                }
                ConfigurationSection section = players.getConfigurationSection(key);
                if (section == null) {
                    continue;
                }
                Record record = new Record();
                record.name = section.getString("nom", "?");
                record.cups = section.getInt("coupes");
                record.wins = section.getInt("victoires");
                record.podiums = section.getInt("podiums");
                record.roundWins = section.getInt("manches-gagnees");
                record.bestTotal = section.getInt("meilleur-total");
                records.put(id, record);
            }
        }
        for (Map<?, ?> map : yaml.getMapList("coupes")) {
            Object podium = map.get("podium");
            List<String> names = new ArrayList<>();
            if (podium instanceof List) {
                for (Object name : (List<?>) podium) {
                    names.add(String.valueOf(name));
                }
            }
            Object count = map.get("joueurs");
            cups.add(new Cup(String.valueOf(map.get("date")), String.valueOf(map.get("hote")),
                    count instanceof Number ? ((Number) count).intValue() : 0, names));
        }
    }

    /** The record of this player, null before their first cup. */
    Record of(UUID id) {
        return records.get(id);
    }

    /** The record of the player of this name (as they were last seen in a cup), null if none. */
    Map.Entry<UUID, Record> named(String name) {
        for (Map.Entry<UUID, Record> entry : records.entrySet()) {
            if (entry.getValue().name != null && entry.getValue().name.equalsIgnoreCase(name)) {
                return entry;
            }
        }
        return null;
    }

    /** The last cups, the last first. */
    List<Cup> cups() {
        return new ArrayList<>(cups);
    }

    /** A cup is over: each player's record and the list of the cups move on, then the file is written. */
    void finished(Cup cup, List<CupStandings.Entry> players, List<CupStandings.Entry> podium) {
        for (CupStandings.Entry entry : players) {
            if (entry.played == 0 && entry.byes == 0) {
                // registered, but never in a round: not a cup played
                continue;
            }
            Record record = records.get(entry.id);
            if (record == null) {
                record = new Record();
                records.put(entry.id, record);
            }
            record.name = entry.name;
            record.cups++;
            record.roundWins += entry.roundWins;
            record.bestTotal = Math.max(record.bestTotal, entry.points);
        }
        for (int i = 0; i < podium.size(); i++) {
            Record record = records.get(podium.get(i).id);
            if (record == null) {
                continue;
            }
            record.podiums++;
            if (i == 0) {
                record.wins++;
            }
        }
        cups.add(0, cup);
        while (cups.size() > KEPT) {
            cups.remove(cups.size() - 1);
        }
        if (!broken) {
            writer.accept(file, toYaml().saveToString());
        }
    }

    YamlConfiguration toYaml() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.options().header("The Rago Cups (/cup): each player's record, then the last cups. Written by RagoLobby.");
        for (Map.Entry<UUID, Record> entry : records.entrySet()) {
            String at = "joueurs." + entry.getKey() + ".";
            Record record = entry.getValue();
            yaml.set(at + "nom", record.name);
            yaml.set(at + "coupes", record.cups);
            yaml.set(at + "victoires", record.wins);
            yaml.set(at + "podiums", record.podiums);
            yaml.set(at + "manches-gagnees", record.roundWins);
            yaml.set(at + "meilleur-total", record.bestTotal);
        }
        List<Map<String, Object>> list = new ArrayList<>();
        for (Cup cup : cups) {
            Map<String, Object> map = new java.util.LinkedHashMap<>();
            map.put("date", cup.date);
            map.put("hote", cup.host);
            map.put("joueurs", cup.players);
            map.put("podium", new ArrayList<>(cup.podium));
            list.add(map);
        }
        yaml.set("coupes", list);
        return yaml;
    }
}
