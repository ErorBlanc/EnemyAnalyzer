import sqlite3
from collections import Counter, defaultdict
from contextlib import closing
from pathlib import Path

DATABASE = Path(__file__).resolve().parents[1] / "database/opendota.db"
RESULTS = {1: "Победа", 0: "Поражение", None: "Неизвестно"}


def clock(seconds):
    return f"{seconds // 60}:{seconds % 60:02}"


def select_recent_matches(db, team):
    return db.execute(
        "SELECT played, opponent, seconds, won FROM recent "
        "WHERE team_id = ? AND rn <= 10 ORDER BY rn",
        (team,),
    ).fetchall()


def show_draft(db, team):
    query = """
        SELECT action, hero FROM actions
        JOIN recent ON recent.id = actions.match_id AND recent.team_id = actions.team_id
        WHERE recent.team_id = ? AND rn <= 10
    """
    counts = {"pick": Counter(), "ban": Counter()}
    for action, hero in db.execute(query, (team,)):
        counts[action][hero] += 1

    for action, title in [("pick", "Пики"), ("ban", "Баны")]:
        print(title, "(топ-5)")
        ranking = sorted(counts[action].items(), key=lambda item: (-item[1], item[0]))
        for hero, count in ranking[:5]:
            print(hero, count)


def show_players(db, team):
    query = """
        SELECT nickname, hero, kills, deaths, assists FROM lineup
        JOIN recent ON recent.id = lineup.match_id AND recent.team_id = lineup.team_id
        WHERE recent.team_id = ? AND rn <= 10
    """
    totals = defaultdict(Counter)
    heroes = defaultdict(Counter)
    for nick, hero, kills, deaths, assists in db.execute(query, (team,)):
        totals[nick].update(kills=kills, deaths=deaths, assists=assists)
        heroes[nick][hero] += 1

    print("Игрок | K/D/A | Герои")
    for nick, stats in sorted(totals.items()):
        kda = f"{stats['kills']}/{stats['deaths']}/{stats['assists']}"
        choices = ", ".join(f"{h} ({n})" for h, n in sorted(heroes[nick].items()))
        print(nick, kda, choices)


def show_report(db, team, name):
    matches = select_recent_matches(db, team)
    if not matches:
        print("Нет матчей для анализа.")
        return

    date, names = db.execute(
        "SELECT played, names FROM roster WHERE team_id = ?", (team,)
    ).fetchone()
    print(f"\n{name} | Состав на последней карте ({date})")
    print(names)
    print("\nСерии, в которые входят последние 10 карт (счёт команды слева)")
    query = "SELECT line FROM summary WHERE team_id = ? ORDER BY last_game DESC"
    for (line,) in db.execute(query, (team,)):
        print(line)

    print("\nПоследние 10 карт")
    wins = losses = total = 0
    for date, opponent, seconds, won in matches:
        wins += won == 1
        losses += won == 0
        total += seconds
        print(date, opponent, RESULTS[won], clock(seconds))

    print("Карт:", len(matches), "Побед:", wins, "Поражений:", losses)
    if wins + losses:
        print("Процент побед:", 100 * wins // (wins + losses), "%")
    print("Среднее время:", clock(total // len(matches)))
    show_draft(db, team)
    show_players(db, team)
    print()


def main():
    with closing(sqlite3.connect(DATABASE.as_uri() + "?mode=ro", uri=True)) as db:
        query = "SELECT number, id, name FROM menu JOIN teams ON id = team_id ORDER BY number"
        teams = {str(number): (team, name) for number, team, name in db.execute(query)}
        print("OpenDota | Данные на 13.12.2026 | МСК")
        while True:
            for number, (_, name) in teams.items():
                print(number, name)
            try:
                choice = input("0 — выход. Номер команды: ").strip()
            except EOFError:
                break
            if choice == "0":
                break
            if choice in teams:
                show_report(db, *teams[choice])
            else:
                print("Такой команды нет.")


if __name__ == "__main__":
    main()
