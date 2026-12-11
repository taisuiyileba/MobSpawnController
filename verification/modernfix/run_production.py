"""Boot installed production Forge/NeoForge with exactly the two release jars."""
from pathlib import Path
import argparse
import hashlib
import json
import queue
import re
import shutil
import subprocess
import threading
import time

ROOT = Path(__file__).resolve().parents[2]


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--loader', choices=['forge', 'neoforge'], required=True)
    args = parser.parse_args()
    loader = args.loader
    mc = '1.20.1' if loader == 'forge' else '1.21.1'
    loader_version = '1.20.1-47.4.20' if loader == 'forge' else '21.1.80'
    java = Path('C:/Program Files/BellSoft') / ('LibericaJDK-17' if loader == 'forge' else 'LibericaJDK-21') / 'bin/java.exe'
    run = ROOT / f'build/modernfix-production-{loader}'
    group = 'net/minecraftforge/forge' if loader == 'forge' else 'net/neoforged/neoforge'
    arg_file = run / 'libraries' / group / loader_version / 'win_args.txt'
    if not arg_file.is_file():
        raise SystemExit('Install the corresponding production server into ' + str(run))
    mods = run / 'mods'
    mods.mkdir(exist_ok=True)
    controller = ROOT / loader / 'build/libs' / f'mobspawncontroller-{loader}-{mc}-1.4.1.jar'
    modernfix = next((ROOT / 'build/modernfix-inspection' / loader).glob('*.jar'))
    for jar in [controller, modernfix]:
        shutil.copy2(jar, mods / jar.name)
    assert sorted(p.name for p in mods.glob('*.jar')) == sorted([controller.name, modernfix.name])
    config = run / 'config/mobspawncontroller'
    config.mkdir(parents=True, exist_ok=True)
    rules = {f'minecraft:{mob}': {'attributes': {'minecraft:generic.max_health': 80,
                                               'minecraft:generic.armor': 9}}
             for mob in ['iron_golem', 'snow_golem', 'villager']}
    (config / 'rules.json').write_text(json.dumps(rules, indent=2), encoding='utf-8')
    (run / 'eula.txt').write_text('eula=true\n', encoding='utf-8')
    properties = {
        'level-name': 'production-test-world', 'level-seed': '87654',
        'level-type': 'minecraft:flat', 'generate-structures': 'false',
        'generator-settings': json.dumps({'layers': [{'block': 'minecraft:bedrock', 'height': 1},
                                                     {'block': 'minecraft:stone', 'height': 3}],
                                          'biome': 'minecraft:plains'}),
        'online-mode': 'false', 'server-ip': '127.0.0.1',
        'server-port': '25651' if loader == 'forge' else '25653',
        'view-distance': '2', 'simulation-distance': '2', 'spawn-protection': '0',
        'max-tick-time': '-1', 'enable-rcon': 'false', 'difficulty': 'normal'}
    (run / 'server.properties').write_text(''.join(f'{k}={v}\n' for k, v in properties.items()), encoding='utf-8')
    destination = Path(__file__).parent / 'results'
    destination.mkdir(exist_ok=True)
    lines = []
    messages = queue.Queue()
    report = {'minecraft': mc, 'loader': loader, 'loader_version': loader_version,
              'artifacts': {p.name: hashlib.sha512(p.read_bytes()).hexdigest() for p in [controller, modernfix]}}
    command = [str(java), '-Xmx2G', '@' + str(arg_file.relative_to(run)), '--nogui']
    print('Starting production pair: ' + mc + ' ' + loader, flush=True)
    with (destination / f'{loader}-production.log').open('w', encoding='utf-8') as log:
        process = subprocess.Popen(command, cwd=run, stdin=subprocess.PIPE, stdout=subprocess.PIPE,
                                   stderr=subprocess.STDOUT, text=True, encoding='utf-8', errors='replace')

        def read_output():
            for line in process.stdout:
                lines.append(line)
                log.write(line)
                log.flush()
                messages.put(line)

        reader = threading.Thread(target=read_output, daemon=True)
        reader.start()

        def send(command):
            process.stdin.write(command + '\n')
            process.stdin.flush()

        def wait_for(pattern, timeout):
            deadline = time.monotonic() + timeout
            while time.monotonic() < deadline:
                try:
                    line = messages.get(timeout=0.5)
                    if re.search(pattern, line):
                        return True
                except queue.Empty:
                    if process.poll() is not None:
                        return False
            return False

        try:
            report['started'] = wait_for(r'Done \(', 180)
            if not report['started']:
                raise RuntimeError('Server did not finish startup')
            send('forceload add 0 0')
            for mob in ['iron_golem', 'snow_golem', 'villager']:
                send(f'summon minecraft:{mob} 0.5 4 0.5 {{NoAI:1b,Tags:["msc_{mob}"]}}')
            send('say MSC_SUMMONS_COMPLETE')
            if not wait_for('MSC_SUMMONS_COMPLETE', 30):
                raise RuntimeError('Summon commands did not complete')
            time.sleep(0.5)
            for mob in ['iron_golem', 'snow_golem', 'villager']:
                send(f'attribute @e[tag=msc_{mob},limit=1] minecraft:generic.max_health base get')
                send(f'attribute @e[tag=msc_{mob},limit=1] minecraft:generic.armor base get')
            send('say MSC_ATTRIBUTE_QUERIES_COMPLETE')
            if not wait_for('MSC_ATTRIBUTE_QUERIES_COMPLETE', 30):
                raise RuntimeError('Attribute queries did not complete')
            report['health_80_queries'] = sum('Base value of attribute' in line and '80.0' in line for line in lines)
            report['armor_9_queries'] = sum('Base value of attribute' in line and '9.0' in line for line in lines)
            report['passed'] = report['health_80_queries'] == 3 and report['armor_9_queries'] == 3
        except Exception as error:
            report['passed'] = False
            report['error'] = str(error)
        finally:
            if process.poll() is None:
                send('stop')
                try:
                    process.wait(timeout=45)
                except subprocess.TimeoutExpired:
                    process.terminate()
                    process.wait(timeout=10)
            reader.join(timeout=5)
            report['exit_code'] = process.returncode
            report['injection_errors'] = [line.strip() for line in lines
                                          if re.search(r'MixinApplyError|InjectionError|InvalidInjection|Critical injection failure|Mixin apply .*failed', line)]
            report['passed'] = report.get('passed', False) and process.returncode == 0 and not report['injection_errors']
    output = destination / f'{loader}-production.json'
    output.write_text(json.dumps(report, indent=2), encoding='utf-8')
    print(json.dumps(report, ensure_ascii=False), flush=True)
    if not report['passed']:
        raise SystemExit(1)


if __name__ == '__main__':
    main()
