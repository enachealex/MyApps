"""A private, in-memory play group for one KidView server."""
import threading
import time

from fastapi import HTTPException

# Stable wire numbers. 0..9 are trails, 10 streets, 11 pier, 12..31 rooms.
SIZES = {9: (14400, 9600), 10: (7600, 3240), 11: (1440, 1000), 17: (2400, 1600)}
LIMITS = dict(area=31, face=1, angle=359, moving=1, moss=1, wave=1, ride=8, coat=9, relay=1)
STYLE_COUNTS = (7, 7, 6, 6, 5, 6, 6)
LIGHTS = ((1045, 630), (1450, 715), (1190, 910), (828, 707), (524, 720), (652, 529))
TTL = 4


def valid(point):
    if point.keys() != LIMITS.keys() | {"x", "y", "look"}:
        return False
    if any(type(point[k]) is not int or not 0 <= point[k] <= n for k, n in LIMITS.items()):
        return False
    area = point["area"]
    if point["relay"] and area != 0:
        return False
    size = SIZES.get(area, (1800, 1200) if area < 10 else (1200, 800))
    if any(type(point[k]) is not int or not 0 <= point[k] <= n for k, n in zip(("x", "y"), size)):
        return False
    look = point["look"]
    return (type(look) is list and len(look) == len(STYLE_COUNTS)
            and all(type(v) is int and 0 <= v < n for v, n in zip(look, STYLE_COUNTS)))


class PlayGroup:
    def __init__(self):
        self.lock = threading.Lock()
        self.players = {}
        self.reset()

    def reset(self):
        self.score = 0
        self.last = None
        self.finished = None

    def exchange(self, device, point, allowed):
        # Identity comes only from the authenticated session. No client-supplied
        # player IDs, addresses, strings, chat, scores or persistent aliases.
        if not valid(point):
            raise HTTPException(400, "Invalid game state")
        with self.lock:
            now = time.monotonic()
            for key, (seen, _) in list(self.players.items()):
                if now - seen >= TTL or not allowed(key):
                    del self.players[key]
            if not allowed(device):
                raise HTTPException(403, "Play time is paused")
            if not any(p["relay"] for _, p in self.players.values()):
                self.reset()
            if device in self.players:
                slot = self.players[device][1]["slot"]
            else:
                taken = {p["slot"] for _, p in self.players.values()}
                slot = next((i for i in range(12) if i not in taken), None)
                if slot is None:
                    raise HTTPException(409, "Play group full")
            self.players[device] = (now, dict(point, slot=slot))
            result = {"slot": slot, "peers": [p for k, (_, p) in self.players.items() if k != device]}
            if not point["relay"]:
                return result
            runners = {k for k, (_, p) in self.players.items() if p["relay"]}
            if self.finished is not None and now - self.finished >= 9:
                self.reset()
            if len(runners) >= 2 and device != self.last and self.finished is None:
                x, y = LIGHTS[self.score]
                if (point["x"] - x)**2 + (point["y"] - y)**2 <= 72**2:
                    self.score += 1
                    self.last = device
                    if self.score == len(LIGHTS):
                        self.finished = now
            result["game"] = dict(score=self.score, goal=len(LIGHTS), count=len(runners),
                                  wait=device == self.last,
                                  light=LIGHTS[self.score] if self.finished is None else None)
            return result
