# Local inference · architecture and proposed experiments

## Existing code

[Retriever.kt](../../app/src/main/java/org/plotback/lab/tutor/Retriever.kt) ranks local passages without embeddings. [Facts.kt](../../app/src/main/java/org/plotback/lab/tutor/Facts.kt) handles questions about measurements. These paths work independently of a generative model. Vosk handles speech commands.

[Generation.kt](../../app/src/main/java/org/plotback/lab/tutor/Generation.kt) defines LocalModel, MlKitLocalModel and GroundedExplainer. The optional explanation path checks AICore availability. A downloadable model still needs installation. The explainer bounds the prompt, checks output and preserves the sourced answer on failure. The team reports a working tutor on its phones. To identify the execution path on iQOO 16, record whether the app shows a generated explanation or the sourced fallback.

## Proposed independent backend

1. Select a small quantized instruction model only after checking redistribution terms, supported Android ABIs, tokenizer compatibility and offline loading. Record artifact hashes and licence text. No separate Llama weights ship today.
2. Implement the existing LocalModel contract in an optional build. Load on request, support cancellation and release memory on exit. Keep retrieval available on low-memory devices.
3. Pass only approved concept passages to generation. Keep grades, private drafts and calculations outside the prompt. Preserve exam and viva restrictions. Reject invented measurements and unsupported units.
4. Extend bilingual retrieval with subject and lesson filters. Compare against the existing lexical ranker using independently authored questions, ambiguous queries and questions with no source. Report incorrect answers separately from abstentions.

## Evidence needed before selecting a backend

Use the same source revision, offline questions and input lengths on each phone. Record OS, available memory, model revision, precision, runtime and power state. Compare retrieval alone, AICore when available and the proposed adapter. Include cold starts, repeated warm runs, cancellation and thermal behavior.

| Question | Record |
|---|---|
| Does it help? | Source fidelity, unsupported claims, fallback rate and learner comprehension by language |
| Is it responsive? | First audible response, completion time, median and p95 with sample counts, peak memory and storage |
| What executed? | Runtime trace or profiler evidence for CPU, GPU, NPU or mixed execution. Mark opaque execution unknown. |
| What happens offline? | Missing model, unavailable service, timeout and invalid output should all leave the cited answer usable. |

No accelerator result is claimed. A requested delegate or a phone specification cannot establish where inference executed.

## Proposed routing checks

The [decision example](../../experiments/future/tutor_policy.py) accepts a supplied model state. Start by comparing its choices with the Android tutor on identical questions.

| Prompt or condition | Expected behavior |
|---|---|
| “What is a period?” with a matching note | Offer the cited note immediately. Generate only when requested and available. |
| “How much did trial B change?” with a zero baseline | Use the calculation path. Explain why percentage change is undefined. |
| Question about an unsupported apparatus | Abstain and identify the limits of the notes. |
| An exam begins during inference | Cancel the pending turn and suppress late speech. |
| Model fails after the learner switches language | Discard the old response and retain the selected language. |

For future retrieval packs, index subject, level, language and source edition. Keep citations stable across translations. Evaluate a smaller context budget by dropping duplicate passages first. Record whether the necessary source remains visible, especially for Hindi questions containing English unit symbols.
