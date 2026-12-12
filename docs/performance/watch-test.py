"""Compare the original sync algorithm with the DAO SQL on a disposable SQLite fixture."""
import re
import sqlite3
from pathlib import Path
from statistics import median
from time import perf_counter

dao = Path("wear/src/main/java/com/theveloper/pixelplay/data/local/LocalSongDao.kt").read_text()
sql = re.search(r'"""\s*(UPDATE local_songs SET isFavorite = :isFavorite, favoriteSyncPending = 0.*?)"""',
                dao, re.S)[1]
db = sqlite3.connect(":memory:")
db.execute("CREATE TABLE local_songs(songId TEXT PRIMARY KEY, isFavorite INTEGER, favoriteSyncPending INTEGER)")


def compare(entries):
    expected = None
    for mode in ["original", "batch"]:
        durations = []
        for _ in range(12):
            db.execute("DELETE FROM local_songs")
            db.executemany("INSERT INTO local_songs VALUES(?,?,?)",
                           ((str(i), i % 2, int(i % 5 == 0)) for i in range(1000)))
            count = 0
            start = perf_counter()
            if mode == "original":
                for song, favorite in entries:
                    row = db.execute("SELECT * FROM local_songs WHERE songId=?", (song,)).fetchone()
                    count += 1
                    if row is None or (row[2] and row[1] != favorite):
                        continue
                    db.execute("UPDATE local_songs SET isFavorite=?,favoriteSyncPending=0 WHERE songId=?",
                               (favorite, song))
                    count += 1
            else:
                for i in range(0, len(entries), 500):
                    batch = entries[i:i + 500]
                    if len({song for song, _ in batch}) != len(batch):
                        groups = [(favorite, [song]) for song, favorite in batch]
                    else:
                        grouped = {}
                        for song, favorite in batch:
                            grouped.setdefault(favorite, []).append(song)
                        groups = grouped.items()
                    for favorite, ids in groups:
                        statement = sql.replace(":songIds", ",".join("?" for _ in ids))
                        # Bind all occurrences of the same Room parameter explicitly.
                        statement = statement.replace(":isFavorite", "?")
                        db.execute(statement, [favorite, *ids, favorite, favorite])
                        count += 1
            durations.append((perf_counter() - start) * 1000)
            rows = db.execute("SELECT * FROM local_songs ORDER BY songId").fetchall()
            if expected is None:
                expected = rows
            assert rows == expected
        print(len(entries), mode, count, "statements, median ms", round(median(durations[2:]), 3))


compare([(str(i), i // 2 % 2) for i in range(1000)])
compare([("0", 1), ("0", 0), ("0", 1), ("missing", 1), ("5", 0)])
compare([])
