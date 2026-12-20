# Foreground voice guide

Applies to the RC. This supersedes the Astra guide for spoken submission and optional model selection. Finish onboarding, turn Quiet mode off, install offline speech output and press Hands-free. Grant the Android microphone prompt yourself. Wait for Listening. Say one phrase per turn. What can I say? shows current actions before activation. Help reads numbered choices and other enabled controls. With several selectable options, numbers refer to those choices first. Exact visible labels require recognition support. Some commands therefore work only by number with a limited grammar.

| Surface | English examples | हिन्दी |
|---|---|---|
| Orientation | Help, Where am I, Read this screen, Repeat, Back, Home, Stop listening | मदद, मैं कहाँ हूँ, स्क्रीन पढ़ें, दोहराएँ, वापस, होम, सुनना बंद करें |
| Home | Open experiments, Open examination, Open science, Open virtual, Open worksheet, Settings | प्रयोग खोलें, परीक्षा खोलें, विज्ञान चुनौती खोलें, वर्चुअल स्टेम खोलें, कार्यपत्रक खोलें, सेटिंग खोलें |
| Pitch practice | Open experiments → Open pitch → Start practice → Higher, Lower or The same → Review → Home | प्रयोग खोलें → पिच खोलें → अभ्यास शुरू करें → ऊँचा, नीचा या समान → समीक्षा → होम |
| Exam | Timed practice, Ten minutes, Start practice, Option one, Read my answer, Confirm, Next, Skip, Time left, Review | समय वाला अभ्यास, अभ्यास शुरू करें, विकल्प एक, मेरा उत्तर पढ़ें, पुष्टि करें, अगला, प्रश्न छोड़ें, समय बताओ, समीक्षा |
| Submission | Submit exam → Confirm submission. Cancel leaves review open | परीक्षा जमा करें → जमा करने की पुष्टि करें। रद्द करें से समीक्षा जारी रहती है |
| Science | Start practice, Next, Next point, Previous point, Read comparison, Read section, Exit | अभ्यास शुरू करें, अगला, अगला बिंदु, पिछला बिंदु, तुलना सुनें, भाग सुनें, बाहर निकलें |
| Studio | Open circuit, Free build, Open diagrams, Open math, Open simulations, Open lessons. Return to the hub between sections. | परिपथ खोलें, आरेख खोलें, गणित खोलें, आभासी प्रयोग खोलें, पाठ खोलें |
| Worksheet | Example sheet, Read checked lines, Make checklist, Read step, Mark step done, Next, Review steps, Finish checklist, Save checklist | उदाहरण शीट आज़माएँ, चेकलिस्ट बनाएँ, चरण सुनाएँ, चरण पूरा, अगला, चेकलिस्ट सहेजें |
| Measurements and graphs | Start measuring, Save reading, Read current value, Play graph, Next point, Compare points. Expand Graph tools if needed. | माप सहेजें, मान पढ़ें, ग्राफ़ पढ़ें, अगला बिंदु |

## Exam safety

Use activity practice or choose a subject and level before beginning. Timed practice toggles timing. Available times are 10, 20, 30 and 45 minutes with optional extra time. Review lets the learner revisit by numbered row before expiry. A draft does not score until confirmed. To replace a choice, select a different one before confirming. For free answers, Answer by voice starts a separate Android dictation turn. The command recognizer is suspended during this turn. Words such as “submit exam” in a dictated sentence are ordinary answer text. Type if unsupported. The older one-shot navigation command remains separate.

Only review or time-up accepts the explicit two-turn submission sequence. Neither a generic yes, an ordinal nor the answer confirmation command submits. The safety gate is scoped to the attempt and stage, resets after a miss, interruption, route change or cancellation and does not replace the touch confirmation dialog. The results page offers revision topics and readback. Unconfirmed drafts and unanswered items stay unscored. Test on disposable practice records before relying on speech.

## Limits

- Standard uses Android on-device recognition on API 31+ when present. English and Bilingual use the bundled finite command recognizer for their packaged languages. Android supplies free dictation and speech output independently. Hindi command and dictation availability differ. The exact Vosk vocabularies are in app/src/vosk/assets/commands*.txt. English numbers through twenty and Hindi through ten cannot directly address every long list. Not every label or platform command in the table is in the finite grammars.
- Session ends after two misses, thirty turns, loss of permission or app pause. Restart by touch. Playback suspends capture, so use Stop audio by touch during TTS or a graph. TalkBack can schedule speech outside app control. Test on the intended device. The directory reads control names, not all unstructured content.
- Native permission and file pickers, camera activation, confirmation dialogs, editing tables and descriptive Science fields still need touch, a keyboard or supported Android input. Open saved work needs a unique saved item or the particular control. Recognition is not universal accessibility. No exam action can be invoked through the optical switch.
