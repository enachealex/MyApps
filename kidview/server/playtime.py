"""Short, server-timed grants for one device's Play tab. Only today is retained."""
from datetime import datetime, timedelta

import schedule
import store

GRANT = 6
DEFAULTS = dict(paused=False, minutes=0, start=0, end=1440, together=True, offline=True)


def valid(changes):
    limits = dict(minutes=(0, 1440), start=(0, 1439), end=(1, 1440), extra=(1, 120))
    if not changes or changes.keys() - (DEFAULTS.keys() | {"extra"}):
        return False
    for key, value in changes.items():
        if key in limits:
            low, high = limits[key]
            if type(value) is not int or not low <= value <= high:
                return False
        elif type(value) is not bool:
            return False
    return True


def status(device_id, *, play=False, changes=None, now=None):
    """A status read never buys time. Retries only extend beyond the previous paid interval."""
    with store.game_settings(device_id) as saved:
        now = now or datetime.now()
        today = now.date().isoformat()
        stamp = int(now.timestamp())
        same_day = saved.get("day") == today
        used = saved.get("used", 0) if same_day else 0
        bonus = saved.get("bonus", 0) if same_day else 0
        until = min(stamp + GRANT, saved.get("until", 0)) if same_day else 0
        options = {k: saved.get(k, v) for k, v in DEFAULTS.items()}
        if changes is not None:
            if not valid(changes):
                raise ValueError("Choose valid game settings")
            options.update({k: v for k, v in changes.items() if k in DEFAULTS})
            if options["start"] >= options["end"]:
                raise ValueError("Choose a start time before the end time")
            if "extra" in changes and not options["minutes"]:
                raise ValueError("Set a daily limit before adding time")
            bonus = min(1440, bonus + changes.get("extra", 0)) if options["minutes"] else 0
            saved.update(options)
            saved.update(day=today, bonus=bonus, used=used, until=until)

        limited = bool(options["minutes"])
        budget = min(1440, options["minutes"] + bonus) * 60
        credit = max(0, until - stamp)
        left = max(0, budget - used + credit) if limited else -1
        minute = now.hour * 60 + now.minute
        family = store.pause_games()
        reason = ""
        if family or options["paused"]:
            reason = "paused"
        elif not options["start"] <= minute < options["end"]:
            reason = "hours"
        elif not left:
            reason = "limit"
        elif not schedule.status(store.rules_for(device_id), now)["on"]:
            reason = "schedule"
        if play:
            if not reason:
                end = now.replace(hour=0, minute=0, second=0, microsecond=0) + timedelta(minutes=options["end"])
                seconds = min(GRANT, left if limited else GRANT, max(0, int(end.timestamp()) - stamp))
                used += max(0, seconds - credit)
                until = stamp + seconds
                credit = seconds
                saved.update(day=today, used=used, bonus=bonus, until=until)
        offline_ok = (not limited and options["offline"] and not family and not options["paused"]
                      and options["start"] == 0 and options["end"] == 1440)
        return dict(**options, family=family, used=max(0, used-credit), remaining=left, bonus=bonus,
                    reason=reason, playing=bool(credit and not reason), seconds=0 if reason else credit,
                    last_play=saved.get("until", 0), offline_ok=offline_ok, policy_us=int(now.timestamp() * 1_000_000))


def together(device_id, now):
    try:
        state = status(device_id, now=now)
        return (not state["reason"] and state["together"]
                and (not state["minutes"] or state["playing"]))
    except KeyError:  # A parent unpaired the device.
        return False
