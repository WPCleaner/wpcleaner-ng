#!/usr/bin/env python3
"""Profile a running WPCleanerNG bot and aggregate its JFR recordings.

Commands:
  status                       bot process, JDK, machine state (AC, frequency, temperature),
                               bzip2 readers with their progress in each content file
  threads <pid> [seconds]      CPU per thread group of the bot (top -H over <seconds>, default 10)
                               and of the bzip2 processes
  record <pid> <file.jfr> [seconds]
                               JFR recording with the profile settings (default 90 s), waits for it
  detectors <file.jfr> [lines] content file phase: CPU of the detector threads by shared analysis,
                               cached element and algorithm, hot methods (default 25 lines)
  recheck <file.jfr>           live re-check phase: time of the re-check thread in network reads,
                               throttle sleeps and CPU, and what the CPU does

The JFR files are read with `jfr print` as a stream: never convert a whole recording to JSON
(4 GB for 90 s of a full run).
"""

import collections
import glob
import os
import re
import subprocess
import sys
import time

BOT_MARKER = "wpcleaner-application-bot"
DETECTOR_FRAME = "PageErrorsDetector.detect"
RECHECK_FRAME = "CurrentRevisionChecker."
SHARED_FRAMES = (
    ("WikiContainer.ensureAnalyzed", "WikiContainer"),
    ("PreprocessorContainer.ensureAnalyzed", "Preprocessor"),
    ("PageAnalysis.getCached", "getCached"),
)
ALGORITHM = re.compile(r"lib\.check\.algorithm\..*\.(CheckAlgorithm\d+)\.")
FRAME = re.compile(r"^\s+([\w$.]+)\(")
THREAD = re.compile(r'(?:sampledThread|eventThread) = "([^"]*)"')
DURATION = re.compile(r"duration = ([\d.]+) (ns|us|ms|s|m|h)")
DURATION_UNITS = {"ns": 1e-9, "us": 1e-6, "ms": 1e-3, "s": 1.0, "m": 60.0, "h": 3600.0}


def run(args):
    return subprocess.run(args, capture_output=True, text=True, check=False).stdout


def jdk_bin(pid):
    return os.path.dirname(os.path.realpath(f"/proc/{pid}/exe"))


def bot_pids():
    pids = []
    for cmdline in glob.glob("/proc/[0-9]*/cmdline"):
        try:
            with open(cmdline, "rb") as file:
                args = file.read().replace(b"\0", b" ").decode(errors="replace")
        except OSError:
            continue
        if BOT_MARKER in args and "java" in args.split(" ")[0]:
            pids.append(int(cmdline.split("/")[2]))
    return sorted(pids)


def read_first(pattern):
    values = []
    for path in sorted(glob.glob(pattern)):
        try:
            with open(path) as file:
                values.append(file.read().strip())
        except OSError:
            pass
    return values


def machine_state():
    ac = read_first("/sys/class/power_supply/A*/online")
    with open("/proc/cpuinfo") as file:
        mhz = [float(line.split(":")[1]) for line in file if line.startswith("cpu MHz")]
    temperatures = [int(value) / 1000 for value in read_first("/sys/class/thermal/thermal_zone*/temp") if value]
    print(f"AC online: {','.join(ac) or 'unknown'}   CPUs: {os.cpu_count()}"
          f"   average frequency: {sum(mhz) / len(mhz):.0f} MHz   max temperature: "
          f"{max(temperatures) if temperatures else 'unknown'} °C")


def bzip2_progress():
    for pid in run(["pgrep", "-f", "bzip2 -dc"]).split():
        fd_dir = f"/proc/{pid}/fd"
        try:
            for fd in os.listdir(fd_dir):
                target = os.readlink(f"{fd_dir}/{fd}")
                if target.endswith(".bz2"):
                    with open(f"/proc/{pid}/fdinfo/{fd}") as info:
                        position = int(next(line for line in info if line.startswith("pos")).split()[1])
                    size = os.path.getsize(target)
                    cpu = run(["ps", "-o", "pcpu=", "-p", pid]).strip()
                    print(f"  bzip2 {pid}: {os.path.basename(target)} {position * 100 // size}% read, CPU {cpu}%")
        except OSError:
            continue


def status():
    pids = bot_pids()
    if not pids:
        print("No bot process found")
    for pid in pids:
        elapsed, cpu, rss = run(["ps", "-o", "etime=,pcpu=,rss=", "-p", str(pid)]).split()
        print(f"bot pid {pid}: elapsed {elapsed}, CPU {cpu}%, RSS {int(rss) // 1024} MB, JDK {jdk_bin(pid)}")
    machine_state()
    bzip2_progress()


def threads(pid, seconds):
    output = run(["top", "-H", "-b", "-n", "2", "-d", str(seconds), "-p", str(pid)])
    second = output.split("\ntop - ")[-1].splitlines()
    header = next(index for index, line in enumerate(second) if line.strip().startswith("PID"))
    cpu = collections.Counter()
    count = collections.Counter()
    for line in second[header + 1:]:
        fields = line.split(None, 11)
        if len(fields) == 12:
            group = re.sub(r"-\d+$", "", fields[11].strip())
            cpu[group] += float(fields[8].replace(",", "."))
            count[group] += 1
    for group, total in cpu.most_common(10):
        print(f"{group:30} {count[group]:3} threads {total:7.1f}%  ({total / count[group]:.0f}% each)")
    bzip2_progress()


def record(pid, path, seconds):
    jcmd = os.path.join(jdk_bin(pid), "jcmd")
    print(run([jcmd, str(pid), "JFR.start", "name=perf-tool", "settings=profile",
               f"duration={seconds}s", f"filename={os.path.abspath(path)}"]).strip().splitlines()[-1])
    time.sleep(seconds + 5)
    while not os.path.exists(path):
        time.sleep(2)
    print(f"{path}: {os.path.getsize(path) // 1024} kB")


def jfr_command():
    candidates = [os.environ.get("JFR", "")]
    candidates += [os.path.join(jdk_bin(pid), "jfr") for pid in bot_pids()]
    candidates.append(os.path.expanduser("~/.sdkman/candidates/java/current/bin/jfr"))
    return next((c for c in candidates if c and os.path.exists(c)), "jfr")


def jfr_events(path, events):
    process = subprocess.Popen([jfr_command(), "print", "--stack-depth", "200", "--events", events, path],
                               stdout=subprocess.PIPE, text=True)
    event = None
    for line in process.stdout:
        if line.startswith("jdk."):
            event = {"type": line.split()[0], "thread": "", "duration": 0.0, "frames": []}
        elif event is None:
            continue
        elif line.startswith("}"):
            yield event
            event = None
        else:
            thread = THREAD.search(line)
            duration = DURATION.search(line)
            frame = FRAME.match(line)
            if thread:
                event["thread"] = thread.group(1)
            elif duration and not event["frames"]:
                event["duration"] = float(duration.group(1)) * DURATION_UNITS[duration.group(2)]
            elif frame:
                event["frames"].append(frame.group(1))
    process.wait()


def percent(value, total):
    return f"{value * 100 / total:5.1f}%" if total else "  -  "


def detector_category(frames):
    for index, frame in enumerate(frames):
        shared = next((label for suffix, label in SHARED_FRAMES if frame.endswith(suffix)), None)
        if shared:
            cached = next((f.rsplit(".", 2)[-2] for f in frames[:index]
                           if ".lib.check." in f or ".api.analysis." in f), "?") if shared == "getCached" else None
            return "SHARED " + shared, cached
        algorithm = ALGORITHM.search(frame)
        if algorithm:
            return algorithm.group(1), None
    return "other: " + next((f for f in frames if f.startswith("org.wpcleaner") and ".bot." not in f), "bot"), None


def detectors(path, lines):
    thread_groups = collections.Counter()
    categories = collections.Counter()
    cached = collections.Counter()
    self_methods = collections.Counter()
    inclusive = collections.Counter()
    algorithm_methods = collections.defaultdict(collections.Counter)
    stream_self = 0
    total = 0
    for event in jfr_events(path, "jdk.ExecutionSample"):
        frames = event["frames"]
        thread_groups[re.sub(r"-\d+$", "", event["thread"])] += 1
        if not any(DETECTOR_FRAME in frame for frame in frames):
            continue
        total += 1
        category, cached_element = detector_category(frames)
        categories[category] += 1
        if cached_element:
            cached[cached_element] += 1
        if category.startswith("CheckAlgorithm"):
            innermost = next((f for f in frames if f.startswith("org.wpcleaner") and "$$Lambda" not in f), "?")
            algorithm_methods[category][innermost.replace("org.wpcleaner.", "")] += 1
        self_methods[frames[0] if frames else "?"] += 1
        stream_self += bool(frames) and frames[0].startswith("java.util.stream.")
        for frame in set(f for f in frames if f.startswith("org.wpcleaner") and ".bot." not in f):
            inclusive[frame.replace("org.wpcleaner.", "")] += 1
    print("Samples per thread group:", ", ".join(f"{k} {v}" for k, v in thread_groups.most_common(6)))
    print(f"Detector samples: {total}   java.util.stream frames on top: {percent(stream_self, total)}")
    shared = sum(v for k, v in categories.items() if k.startswith("SHARED"))
    print(f"\n--- by category (shared analysis {percent(shared, total)}, counted where it is computed)")
    for key, value in categories.most_common(lines):
        print(f"{percent(value, total)} {key}")
    print("\n--- getCached by cached element (innermost class)")
    for key, value in cached.most_common(10):
        print(f"{percent(value, total)} {key}")
    print("\n--- top algorithms: innermost wpcleaner methods")
    for key, _ in [item for item in categories.most_common() if item[0].startswith("CheckAlgorithm")][:10]:
        methods = ", ".join(f"{m} {percent(v, total).strip()}" for m, v in algorithm_methods[key].most_common(3))
        print(f"{key}: {methods}")
    print("\n--- self time (top frame)")
    for key, value in self_methods.most_common(lines):
        print(f"{percent(value, total)} {key}")
    print("\n--- inclusive time (wpcleaner methods, bot classes excluded)")
    for key, value in inclusive.most_common(lines):
        print(f"{percent(value, total)} {key}")


def recheck(path):
    socket = collections.Counter()
    sleep = collections.Counter()
    samples = collections.Counter()
    cpu = collections.defaultdict(collections.Counter)
    recheck_threads = set()
    first = None
    for event in jfr_events(path, "jdk.ExecutionSample,jdk.SocketRead,jdk.ThreadSleep"):
        thread = event["thread"]
        frames = event["frames"]
        if any(RECHECK_FRAME in frame for frame in frames):
            recheck_threads.add(thread)
        if event["type"] == "jdk.SocketRead":
            socket[thread] += event["duration"]
        elif event["type"] == "jdk.ThreadSleep":
            sleep[thread] += event["duration"]
        else:
            samples[thread] += 1
            if any(DETECTOR_FRAME in frame for frame in frames):
                key = "page analysis"
            elif any("jackson" in f or ".hc." in f or ".ssl." in f for f in frames):
                key = "HTTP and JSON"
            else:
                key = next((f.replace("org.wpcleaner.", "") for f in frames if "wpcleaner" in f), frames[0] if frames else "?")
            cpu[thread][key] += 1
    if not recheck_threads:
        print("No re-check thread found (no CurrentRevisionChecker frame): is the bot in its re-check phase?")
        return
    seconds = recording_seconds(path)
    for thread in sorted(recheck_threads):
        print(f"{thread}: recording {seconds:.0f} s, network reads {socket[thread]:.1f} s ({percent(socket[thread], seconds).strip()}),"
              f" throttle sleeps {sleep[thread]:.1f} s ({percent(sleep[thread], seconds).strip()}),"
              f" remaining (CPU and other waits) {percent(seconds - socket[thread] - sleep[thread], seconds).strip()},"
              f" {samples[thread]} CPU samples")
        for key, value in cpu[thread].most_common(10):
            print(f"  {percent(value, samples[thread])} {key}")


def recording_seconds(path):
    summary = run([jfr_command(), "summary", path])
    match = re.search(r"Duration: (\d+) s", summary)
    return float(match.group(1)) if match else 1.0


def main(argv):
    if len(argv) < 2:
        print(__doc__)
        return 1
    command, args = argv[1], argv[2:]
    if command == "status":
        status()
    elif command == "threads":
        threads(int(args[0]), int(args[1]) if len(args) > 1 else 10)
    elif command == "record":
        record(int(args[0]), args[1], int(args[2]) if len(args) > 2 else 90)
    elif command == "detectors":
        detectors(args[0], int(args[1]) if len(args) > 1 else 25)
    elif command == "recheck":
        recheck(args[0])
    else:
        print(__doc__)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
