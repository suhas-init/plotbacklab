# PlotProof

**Plot a graph without looking. Verify it without guessing.**

A student plots five measurements. The table says **2.1 m** at three seconds. The exported graph shows **2.4 m**. Can the student find the difference, correct it and check the new image independently?

[Download the single HTML file](https://github.com/suhas-init/plotbacklab/raw/refs/heads/main/experiments/plotproof/index.html) · [Read the validation report](VALIDATION.md) · [Inspect the pixel reader](src/scan.js)

Save **index.html** and open it in a recent browser with JavaScript enabled. The graph editor, image check, examples and generated sound analysis run offline. No account, install, server, CDN or API key is needed. If a file viewer only previews text, open the saved file in a browser.

**हिन्दी में** — फ़ाइल सहेजकर ब्राउज़र में खोलें। **हिन्दी** चुनें और **गलत जगह रखा बिंदु खोजें** दबाएँ। तीसरे बिंदु का माप 2.1 m है। ग्राफ़ पर वह 2.4 m है। **ग्राफ़ बदलें** में तीसरे बिंदु को चुनकर Y में 2.1 लिखें, **यहाँ लाएँ** दबाएँ और **निर्यातित PNG जाँचें** चुनें।

![PlotProof home with Build a graph, Verify a graph and Try a challenge](screenshots/home.png)

## A one-minute investigation

1. **0–20 seconds** — Choose **Find the displaced point**. PlotProof exports the example to PNG, decodes that image and reports the first difference. Try **Read discrepancy**.
2. **20–40 seconds** — Choose **Edit graph**. Under **Your graph**, choose **Inspect** for point 3. Enter **2.1** for Y and choose **Move here**.
3. **40–60 seconds** — Choose **Check exported PNG**. Look for five verified observations. Open **Teacher review** to compare the two attempts. The times are suggestions. There is no timer or speed score.

![The reader verifies four of five observations, identifies the third and suggests moving it down](screenshots/discrepancy.png)

## Make your own graph

- **Build a graph** starts with empty axes and a sample reference table. Choose **Axes & units** to set quantities, units, bounds, intervals and line, scatter or bar mode. Apply changes before plotting. Changing axis definitions clears the reference. Bar charts need zero in the vertical range.
- **Edit reference table** accepts one pair per line, such as `1, -1` or `3, ?`. Apply the table separately from the graph. A question mark records a missing Y. It breaks a line and appears as a diamond above the grid.
- Enter X and Y directly, or focus the direction pad and use the arrow keys. **Enter** on the pad places a point. **Space** activates the focused button. **Inspect** selects a point, **Move here** changes it, and **Delete** removes the selection outside typing fields. Undo and redo retain up to 80 edits. **Escape** stops sound and devices and closes Tools.
- Use up to 40 points, 1–12 equal intervals per axis and values from −524 to 524 with up to three decimal places. Leave at least 18 template pixels between marks. Closely spaced points can be ambiguous. Choose a narrower range to separate them.
- **Play graph** follows entry order. X shifts stereo balance from left to right. Y raises pitch from 280 to 840 Hz. A missing value uses one silent slot. The coordinate list and status messages work without audio.
- Save a colour **PNG**, a vector **SVG** or a **record** containing axes, ordered points, observations and the note. Under **Verify a graph**, enter the matching reference and axes, then import a saved PNG. A file check leaves the editor unchanged. **Edit graph** always returns to the authored points.
- **Check consistency** compares the table, description, generated audio, scientific record and most recent PNG. Without a PNG it generates one. To test an external record, select a PlotProof JSON file first.

[Corrected graph](screenshots/build.png) · [Hindi on a narrow display](screenshots/hindi.png) · [Sound analysis](screenshots/sound.png)

## Work together

**Try a challenge** offers a position series, a cooling series with a missing measurement and a two-person handover. Set axes and enter the observations, then choose **Hand over a blank graph**. Only student marks appear during construction. The task locks the observations. **Exit challenge** unlocks editing and the teacher print sheet. The review lists attempts, recovered coordinates, original observations and notes. This is a shared-device exercise without access controls.

Examples and the guide replace the working graph. Save important work first. Graphs, attempts and sound estimates last until reload. **Tools → Keys & phrases** assigns single letter or digit shortcuts for the editor and three custom phrases. The expression board reads symbols in words. Preferences and phrases use browser storage when available. Avoid sensitive details. Speech requires an installed local voice. Vibration and stereo output depend on the device.

## Experiments under Tools

**Paper lab** prints a blank marked grid and a separate teacher reference outside challenge mode. Enable the raised-line guide or save the monochrome preparation SVG for supervised adaptation. Ordinary print is flat. No embosser or tactile reading trial has been validated.

For the experimental camera check, put solid crimson dots about half a corner square wide on the blank grid. Keep all four squares and the code rows visible and upright. Use even lighting. A single local PNG or JPEG gives one assessment. Live capture needs three agreeing frames. Use the colour template for verification. The monochrome sheet is for preparation.

**Sound lab** compares two slots. Try 440 Hz with strong harmonics, step through the peaks, then measure a second tone or WAV. The strongest peak may be twice the estimated fundamental. Play 440 and 444 Hz together to hear four beats per second. Use a low volume. Microphone analysis takes one short window and releases the stream. Use steady non-speech sounds. Camera and microphone require permission and may require localhost or HTTPS. Raw camera frames and microphone samples are not saved. No network upload occurs.

## Reproduce

From this directory, build the single file with `python3 -B verify.py --build`. Run **`python3 -B verify.py`** for the full offline browser suite once the [test dependencies](VALIDATION.md#reproduce-the-run) are installed. Edit [src](src/) and regenerate the HTML. [Graph rendering](src/graph.js), [image recovery](src/scan.js), [audio and consistency checks](src/audio.js) and [test fixtures](tests/benchmark.js) are separate.

PlotProof is an independent companion experiment for Team PIRATEHUNTERS. Its examples and generated signals are illustrative. It checks a controlled PlotProof template only. See [scope, methods, attribution and limitations](VALIDATION.md) before relying on a result.
