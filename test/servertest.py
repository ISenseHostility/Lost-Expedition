#!/usr/bin/env python3
"""Tests the finished jars on real servers and in the real game.

    python3 test/servertest.py --accept-eula                          everything
    python3 test/servertest.py --accept-eula --mc 26.4 --loader forge only a part
    python3 test/servertest.py --accept-eula --only servers           servers, games, worlds or mods

Build the jars first. There are four parts:

- servers: every jar on a normally installed server, for every Minecraft version it's for.
- games:   a real game joins, digs up what a creeper leaves of a camp, reads the pages, and uses the relics. Screenshots go to <work>/screenshots.
- worlds:  worlds that move to a new version of the mod or of Minecraft keep everything. This needs the last release:
           --old <folder> is a checkout of it, with its jars built.
- mods:    the same jars next to other mods, downloaded from Modrinth: ones that replace structures or add biomes, and Sodium and Lithium in the game.

Needs Java 17, 21 and 25 in /usr/lib/jvm. Everything but the servers also needs portablemc, Xvfb, xdotool and ImageMagick.
Loaders, servers and games are downloaded to --work, and used again the next time.
"""
import argparse
import contextlib
import functools
import hashlib
import json
import math
import os
import re
import select
import shutil
import signal
import socket
import struct
import subprocess
import sys
import time
import traceback
import urllib.request
import uuid
import xml.etree.ElementTree as xml
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
MOD = 'lost_expedition'
LOADERS = ('fabric', 'forge', 'neoforge')
# Mods to test with, and what to look at: where the expeditions are headed, or the camps in the biomes of the mod with this id.
OTHER_MODS = {
    'yungs-better-desert-temples': 'scholars',
    'yungs-better-ocean-monuments': 'divers',
    'terralith': 'terralith',
    'biomes-o-plenty': 'biomesoplenty',
    'regions-unexplored': 'regions_unexplored',
    'oh-the-biomes-weve-gone': 'biomeswevegone',
}
# What Modrinth doesn't say that a mod needs.
ALSO_NEEDS = {'biomes-o-plenty': ('glitchcore', 'terrablender')}
# Mods with trees that grow through a camp, like a village can be built through it.
BIG_TREES = ('oh-the-biomes-weve-gone',)
# Camps that other mods have from Minecraft 26.4 on, with the least dirt paths.
SANDY_CAMPS = {'terralith': ('ancient_sands', 'red_oasis', 'bryce_canyon', 'ice_marsh')}
GAME_MODS = ('sodium', 'lithium')
CLIENT_ONLY = ('sodium',)
RELICS = {'felt_wraps': 'muffled', 'forged_signet': 'disguised', 'pearl_charm': 'clear_headed', 'reed_sandals': 'light_footed'}
PLAYER = 'Tester'
PLAYER_ID = uuid.UUID(bytes=hashlib.md5(f'OfflinePlayer:{PLAYER}'.encode()).digest(), version=3)
SEED = '1470'
WIDTH, HEIGHT, GUI_SCALE = 854, 480, 2


class Failed(Exception):
    pass


def check(condition, message):
    if not condition:
        raise Failed(message)


def say(text):
    print(time.strftime('%H:%M:%S'), text, flush=True)


def wait_for(what, condition, seconds=20, every=0.5):
    """Returns the first true value of condition()."""
    end = time.time() + seconds
    while True:
        value = condition()
        if value:
            return value
        check(time.time() < end, f'Waited {seconds} seconds for {what}')
        time.sleep(every)


# Versions -------------------------------------------------------------------------------------------------------------

def number(mc):
    return tuple(int(part) for part in mc.split('.'))


def properties(file):
    lines = [line.split('=', 1) for line in file.read_text().splitlines() if '=' in line and not line.startswith('#')]
    return {key.strip(): value.strip() for key, value in lines}


def lines():
    """Every jar line of the mod, and the Minecraft versions it's for."""
    found = {mc: [mc] for mc in ('1.20.1', '1.21.1')}
    for file in sorted((ROOT / '26.x/minecraft').glob('*.properties'), key=lambda file: number(file.stem)):
        found[file.stem] = properties(file)['publish_game_versions'].split(',')
    return found


def line_of(mc):
    return next(line for line, versions in lines().items() if mc in versions)


def jar(root, mc, loader):
    line = line_of(mc)
    if line == '1.20.1' and loader == 'neoforge':
        loader = 'forge'
    folder = f'{line}/{loader}/build/libs' if line.startswith('1.') else f'26.x/{loader}/versions/{line}/build/libs'
    version = properties(root / folder.split('/')[0] / 'gradle.properties')['mod_version']
    jars = list((root / folder).glob(f'{MOD}-{loader}-*-{version}.jar'))
    check(len(jars) == 1, f'Expected one jar in {root / folder}, found {jars}. Build it first')
    return jars[0]


def java(mc):
    major = 17 if number(mc) < (1, 20, 5) else 21 if number(mc) < (26,) else 25
    found = sorted(Path('/usr/lib/jvm').glob(f'java-{major}-*/bin/java')) + sorted(Path('/usr/lib/jvm').glob(f'*{major}*/bin/java'))
    check(found, f'No Java {major} in /usr/lib/jvm')
    return str(found[0])


# Downloads ------------------------------------------------------------------------------------------------------------

def fetch(url):
    for attempt in range(4):
        try:
            with urllib.request.urlopen(urllib.request.Request(url, headers={'User-Agent': 'servertest'}), timeout=120) as response:
                return response.read()
        except OSError as e:
            if attempt == 3 or getattr(e, 'code', 0) == 404:
                raise Failed(f'Download failed: {url}: {e}')
            say(f'  {url}: {e}, trying again')
            time.sleep(60 * (attempt + 1))


def download(url, file):
    if not file.exists():
        file.parent.mkdir(parents=True, exist_ok=True)
        part = file.with_name(file.name + '.part')
        part.write_bytes(fetch(url))
        part.rename(file)
    return file


@functools.cache
def newest_loader(mc, loader):
    """The newest version of the loader for a Minecraft version."""
    if loader == 'fabric':
        return next(entry['loader']['version'] for entry in json.loads(fetch(f'https://meta.fabricmc.net/v2/versions/loader/{mc}')) if entry['loader']['stable'])
    if loader == 'forge':
        return json.loads(fetch('https://files.minecraftforge.net/net/minecraftforge/forge/promotions_slim.json'))['promos'][f'{mc}-latest']
    if mc == '1.20.1':
        versions = xml.fromstring(fetch('https://maven.neoforged.net/releases/net/neoforged/forge/maven-metadata.xml')).iter('version')
        return [v.text for v in versions if v.text.startswith('1.20.1-47.1.')][-1]
    versions = json.loads(fetch('https://maven.neoforged.net/api/maven/versions/releases/net/neoforged/neoforge'))['versions']
    prefix = {2: f'{mc}.0.', 3: f'{mc}.'}[len(number(mc))] if number(mc) >= (26,) else mc[2:] + '.'
    return [version for version in versions if version.startswith(prefix)][-1]


@functools.cache
def fabric_api(mc):
    query = f'https://api.modrinth.com/v2/project/fabric-api/version?game_versions=%5B%22{mc}%22%5D&loaders=%5B%22fabric%22%5D'
    file = json.loads(fetch(query))[0]['files'][0]
    return file['url'], file['filename']


@functools.cache
def modrinth(slug, mc, loader):
    """The newest files of a mod and of every mod it needs: {project: (address, name)}. Empty if it isn't out for this version."""
    found = {}

    def add(project):
        query = f'https://api.modrinth.com/v2/project/{project}/version?game_versions=%5B%22{mc}%22%5D&loaders=%5B%22{loader}%22%5D'
        versions = json.loads(fetch(query))
        if not versions:
            return False
        version = versions[0]
        file = next((file for file in version['files'] if file['primary']), version['files'][0])
        found[version['project_id']] = file['url'], file['filename']
        return all(need['project_id'] in found or add(need['project_id']) for need in version['dependencies']
                   if need['dependency_type'] == 'required' and need['project_id'] and need['project_id'] != 'P7dR8mSH')  # Fabric API is there already
    return found if add(slug) and all(add(need) for need in ALSO_NEEDS.get(slug, ())) else {}


def mods(work, folder, root, mc, loader, others=()):
    shutil.rmtree(folder, ignore_errors=True)
    folder.mkdir(parents=True)
    shutil.copy(jar(root, mc, loader), folder)
    if loader == 'fabric':
        url, name = fabric_api(mc)
        shutil.copy(download(url, work / 'downloads' / name), folder)
    for slug in others:
        for url, name in modrinth(slug, mc, loader).values():
            shutil.copy(download(url, work / 'downloads' / f'{mc}-{loader}' / name), folder)


# Server ---------------------------------------------------------------------------------------------------------------

class Rcon:
    def __init__(self, port):
        self.socket = socket.create_connection(('127.0.0.1', port), timeout=120)
        self.send(1, 3, 'test')
        check(self.receive()[0] == 1, 'RCON refused the password')

    def send(self, number, kind, text):
        data = struct.pack('<ii', number, kind) + text.encode() + b'\0\0'
        self.socket.sendall(struct.pack('<i', len(data)) + data)

    def exactly(self, size):
        data = b''
        while len(data) < size:
            part = self.socket.recv(size - len(data))
            if not part:
                raise ConnectionError('The server closed RCON')
            data += part
        return data

    def receive(self):
        data = self.exactly(struct.unpack('<i', self.exactly(4))[0])
        return struct.unpack('<i', data[:4])[0], data[8:-2].decode(errors='replace')

    def command(self, text):
        # Long answers come in parts. The answer to an unknown kind of packet marks the end. It can't be sent right
        # away, as the server only reads one packet at a time. Forge 1.21.1 doesn't answer at all if there's nothing to say.
        self.send(2, 2, text)
        select.select([self.socket], [], [], 1)
        self.send(3, 99, '')
        answer = ''
        while True:
            number, part = self.receive()
            if number == 3:
                return answer.strip()
            answer += part


def free_port():
    with socket.socket() as s:
        s.bind(('127.0.0.1', 0))
        return s.getsockname()[1]


# What Forge and NeoForge say about every mod and about the game itself, when a world moves to a newer version.
# NeoForge gave the data packs of mods other names after 1.20.1: test_move checks that they're still there.
# Fabric names everything that a new version of a mod adds to an existing world.
MOVED = ('mods have version differences that were not resolved', 'Object did not get ID it asked for', 'Missing data pack mod:', 'to saved/remote registry.')


def problems(log):
    """Warnings and errors about the mod in a log file."""
    found, record = [], []
    for line in log.read_text(errors='replace').splitlines() + ['[end]']:
        if re.match(r'\[', line):
            text = '\n'.join(record)
            if record and re.search(r'[/\[](WARN|ERROR|FATAL)\]', record[0]) and re.search(r'lost_expedition|Lost Expedition|isensehostility', text) \
                    and not any(notice in record[0] for notice in MOVED):
                found.append(text[:3000])
            record = [line]
        else:
            record.append(line)
    return found


def stop_process(process, seconds=60):
    if process.poll() is None:
        with contextlib.suppress(ProcessLookupError):
            os.killpg(process.pid, signal.SIGTERM)
        try:
            process.wait(seconds)
        except subprocess.TimeoutExpired:
            os.killpg(process.pid, signal.SIGKILL)
            process.wait()


class Server:
    def __init__(self, work, mc, loader, root, others=()):
        self.mc, self.loader, self.number, self.others = mc, loader, number(mc), others
        self.version = newest_loader(mc, loader)
        self.folder = work / 'servers' / f'{loader}-{mc}'
        self.logs = work / 'logs'
        self.clean_log = True
        self.process = None
        self.install(work)
        mods(work, self.folder / 'mods', root, mc, loader, [mod for mod in others if mod not in CLIENT_ONLY])
        shutil.rmtree(self.folder / 'world', ignore_errors=True)

    def install(self, work):
        done = self.folder / f'installed-{self.version}'
        if done.exists():
            return
        shutil.rmtree(self.folder, ignore_errors=True)
        self.folder.mkdir(parents=True)
        if self.loader == 'fabric':
            installer = json.loads(fetch('https://meta.fabricmc.net/v2/versions/installer'))[0]['version']
            download(f'https://meta.fabricmc.net/v2/versions/loader/{self.mc}/{self.version}/{installer}/server/jar', self.folder / 'server.jar')
        else:
            if self.loader == 'forge':
                name, base = f'{self.mc}-{self.version}', 'https://maven.minecraftforge.net/net/minecraftforge/forge/{0}/forge-{0}-installer.jar'
            elif self.mc == '1.20.1':
                name, base = self.version, 'https://maven.neoforged.net/releases/net/neoforged/forge/{0}/forge-{0}-installer.jar'
            else:
                name, base = self.version, 'https://maven.neoforged.net/releases/net/neoforged/neoforge/{0}/neoforge-{0}-installer.jar'
            installer = download(base.format(name), work / 'downloads' / f'{self.loader}-{name}-installer.jar')
            for attempt in range(4):
                result = subprocess.run([java(self.mc), '-jar', str(installer), '--installServer'], cwd=self.folder, capture_output=True, text=True, timeout=1200)
                if result.returncode == 0:
                    break
                check(attempt < 3, f'The installer failed:\n{result.stdout[-3000:]}{result.stderr[-1000:]}')
                time.sleep(60 * (attempt + 1))
        done.touch()

    def start(self):
        self.port, rcon = free_port(), free_port()
        (self.folder / 'eula.txt').write_text('eula=true\n')
        settings = {'online-mode': 'false', 'enforce-secure-profile': 'false', 'white-list': 'false', 'server-port': self.port, 'enable-rcon': 'true', 'rcon.port': rcon,
                    'rcon.password': 'test', 'level-seed': SEED, 'spawn-protection': 0, 'difficulty': 'peaceful', 'view-distance': 5, 'simulation-distance': 5,
                    'max-tick-time': -1, 'sync-chunk-writes': 'false', 'pause-when-empty-seconds': -1}
        (self.folder / 'server.properties').write_text(''.join(f'{key}={value}\n' for key, value in settings.items()))
        self.logs.mkdir(parents=True, exist_ok=True)
        self.log = self.logs / f'server-{self.loader}-{self.mc}-{time.time_ns()}.log'
        arguments = ['-jar', 'server.jar'] if self.loader == 'fabric' else ['@' + str(next(self.folder.glob('libraries/net/*/*/*/unix_args.txt')).relative_to(self.folder))]
        with self.log.open('w') as log:
            self.process = subprocess.Popen([java(self.mc), '-Xmx2G', *arguments, 'nogui'], cwd=self.folder, stdin=subprocess.PIPE, stdout=log, stderr=subprocess.STDOUT, text=True,
                                            start_new_session=True)
        wait_for('the server to start', lambda: self.alive() and 'Done (' in self.text() and 'RCON running' in self.text(), 600, 1)
        self.rcon = Rcon(rcon)
        for old, new, value in (('commandModificationBlockLimit', 'max_block_modifications', '4000000'), ('doDaylightCycle', 'advance_time', 'false'),
                                ('doWeatherCycle', 'advance_weather', 'false'), ('keepInventory', 'keep_inventory', 'true')):
            self.run(f'gamerule {new if self.number >= (1, 21, 11) else old} {value}')
        self.run('time set day')

    def alive(self):
        check(self.process.poll() is None, f'The server stopped, see {self.log}\n' + self.text()[-2500:])
        return True

    def text(self):
        return self.log.read_text(errors='replace')

    def run(self, command):
        try:
            return self.rcon.command(command)
        except TimeoutError:
            self.process.send_signal(signal.SIGQUIT)  # writes what every thread is doing to the log
            time.sleep(5)
            raise Failed(f'The server did not answer "{command}" for two minutes, see the threads in {self.log}')

    def test(self, condition):
        return 'Test passed' in self.run(f'execute if {condition}')

    def stop(self):
        time.sleep(10)
        self.run('save-all flush')
        self.process.stdin.write('stop\n')
        self.process.stdin.flush()
        try:
            self.process.wait(120)
        except subprocess.TimeoutExpired:
            say('  The server hangs while stopping. It had saved everything, so it gets killed')
            self.kill()
        found = problems(self.log)
        check(not found or not self.clean_log, f'Problems in {self.log}:\n' + '\n'.join(found))

    def kill(self):
        if self.process:
            stop_process(self.process, 5)

    # Camps

    def find_camp(self, start=(0, 0)):
        answer = self.run(f'execute positioned {start[0]} 100 {start[1]} run locate structure #{MOD}:camps')
        found = re.search(r'\[(-?\d+), ~, (-?\d+)\]', answer)
        check(found, f'No camp: {answer}')
        x, z = int(found[1]), int(found[2])
        self.camp = (x >> 4) * 16, (z >> 4) * 16
        self.load_camp()
        return self.camp

    def load_camp(self):
        x, z = self.camp
        self.run(f'forceload add {x - 48} {z - 48} {x + 63} {z + 63}')
        for cx in range(x - 48, x + 64, 16):
            for cz in range(z - 48, z + 64, 16):
                wait_for('the camp to load', lambda: self.test(f'loaded {cx} 64 {cz}'), 180)

    def copy_patches(self, low, high):
        """Copies the suspicious dirt in a box into the sky, and returns whether there was any."""
        up = 319 - 184
        sky = low[1] + up
        answer = self.run('clone {} {} {} {} {} {} {} {} {} filtered {}:suspicious_dirt'.format(*low, *high, low[0], sky, low[2], MOD))
        check(re.search(r'cloned|No blocks', answer), f'clone said: {answer}')
        return 'uccessfully' in answer

    def count_patches(self):
        """How many blocks of suspicious dirt the camp has. It counts a copy, so the camp stays as it is."""
        x, z = self.camp
        low, high = (x - 48, 50, z - 48), (x + 63, 184, z + 63)
        self.run('fill {} {} {} {} {} {} air replace {}:suspicious_dirt'.format(x - 48, 185, z - 48, x + 63, 319, z + 63, MOD))
        if not self.copy_patches(low, high):
            return 0
        answer = self.run('fill {} {} {} {} {} {} air replace {}:suspicious_dirt'.format(x - 48, 185, z - 48, x + 63, 319, z + 63, MOD))
        found = re.search(r'filled (\d+)', answer)
        check(found, f'fill said: {answer}')
        return int(found[1])

    def clear_patches(self):
        """How many blocks of suspicious dirt the camp had, also if it's up in the mountains. They are gone after this."""
        x, z = self.camp
        found = re.search(r'filled (\d+)', self.run(f'fill {x - 48} 50 {z - 48} {x + 63} 315 {z + 63} air replace {MOD}:suspicious_dirt'))
        return int(found[1]) if found else 0

    def patches(self):
        """Where the camp's suspicious dirt is, by halving the box around it until it's one block."""
        x, z = self.camp
        found = []

        def search(low, high):
            if not self.copy_patches(low, high):
                return
            if low == high:
                found.append(low)
                return
            axis = max(range(3), key=lambda i: high[i] - low[i])
            middle = (low[axis] + high[axis]) // 2
            search(low, tuple(middle if i == axis else high[i] for i in range(3)))
            search(tuple(middle + 1 if i == axis else low[i] for i in range(3)), high)

        search((x - 48, 50, z - 48), (x + 63, 184, z + 63))
        self.run('fill {} {} {} {} {} {} air replace {}:suspicious_dirt'.format(x - 48, 185, z - 48, x + 63, 319, z + 63, MOD))
        return found


def test_server(work, mc, loader, root):
    """Installs a server, looks at a camp and at everything the mod adds, and looks again after a restart."""
    server = Server(work, mc, loader, root)
    items = ['suspicious_dirt', 'torn_page', 'field_journal', 'relic_scrap', *RELICS] + (['filed_key'] if server.number >= (1, 21) else [])
    try:
        server.start()
        server.find_camp()
        x, z = server.camp
        patches = server.count_patches()
        check(patches == 6, f'The camp at {server.camp} has {patches} patches of suspicious dirt')
        chest, pig = f'{x} 300 {z}', f'@e[type=pig,tag={MOD}]'
        server.run(f'setblock {chest} chest')
        for slot, item in enumerate(items):
            answer = server.run(f'item replace block {chest} container.{slot} with {MOD}:{item}')
            check('Replaced' in answer, f'{item}: {answer}')
        server.run(f'summon pig {x} 310 {z} {{NoAI:1b,NoGravity:1b,PersistenceRequired:1b,Tags:["{MOD}"]}}')
        for effect in RELICS.values():
            answer = server.run(f'effect give {pig} {MOD}:{effect} 1000000')
            check('Applied' in answer, f'{effect}: {answer}')
        if server.number >= (1, 21):  # 1.20.1 has no crafter. There, the game looks for the recipe
            server.run('setblock {} 304 {} crafter{{Items:[{{Slot:0b,id:"minecraft:book",count:1}},{{Slot:1b,id:"minecraft:string",count:1}}]}}'.format(x, z))
            server.run(f'setblock {x} 305 {z} redstone_block')
            wait_for('the recipe for the Field Journal', lambda: server.test(f'entity @e[type=item,nbt={{Item:{{id:"{MOD}:field_journal"}}}}]'), 10)
        for restarted in (False, True):
            if restarted:
                server.stop()
                server.start()
                server.load_camp()
                patches = server.count_patches()
                check(patches == 6, f'The camp has {patches} patches after a restart')
                wait_for('the pig to load', lambda: server.test(f'entity {pig}'))
            for slot, item in enumerate(items):
                check(server.test(f'data block {chest} Items[{{Slot:{slot}b,id:"{MOD}:{item}"}}]'), f'{item} is gone')
        for effect in RELICS.values():
            answer = server.run(f'effect clear {pig} {MOD}:{effect}')
            check('Removed' in answer, f'{effect} is gone after a restart: {answer}')
        server.stop()
    finally:
        server.kill()


# Game -----------------------------------------------------------------------------------------------------------------

class Game:
    """A real game on a screen of its own, played with the keyboard and the mouse, and checked through the server."""

    def __init__(self, work, server, root, name):
        self.work, self.server, self.name = work, server, name
        self.folder = work / 'games' / f'{server.loader}-{server.mc}'
        self.shots = work / 'screenshots'
        self.shots.mkdir(parents=True, exist_ok=True)
        self.process = self.screen = None
        mods(work, self.folder / 'mods', root, server.mc, server.loader, server.others)

    def start(self):
        server = self.server
        (self.folder / 'options.txt').write_text('\n'.join((
            'pauseOnLostFocus:false', 'onboardAccessibility:false', 'skipMultiplayerWarning:true', 'joinedFirstServer:true', 'tutorialStep:none', 'narrator:0',
            f'guiScale:{GUI_SCALE}', 'renderDistance:4', 'simulationDistance:5', 'maxFps:30', 'graphicsMode:0', 'soundCategory_master:0.0', 'toggleCrouch:false')) + '\n')
        runtime = self.work / 'runtime'
        runtime.mkdir(mode=0o700, exist_ok=True)
        read, write = os.pipe()
        self.screen = subprocess.Popen(['Xvfb', '-displayfd', str(write), '-screen', '0', f'{WIDTH}x{HEIGHT}x24'], pass_fds=[write], stdout=subprocess.DEVNULL,
                                       stderr=subprocess.DEVNULL, start_new_session=True)
        os.close(write)
        with os.fdopen(read) as pipe:
            display = pipe.readline().strip()
        self.env = dict(os.environ, DISPLAY=f':{display}', LIBGL_ALWAYS_SOFTWARE='1', SDL_VIDEO_FORCE_EGL='1', SDL_VIDEO_X11_FORCE_EGL='1', XDG_RUNTIME_DIR=str(runtime))
        version = {'fabric': f'fabric:{server.mc}:{server.version}', 'forge': f'forge::{server.mc}-{server.version}', 'neoforge': f'neoforge::{server.version}'}[server.loader]
        launcher = ['portablemc', '--main-dir', str(self.work / 'launcher'), 'start', version, '--mc-dir', str(self.folder), '--bin-dir', str(self.work / 'bin' / self.folder.name),
                    '--jvm', java(server.mc), '--username', PLAYER, '--join-server', 'localhost', '--join-server-port', str(server.port), '--resolution', f'{WIDTH}x{HEIGHT}']
        if '--main-dir' not in subprocess.run(['portablemc', '--help'], capture_output=True, text=True).stdout:
            launcher = ['portablemc', 'start', '--main-dir', launcher[2], *launcher[4:]]
        for attempt in range(4):
            seen = len(server.text())
            self.log = server.logs / f'game-{server.loader}-{server.mc}-{time.time_ns()}.log'
            with self.log.open('w') as log:
                self.process = subprocess.Popen(launcher, cwd=self.folder, env=self.env, stdout=log, stderr=subprocess.STDOUT, start_new_session=True)
            wait_for('the game to join', lambda: f'{PLAYER} joined the game' in server.text()[seen:] or self.process.poll() is not None, 900, 1)
            if self.process.poll() is None:
                break
            text = self.log.read_text(errors='replace')
            check(attempt < 3 and 'Setting user' not in text, f'The game stopped, see {self.log}\n{text[-2500:]}')
            say('  The game could not be downloaded, trying again')
            time.sleep(60 * (attempt + 1))
        server.run(f'gamemode survival {PLAYER}')
        # The window has no name on newer versions, but it's the one below the mouse.
        found = wait_for('the window', lambda: re.search(r'WINDOW=(\d+)', self.tool('mousemove', str(WIDTH // 2), str(HEIGHT // 2), 'getmouselocation', '--shell')))
        self.tool('windowfocus', found[1])
        # The keyboard works as soon as the world is on the screen.
        for slot in (4, 7):
            self.select(slot, 180)
        time.sleep(5)

    def tool(self, *arguments):
        return subprocess.run(['xdotool', *arguments], env=self.env, capture_output=True, text=True).stdout

    def key(self, name):
        self.tool('keydown', name)
        time.sleep(0.15)
        self.tool('keyup', name)
        time.sleep(0.3)

    def click(self, button=3, hold=0.12):
        self.tool('mousedown', str(button))
        time.sleep(hold)
        self.tool('mouseup', str(button))
        time.sleep(0.5)

    def screenshot(self, name):
        time.sleep(1)
        file = self.shots / f'{self.name}-{name}.png'
        subprocess.run(['import', '-window', 'root', str(file)], env=self.env, check=True, stderr=subprocess.DEVNULL)
        check(int(subprocess.run(['identify', '-format', '%k', str(file)], capture_output=True, text=True, check=True).stdout) > 20, f'{file} is empty')

    def data(self, path):
        return self.server.run(f'data get entity {PLAYER} {path}')

    def select(self, slot, seconds=20):
        def selected():
            check(self.process.poll() is None, f'The game stopped, see {self.log}')
            self.key(str(slot + 1))
            return self.data('SelectedItemSlot').endswith(f' {slot}')
        wait_for(f'slot {slot}', selected, seconds)

    def slots(self, item):
        """Where in the inventory an item is."""
        answers = (self.data(f'Inventory[{{Slot:{slot}b}}].id') for slot in range(36))
        return [slot for slot, answer in enumerate(answers) if answer.endswith(f'"{item}"')]

    def item(self, slot):
        return self.data(f'Inventory[{{Slot:{slot}b}}]')

    def put(self, slot, item):
        answer = self.server.run(f'item replace entity {PLAYER} hotbar.{slot} with {item}')
        check('Replaced' in answer, answer)

    def charges(self, slot):
        item = self.item(slot)
        # An item from 1.20.1 can have both, and then the component counts.
        found = re.search(r'lost_expedition:charges"?: ?(\d)', item) or re.search(r'Charges"?: ?(\d)', item)
        return int(found[1]) if found else 3

    def dig(self, pos):
        """Brushes a patch from above, and picks up what comes out."""
        x, y, z = pos
        server = self.server
        server.run(f'fill {x} {y + 1} {z} {x} {y + 2} {z} air')
        self.put(8, 'minecraft:brush')
        self.select(8)
        server.run(f'tp {PLAYER} {x}.5 {y + 1} {z}.5 0 90')
        time.sleep(2)
        near = f'@e[type=item,x={x},y={y},z={z},distance=..4]'
        server.run(f'kill {near}')  # seeds and the like, from the plants around the camp
        self.tool('mousedown', '3')
        try:
            wait_for('the patch to be brushed', lambda: server.test(f'block {x} {y} {z} dirt'), 60, 0.2)
        finally:
            self.tool('mouseup', '3')

        def picked_up():
            server.run(f'tp {near} {PLAYER}')  # it can roll out of reach
            time.sleep(0.5)
            return not server.test(f'entity {near}')
        wait_for('the find to be picked up', picked_up, 15)

    def read(self, slot):
        """Reads the Torn Page in a slot. It's used up then."""
        self.select(slot)
        self.click()
        wait_for('the page to be read', lambda: f'"{MOD}:torn_page"' not in self.item(slot))

    def journal(self, picture=None):
        """Opens the journal, and returns what's in it."""
        slot = self.slots(f'{MOD}:field_journal')
        if not slot:
            self.put(7, f'{MOD}:field_journal')
            slot = [7]
        self.select(slot[0])
        self.server.run(f'tp {PLAYER} ~ ~ ~ 0 -90')
        self.click()
        wait_for('the journal', lambda: 'journal.' in self.item(slot[0]))
        if picture:
            time.sleep(1)
            self.screenshot(picture)
            for _ in range(2):  # to the first page of the newest camp
                self.key('Next')
            self.screenshot(picture + '-page')
        self.key('Escape')
        time.sleep(1)
        return self.item(slot[0])

    def use_relic(self, item, slot, left):
        effect = RELICS[item]
        self.server.run(f'effect clear {PLAYER}')
        self.server.run(f'tp {PLAYER} ~ ~ ~ 0 -90')
        self.select(slot)
        self.click()
        wait_for(f'{item} to be used', lambda: self.charges(slot) == left, 10)
        self.screenshot(item)
        answer = self.server.run(f'effect clear {PLAYER} {MOD}:{effect}')
        check('Removed' in answer, f'{item} gives no {effect}: {answer}')

    def recharge(self, relic, scraps):
        """Clicks scraps onto a relic, both in the hotbar."""
        before = self.charges(relic)
        self.key('e')
        time.sleep(1.5)
        for slot in (scraps, relic):
            x, y = (WIDTH // GUI_SCALE - 176) // 2 + 16 + 18 * slot, (HEIGHT // GUI_SCALE - 166) // 2 + 150
            self.tool('mousemove', str(x * GUI_SCALE), str(y * GUI_SCALE))
            time.sleep(0.5)
            self.click(1)
        self.screenshot('recharged')
        self.key('Escape')
        wait_for('the relic to recharge', lambda: self.charges(relic) > before, 5)

    def stop(self):
        stop_process(self.process)
        stop_process(self.screen, 5)
        found = problems(self.log)
        check(not found, f'Problems in {self.log}:\n' + '\n'.join(found))

    def kill(self):
        for process in (self.process, self.screen):
            if process:
                stop_process(process, 5)


@contextlib.contextmanager
def playing(work, server, root, name):
    """A server with a real game on it. Both are stopped after."""
    game = Game(work, server, root, name)
    try:
        server.start()
        if getattr(server, 'camp', None):
            server.load_camp()
        game.start()
        yield game
        game.stop()
        server.stop()
    except BaseException:
        with contextlib.suppress(Exception):
            game.screenshot('FAILED')
        raise
    finally:
        game.kill()
        server.kill()


def page(camp, expedition, story, number_, mc):
    content = f'{{camp:{{dimension:"minecraft:overworld",pos:[I;{camp[0]},{camp[1]},{camp[2]}]}},expedition:"{MOD}:{expedition}",story:{story},page:{number_}}}'
    return f'{MOD}:torn_page{{Page:{content}}}' if number(mc) < (1, 20, 5) else f'{MOD}:torn_page[{MOD}:torn_page={content}]'


def test_game(work, mc, loader, root, others=()):
    """Plays a whole trip: dig, read, follow the map, use every relic, and recharge one."""
    server = Server(work, mc, loader, root, others)
    name = '-'.join((mc, loader, *others))
    with playing(work, server, root, name) as game:
        server.run(f'clear {PLAYER}')
        answer = server.run(f'recipe give {PLAYER} {MOD}:field_journal')
        check('Unlocked' in answer or 'No new recipes' in answer, f'The recipe: {answer}')
        server.find_camp()
        patches = server.patches()
        check(len(patches) == 6, f'The camp has {len(patches)} patches')
        blow_up(server, max(patches, key=lambda patch: min(math.dist(patch, other) for other in patches if other != patch)))
        patches = server.patches()
        check(4 <= len(patches) <= 5, f'The camp has {len(patches)} patches left after the explosion')
        for i, pos in enumerate(patches):
            game.dig(pos)
            if i == 0:
                game.screenshot('camp')
        pages = game.slots(f'{MOD}:torn_page')
        relics = [slot for relic in (*RELICS, 'filed_key') for slot in game.slots(f'{MOD}:{relic}')]
        check(len(pages) == 3 and len(relics) == 1, f'Got {len(pages)} pages and {len(relics)} relics')
        for i, slot in enumerate(pages):
            game.read(slot)
            game.screenshot(f'page-{i + 1}')
        if not game.slots('minecraft:filled_map'):
            say(f'  {name}: there is no such place near this camp. Reading the pages of a camp of divers')
            for i in range(3):
                game.put(0, page((server.camp[0], 1, server.camp[1]), 'divers', 0, i, mc))
                game.read(0)
        maps = game.slots('minecraft:filled_map')
        check(len(maps) == 1, f'Got {len(maps)} maps')
        game.select(maps[0])
        game.screenshot('map')
        book = game.journal('journal')
        check(book.count('.story.') >= 3 and 'journal.lost_expedition.missing' not in book, f'The journal is not complete: {book[:3000]}')
        server.run(f'clear {PLAYER}')
        for slot, relic in enumerate(RELICS):
            game.put(slot, f'{MOD}:{relic}')
            if relic == 'pearl_charm':
                server.run(f'effect give {PLAYER} mining_fatigue 1000 2')
            game.use_relic(relic, slot, 2)
            check(relic != 'pearl_charm' or 'Removed' not in server.run(f'effect clear {PLAYER} mining_fatigue'), 'Mining Fatigue is still there')
        step_on_plate(server)
        if server.number >= (1, 21):
            use_key(game)
        game.put(5, f'{MOD}:relic_scrap 3')
        game.recharge(0, 5)
        check(game.charges(0) == 3 and f'"{MOD}:relic_scrap"' in game.item(5) + game.data('Inventory'), 'One scrap should be one charge')
    with playing(work, server, root, name) as game:
        again = game.journal()
        check(book.count('.story.') == again.count('.story.'), f'The journal changed after a restart: {again[:3000]}')
        check(game.charges(1) == 2, 'The charges changed after a restart')


def blow_up(server, pos):
    """Blows up a patch of suspicious dirt with a small creeper. The rest of the camp can still hold its pages and relic."""
    x, y, z = pos
    server.run(f'tp {PLAYER} {x + 5}.5 {y + 2} {z}.5')  # mobs far away from players stand still
    server.run('difficulty easy')  # there are no creepers on peaceful
    server.run(f'summon creeper {x}.5 {y + 1} {z}.5 {{ignited:1b,Fuse:1s,ExplosionRadius:1b}}')
    wait_for('the creeper to blow up the patch', lambda: server.test(f'block {x} {y} {z} air'), 10)
    server.run('difficulty peaceful')


def step_on_plate(server):
    """Stands on a pressure plate with the effect of the sandals, until it's gone."""
    x, z = server.camp
    server.run(f'setblock {x} 259 {z} stone')
    server.run(f'setblock {x} 260 {z} stone_pressure_plate')
    server.run(f'effect give {PLAYER} {MOD}:light_footed 1000')
    server.run(f'tp {PLAYER} {x}.5 260 {z}.5')
    time.sleep(3)
    check(server.test(f'entity @a[name={PLAYER},x={x},y=260,z={z},distance=..2]'), 'The player should be on the plate')
    check(server.test(f'block {x} 260 {z} stone_pressure_plate[powered=false]'), "The plate shouldn't feel the player")
    server.run(f'effect clear {PLAYER}')
    wait_for('the plate to feel the player', lambda: server.test(f'block {x} 260 {z} stone_pressure_plate[powered=true]'), 5)


def use_key(game):
    """Reopens a vault that has paid the player already."""
    server = game.server
    x, z = server.camp
    parts = struct.unpack('>iiii', PLAYER_ID.bytes)
    server.run(f'fill {x - 1} 249 {z - 1} {x + 1} 249 {z + 3} stone')
    server.run(f'setblock {x} 250 {z + 2} vault{{server_data:{{rewarded_players:[[I;{",".join(map(str, parts))}]]}}}}')
    check(server.test(f'data block {x} 250 {z + 2} server_data.rewarded_players[0]'), 'The vault should know the player')
    server.run(f'tp {PLAYER} {x}.5 250 {z}.5 0 35')
    time.sleep(2)
    game.put(4, f'{MOD}:filed_key')
    game.select(4)
    game.click()
    wait_for('the key to be used', lambda: game.charges(4) == 2, 10)
    game.screenshot('filed_key')
    check(not server.test(f'data block {x} 250 {z + 2} server_data.rewarded_players[0]'), 'The vault should have forgotten the player')


# Other mods -----------------------------------------------------------------------------------------------------------

def test_destination(work, mc, loader, root, mod):
    """A mod that replaces a structure: the expedition that was headed there still has somewhere to go."""
    server = Server(work, mc, loader, root, (mod,))
    try:
        server.start()
        answer = server.run(f'locate structure #{MOD}:destination/{OTHER_MODS[mod]}')
        check('is at' in answer, f'The {OTHER_MODS[mod]} are headed nowhere: {answer}')
        say(f'  {answer}')
        server.stop()
    finally:
        server.kill()


def test_biomes(work, mc, loader, root, mod, camps=8):
    """A mod that adds biomes: they have camps, and every camp has its six patches."""
    server = Server(work, mc, loader, root, (mod,))
    space, seen = OTHER_MODS[mod], {}
    own = ROOT / ('26.x/common/versions/26.4' if server.number >= (26, 3) else '1.21.1/common') / f'src/main/resources/data/{MOD}/tags/worldgen/biome/has_structure'
    biomes = {value['id'] for file in own.glob('camp_*.json') for value in json.loads(file.read_text())['values'] if isinstance(value, dict)}
    biomes = sorted(biome for biome in biomes if biome.startswith(space + ':'))
    try:
        server.start()
        for i in range(camps * 3):
            if len(seen) == camps:
                break
            start = (i % 6 * 1500 - 3750, i // 6 * 1500 - 3750)
            answer = server.run(f'execute positioned {start[0]} 100 {start[1]} run locate structure #{MOD}:camps')
            check('is at' in answer, f'No camp: {answer}')
            server.find_camp(start)
            x, z = server.camp
            if server.camp not in seen:
                structure = re.search(r'\((.+?)\)', answer)
                biome = next((biome for biome in biomes if server.test(f'biome {x + 8} 100 {z + 8} {biome}')), structure[1] if structure else '')
                seen[server.camp] = server.clear_patches(), biome
            server.run('forceload remove all')
        say(f'  {mod} {mc}: ' + ', '.join(f'{patches} patches in {biome}' for patches, biome in seen.values()))
        check(any(biome.startswith(space + ':') for _, biome in seen.values()), f'None of the camps is in a biome of {mod}')
        for (x, z), (patches, biome) in seen.items():
            if patches != 6:
                # A village or a tree can cover a part of a camp. What matters is still in there, if there are four patches left.
                answer = server.run(f'execute positioned {x} 100 {z} run locate structure #minecraft:village')
                village = re.search(r'\[(-?\d+), ~, (-?\d+)\]', answer)
                covered = mod in BIG_TREES or village and math.dist((x, z), (int(village[1]), int(village[2]))) < 120
                check(patches >= 4 and covered, f'The camp at {x}, {z} ({biome}) has {patches} patches')
        placed = []
        for i, camp in enumerate(SANDY_CAMPS.get(mod, ()) * 4 if server.number >= (26, 4) else ()):
            server.camp = 20000 + i * 160, 20000
            server.load_camp()
            answer = server.run(f'place structure {space}:abandoned_camp/{camp} {server.camp[0] + 8} 100 {server.camp[1] + 8}')
            check('Generated' in answer, answer)
            placed.append((camp, server.clear_patches()))
            server.run('forceload remove all')
        if placed:
            say(f'  {mod} {mc}, placed: {placed}')
        check(all(patches == 6 for _, patches in placed), 'A camp has fewer than six patches')
        server.stop()
    finally:
        server.kill()


def mod_tests(work, root, wanted, loaders):
    """Every mod on the newest version of every line that it's out for, with each loader."""
    for mc in wanted:
        if mc != lines()[line_of(mc)][-1]:
            continue
        for loader in loaders:
            for mod, space in OTHER_MODS.items():
                if modrinth(mod, mc, loader):
                    test = test_destination if space in ('scholars', 'divers') else test_biomes
                    # From 26.3 on the camps are the game's own, so they're only in the biomes of mods that add them.
                    if test == test_destination or number(mc) < (26, 3) or mod == 'terralith':
                        yield f'mods {mc} {loader} {mod}', functools.partial(test, work, mc, loader, root, mod)
            others = tuple(mod for mod in GAME_MODS if modrinth(mod, mc, loader))
            if others and mc in games():
                yield f'mods {mc} {loader} {" ".join(others)}', functools.partial(test_game, work, mc, loader, root, others)


# Worlds ---------------------------------------------------------------------------------------------------------------

def test_move(work, old, name, stages):
    """Half of a trip in the first stage, and the other half after moving the world through the others.

    stages: (Minecraft version, loader, checkout with the jars)
    """
    world = camp = None
    stories = set()
    for i, (mc, loader, root) in enumerate(stages):
        server = Server(work, mc, loader, root)
        server.clean_log = root != old  # what the last release logs can't be changed any more
        if world:
            shutil.copytree(world, server.folder / 'world')
            server.camp = camp
        with playing(work, server, root, f'move-{name}-{i + 1}-{mc}') as game:
            answer = server.run(f'locate structure #{MOD}:camps')
            check('is at' in answer, f'The data of the mod is missing: {answer}')
            if i == 0:
                server.run(f'clear {PLAYER}')
                camp = server.find_camp()
                patches = server.patches()
                check(len(patches) == 6, f'The camp has {len(patches)} patches')
                for pos in patches[:3]:
                    game.dig(pos)
                pages = game.slots(f'{MOD}:torn_page')
                check(len(pages) == 2, f'Expected two pages in the first three patches, got {len(pages)}')
                game.read(pages[0])
                game.put(6, f'{MOD}:pearl_charm')
                game.use_relic('pearl_charm', 6, 2)
                server.run(f'clear {PLAYER} {MOD}:field_journal')
                stories = set(re.findall(r'expedition\.[\w.]+\.story\.\d+\.\d', game.journal()))
                check(len(stories) == 1, f'Expected one page in the journal, got {stories}')
            elif root == old and number(mc) >= (26,):
                # The last release loses the journal here. What's read now has to stay as well.
                game.put(0, page((100, 1, 100), 'divers', 1, 0, mc))
                game.read(0)
                stories.add(f'expedition.{MOD}.divers.story.2.1')
            else:
                server.run(f'clear {PLAYER} {MOD}:field_journal')
                now = set(re.findall(r'expedition\.[\w.]+\.story\.\d+\.\d', game.journal('journal')))
                check(now == stories, f'The journal had {stories}, and now {now}')
            if i == len(stages) - 1:
                game.use_relic('pearl_charm', 6, 1)
                check(len(server.patches()) == 3, 'There should be three patches left')
                for pos in patches[3:]:
                    game.dig(pos)
                pages = game.slots(f'{MOD}:torn_page')
                check(len(pages) == 2, f'Expected the old page and the last one, got {len(pages)}')
                for slot in pages:
                    game.read(slot)
                book = game.journal('journal-complete')
                check(len(set(re.findall(r'expedition\.[\w.]+\.story\.\d+\.\d', book))) == len(stories) + 2, f'The story should be complete: {book[:3000]}')
                check(re.search(r'journal\.lost_expedition\.(destination|trail_cold)', book), 'The journal should say where they were going')
                relics = sum(len(game.slots(f'{MOD}:{relic}')) for relic in (*RELICS, 'filed_key')) + len(game.slots(f'{MOD}:relic_scrap'))
                check(relics == 2, f'Expected the charm and one find, got {relics}')
        world = work / 'worlds' / name
        shutil.rmtree(world, ignore_errors=True)
        shutil.copytree(server.folder / 'world', world)


def moves(old, new, mc, loaders):
    """name: stages, for every way a world can move."""
    found = {}
    every = [versions[-1] for versions in lines().values()]
    newest = every[-1]
    for version in every:
        for loader in loaders if line_of(version) in map(line_of, games()) else [loader for loader in loaders if loader == 'fabric']:
            found[f'{version}-{loader}'] = [(version, loader, old), (version, loader, new)]
    first_26 = next(versions[0] for line, versions in lines().items() if line.startswith('26.'))
    for loader in loaders:
        found[f'all-{loader}'] = [('1.20.1', loader, old), ('1.21.1', loader, new), (first_26, loader, new), (newest, loader, new)]
    if 'fabric' in loaders:
        found['direct'] = [('1.20.1', 'fabric', old), (newest, 'fabric', new)]
        found['moved-already'] = [('1.21.1', 'fabric', old), (newest, 'fabric', old), (newest, 'fabric', new)]
    return {name: stages for name, stages in found.items() if not mc or any(line_of(stage[0]) in mc or stage[0] in mc for stage in stages)}


def games():
    """The versions to play on: 1.20.1, 1.21.1, and the oldest and newest 26.x."""
    lines_26 = [versions for line, versions in lines().items() if line.startswith('26.')]
    return ['1.20.1', '1.21.1', lines_26[0][0], lines_26[-1][-1]]


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('--accept-eula', action='store_true', help='you accept https://aka.ms/MinecraftEULA for the servers')
    parser.add_argument('--mc', action='append', default=[], help='only this Minecraft version (26.4 also means 26.4.1). Can be given more than once')
    parser.add_argument('--loader', action='append', choices=LOADERS, help='only this loader. Can be given more than once')
    parser.add_argument('--only', action='append', choices=('servers', 'games', 'worlds', 'mods'), help='only this part. Can be given more than once')
    parser.add_argument('--name', action='append', help='only the tests with this in their name')
    parser.add_argument('--jars', type=Path, default=ROOT, help='test the jars of another checkout')
    parser.add_argument('--old', type=Path, help='a checkout of the last release with its jars built, for worlds that move')
    parser.add_argument('--work', type=Path, default=ROOT / 'test/run', help='where everything is downloaded and run')
    options = parser.parse_args()
    if not options.accept_eula:
        parser.error('running a server needs --accept-eula')
    parts = options.only or ['servers', 'games', 'worlds', 'mods']
    if 'worlds' in parts and not options.old:
        parser.error('worlds that move need --old, or leave them out with --only')
    work, loaders = options.work.resolve(), options.loader or list(LOADERS)
    wanted = [mc for line, versions in lines().items() for mc in versions if not options.mc or mc in options.mc or line in options.mc]
    if not wanted:
        parser.error(f'the versions are {", ".join(mc for versions in lines().values() for mc in versions)}')
    tests = []
    if 'servers' in parts:
        tests += [(f'server {mc} {loader}', functools.partial(test_server, work, mc, loader, options.jars.resolve())) for mc in wanted for loader in loaders]
    if 'games' in parts:
        tests += [(f'game {mc} {loader}', functools.partial(test_game, work, mc, loader, options.jars.resolve())) for mc in wanted if mc in games() for loader in loaders]
    if 'worlds' in parts:
        tests += [(f'world {name}', functools.partial(test_move, work, options.old.resolve(), name, stages)) for name, stages in moves(options.old.resolve(), options.jars.resolve(), options.mc, loaders).items()]
    if 'mods' in parts:
        tests += mod_tests(work, options.jars.resolve(), wanted, loaders)
    failed = []
    tests = [(name, test) for name, test in tests if not options.name or any(part in name for part in options.name)]
    for name, test in tests:
        start = time.time()
        try:
            test()
            say(f'PASSED {name} ({time.time() - start:.0f} s)')
        except Exception as e:
            failed.append(name)
            say(f'FAILED {name}: {e}' if isinstance(e, Failed) else f'FAILED {name}:\n{traceback.format_exc()}')
    say(f'{len(tests) - len(failed)} of {len(tests)} passed' + (', failed: ' + ', '.join(failed) if failed else ''))
    return 1 if failed or not tests else 0


if __name__ == '__main__':
    sys.exit(main())
