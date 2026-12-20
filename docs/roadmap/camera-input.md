# Camera input · proposed extensions

## Current boundary

[HandSwitch.kt](../../app/src/main/java/org/plotback/lab/duo/HandSwitch.kt) detects short and long lens covers from brightness changes. [HandPanel.kt](../../app/src/main/java/org/plotback/lab/HandPanel.kt) supplies the user controls. Confirmed Duo worksheet sessions can carry next and previous events. The switch does not identify fingers, faces or lab objects.

## Proposed finger-count input

Start with a supervised practice screen. Offer spoken camera alignment and an explicit cancel control. Evaluate one and two fingers for next and previous before testing a larger vocabulary. Require a stable pose, release and cooldown. Abstain when framing, lighting or confidence is inadequate. Keep the lens switch and touch controls available.

For a second phone, build on [DuoHub.kt](../../app/src/main/java/org/plotback/lab/DuoHub.kt). Require a fresh confirmed session and negotiate support before enabling input. Send only the allowed navigation event, session identifier and sequence. Acknowledge accepted events and discard duplicates, expired messages and events from an earlier session. Stop on disconnect. Never map gestures to exam submission, deletion or editing a measurement.

Before packaging MediaPipe or another landmark model, confirm licence, model provenance, supported architectures, permissions and size. Compare gesture detection with the existing switch using deliberate commands and idle periods. Report missed commands, false activations per minute, response delay and fatigue under different lighting, orientations and hand mobility. Keep raw frames transient.

## Separate exploration · equipment identification

Evaluate a small set of classroom objects with spoken framing guidance and an explicit “unknown” outcome. Test visually similar items and cluttered benches. Do not infer chemical identity, safety or suitability from appearance. Keep teacher supervision requirements visible. The earlier object-detection prototype is outside this app.

## Proposed instrument reader

Begin with a single digital balance in grams. After spoken framing guidance, compare literal decimal strings and units across consecutive frames. Read the candidate back before saving. Keep uncertain scans separate from the notebook. The [preview exercise](../../experiments/future/measurement.py) starts after OCR. Test glare, partial digits, missing units and a consistent but wrong decimal.

## Proposed accessible switching trial

Offer an adjustable hold interval with rehearsal and undo. Compare button, lens cover and gesture control on the same three-step worksheet. Log aggregate missed actions and accidental advances with consent. The [navigation exercise](../../experiments/future/navigation.py) models ordered events only. For a real reconnect, close the old session, announce the last confirmed step on both devices and require a new invitation.

An alternative facial switch for learners unable to use their hands is a separate research question. Establish demand and accessibility with those learners before collecting any images. Keep manual alternatives, avoid identity recognition and require a visible, reversible opt-in.
