"""Desktop smoke test only. Requires ffmpeg with flite, Python vosk and a local model directory."""
import argparse
import json
from pathlib import Path
import subprocess
import time

from vosk import KaldiRecognizer, Model, SetLogLevel


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("model", type=Path)
    args = parser.parse_args()
    phrases = Path(__file__).resolve().parents[1] / "app/src/vosk/assets/commands.txt"
    grammar = json.dumps(phrases.read_text().splitlines())
    SetLogLevel(-1)
    start = time.monotonic()
    model = Model(str(args.model))
    print(f"Desktop model load {time.monotonic()-start:.3f} seconds")
    commands = ["open experiments", "open pitch", "start practice", "higher", "review",
                "home", "stop listening", "help", "option one", "next point",
                "previous point", "where am i"]
    misses = []
    for command in commands:
        pcm = subprocess.check_output([
            "ffmpeg", "-v", "error", "-f", "lavfi", "-i", f"flite=text={command}:voice=slt",
            "-ar", "16000", "-f", "s16le", "-",
        ])
        start = time.monotonic()
        recognizer = KaldiRecognizer(model, 16000, grammar)
        recognizer.SetWords(True)
        recognizer.AcceptWaveform(pcm)
        result = json.loads(recognizer.FinalResult())
        confidence = min((word["conf"] for word in result.get("result", [])), default=0)
        elapsed = (time.monotonic() - start) * 1000
        print(f"{command} -> {result.get('text')} ({confidence:.2f}, {elapsed:.0f} ms)")
        if result.get("text") != command or confidence < .55:
            misses.append(command)
    if misses:
        raise SystemExit(f"Missed {misses}")
    print(f"Matched {len(commands)} synthetic commands")


if __name__ == "__main__":
    main()
