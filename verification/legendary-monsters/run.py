"""Inspect the current checkout with Legendary Monsters 2.2.4 in an isolated Forge server."""
from pathlib import Path
import argparse
import hashlib
import json
import math
import subprocess
import urllib.request

ROOT = Path(__file__).resolve().parents[2]
HERE = Path(__file__).resolve().parent
RESULTS = HERE / "results"
RUN = ROOT / "build/legendary-verification-run-forge"
CACHE = ROOT / "build/legendary-inspection"
VERSION_URL = "https://api.modrinth.com/v2/version/IznH3qje"
UPSTREAM_COMMIT = "dc5063fac4b23be9ba78533b115df48bd352a293"


def prepare(offline):
    CACHE.mkdir(parents=True, exist_ok=True)
    metadata = CACHE / "modrinth-version.json"
    if not metadata.exists():
        if offline:
            raise SystemExit("Run once without --offline to cache Legendary Monsters 2.2.4.")
        request = urllib.request.Request(VERSION_URL, headers={"User-Agent": "MobSpawnController-compatibility-inspection"})
        metadata.write_bytes(urllib.request.urlopen(request, timeout=45).read())
    version = json.loads(metadata.read_text(encoding="utf8"))
    assert version["id"] == "IznH3qje" and version["version_number"] == "2.2.4"
    artifact = next(item for item in version["files"] if item["primary"])
    jar = CACHE / "legendarymonsters-2.2.4.jar"
    if not jar.exists():
        if offline:
            raise SystemExit("Legendary Monsters jar is not cached. Run once without --offline.")
        with urllib.request.urlopen(artifact["url"], timeout=90) as source:
            jar.write_bytes(source.read())
    assert hashlib.sha512(jar.read_bytes()).hexdigest() == artifact["hashes"]["sha512"]

    RUN.mkdir(parents=True, exist_ok=True)
    (RUN / "eula.txt").write_text("eula=true\n", encoding="utf8")
    generator = {"biome": "minecraft:plains", "layers": [
        {"block": "minecraft:bedrock", "height": 1},
        {"block": "minecraft:dirt", "height": 2},
        {"block": "minecraft:grass_block", "height": 1}], "structure_overrides": []}
    properties = {
        "level-name": "legendary-test-world", "level-type": "minecraft:flat",
        "generator-settings": json.dumps(generator, separators=(",", ":")), "level-seed": "87654",
        "online-mode": "false", "server-ip": "127.0.0.1", "server-port": "25616",
        "view-distance": "2", "simulation-distance": "2", "spawn-protection": "0",
        "max-tick-time": "-1", "enable-rcon": "false", "difficulty": "normal"}
    (RUN / "server.properties").write_text("".join(f"{key}={value}\n" for key, value in properties.items()), encoding="utf8")
    return version["version_number"]


def validate(data):
    checks = []

    def check(name, condition):
        checks.append({"name": name, "passed": bool(condition)})

    def case(name):
        return next(item for item in data["cases"] if item["name"] == name)

    def attributes(stats, health=800, attack=77, armor=23):
        return (math.isclose(stats["max_health_base"], health)
                and math.isclose(stats["health"], health)
                and math.isclose(stats["attack_base"], attack)
                and math.isclose(stats["armor_base"], armor))

    check("Dedicated-server harness completed", data.get("completed"))
    for name in ["spawn_egg_before_tick", "spawn_egg_after_tick"]:
        check(name + " retains configured attributes", attributes(case(name)))
    for name, stages in [
        ("live_template_finalize_true_deny_false", ["before_tick", "after_tick"]),
        ("worldgen_template_finalize_true_deny_false_all_false", ["serialized", "after_worldgen_join", "after_tick"]),
        ("worldgen_template_finalize_false_deny_true_all_false", ["serialized", "after_worldgen_join", "after_tick"]),
    ]:
        result = case(name)
        check(name + " creates one boss", result["count"] == 1)
        for stage in stages:
            check(name + " " + stage + " retains attributes while asleep",
                  attributes(result[stage]) and result[stage]["sleep"])
    for name in ["live_template_finalize_true_deny_true", "worldgen_template_finalize_true_deny_true_all_false"]:
        check(name + " blocks the boss", case(name)["count"] == 0)
    for name in ["live_template_finalize_false_deny_true", "worldgen_template_finalize_false_deny_true_all_false"]:
        check(name + " reproduces missing structure-source classification", case(name)["count"] == 1)
    check("All spawn switches disabled blocks unfinalized template entities",
          case("worldgen_template_finalize_false_deny_true_all_true")["count"] == 0)
    for name in ["existing_template_nbt_before_join", "existing_template_nbt_after_worldgen_join", "existing_template_nbt_after_tick"]:
        check(name + " keeps already-saved attributes", attributes(case(name), 400, 15, 12))
    check("Real extra-spawner creates five bosses", case("extra_spawner_deny_natural_false")["count"] == 5)
    check("Natural-spawn switch blocks extra-spawner", case("extra_spawner_deny_natural_true")["count"] == 0)
    extra = [item for item in data["cases"] if item["name"] == "extra_spawner_entity"]
    check("Every extra-spawner boss receives the configured attributes", len(extra) == 5 and all(attributes(item) for item in extra))
    for attack in [15.0, 77.0]:
        result = case(f"real_skill_with_attack_attribute_{attack}")
        check(f"Real skill at attack attribute {attack} deals 13 damage",
              result["attack_base"] == attack and result.get("living_hurt_event_amount") == 13)
    limits = case("attribute_limits_requested_health_2000_armor_31")
    check("Vanilla attribute ranges clamp health and armor", limits["max_health_base"] == 1024 and limits["armor_base"] == 30)
    data["checks"] = checks
    data["checks_passed"] = all(check["passed"] for check in checks)
    return data


def record_run(command, legendary_monsters_version):
    status = subprocess.check_output(
        ["git", "status", "--porcelain", "--untracked-files=normal"], cwd=ROOT, text=True)
    inputs = [
        CACHE / "legendarymonsters-2.2.4.jar",
        HERE / "src/com/mobspawncontroller/verification/LegendaryMonsterVerification.java",
    ]
    provenance = {
        "mobspawncontroller_commit": subprocess.check_output(["git", "rev-parse", "HEAD"], cwd=ROOT, text=True).strip(),
        "mobspawncontroller_worktree_dirty": bool(status.strip()),
        "legendary_monsters_version": legendary_monsters_version,
        "modrinth_version": "IznH3qje",
        "upstream_source_commit": UPSTREAM_COMMIT,
        "runtime": "Dedicated Forge development server built from the current checkout",
        "template": "legendary_monsters:collapsed_kingdom_arena",
        "template_changes": "Building blocks omitted and entity relocated with its shipped NBT preserved",
        "configured_attributes": {"max_health": 800, "attack_damage": 77, "armor": 23},
        "command": subprocess.list2cmdline([Path(command[0]).name, *command[1:]]),
        "hashes": {path.relative_to(ROOT).as_posix(): hashlib.sha256(path.read_bytes()).hexdigest()
                   for path in inputs},
    }
    (RUN / "legendary-monsters-run.json").write_text(json.dumps(provenance, indent=2), encoding="utf8")


def collect():
    report = RUN / "legendary-monsters-results.json"
    if not report.exists():
        raise SystemExit("No completed Legendary Monsters run found. Run the inspection first.")
    data = json.loads(report.read_text(encoding="utf8"))
    if not data.get("completed"):
        raise SystemExit(f"Server verification did not complete. Inspect {report} and {CACHE / 'server.log'}.")
    provenance = data.pop("provenance", None)
    if provenance is None:
        raise SystemExit("The saved run predates version tracking. Run a fresh inspection before collecting.")
    data = validate(data)
    RESULTS.mkdir(exist_ok=True)
    (RESULTS / "forge.json").write_text(json.dumps(data, indent=2, ensure_ascii=False), encoding="utf8")
    (RESULTS / "provenance.json").write_text(json.dumps(provenance, indent=2), encoding="utf8")
    print(f"Completed={data['completed']}; checks={len(data['checks'])}; all_passed={data['checks_passed']}")
    if not data["checks_passed"]:
        raise SystemExit("Unexpected results: " + str([item for item in data["checks"] if not item["passed"]]))


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--offline", action="store_true")
    parser.add_argument("--collect", action="store_true", help="Validate and retain the last completed run without starting another server")
    args = parser.parse_args()
    if not args.collect:
        legendary_monsters_version = prepare(args.offline)
        report = RUN / "legendary-monsters-results.json"
        command = [str(ROOT / "gradlew.bat"), "-I", "verification/legendary-monsters/verify.init.gradle",
                   ":forge:runServer", "-x", ":forge:downloadAssets", "--console=plain"]
        if args.offline:
            command.append("--offline")
        record_run(command, legendary_monsters_version)
        report.unlink(missing_ok=True)
        print("Starting isolated Legendary Monsters inspection", flush=True)
        with (CACHE / "server.log").open("w", encoding="utf8") as log:
            process = subprocess.run(command, cwd=ROOT, stdout=log, stderr=subprocess.STDOUT, timeout=600)
        if process.returncode or not report.exists():
            raise SystemExit(f"Server verification failed; inspect {CACHE / 'server.log'}")
    collect()


if __name__ == "__main__":
    main()
