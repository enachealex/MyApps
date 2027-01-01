"""Run with python -m unittest discover -s server/tests. No home data or YouTube required."""
import asyncio
import copy
import os
import sys
import time
import tempfile
import threading
import unittest
from pathlib import Path
from unittest.mock import patch

import httpx

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
_tmp = tempfile.TemporaryDirectory()
with patch.dict(os.environ, KIDVIEW_DATA=_tmp.name):
    import app
    import library
    import store
    import version
    import youtube

assert store.DATA == Path(_tmp.name)
unittest.addModuleCleanup(_tmp.cleanup)
VID = "testvideo01"
INFO = dict(id=VID, title="Clouds", channel="Weather", channel_id="weather", duration=60,
            streams={"combined": {"url": "https://example.invalid/video", "mime": "video/mp4", "headers": {}}})


class KidViewTests(unittest.IsolatedAsyncioTestCase):
    async def asyncSetUp(self):
        store._settings = dict(family_code="654321", code_until=time.time()+600, devices={}, parents=[], parent_sessions={},
                               rules=copy.deepcopy(store.DEFAULT_RULES))
        store._failed.clear()
        store._pair_failures.clear()
        library._items.clear()
        library._meta.clear()
        youtube._video_cache.clear()
        token = store.pair("654321", "Test tablet")
        self.device = store.device(token)["id"]
        self.auth = {"Authorization": f"Bearer {token}"}
        self.client = httpx.AsyncClient(transport=httpx.ASGITransport(app=app.app), base_url="http://localhost")
        self.addAsyncCleanup(self.client.aclose)
        self.enterContext(patch.object(version, "update", return_value=None))
        self.enterContext(patch.object(app, "_addresses", return_value=[]))
        self.extract = self.enterContext(patch.object(youtube, "_extract_video", return_value=INFO))

    async def test_bay_presence_is_paired_ephemeral_and_scoped(self):
        self.enterContext(patch.object(app, "_explorers", {}))
        point = dict(zone=2, x=241, y=570, wave=1)
        token = store.pair(store.family_code(), "Another tablet")
        other = {"Authorization": f"Bearer {token}"}

        async def visit(headers, **changes):
            return await self.client.post("/api/bay", json={**point, **changes}, headers=headers)

        self.assertIn((await visit({})).status_code, (401, 403))
        for bad in ({"zone": 10}, {"x": -1}, {"y": True}, {"wave": "hello"}, {"name": "Tom"}):
            self.assertEqual(400, (await visit(self.auth, **bad)).status_code)
        self.assertEqual({"peers": []}, (await visit(self.auth)).json())
        self.assertEqual({"peers": []}, (await visit(other, zone=1)).json())
        self.assertEqual({"peers": [point]}, (await visit(other)).json())
        self.assertEqual(400, (await visit(other, x=1801)).status_code)
        self.assertEqual(400, (await visit(other, zone=9, y=9601)).status_code)
        self.assertEqual(400, (await visit(other, zone=9, x=14401)).status_code)
        self.assertEqual({"peers": []}, (await visit(other, zone=9, x=14390, y=9460)).json())
        self.assertEqual({"peers": [point]}, (await visit(other)).json())
        seen, pos = app._explorers[self.device]
        app._explorers[self.device] = (seen - 5, pos)
        self.assertEqual({"peers": []}, (await visit(other)).json())
        with patch.object(app.schedule, "status", return_value={"on": False}):
            self.assertEqual(403, (await visit(other)).status_code)

    async def _join(self, auth, **changes):
        pose = dict(area=0, x=700, y=600, angle=0, face=1, moving=0, moss=1, ride=0,
                    wave=0, coat=0, look=[6, 6, 5, 5, 4, 5, 5], relay=0)
        return await self.client.post("/api/bay/together", headers=auth, json={**pose, **changes})

    async def test_team_requires_pairing_and_excludes_paused_and_detached_devices(self):
        self.enterContext(patch.object(app, "_play_group", app.bay_team.PlayGroup()))
        token = store.pair(store.family_code(), "Private name")
        other = {"Authorization": f"Bearer {token}"}
        self.assertEqual(401, (await self._join({})).status_code)
        self.assertEqual(401, (await self._join({"Authorization": "Bearer foreign-device"})).status_code)
        first = (await self._join(other, wave=1)).json()
        self.assertEqual([], first["peers"])
        reply = await self._join(self.auth, area=10, x=5600)
        peer, = reply.json()["peers"]
        self.assertEqual(first["slot"], peer["slot"])
        self.assertEqual(1, peer["wave"])
        for private in (token, "Private name", self.device, store.device(token)["id"]):
            self.assertNotIn(private, reply.text)
        with patch.object(app.schedule, "status", return_value={"on": False}):
            self.assertEqual(403, (await self._join(other)).status_code)
        self.assertEqual([], (await self._join(self.auth)).json()["peers"])
        await self._join(other)
        store.remove_device(store.device(token)["id"])
        self.assertEqual([], (await self._join(self.auth)).json()["peers"])
        self.assertEqual(401, (await self._join(other)).status_code)

    async def test_team_rejects_extra_fields_out_of_bounds_and_non_numeric_clothes(self):
        self.enterContext(patch.object(app, "_play_group", app.bay_team.PlayGroup()))
        for changes in (dict(area=32), dict(slot=3), dict(text="hey"), dict(ride=9), dict(face=True),
                        dict(look=[1]), dict(look=[1,2,3,4,5,6,7]), dict(look=[1,2,3,4,0,1,"hi"]),
                        dict(area=9, x=14401), dict(area=17, y=1601), dict(area=11, relay=1)):
            self.assertEqual(400, (await self._join(self.auth, **changes)).status_code, changes)
        for a in range(32):
            self.assertEqual(200, (await self._join(self.auth, area=a)).status_code)

    async def test_relay_needs_two_different_players_and_expires_without_visits(self):
        group = app.bay_team.PlayGroup()
        self.enterContext(patch.object(app, "_play_group", group))
        token = store.pair(store.family_code(), "Other tablet")
        other = {"Authorization": f"Bearer {token}"}

        async def visit(auth, n):
            x, y = app.bay_team.LIGHTS[n]
            return (await self._join(auth, relay=1, x=x, y=y)).json()["game"]

        self.assertEqual(0, (await visit(self.auth, 0))["score"])
        await self._join(other, relay=1)
        for i in range(6):
            who = self.auth if i % 2 == 0 else other
            state = await visit(who, i)
            self.assertEqual(i+1, state["score"])
            self.assertTrue(state["wait"])
            if i < 5:
                self.assertEqual(i+1, (await visit(who, i+1))["score"])
        self.assertIsNone((await visit(self.auth, 0))["light"])
        for key, (seen, peer) in group.players.items():
            group.players[key] = (seen - 5, peer)
        self.assertEqual(0, (await visit(self.auth, 0))["score"])
        self.assertEqual(1, len(group.players))

    async def test_game_control_is_parent_only_and_keeps_videos_available(self):
        path = "devices/" + self.device + "/game"
        for url in ("/admin/api/games", "/admin/api/" + path):
            r = await self.client.post(url, headers=self.auth, json={"paused": True})
            self.assertIn(r.status_code, (401, 403))
        self.assertEqual(401, (await self.client.post("/api/bay/time")).status_code)
        for changes in ({"minutes": -1}, {"minutes": True}, {"used": 0}, {"start": 500, "end": 400},
                        {"together": 1}, {"extra": 10}, {"offline": "false"}, {"paused": 0}):
            r = await self.client.post("/admin/api/" + path, headers={"X-KidView-Admin": "1"}, json=changes)
            self.assertEqual(400, r.status_code, changes)
        before = (await self.get("/api/home")).json()
        self.assertTrue(before["game_offline"])
        await self.admin(path, {"paused": True})
        info = (await self.get("/api/home")).json()
        self.assertFalse(info["game_offline"])
        self.assertFalse(info["paused"])
        self.assertEqual(before["rules_rev"], info["rules_rev"])
        blocked = (await self.client.post("/api/bay/time", headers=self.auth, json={"paused": False})).json()
        self.assertEqual(("paused", 0), (blocked["reason"], blocked["seconds"]))
        self.assertEqual(403, (await self._join(self.auth)).status_code)
        await self.admin(path, {"paused": False, "together": False})
        self.assertEqual(403, (await self._join(self.auth)).status_code)
        self.assertEqual(403, (await self.client.post("/api/bay", headers=self.auth,
                              json=dict(zone=0, x=0, y=0, wave=0))).status_code)
        self.assertGreater((await self.client.post("/api/bay/time", headers=self.auth)).json()["seconds"], 0)
        await self.admin(path, {"offline": False})
        self.assertFalse((await self.get("/api/library")).json()["game_offline"])

    async def test_game_grants_are_idempotent_durable_and_reset_at_midnight(self):
        from datetime import datetime, timedelta
        start = datetime(2027, 1, 1, 10)
        def at(offset=0, **kwargs):
            return app.playtime.status(self.device, now=start + timedelta(seconds=offset), **kwargs)
        self.assertFalse(at(changes={"minutes": 1})["offline_ok"])
        self.assertFalse(app.playtime.together(self.device, start))
        self.assertEqual(6, at(play=True)["seconds"])
        self.assertTrue(app.playtime.together(self.device, start))
        self.assertEqual(60, at(play=True)["remaining"])
        self.assertEqual(54, at(120)["remaining"])  # Background time is free.
        store._settings = store._load()
        for elapsed in range(0, 54, 2):
            state = at(120 + elapsed, play=True)
            self.assertEqual(54 - elapsed, state["remaining"])
            self.assertEqual(min(6, 54 - elapsed), state["seconds"])
        self.assertEqual("limit", at(174, play=True)["reason"])
        self.assertEqual(300, at(174, changes={"extra": 5})["remaining"])
        self.assertEqual(60, at(86400)["remaining"])
        self.assertEqual(0, at(86400)["bonus"])
        self.assertEqual(2, at(14*3600-2, play=True)["seconds"])
        self.assertEqual("hours", at(86400, changes={"start": 660, "end": 720})["reason"])
        self.assertEqual(6, at(90000, play=True)["seconds"])
        self.assertEqual("hours", at(93600)["reason"])

    async def test_family_pause_preserves_individual_settings_and_hides_peers(self):
        token = store.pair(store.family_code(), "Second player")
        other = {"Authorization": "Bearer " + token}
        path = "devices/" + self.device + "/game"
        await self._join(self.auth)
        self.assertEqual(1, len((await self._join(other)).json()["peers"]))
        await self.admin(path, {"paused": True})
        self.assertEqual([], (await self._join(other)).json()["peers"])
        await self.admin("games", {"paused": True})
        self.assertEqual(403, (await self._join(other)).status_code)
        await self.admin("games", {"paused": False})
        self.assertEqual(200, (await self._join(other)).status_code)
        self.assertEqual(403, (await self._join(self.auth)).status_code)

    async def get(self, path):
        return await self.client.get(path, headers=self.auth)

    async def admin(self, path, data):
        res = await self.client.post("/admin/api/" + path, headers={"X-KidView-Admin": "1"}, json=data)
        self.assertEqual(200, res.status_code, res.text)
        return res.json()

    async def test_autoplay_is_opt_in_and_can_be_overridden_per_child(self):
        self.assertFalse((await self.get("/api/home")).json()["autoplay"])
        res = await self.client.post("/api/prepare/" + VID, headers=self.auth)
        self.assertFalse(res.json()["ready"])
        self.assertFalse((await self.get(f"/api/play/{VID}?automatic=true")).json()["allowed"])
        self.extract.assert_not_called()
        await self.admin("rules", {"autoplay": True})
        self.assertTrue((await self.get("/api/library")).json()["autoplay"])
        await self.admin(f"devices/{self.device}/limits", {"autoplay": False})
        self.assertFalse((await self.get("/api/home")).json()["autoplay"])
        await self.admin(f"devices/{self.device}/limits", {"autoplay": None})
        self.assertTrue((await self.get("/api/home")).json()["autoplay"])

    async def test_warm_then_play_once_and_recheck_blocks(self):
        store.update_rules({"autoplay": True})
        res = await self.client.post("/api/prepare/" + VID, headers=self.auth)
        self.assertEqual({"ready": True}, res.json())
        self.assertEqual([], store.history(self.device))
        play = (await self.get(f"/api/play/{VID}?automatic=true")).json()
        self.assertEqual({"combined": f"/media/{VID}/combined"}, play["streams"])
        self.assertTrue(play["autoplay"])
        self.assertEqual(1, len(store.history(self.device)))
        store.device_list_add(self.device, "blocked_videos", {"id": VID})
        self.assertFalse((await self.get(f"/api/home?playing={VID}")).json()["allowed"])
        self.assertFalse((await self.get(f"/api/play/{VID}")).json()["allowed"])
        self.assertEqual(403, (await self.get(f"/media/{VID}/combined")).status_code)
        self.extract.assert_called_once()

    async def test_overlap_shares_work_and_errors_are_retryable(self):
        started, finish = threading.Event(), threading.Event()

        def lookup(*args):
            started.set()
            self.assertTrue(finish.wait(3))
            return INFO

        self.extract.side_effect = lookup
        first = asyncio.create_task(asyncio.to_thread(youtube.video, VID))
        self.assertTrue(await asyncio.to_thread(started.wait, 3))
        second = asyncio.create_task(asyncio.to_thread(youtube.video, VID))
        await asyncio.sleep(0.05)
        finish.set()
        self.assertEqual([INFO, INFO], await asyncio.gather(first, second))
        self.extract.assert_called_once()
        youtube.forget(VID)
        self.extract.side_effect = RuntimeError("offline")
        with self.assertRaises(RuntimeError):
            youtube.video(VID)
        self.extract.side_effect = None
        self.assertEqual(INFO, youtube.video(VID))

    async def test_parent_pause_during_resolution_prevents_watch(self):
        def pause(*args):
            store.set_device_limits(self.device, {"watching": False})
            return INFO
        self.extract.side_effect = pause
        self.assertTrue((await self.get("/api/play/" + VID)).json()["paused"])
        self.assertEqual([], store.history(self.device))
        self.assertEqual(403, (await self.get("/media/" + VID + "/combined")).status_code)

    async def test_seek_across_multiple_upstream_requests(self):
        ranges = []
        def upstream(req):
            ranges.append(req.headers["range"])
            start, end = map(int, ranges[-1].removeprefix("bytes=").split("-"))
            return httpx.Response(206, content=b"abcdefghij"[start:end + 1],
                                  headers={"Content-Range": f"bytes {start}-{end}/10"})
        async with httpx.AsyncClient(transport=httpx.MockTransport(upstream)) as client:
            with patch.object(app, "http", client), patch.object(app, "CHUNK", 3):
                path = f"/media/{VID}/combined"
                res = await self.client.get(path, headers={**self.auth, "Range": "bytes=2-8"})
                self.assertEqual(206, res.status_code)
                self.assertEqual("bytes 2-8/10", res.headers["content-range"])
                self.assertEqual(b"cdefghi", res.content)
                invalid = await self.client.get(path, headers={**self.auth, "Range": "bytes=8-2"})
                self.assertEqual(416, invalid.status_code)
                self.assertEqual(["bytes=2-4", "bytes=5-7", "bytes=8-8"], ranges)

    async def test_only_content_changes_invalidate_the_visible_list(self):
        before = (await self.get("/api/home")).json()
        store.update_rules({"autoplay": True})
        after = (await self.get("/api/home")).json()
        self.assertEqual(before["content_rev"], after["content_rev"])
        self.assertNotEqual(before["rules_rev"], after["rules_rev"])
        store.device_list_add(self.device, "blocked_videos", {"id": VID})
        self.assertNotEqual(before["content_rev"], (await self.get("/api/home")).json()["content_rev"])

    async def test_library_list_file_and_player_use_the_same_rules(self):
        store.update_rules({"library_videos": [{"id": VID}]})
        library._items[VID] = {"state": "ready"}
        library._meta[VID] = INFO
        library.path(VID).write_bytes(b"contents")
        self.assertEqual(b"contents", (await self.get("/library/" + VID)).content)
        self.assertTrue((await self.get(f"/api/home?playing={VID}&local=true")).json()["allowed"])
        store.device_list_add(self.device, "blocked_words", {"word": "clouds"})
        self.assertEqual([], (await self.get("/api/library")).json()["items"])
        self.assertEqual(403, (await self.get("/library/" + VID)).status_code)
        self.assertFalse((await self.get(f"/api/home?playing={VID}&local=true")).json()["allowed"])
        store.device_list_remove(self.device, "blocked_words", "clouds")
        store.update_rules({"override": {"watching": False}})
        self.assertEqual(403, (await self.get("/library/" + VID)).status_code)
        self.assertEqual(1, len((await self.get("/api/library")).json()["items"]))
        store.update_rules({"override": None, "library_videos": []})
        self.assertEqual(403, (await self.get("/library/" + VID)).status_code)

    async def test_blocked_channel_wins_over_pick_and_search_off_hides_recommendations(self):
        store.update_rules({"approved_videos": [INFO], "search_enabled": False})
        store.device_list_add(self.device, "blocked_channels", {"id": "weather"})
        self.assertEqual([], (await self.get("/api/home")).json()["picks"])
        self.assertEqual([], (await self.get("/api/recommended")).json()["sections"])
        self.assertFalse((await self.get("/api/play/" + VID)).json()["allowed"])

    async def test_per_child_word_beats_family_pick(self):
        store.update_rules({"approved_videos": [INFO]})
        store.device_list_add(self.device, "blocked_words", {"word": "clouds"})
        self.assertEqual([], (await self.get("/api/home")).json()["picks"])
        self.assertFalse((await self.get("/api/play/" + VID)).json()["allowed"])

    async def test_watching_and_schedule_changes_return_updated_state(self):
        self.assertFalse((await self.admin("watching", {"on": False}))["watching"]["on"])
        self.assertTrue((await self.admin("watching/resume", {}))["watching"]["on"])
        schedule = {"days": [1, 2], "start": "19:00", "end": "22:00"}
        state = await self.admin("schedules/save", {"schedule": schedule})
        self.assertEqual("PC dashboard", state["me"])
        sid = state["rules"]["schedules"][0]["id"]
        self.assertEqual([], (await self.admin("schedules/delete", {"id": sid}))["rules"]["schedules"])

    async def test_authentication_boundaries(self):
        self.assertEqual(401, (await self.client.post("/api/prepare/" + VID)).status_code)
        self.assertEqual(401, (await self.client.get("/api/home?t=" + self.auth["Authorization"][7:])).status_code)
        self.assertEqual(401, (await self.client.get("http://other.invalid/admin/api/state")).status_code)
        self.assertEqual(403, (await self.client.post("/admin/api/rules", json={"autoplay": True})).status_code)
        self.assertFalse(store.rules()["autoplay"])

    async def test_failed_pairing_budget_is_shared_with_qr_page(self):
        with patch.object(version, "kids_app_url", return_value=None):
            store._pair_failures["127.0.0.1"] = [store.time.monotonic()] * 4
            await self.client.get("/add?code=invalid")
            result = await self.client.post("/api/pair", json={"code": "654321"})
            self.assertEqual(429, result.status_code)

    def test_pin_change_revokes_other_sessions(self):
        parent = store.add_parent("Mom", "123456")
        old = store.parent_login("Mom", "123456", "Old phone")
        current = store.parent_login("Mom", "123456", "Tablet")
        store.change_pin(parent["id"], "123456", "789123", current)
        self.assertIsNone(store.parent_session(old))
        self.assertEqual("Tablet", store.parent_session(current)["device"])

    async def test_input_validation(self):
        self.assertFalse(youtube.is_video_id(VID + "\n"))
        with self.assertRaises(ValueError):
            youtube.channel_from_url("https://example.invalid/channel")
        for body in ({"autoplay": "false"}, {"max_minutes": -1}, {"mode": "other"}):
            res = await self.client.post("/admin/api/rules", headers={"X-KidView-Admin": "1"}, json=body)
            self.assertEqual(400, res.status_code)
        with self.assertRaises(ValueError):
            version.download({"server": "missing-checksum.tar.gz"}, "server")

    async def test_personal_approvals_do_not_inherit_family_or_sibling_choices(self):
        store.update_rules({"approved_videos": [INFO], "library_videos": [INFO], "autoplay": True})
        library._items[VID] = {"state": "ready"}
        library._meta[VID] = INFO
        library.path(VID).write_bytes(b"contents")
        sibling = store.device(store.pair(store.family_code(), "Sibling"))["id"]
        for d in (self.device, sibling):
            await self.admin(f"devices/{d}/limits", {"reviewed_only": True})
        await self.admin("list/add", {"device": sibling, "key": "reviewed_videos", "item": {"id": VID}})
        self.assertTrue(app.api_home({"id": sibling})["picks"])
        self.assertEqual([VID], app.api_library({"id": sibling})["offline_ids"])
        store.set_saved(self.device, INFO, True)
        store.log("watch", "Test tablet", device_id=self.device, video_id=VID, title="Clouds")
        self.extract.reset_mock()
        self.assertFalse((await self.get("/api/home")).json()["search_enabled"])
        self.assertEqual([], (await self.get("/api/home")).json()["picks"])
        self.assertTrue((await self.get("/api/search?q=clouds")).json()["blocked"])
        self.assertEqual([], (await self.get("/api/recommended")).json()["sections"])
        for route in ("library", "history", "saved"):
            self.assertEqual([], (await self.get("/api/" + route)).json()["items"])
        for route in ("/library/" + VID, "/media/" + VID + "/combined", "/thumb/" + VID):
            self.assertEqual(403, (await self.get(route)).status_code)
        self.assertFalse((await self.get("/api/play/" + VID)).json()["allowed"])
        self.assertFalse((await self.client.post("/api/prepare/" + VID, headers=self.auth)).json()["ready"])
        self.assertEqual(403, (await self.client.post("/api/saved/" + VID, headers=self.auth, json={})).status_code)
        self.extract.assert_not_called()

    async def test_reviewed_only_download_and_withdrawal(self):
        await self.admin(f"devices/{self.device}/limits", {"reviewed_only": True, "offline_hours": 6})
        args = {"device": self.device, "key": "reviewed_videos"}
        await self.admin("list/add", {**args, "item": {"id": VID, "title": "wrong title"}})
        self.assertIn(VID, library._wanted(store.rules()))
        self.assertEqual("Clouds", (await self.get("/api/home")).json()["picks"][0]["title"])
        self.assertTrue((await self.get("/api/play/" + VID)).json()["allowed"])
        library._items[VID] = {"state": "ready"}
        library._meta[VID] = INFO
        library.path(VID).write_bytes(b"contents")
        other = store.device(store.pair(store.family_code(), "Sibling"))["id"]
        self.assertEqual([], app.api_library({"id": other})["items"])
        manifest = (await self.get("/api/library")).json()
        self.assertEqual([VID], manifest["offline_ids"])
        self.assertEqual(21600, manifest["offline_until"] - manifest["policy_us"] // 1_000_000)
        self.assertEqual(200, (await self.get("/library/" + VID)).status_code)
        ack = {"rules_rev": manifest["rules_rev"]}
        self.assertEqual(200, (await self.client.post("/api/library/synced", headers=self.auth, json=ack)).status_code)
        self.assertTrue(app.admin_device(self.device)["policy_current"])
        cards = app.admin_device_recommended(self.device)["sections"][0]["videos"]
        self.assertEqual("Approved by PC dashboard", cards[0]["reason"])
        store.device_list_add(self.device, "blocked_channels", {"id": "weather"})
        self.assertFalse((await self.get("/api/play/" + VID)).json()["allowed"])
        self.assertFalse(app.admin_device(self.device)["policy_current"])
        store.device_list_remove(self.device, "blocked_channels", "weather")
        await self.admin(f"devices/{self.device}/limits", {"offline_hours": 0})
        self.assertEqual(403, (await self.get("/library/" + VID)).status_code)
        self.assertTrue((await self.get("/api/play/" + VID)).json()["allowed"])
        await self.admin("list/remove", {**args, "id": VID})
        self.assertEqual(409, (await self.client.post("/api/library/synced", headers=self.auth, json=ack)).status_code)
        self.assertEqual([], (await self.get("/api/home")).json()["offline_ids"])
        self.assertFalse((await self.get("/api/play/" + VID)).json()["allowed"])
        self.assertNotIn(VID, library._wanted(store.rules()))

    async def test_single_use_code_and_expiry(self):
        self.assertIsNone(store.pair("654321", "reuse"))
        current = store.family_code()
        self.assertIsNotNone(store.pair(current, "next"))
        self.assertIsNone(store.pair(current, "reuse"))
        expired = store.family_code()
        with patch.object(time, "time", return_value=time.time()+601):
            self.assertIsNone(store.pair(expired, "expired"))
            self.assertNotEqual(expired, store.family_code())

    async def test_local_login_and_signed_in_devices(self):
        store.add_parent("One", "5678")
        self.assertEqual(401, (await self.client.get("/admin/api/state")).status_code)
        t = store.parent_login("One", "5678", "Phone")
        other = store.parent_login("One", "5678", "Other")
        auth = {"Authorization": "Bearer " + t}
        sessions = (await self.client.get("/admin/api/state", headers=auth)).json()["sessions"]
        self.assertEqual(2, len(sessions))
        self.assertNotIn(other, str(sessions))
        sid = next(s["id"] for s in sessions if not s["current"])
        self.assertEqual(200, (await self.client.post("/admin/api/sessions/revoke", json={"id": sid}, headers=auth)).status_code)
        self.assertIsNone(store.parent_session(other))
        with patch.object(time, "time", return_value=time.time()+8*86400):
            self.assertIsNone(store.parent_session(t))

    async def test_https_qr_and_header_only_thumbnails(self):
        with patch.object(app, "ORIGIN", "https://home.example:8765"):
            self.assertEqual("https://home.example:8765/admin", app.pair_link("parent", "other"))
            self.assertTrue(app.pair_link("kid", "other").startswith("https://home.example:8765/add?code="))
        url = "http://other.invalid/thumb/" + VID + "?t=" + self.auth["Authorization"][7:]
        self.assertEqual(401, (await self.client.get(url)).status_code)

    async def test_home_prewarm_only_prepares_the_first_pick(self):
        store.update_rules({"approved_videos": [INFO]})
        bad = await self.client.post("/api/prepare/testvideo02?home=true", headers=self.auth)
        self.assertFalse(bad.json()["ready"])
        self.extract.assert_not_called()
        ok = await self.client.post(f"/api/prepare/{VID}?home=true", headers=self.auth)
        self.assertTrue(ok.json()["ready"])
        self.assertFalse(store.history(self.device))

    def test_unicode_and_deceptive_titles(self):
        import filters
        self.assertIsNotNone(filters.find_word("Un vídeo de terror", ["video"]))
        self.assertIsNotNone(filters.find_word("Тест ужас", ["ужас"]))
        self.assertIsNotNone(filters.find_word("h0rr0r", ["horror"]))
        self.assertIsNone(filters.find_word("skills", ["kill"]))

    def test_signed_manifest_ignores_unsigned_fields_and_rejects_tampering(self):
        import base64
        from cryptography.hazmat.primitives import hashes, serialization
        from cryptography.hazmat.primitives.asymmetric import padding, rsa
        private = rsa.generate_private_key(public_exponent=65537, key_size=2048)
        key = private.public_key().public_bytes(serialization.Encoding.DER, serialization.PublicFormat.SubjectPublicKeyInfo)
        payload = b'{"version":"2.1.0"}'
        sig = private.sign(payload, padding.PKCS1v15(), hashes.SHA256())
        bundle = dict(version="8.0.0", signed=base64.b64encode(payload), signature=base64.b64encode(sig))
        with patch.object(Path, "read_bytes", return_value=base64.b64encode(key)):
            self.assertEqual("2.1.0", version.verified_release(bundle)["version"])
            with self.assertRaises(ValueError):
                version.verified_release({**bundle, "signed": base64.b64encode(b"{}")})
            with self.assertRaises(ValueError):
                version.verified_release({})

    async def test_change_during_lookup_discards_results(self):
        def change(*args):
            store.set_device_limits(self.device, {"reviewed_only": True})
            return [INFO]
        with patch.object(youtube, "search", side_effect=change):
            self.assertEqual([], (await self.get("/api/search?q=weather")).json()["results"])
        store.set_device_limits(self.device, {"reviewed_only": False})
        with patch.object(app.recommend, "for_device", side_effect=change):
            self.assertEqual([], (await self.get("/api/recommended")).json()["sections"])

    def test_older_release_is_never_installed(self):
        with patch.object(version, "can_update_itself", return_value=True), \
                patch.object(version, "fetch_latest", return_value={"version": "0.9.9"}):
            with self.assertRaisesRegex(RuntimeError, "up to date"):
                version.start_install()

    def test_https_setup_page_preserves_server_identity(self):
        page = app.webapp.add_page("https://home.example:8765", "654321", True, None, True)
        self.assertIn("https%3A%2F%2Fhome.example%3A8765", page)
        self.assertIn("code=654321", page)

    async def test_legacy_listener_authenticates_address_without_serving_content(self):
        import hashlib, hmac
        token = self.auth["Authorization"][7:]
        nonce = "a" * 64
        handle = hashlib.sha256(token.encode()).hexdigest()
        with patch.object(app, "ORIGIN", "https://home.example:8766"), patch.object(app, "LAN_IP", "192.168.1.2"):
            async with httpx.AsyncClient(transport=httpx.ASGITransport(app=app.migration), base_url="http://localhost") as old:
                self.assertEqual(404, (await old.get("/api/home", headers=self.auth)).status_code)
                self.assertEqual(404, (await old.get("/admin/api/state")).status_code)
                url = f"/.well-known/kidview?handle={handle}&challenge={nonce}"
                data = (await old.get(url)).json()
                target = "https://home.example:8766#192.168.1.2"
                self.assertEqual(target, data["target"])
                self.assertEqual(hmac.digest(token.encode(), f"kidview-upgrade-v1|{nonce}|{target}".encode(), "sha256").hex(), data["proof"])
                store.remove_device(self.device)
                self.assertEqual(403, (await old.get(url)).status_code)
