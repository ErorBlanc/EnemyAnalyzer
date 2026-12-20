"""Сравнение двух реализаций на всех командах локального снимка."""
import sqlite3
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parent


def run(launcher):
    choices = b"9\n1\n2\n3\n4\n5\n6\n7\n8\n0\n"
    output = subprocess.check_output(
        ["cmd.exe", "/c", launcher], cwd=ROOT, input=choices, timeout=100
    )
    return output.decode("utf8").splitlines()


def check_database():
    db = sqlite3.connect(":memory:")
    db.executescript((ROOT / "database/schema.sql").read_text(encoding="utf8"))
    db.execute("ATTACH DATABASE ? AS source", (str(ROOT / "database/opendota.db"),))
    db.execute("PRAGMA defer_foreign_keys = ON")
    tables = db.execute("SELECT name FROM main.sqlite_master WHERE type = 'table'").fetchall()
    for (table,) in tables:
        db.execute(f"INSERT INTO main.{table} SELECT * FROM source.{table}")
    db.commit()
    assert not db.execute("PRAGMA foreign_key_check").fetchall()
    for view in ("summary", "roster", "recent"):
        original = db.execute(f"SELECT * FROM source.{view}").fetchall()
        rebuilt = db.execute(f"SELECT * FROM main.{view}").fetchall()
        assert sorted(original) == sorted(rebuilt), view

    for number, team in db.execute("SELECT number, team_id FROM menu"):
        games = db.execute(
            "SELECT id FROM recent WHERE team_id = ? AND rn <= 10", (team,)
        ).fetchall()
        assert len(games) == 10, number
        for (match_id,) in games:
            count = db.execute(
                "SELECT COUNT(*) FROM lineup WHERE match_id = ? AND team_id = ?",
                (match_id, team),
            ).fetchone()[0]
            assert count == 5, (number, match_id, count)
    db.close()


if __name__ == "__main__":
    check_database()
    report = run("Python.cmd")
    assert report == run("Java.cmd")
    assert sum(line.startswith("Карт: 10") for line in report) == 8
    print("База и обе программы проверены для восьми команд.")
