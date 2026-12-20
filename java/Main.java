import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Scanner;

public class Main {
    private static final String DATABASE = "jdbc:sqlite:file:database/opendota.db?mode=ro";

    public static void main(String[] args) throws SQLException {
        try (Connection db = DriverManager.getConnection(DATABASE);
             Scanner input = new Scanner(System.in)) {
            Map<String, Integer> teams = new LinkedHashMap<>();
            StringBuilder menu = new StringBuilder();
            String sql = "SELECT number, id, name FROM menu JOIN teams ON id = team_id ORDER BY number";
            try (Statement query = db.createStatement();
                 ResultSet rows = query.executeQuery(sql)) {
                while (rows.next()) {
                    String number = rows.getString("number");
                    teams.put(number, rows.getInt("id"));
                    menu.append(number).append(" ").append(rows.getString("name")).append("\n");
                }
            }

            System.out.println("OpenDota | Данные на 13.12.2026 | МСК");
            while (true) {
                System.out.print(menu);
                System.out.print("0 — выход. Номер команды: ");
                if (!input.hasNextLine()) {
                    return;
                }
                String choice = input.nextLine().trim();
                if (choice.equals("0")) {
                    return;
                }
                if (!teams.containsKey(choice)) {
                    System.out.println("Такой команды нет.");
                    continue;
                }
                Analyzer analyzer = new MatchAnalyzer(db, teams.get(choice));
                analyzer.run();
                System.out.println();
            }
        }
    }
}
