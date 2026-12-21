# Accessible controls

In [Evidence Lab](../../docs/media/evidence-lab.html), open **Access settings & typed commands**. Try “start investigation”, “next observation”, “मैं कहाँ हूँ?” and “submit mat karo”. Typed commands can choose actions. They cannot submit the record. The browser does not listen to the microphone. The [Android voice implementation](../../docs/release/VOICE_COVERAGE.md) has its own recognition and device requirements.

- `node benchmarks/access/run.js` exercises the [production parser](../../tools/lab/access.js) against [typed phrases](corpus.tsv). Each of English, Hindi and Hinglish has 39 accepted and 15 intentionally refused inputs. These fixed phrases test matching, not speech accuracy.
- `python3 -B benchmarks/access/check_ui.py` exercises scanning with Space twice to confirm, Escape to stop, a full decision and save using keyboard text entry, dwell focus, contrast, silent mode, missing storage and six device diagnostic rows. Timers in this test use a simulated clock. Open **Device checks** on the intended handset for actual local timings.
- `python3 -B -m unittest discover -s benchmarks/access` checks the USB report parser with fixtures. With one authorized Android phone connected and ADB available, `python3 benchmarks/access/phone.py` inspects the installed package. Save work before adding `--cold-start`, which stops and relaunches the app. Review the output before sharing it.

Use the [phone protocol](../../docs/release/PHYSICAL_DEVICE_CHECKLIST.md) for actual TalkBack focus, pronunciation, Bluetooth, input permissions and handoff.
