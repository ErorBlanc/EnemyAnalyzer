PRAGMA foreign_keys = ON;

CREATE TABLE tournaments (
    id INTEGER PRIMARY KEY,
    name TEXT NOT NULL,
    starts TEXT,
    ends TEXT
);

CREATE TABLE teams (
    id INTEGER PRIMARY KEY,
    name TEXT NOT NULL
);

CREATE TABLE players (
    id INTEGER PRIMARY KEY,
    nickname TEXT NOT NULL,
    position INTEGER
);

CREATE TABLE heroes (
    id INTEGER PRIMARY KEY,
    name TEXT NOT NULL,
    role TEXT
);

CREATE TABLE matches (
    id INTEGER PRIMARY KEY,
    tournament_id INTEGER REFERENCES tournaments,
    played TEXT NOT NULL,
    seconds INTEGER CHECK (seconds > 0),
    winner TEXT CHECK (winner IN ('Radiant', 'Dire'))
);

CREATE TABLE team_matches (
    match_id INTEGER REFERENCES matches,
    team_id INTEGER REFERENCES teams,
    side TEXT NOT NULL CHECK (side IN ('Radiant', 'Dire')),
    PRIMARY KEY (match_id, team_id),
    UNIQUE (match_id, side)
);

CREATE TABLE player_matches (
    match_id INTEGER,
    team_id INTEGER,
    player_id INTEGER REFERENCES players,
    hero_id INTEGER NOT NULL REFERENCES heroes,
    kills INTEGER CHECK (kills >= 0),
    deaths INTEGER CHECK (deaths >= 0),
    assists INTEGER CHECK (assists >= 0),
    PRIMARY KEY (match_id, player_id),
    UNIQUE (match_id, hero_id),
    FOREIGN KEY (match_id, team_id) REFERENCES team_matches
);

CREATE TABLE draft (
    match_id INTEGER,
    team_id INTEGER,
    step INTEGER,
    action TEXT CHECK (action IN ('pick', 'ban')),
    hero_id INTEGER NOT NULL REFERENCES heroes,
    role TEXT,
    PRIMARY KEY (match_id, step),
    UNIQUE (match_id, hero_id),
    FOREIGN KEY (match_id, team_id) REFERENCES team_matches
);

CREATE TABLE menu (
    number INTEGER PRIMARY KEY,
    team_id INTEGER UNIQUE
);

CREATE TABLE series_info (
    match_id INTEGER PRIMARY KEY REFERENCES matches,
    series_id INTEGER,
    bo INTEGER
);

CREATE VIEW history AS
SELECT m.id, a.team_id, m.played, t.name AS opponent, m.seconds, m.winner = a.side AS won
FROM matches m
JOIN team_matches a ON a.match_id = m.id
JOIN team_matches b ON b.match_id = m.id AND b.team_id <> a.team_id
JOIN teams t ON t.id = b.team_id;

CREATE VIEW lineup AS
SELECT match_id, team_id, nickname, name AS hero, kills, deaths, assists
FROM player_matches
JOIN heroes ON heroes.id = hero_id
JOIN players ON players.id = player_id;

CREATE VIEW actions AS
SELECT match_id, team_id, step, action, name AS hero
FROM draft JOIN heroes ON heroes.id = hero_id;

CREATE VIEW recent AS
SELECT *, ROW_NUMBER() OVER (PARTITION BY team_id ORDER BY played DESC, id DESC) AS rn
FROM history;

CREATE VIEW roster AS
SELECT r.team_id, r.played, GROUP_CONCAT(l.nickname, ', ') AS names
FROM recent r
LEFT JOIN lineup l ON l.match_id = r.id AND l.team_id = r.team_id
WHERE rn = 1
GROUP BY r.team_id, r.played;

-- Сначала считаем все доступные карты серии, затем отбираем серии из последней десятки.
CREATE VIEW summary AS
WITH games AS (
    SELECT r.*, COALESCE(s.series_id, -r.id) AS sid, s.bo, t.name AS league
    FROM recent r
    LEFT JOIN series_info s ON s.match_id = r.id
    JOIN matches m ON m.id = r.id
    JOIN tournaments t ON t.id = m.tournament_id
), totals AS (
    SELECT team_id, opponent, sid, league, bo, MAX(played) AS last_game,
           SUM(won = 1) AS wins, SUM(won = 0) AS losses
    FROM games
    GROUP BY team_id, opponent, sid, league, bo
    HAVING MIN(rn) <= 10
)
SELECT team_id, last_game,
       SUBSTR(last_game, 1, 10) || '  ' || opponent || '  ' ||
       CASE
           WHEN sid < 0 THEN 'Отдельная карта'
           WHEN bo IS NULL THEN 'Серия'
           ELSE 'BO' || bo
       END || '  ' || wins || ':' || losses || '  ' ||
       CASE
           WHEN bo IS NULL THEN 'формат неизвестен'
           WHEN wins = bo / 2 + 1 THEN 'Победа'
           WHEN losses = bo / 2 + 1 THEN 'Поражение'
           ELSE 'счёт по доступным картам'
       END || '  |  ' || league AS line
FROM totals;
