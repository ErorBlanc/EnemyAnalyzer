import java.util.Map;
import java.util.StringJoiner;
import java.util.TreeMap;

class PlayerStats {
    private int kills, deaths, assists;
    private final Map<String, Integer> heroes = new TreeMap<>();

    void add(String hero, int kills, int deaths, int assists) {
        this.kills += kills;
        this.deaths += deaths;
        this.assists += assists;
        heroes.merge(hero, 1, Integer::sum);
    }

    @Override
    public String toString() {
        StringJoiner names = new StringJoiner(", ");
        heroes.forEach((hero, count) -> names.add(hero + " (" + count + ")"));
        return kills + "/" + deaths + "/" + assists + " " + names;
    }
}
