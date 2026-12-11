"""Prepare and run an isolated, naturally generated world on any supported loader."""
from pathlib import Path
import argparse
import json
import shutil
import subprocess

ROOT = Path(__file__).resolve().parents[2]


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--loader', choices=['fabric', 'forge', 'neoforge'], required=True)
    parser.add_argument('--offline', action='store_true')
    parser.add_argument('--alexsmobs', type=Path)
    parser.add_argument('--citadel', type=Path)
    args = parser.parse_args()
    loader = args.loader
    run = ROOT / f'build/structure-verification-run-{loader}'
    run.mkdir(parents=True, exist_ok=True)
    (run / 'eula.txt').write_text('eula=true\n', encoding='utf-8')
    properties = {
        'level-name': 'structure-test-world', 'level-seed': '87654',
        'online-mode': 'false', 'server-ip': '127.0.0.1',
        'server-port': '25605' if loader == 'fabric' else '25606',
        'view-distance': '2', 'simulation-distance': '2', 'spawn-protection': '0',
        'max-tick-time': '-1', 'enable-rcon': 'false', 'difficulty': 'normal',
        'sync-chunk-writes': 'false'}
    (run / 'server.properties').write_text(''.join(f'{k}={v}\n' for k, v in properties.items()), encoding='utf-8')
    for mod in [args.alexsmobs, args.citadel]:
        if mod:
            mod_repo = ROOT / 'build/structure-verification-mods'
            mod_repo.mkdir(exist_ok=True)
            shutil.copy2(mod, mod_repo / mod.name)
    destination = Path(__file__).parent / 'results'
    destination.mkdir(exist_ok=True)
    report = run / 'structure-spawn-results.json'
    report.unlink(missing_ok=True)
    command = [str(ROOT / 'gradlew.bat'), '-I', 'verification/structure-spawns/verify.init.gradle',
               f'-Dmsc.verify.loader={loader}', f':{loader}:runServer', '--console=plain']
    if args.offline:
        command.append('--offline')
    if args.alexsmobs and args.citadel:
        command.append('-Dmsc.verify.modded=true')
    print('Starting structure reproduction: ' + loader, flush=True)
    with (destination / f'{loader}.log').open('w', encoding='utf-8') as log:
        process = subprocess.run(command, cwd=ROOT, stdout=log, stderr=subprocess.STDOUT, timeout=900)
    if report.exists():
        data = json.loads(report.read_text(encoding='utf-8'))
        if args.alexsmobs and not all('alexsmobs:raccoon' in case.get('spawned_30_triggers_focused', {})
                                     for case in data.get('cases', [])):
            data['passed'] = False
            data['error'] = 'Alex\'s Mobs raccoon was not exercised in every structure'
        (destination / f'{loader}.json').write_text(json.dumps(data, indent=2), encoding='utf-8')
        print(f'Passed={data["passed"]}; {len(data["checks"])} checks; {destination / (loader + ".json")}', flush=True)
        if data['passed'] and process.returncode == 0:
            return
    raise SystemExit(f'Failed: inspect {destination / (loader + ".log")}')


if __name__ == '__main__':
    main()
