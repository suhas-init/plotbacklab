# PlotBack Lab | Codex Cloud handoff

**13 December 2026 IST · Android 0.5.0 (5) · pre-shortlist**
Read [section 00 and the decision log](PlotBack_v1.2_MASTER.md) first. Planning version v1.2 continues. Private feature branch `codex/plotback-accessible-demo-0-5` starts at `ded7db4`. The app source was verified at `ccb7614`. Check the remote head and current work before editing. The M0 instructions below are historical.

- [Linux workflow](README.md) and [release evidence](docs/review/CHECKLIST.md) cover the verified build, test counts, signing, open risks and later roadmap. Keep the original Linux debug key. Work from the exact SHA in the delivery message. Do not assume this branch has been merged.
- First phone pass on the Redmi K20 Pro is pending. Authorize USB and use the existing installer. For MIUI use `./phone.sh --copy` and install from Downloads. Preserve the existing app. Record the local APK hash, Android version and actual foreground screen. Check sensor readback and July 80 → 8 → undo, then run the separate TalkBack pass.
- Follow the [recording guide](docs/review/FINAL_DEMO.md). Camera import is experimental until two real views and rejection pass. The teacher sheet starts with June 90. The fictional example starts with June 45. Retain both routes. A rendered clip cannot establish on-device performance.
- Idea deadline 15 December at 23:59 IST. Suhas needs app and recording workflows by then. Portal constraints and stage carry-forward permission require current organizer confirmation. No submission, public release or later-phase implementation is authorized by this checkpoint.

## Original M0 handoff

Read `PlotBack_v1.2_MASTER.md` completely. Section 00 is the current checkpoint and section 21 is the decision history. Continue the existing v1.2 plan. The master carries the prior product research, scope, architecture, competition plan, validation protocols, reference calculations and working preferences.

1. Confirm the task has a checkout of the private repository `suhas-init/plotbacklab`, based on `main`. Inspect the actual files and setup report. The default branch, README and Android `.gitignore` were verified through GitHub before this handoff. The bootstrap commit was `3ce8a5c7447c80428f3f6d035920e9144942f409`.
2. Continue with the Codex Cloud environment setup. Review the report before publishing. Check the installed JDK, Android SDK and platform tools against the intended Android setup. Resolve or document missing tools using current official documentation. Verify the local Linux tooling and physical device separately when they are needed.
3. Stay in M0 for this task. Verify the current event terms and wait for the permitted build work and Suhas's direction before writing application code.

GitHub access was verified from the first chat after Suhas authorized it. A repository link alone had not granted access. Access from the new Cloud checkout, setup results, environment publication, local Android tooling, phone model, device authorization and app execution have yet to be verified. No Android project, APK, device tests or Codex Cloud setup report were produced in the first chat.

## Instructions Suhas gave in the first chat

> You are now my lead systems architect, senior Android engineer, technical mentor and hackathon teammate for PlotBack Lab v1.2.
>
> Read the attached master Markdown file COMPLETELY before proceeding. It contains our previous research, decisions, architecture, competition strategy and working preferences.
>
> We are continuing an existing project from the planning stage. Our goal is to reach the iQOO Builders Cup Top 15 and ultimately win.
>
> START FROM ABSOLUTE ZERO.

The starting assumption was zero repo or development environment. Suhas requested guidance for creating and configuring a private `PlotBackLab` repo, connecting GitHub to Codex Web, setting up the development environment, choosing models and reasoning effort for each development phase on ChatGPT Plus, adding the master and `AGENTS.md`, setting up the Android project and workflow, and building, testing and validating every component in order.

Suhas asked for very short, precise replies and two or three actionable steps at a time. Wait for his confirmation when he must do a manual step. Do the technical work wherever possible. Verify official documentation before setup instructions. Verify installations, connections and results directly. Maintain technical quality, challenge decisions where warranted, and research better approaches when justified. Keep the master a living document and record checkpoints and decisions after meaningful milestones. Preserve the ₹0 additional spending constraint, follow official iQOO rules, keep the phone central, and report benchmarks and test outcomes honestly. Continue the existing work with Suhas as a teammate.

The first reply was limited to project confirmation, a model recommendation and repo creation. Suhas then clarified that he uses Linux and prefers direct terminal commands for development work he performs himself. He has an Android phone for testing. **Codex Web remains the assistant interface.** Build, install and device checks on his end can use Gradle and `adb` in the Linux terminal once verified. The project should use only the existing Plus allowance.

## Decisions and progress in the first chat

- Recommended **GPT-6.2 Sol with Medium reasoning** for M0 if available in Suhas's Web model picker. A per-phase model plan is still pending and should be based on the actual picker and official guidance. Availability can vary by account and interface.
- Chose Suhas's personal GitHub account, **Private** visibility, README on, Android `.gitignore` and no license selection during bootstrap. GitHub reports the actual repo name as lowercase `plotbacklab`, with `main` as default. No publication or competition submission was authorized.
- GitHub app access was scoped to the project by the user-facing instructions. The first chat subsequently saw one accessible repo and verified the private repo and its initial files.
- Official OpenAI documentation identifies **Work in → Cloud → Select environment → Create environment**, followed by selecting the repo and **Get started**. The setup report precedes **Publish**. The conversation paused at the question of how a new chat would inherit project context.
- A new Cloud task has its own workspace and conversation. This handoff, the complete attached master, and root `AGENTS.md` carry the project context through Git. No fresh upload is needed after the Cloud checkout includes these files.
- Competition terms checked on 12 December listed the idea submission deadline as **15 December 2026 at 23:59 IST** and the prototype window for shortlisted teams as **16–20 December**. The terms require original work built within the hackathon window. Registration, submission, team status and official shortlist outcome remain unverified. The handoff is setup documentation.

## Official references checked

- [iQOO Builders Cup terms](https://iqoobuilderscup.reskilll.com/terms/)
- [GitHub repository creation](https://docs.github.com/en/repositories/creating-and-managing-repositories/creating-a-new-repository)
- [Connecting GitHub](https://help.openai.com/en/articles/11145903-connecting-github-to-chatgpt)
- [Codex Cloud environment setup](https://developers.openai.com/codex/environments/cloud-environments/#create-and-publish-an-environment)
- [Codex project instructions](https://developers.openai.com/codex/guides/agents-md/)
- [Codex models and reasoning](https://developers.openai.com/codex/models/)
