import html
import os
import subprocess as sp
import sys
import textwrap
from pathlib import Path

out = Path.cwd() / "build" / "demo"
out.mkdir(exist_ok=True, parents=True)
os.chdir(sys.argv[1])
screens = Path("frames").absolute()
shots = [
    (
        6,
        "home",
        0,
        "Can you hear|a graph?",
        "How can a blind student check a graph without someone reading it out?",
    ),
    (
        5,
        "science",
        1,
        "Choose an|experiment",
        "PlotBack Lab offers spoken instructions, large controls and optional touch cues.",
    ),
    (
        5,
        "intro",
        1,
        "Make a|prediction",
        "In pendulum practice, I predict that a longer string swings more slowly.",
    ),
    (
        5,
        "swing",
        1,
        "Count full|swings",
        "This is a simulation. The string is thirty five centimetres long.",
    ),
    (5, "pause", 1, "Pause at three", "I pause. Three full swings are saved. Seven remain."),
    (
        7,
        "resume",
        1,
        "Resume without|losing your work",
        "I resume the count. Each swing returns to the same position, moving in the same direction.",
    ),
    (
        5,
        "finish",
        1,
        "Ten swings|complete",
        "The average time for one simulated swing is one point one nine seconds.",
    ),
    (
        5,
        "plot",
        1,
        "Plot your own|coordinates",
        "I can enter both coordinates myself, then check what I typed.",
    ),
    (
        5,
        "table",
        2,
        "From physics|to geography",
        "In Data Lab, I open a fictional rainfall table for three months.",
    ),
    (
        6,
        "entries",
        2,
        "One point|per month",
        "I enter forty five millimetres for June, eighty for July, and sixty five for August.",
    ),
    (4, "graph", 2, "Listen to the|three points", "More rain produces a higher tone."),
    (2, "graph", 2, "June, July,|August", "[Graph tones rise, then fall.]"),
    (
        5,
        "edit",
        2,
        "What if I miss|a zero?",
        "I change July from eighty to eight. The app keeps my entry.",
    ),
    (4, "badgraph", 2, "Spot the dip", "The middle point drops. I can check its exact value."),
    (4, "undo", 2, "Undo the edit", "Undo restores July to eighty millimetres."),
    (
        5,
        "answer",
        2,
        "Commit before|the reveal",
        "I choose July and lock my answer before opening the solution.",
    ),
    (
        5,
        "result",
        2,
        "Check the|reasoning",
        "July had the most rain. Eighty is greater than forty five and sixty five.",
    ),
    (
        6,
        "home",
        0,
        "Next up|Phone testing",
        "Next we need live camera checks and feedback from blind and low vision students.",
    ),
]
assert sum(s[0] for s in shots) <= 90


def run(*args):
    sp.run(args, check=True, stdout=sp.DEVNULL)


def ts(i):
    return f"00:{i // 60:02}:{i % 60:02}.000"


vtt = ["WEBVTT", ""]
script = [
    "# PlotBack Lab • demo shot list",
    "",
    "Narrated Android UI demonstration, version 0.4.0. These frames come from the app rendered by Robolectric on Android API 35. The pendulum sequence is sampled and retimed. The speech is a separate synthetic narration. The graph tones come from the app’s audio generator. No physical phone, live camera footage or TalkBack session is represented.",
    "",
    "| Time | Shot | Narration and captions |",
    "|---|---|---|",
]
frames = 0
sound = bytearray()


def text(x, y, msg, size, weight=600, color="#F7FAFF", spacing=0):
    return f'<text x="{x}" y="{y}" font-family="Open Sans" font-size="{size}" font-weight="{weight}" fill="{color}" letter-spacing="{spacing}">{html.escape(msg)}</text>'


for k, (d, shot, mode, heading, line) in enumerate(shots):
    start = frames // 12
    vtt.extend([ts(start) + " --> " + ts(start + d), *textwrap.wrap(line, 46), ""])
    script.append(f"| {start:02}–{start + d:02} s | {heading.replace('|', ' ')} • {shot} | {line} |")
    if line.startswith("["):
        audio = (screens / "graph.pcm").read_bytes()
    else:
        Path("voice.txt").write_text(line)
        run(
            "ffmpeg",
            "-v",
            "error",
            "-y",
            "-f",
            "lavfi",
            "-i",
            "flite=textfile=voice.txt:voice=slt",
            "-ar",
            "24000",
            "-f",
            "s16le",
            "speech.raw",
        )
        factor = max(0.93, Path("speech.raw").stat().st_size / 48000 / (d - 0.45))
        print(f"Rendering {shot} ({d} seconds)", flush=True)
        run(
            "ffmpeg",
            "-v",
            "error",
            "-y",
            "-f",
            "s16le",
            "-ar",
            "24000",
            "-i",
            "speech.raw",
            "-af",
            f"atempo={factor},loudnorm=I=-17:TP=-2:LRA=7",
            "-ar",
            "24000",
            "-f",
            "s16le",
            "read.raw",
        )
        audio = Path("read.raw").read_bytes()
    assert len(audio) <= d * 48000
    silence = d * 48000 - len(audio)
    lead = min(12000, silence // 4 * 2)
    sound.extend(bytes(lead) + audio + bytes(silence - lead))
    c = ["#73F2D3", "#79EADB", "#C5B6FF"][mode]
    label = ["ANDROID UI DEMO", "PENDULUM    /    SIMULATION", "DATA LAB    /    EXAMPLE DATA"][mode]
    svg = [
        """<svg xmlns="http://www.w3.org/2000/svg" width="1920" height="1080">
    <defs><linearGradient id="bg" x2="1" y2=".5"><stop stop-color="#081222"/><stop offset="1" stop-color="#192A47"/></linearGradient>
    <pattern id="dot" width="35" height="35" patternUnits="userSpaceOnUse"><circle cx="5" cy="5" r="1.6" fill="#4C6483" /></pattern></defs>
    <rect width="1920" height="1080" fill="url(#bg)"/>
    <path d="M1090 0H1920V1080H1090Z" fill="url(#dot)" opacity=".45"/>
    <rect x="1250" y="27" width="482" height="1026" rx="39" fill="#050C17" stroke="#597494" stroke-width="3"/>
    <path d="M115 128L151 90L188 109" fill="none" stroke="#73F2D3" stroke-width="6"/>
    <circle cx="115" cy="128" r="8" fill="#73F2D3"/><circle cx="151" cy="90" r="8" fill="#FFCD75"/><circle cx="188" cy="109" r="8" fill="#73F2D3"/>""",
        text(218, 128, "PlotBack Lab", 46, 700),
        text(113, 263, label, 27, 700, c, 3),
    ]
    for n, h in enumerate(heading.split("|")):
        svg.append(text(110, 390 + n * 108, h, 94 if len(h) < 16 else 82, 700))
    for j in range(len(shots)):
        svg.append(
            f'<rect x="{115 + j * 53}" y="598" width="42" height="7" rx="3" fill="{c if j <= k else "#344761"}"/>'
        )
    for n, cap in enumerate(textwrap.wrap(line, 43)):
        svg.append(text(113, 735 + 65 * n, cap, 42, 500))
    svg.extend(
        [
            text(
                114, 988, "ANDROID   /   0.4.0      •      RENDERED APP SCREENS", 23, 700, "#9FB5CF", 2
            ),
            "</svg>",
        ]
    )
    Path(f"bg{k}.svg").write_text("".join(svg))
    run("inkscape", f"bg{k}.svg", "-o", f"bg{k}.png")
    for n in range(d * 12):
        name = shot
        if shot in ("swing", "resume"):
            count = len(list(screens.glob(shot + "*.png")))
            name += str(n * count // (d * 12))
        if shot == "entries":
            name = ["june45", "july80", "aug65"][n // 24]
        if shot == "answer":
            name = ["question", "choice", "locked"][min(n // 20, 2)]
        for prefix, src in [("b", Path(f"bg{k}.png").absolute()), ("a", screens / (name + ".png"))]:
            assert src.exists(), src
            target = Path(f"{prefix}{frames:04d}.png")
            if not target.is_symlink():
                target.symlink_to(src)
        frames += 1
Path("narration.pcm").write_bytes(sound)
(out / "demo.vtt").write_text("\n".join(vtt) + "\n")
(out / "DEMO.md").write_text("\n".join(script) + "\n")
video = out / "PlotBack-Lab-0.4.0.mp4"
run(
    "ffmpeg",
    "-hide_banner",
    "-loglevel",
    "error",
    "-y",
    "-framerate",
    "12",
    "-i",
    "b%04d.png",
    "-framerate",
    "12",
    "-i",
    "a%04d.png",
    "-f",
    "s16le",
    "-ar",
    "24000",
    "-i",
    "narration.pcm",
    "-filter_complex",
    "[1:v]scale=450:974:flags=lanczos[v];[0:v][v]overlay=1266:53,fps=24[final]",
    "-map",
    "[final]",
    "-map",
    "2:a",
    "-metadata",
    "title=PlotBack Lab | Android UI demo • 0.4.0",
    "-c:v",
    "libx264",
    "-threads",
    "4",
    "-preset",
    "veryfast",
    "-crf",
    "16",
    "-pix_fmt",
    "yuv420p",
    "-c:a",
    "aac",
    "-ar",
    "48000",
    "-b:a",
    "128k",
    "-movflags",
    "+faststart",
    str(video),
)
print("Rendered", video)
