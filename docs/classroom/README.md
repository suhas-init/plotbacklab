# One record, two decisions

Use the [offline Evidence Lab](../media/evidence-lab.html) in a browser. The classroom tools here belong to that companion. The submitted Android app uses its own notebook and export formats.

## A five-minute handoff

1. In **Teacher replay**, open [example.json](example.json) using **Open a Passport**. This is an illustrative practice record. Hear the original series, then choose the revised series. The third observation, 1.91 s, became a gap because the count failed. The original remains readable.
2. In **Review**, compare the first decision with the final one. Which evidence changed the decision? Identify one check the learner could use next time. Missing fields may have been withheld.
3. Expand **Write teacher feedback**. Give one comment on reasoning and another on measurement quality. Check consent and save the two comments as text. Keep access difficulties separate from conceptual assessment.
4. Try **Create a lesson**. Load [scenario.json](scenario.json) at the bottom of the form, or choose a model and apply it. Check the values, source and answer, then select **Try investigation**. A scenario file includes its expected answer. Use it for practice.
5. In **School costs**, load one of the three starting assumptions. Change the number of phones, staff time and utilisation before discussing station capacity.

## How the files work

**Share a copy** previews the content before export. JSON keeps the subject, source, unit and both series. Select other sections individually. In particular, check the date, history and free text before sharing. CSV lets you pick individual rows. A revised blank can indicate a missing or excluded observation. The original column stays intact. The text and print options use the preview. No export automatically sends a file.

The format accepts UTF-8 JSON up to 256 KiB with a version of 1. Each envelope contains a format, version, payload and optional SHA-256. The Passport format accepts 1–200 paired positions. Each value is finite with absolute magnitude at most 10¹², or null for a gap. Observation numbers start at 1. A record time describes the investigation. Measurement timestamps, when supplied with the source evidence, are separate. No timestamps or calibrations are inferred. The [schema checks](../../tools/lab/teacher.js) reject unknown keys, incompatible versions and mismatched lengths. Keep backups of original records.

Where Web Crypto is available the application computes SHA-256 over UTF-8 bytes of the compact JavaScript JSON serialization of the payload, including property order. Files with a digest require Web Crypto for import. This can detect accidental changes. Anyone editing the file can recalculate or remove a digest. It proves neither authorship nor the accuracy of an observation. Check the original source. Imported strings appear as text. Keep text columns as text when importing CSV into a spreadsheet.

The scenario format takes 3–20 positions. Use a question mark for a gap. Blank values create an all-gap investigation. Students review the final observation. The five model templates compute three ideal predictions at the starting setting, 1.5 times and twice that setting. The optional copying fault multiplies the final value by 1.25 while keeping the source value for comparison. The model is an instructional reference. It cannot establish what happened in a physical experiment.

| Template | Input | Predicted value and assumptions |
|---|---|---|
| Pendulum | Length in metres | Period in seconds, 2π√(L/9.81), small angles and negligible drag |
| Light | Distance in metres | Illuminance in lux, 100/d², point source of 100 cd at normal incidence without stray light |
| Circuit | Voltage in volts | Current in amperes, V/10, ideal 10 Ω resistor |
| Density | Mass in grams | Density in g/cm³, mass/20, fixed volume of 20 cm³ |
| Lever | Load arm in metres | Effort in newtons, 2 × load arm / 0.5, perpendicular forces on a massless lever |

## Plan a school trial

Build on the [shared-phone pilot design](../release/IMPACT_AND_ADOPTION.md). Start with an inclusive school, a science teacher, a special educator and a small group including blind and low-vision learners. Obtain school approval, learner assent and appropriate guardian consent before collecting any data. Provide an equivalent supported practical for anyone who declines. Participants may stop at any point.

- **School coordinator** checks devices, local voices, safe apparatus, charging and headset hygiene. Establish a contact for access failures, a retention deadline and a secure place for anonymous records.
- **Teacher and special educator** rehearse the whole task offline on the actual phones, practise keyboard, screen reader, switch and non-audio alternatives and test export, deletion and recovery. Check scientific terms and language with learners in advance.
- **Learner** chooses the access path and what to share. Use private sessions by default. End each rotation by closing imported records, clearing saved work with permission and checking downloads. Files remain accessible to people sharing that device profile. Avoid names, diagnoses, raw audio and personal identifiers.
- **Evaluation** counterbalances usual supported instruction and the companion on matched trials. Include a confirmed outlier and a failed count. Follow with a new light or electricity problem after a delay. Record requests for help separately from safety interventions.

Use the [blank observation log](pilot-log.csv). Use an anonymous session code, with no identity key in the file. Enter attempted, completed, independent and transfer fields as 1 or 0. Leave unavailable measures blank. Count a task as independent if the learner completed the scientific decisions without prompts. Record assistance requests and safety interventions separately. Ask for optional confidence in defending a decision before and after on the same 1–5 scale. Never grade speed. Summarise medians for time, teacher review and confidence changes, then publish counts and denominators for independent completion, correct detections, false rejections, transfer and access failures. Report interruptions and missing data.

**Exit criteria.** Stop immediately for safety or privacy incidents. Pause any route with an unresolved access barrier and offer support. Before expanding, require a usable route for every participant, no unresolved serious incident, verified handoff and cleanup, and staff review of access failures, scientific errors, workload and transfer compared with the baseline. Record reasons for proceeding, revising or stopping. The proposal supplies no measured learner outcomes.

## Reading the budget

Each preset is an editable planning exercise in INR. Phones, chargers and ordinary apparatus are already available. In the one-teacher case the first cycle includes ₹800 for two headsets, ₹900 of preparation time and ₹300 of consumables. The result is ₹2,000 for ten enrolled learners. Review time starts at zero **only** to reproduce that example. Set a real review estimate before budgeting. Later cycles reuse the kit. Include additional local costs separately.

- Capacity = the smaller of phones and stations × sessions × slots per station per session. Expected completions = capacity × utilisation fraction. Slots measure throughput. One learner can complete more than one investigation.
- One-time cost = training + missing kits for active stations × accessory price. Existing kits go to active stations first.
- Teacher minutes = total preparation + minutes per review × expected completions. Recurring cost = consumables + maintenance + teacher minutes × hourly rate / 60.
- Divide the first-cycle total by enrolment, sessions or expected completions for the respective unit costs. At zero utilisation cost per completion is undefined. The sensitivity comparison recalculates teacher time at each utilisation level.

Run the classroom checks from the repository root with Node.js 22 or newer.

```sh
node --test tools/lab/teacher.test.js
```
