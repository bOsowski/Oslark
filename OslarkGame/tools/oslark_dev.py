#!/usr/bin/env python3
"""Oslark dev harness: mock backend + game launch + debug-console driving.

Subcommands:
  start          launch mock server (if needed) + game, wait until the game answers commands
  stop           kill the game and the mock server
  play [name]    select a character and enter the world
  send <cmd...>  send a debug-console command (info, move right 2, attack, ...) and print the reply
  status         info + screenshot saved to game_state.png
  shot [path]    screenshot only
  test           run ./gradlew core:test
"""
import argparse
import shutil
import socket
import subprocess
import sys
import time
from pathlib import Path

GAME_DIR = Path(__file__).resolve().parent.parent
HOME = Path.home()
CMD_FILE = HOME / "oslark_cmd.txt"
OUT_FILE = HOME / "oslark_out.txt"
SHOT_FILE = HOME / "OslarkScreenshot.png"
GAME_LOG = HOME / "oslark_game.log"
DETACHED = 0x00000008 | 0x00000200  # DETACHED_PROCESS | CREATE_NEW_PROCESS_GROUP
NEW_CONSOLE = 0x00000010


def powershell(script):
    return subprocess.run(
        ["powershell", "-NoProfile", "-Command", script],
        capture_output=True, text=True,
    ).stdout


def kill_matching(pattern):
    script = (
        "Get-CimInstance Win32_Process | "
        f"Where-Object {{ $_.CommandLine -like '*{pattern}*' }} | "
        "ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }"
    )
    powershell(script)


def port_open(host="127.0.0.1", port=8080):
    with socket.socket() as s:
        s.settimeout(0.5)
        return s.connect_ex((host, port)) == 0


def start_mock():
    if port_open():
        print("mock server already running on :8080")
        return
    subprocess.Popen(
        [sys.executable, str(Path(__file__).resolve()), "server"],
        creationflags=DETACHED,
        stdout=open(HOME / "oslark_mock.log", "w"),
        stderr=subprocess.STDOUT,
    )
    for _ in range(20):
        if port_open():
            break
        time.sleep(0.25)
    print("mock server started on :8080" if port_open() else "mock server FAILED to start")


def start_game():
    GAME_LOG.write_text("")
    # a visible console window: gradle output goes both there and the log, and a detached
    # gradle launch on this machine dies silently without one.
    subprocess.Popen(
        ["cmd", "/c", "gradlew.bat desktop:run > %s 2>&1" % GAME_LOG],
        cwd=GAME_DIR, creationflags=NEW_CONSOLE,
    )
    print("game launching (log: %s)..." % GAME_LOG)


def wait_ready(timeout=180):
    """Poll the debug console until the game process answers a command.

    Probes with 'stop' because 'info' touches World.player, which is not yet
    initialized on the character-selection screen.
    """
    deadline = time.time() + timeout
    while time.time() < deadline:
        if OUT_FILE.exists():
            OUT_FILE.unlink()
        CMD_FILE.write_text("stop")
        time.sleep(1)
        if OUT_FILE.exists():
            reply = OUT_FILE.read_text().strip()
            if reply:
                print("game ready")
                return True
        log = GAME_LOG.read_text(errors="replace")
        if "BUILD FAILED" in log or "Exception in thread" in log:
            print("game failed to start; tail of log:")
            print("\n".join(log.splitlines()[-15:]))
            return False
    print("game did not become ready in %ss" % timeout)
    return False


def send(command, timeout=10):
    if OUT_FILE.exists():
        OUT_FILE.unlink()
    CMD_FILE.write_text(command)
    deadline = time.time() + timeout
    while time.time() < deadline:
        time.sleep(0.3)
        if OUT_FILE.exists():
            reply = OUT_FILE.read_text().strip()
            if reply:
                return reply
    return "(no reply within %ss)" % timeout


def screenshot(dest):
    before = SHOT_FILE.stat().st_mtime if SHOT_FILE.exists() else 0
    send("screenshot")
    if SHOT_FILE.exists() and SHOT_FILE.stat().st_mtime > before:
        shutil.copyfile(SHOT_FILE, dest)
        return True
    return False


def cmd_start(args):
    start_mock()
    start_game()
    wait_ready()


def cmd_stop(_):
    kill_matching("com.bosowski.oslark.desktop.DesktopLauncher")
    kill_matching("oslark_dev.py server")
    kill_matching("org.gradle.appname=gradlew")
    print("game and mock server stopped")


def cmd_play(args):
    print(send("select %s" % (args.name or "SirLoin")))
    print(send("enter"))


def cmd_send(args):
    print(send(" ".join(args.args)))


def cmd_status(args):
    print(send("info"))
    dest = Path(args.path) if args.path else GAME_DIR / "game_state.png"
    if screenshot(dest):
        print("screenshot: %s" % dest)


def cmd_shot(args):
    dest = Path(args.path) if args.path else GAME_DIR / "game_state.png"
    if screenshot(dest):
        print("screenshot: %s" % dest)
    else:
        print("screenshot failed")


def cmd_test(_):
    subprocess.run(["cmd", "/c", "gradlew.bat", "core:test"], cwd=GAME_DIR)


def cmd_server(_):
    # the mock backend, kept here so the harness has no external file dependency
    import json
    from http.server import BaseHTTPRequestHandler, HTTPServer
    from urllib.parse import urlparse, parse_qs, parse_qsl

    characters = [
        {"name": "SirLoin", "characterClass": "Knight", "gender": "male"},
        {"name": "Elara", "characterClass": "Elf", "gender": "female"},
        {"name": "Morwun", "characterClass": "Wizard", "gender": "male"},
    ]
    seeds = [101, 202, 303]

    class Handler(BaseHTTPRequestHandler):
        def _send(self, body, content_type="application/json"):
            data = body.encode("utf-8")
            self.send_response(200)
            self.send_header("Content-Type", content_type)
            self.send_header("Content-Length", str(len(data)))
            self.end_headers()
            self.wfile.write(data)

        def do_GET(self):
            url = urlparse(self.path)
            if url.path == "/profile/profile":
                self._send(json.dumps({"username": "admin", "characters": characters}))
            elif url.path == "/seed/findId":
                self._send(parse_qs(url.query).get("value", ["0"])[0], "text/plain")
            elif url.path == "/highscore/characterHighscores":
                self._send(json.dumps({"highscores": [{"seed": s} for s in seeds]}))
            else:
                self._send("{}", "text/plain")

        def do_POST(self):
            url = urlparse(self.path)
            length = int(self.headers.get("Content-Length", 0))
            body = self.rfile.read(length).decode("utf-8") if length else ""
            if url.path == "/highscore/save":
                print("score saved:", dict(parse_qsl(body)), flush=True)
            self._send("ok", "text/plain")

        def log_message(self, fmt, *args):
            pass

    print("oslark mock server on http://127.0.0.1:8080", flush=True)
    HTTPServer(("127.0.0.1", 8080), Handler).serve_forever()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest="command", required=True)
    sub.add_parser("start")
    sub.add_parser("stop")
    play = sub.add_parser("play")
    play.add_argument("name", nargs="?")
    send_p = sub.add_parser("send")
    send_p.add_argument("args", nargs="+")
    status = sub.add_parser("status")
    status.add_argument("path", nargs="?")
    shot = sub.add_parser("shot")
    shot.add_argument("path", nargs="?")
    sub.add_parser("test")
    sub.add_parser("server")
    args = parser.parse_args()
    {
        "start": cmd_start, "stop": cmd_stop, "play": cmd_play, "send": cmd_send,
        "status": cmd_status, "shot": cmd_shot, "test": cmd_test, "server": cmd_server,
    }[args.command](args)


if __name__ == "__main__":
    main()