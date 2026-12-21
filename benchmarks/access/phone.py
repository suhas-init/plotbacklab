"""Opt-in USB check for PlotBack Lab. No installs or permission changes."""
import argparse
from collections import Counter
import hashlib
import json
from pathlib import Path
import re
import shutil
import subprocess
from tempfile import TemporaryDirectory

PACKAGE = 'org.plotback.lab'


def adb(*args):
    try:
        out = subprocess.run(['adb', '-d', *args], stdout=subprocess.PIPE,
                             stderr=subprocess.DEVNULL, timeout=60, check=True)
        return out.stdout.decode('utf-8', 'replace').strip()
    except (OSError, subprocess.SubprocessError):
        return ''


def first(pattern, text):
    match = re.search(pattern, text)
    return match.group(1) if match else None


def report(cold_start=False):
    if adb('get-state') != 'device':
        raise SystemExit('Connect one authorized USB device with adb on PATH.')
    result = {
        'model': adb('shell', 'getprop', 'ro.product.model') or None,
        'android': adb('shell', 'getprop', 'ro.build.version.release') or None,
        'package': PACKAGE,
    }
    sensors = adb('shell', 'dumpsys', 'sensorservice')
    result['reported_sensor_types'] = sorted(set(re.findall(r'android\.sensor\.[a-z_]+', sensors)))
    paths = adb('shell', 'pm', 'path', PACKAGE)
    apk = first(r'(?m)^package:(/[^\r\n]+/base\.apk)\r?$', paths)
    result['base_apk_found'] = bool(apk)
    if not apk:
        return result
    meta = adb('shell', 'dumpsys', 'package', PACKAGE)
    result['version'] = first(r'\bversionName=(\S+)', meta)
    result['version_code'] = first(r'\bversionCode=(\d+)', meta)
    with TemporaryDirectory() as tmp:
        copy = Path(tmp) / 'base.apk'
        digest = None
        try:
            subprocess.run(['adb', '-d', 'pull', apk, str(copy)], stdout=subprocess.DEVNULL,
                           stderr=subprocess.DEVNULL, timeout=120, check=True)
            with copy.open('rb') as handle:
                sha = hashlib.sha256()
                for chunk in iter(lambda: handle.read(1024 * 1024), b''):
                    sha.update(chunk)
                digest = sha.hexdigest()
        except (OSError, subprocess.SubprocessError):
            pass
        result['base_apk_sha256'] = digest
    if cold_start:
        launch = adb('shell', 'am', 'start', '-S', '-W', '-n', PACKAGE + '/.MainActivity')
        result['launch_status'] = first(r'Status:\s*(\w+)', launch)
        result['launch_state'] = first(r'LaunchState:\s*(\w+)', launch)
        result['total_time_ms'] = first(r'TotalTime:\s*(\d+)', launch)
    # Ask only for this package. Do not collect logcat, exception text or exit descriptions.
    exits = adb('shell', 'dumpsys', 'activity', 'exit-info', PACKAGE)
    counts = Counter(re.findall(r'\breason=(\d+)\b', exits))
    result['historical_exit_counts'] = ({
        'crash': counts['4'], 'native_crash': counts['5'], 'anr': counts['6']
    } if counts else None)
    return result


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--cold-start', action='store_true',
                        help='Stop and launch PlotBack. Save your work before this option.')
    args = parser.parse_args()
    if not shutil.which('adb'):
        parser.error('Put Android platform-tools on PATH.')
    print(json.dumps(report(args.cold_start), ensure_ascii=False, indent=2))
