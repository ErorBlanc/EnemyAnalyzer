import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Map;
import java.util.TreeMap;

interface Analyzer {
    void run() throws SQLException;
}

class MatchAnalyzer implements Analyzer {
    private final Connection db;
    private final int team;

    MatchAnalyzer(Connection db, int team) {
        this.db = db;
        this.team = team;
    }

    private PreparedStatement query(String sql) throws SQLException {
        PreparedStatement statement = db.prepareStatement(sql);
        statement.setInt(1, team);
        return statement;
    }

    @Override
    public void run() throws SQLException {
        String sql = "SELECT name, played, names FROM roster JOIN teams ON id = team_id WHERE id = ?";
        try (PreparedStatement statement = query(sql);
             ResultSet squad = statement.executeQuery()) {
            if (!squad.next()) {
                System.out.println("Нет матчей для анализа.");
                return;
            }
            System.out.printf("%n%s | Состав на последней карте (%s)%n",
                    squad.getString("name"), squad.getString("played"));
            System.out.println(squad.getString("names"));
        }

        System.out.println("\nСерии, в которые входят последние 10 карт (счёт команды слева)");
        try (PreparedStatement statement = query(
                "SELECT line FROM summary WHERE team_id = ? ORDER BY last_game DESC");
             ResultSet series = statement.executeQuery()) {
            while (series.next()) {
                System.out.println(series.getString("line"));
            }
        }
        showMatches();
        showDraft();
        showPlayers();
    }

    private static String clock(int seconds) {
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }

    private void showMatches() throws SQLException {
        int wins = 0, losses = 0, total = 0, games = 0;
        String sql = "SELECT played, opponent, seconds, won FROM recent "
                + "WHERE team_id = ? AND rn <= 10 ORDER BY rn";
        System.out.println("\nПоследние 10 карт");
        try (PreparedStatement statement = query(sql);
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                games++;
                int seconds = rows.getInt("seconds");
                total += seconds;
                String result = "Неизвестно";
                if (rows.getObject("won") != null) {
                    if (rows.getBoolean("won")) {
                        wins++;
                        result = "Победа";
                    } else {
                        losses++;
                        result = "Поражение";
                    }
                }
                System.out.printf("%s %s %s %s%n", rows.getString("played"),
                        rows.getString("opponent"), result, clock(seconds));
            }
        }
        System.out.printf("Карт: %d Побед: %d Поражений: %d%n", games, wins, losses);
        if (wins + losses > 0) {
            System.out.println("Процент побед: " + 100 * wins / (wins + losses) + " %");
        }
        System.out.println("Среднее время: " + clock(total / games));
    }

    private void showDraft() throws SQLException {
        Map<String, Integer> picks = new TreeMap<>();
        Map<String, Integer> bans = new TreeMap<>();
        String sql = "SELECT action, hero FROM actions "
                + "JOIN recent ON recent.id = actions.match_id AND recent.team_id = actions.team_id "
                + "WHERE recent.team_id = ? AND rn <= 10";
        try (PreparedStatement statement = query(sql);
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                String hero = rows.getString("hero");
                DraftAction action = rows.getString("action").equals("pick")
                        ? new Pick(hero) : new Ban(hero);
                action.count(picks, bans);
            }
        }
        showTop("Пики", picks);
        showTop("Баны", bans);
    }

    private static void showTop(String title, Map<String, Integer> counts) {
        System.out.println(title + " (топ-5)");
        counts.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(5)
                .forEach(entry -> System.out.println(entry.getKey() + " " + entry.getValue()));
    }

    private void showPlayers() throws SQLException {
        Map<String, PlayerStats> players = new TreeMap<>();
        String sql = "SELECT nickname, hero, kills, deaths, assists FROM lineup "
                + "JOIN recent ON recent.id = lineup.match_id AND recent.team_id = lineup.team_id "
                + "WHERE recent.team_id = ? AND rn <= 10";
        try (PreparedStatement statement = query(sql);
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                String nick = rows.getString("nickname");
                PlayerStats stats = players.computeIfAbsent(nick, key -> new PlayerStats());
                stats.add(rows.getString("hero"), rows.getInt("kills"),
                        rows.getInt("deaths"), rows.getInt("assists"));
            }
        }
        System.out.println("Игрок | K/D/A | Герои");
        players.forEach((nick, stats) -> System.out.println(nick + " " + stats));
    }
}
