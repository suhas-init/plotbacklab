package org.plotback.lab.domain

/**
 * Hindi for the sentences that session models generate at run time (notices, read-backs, rubric
 * lines). The English sentence is the key, so a missing entry falls back to English and nothing is
 * ever blank. `%s` marks a value placeholder; every value must keep its position. Machine-drafted;
 * scientific terms and safety instructions need a human reviewer. `HindiTextTest` checks that every
 * wrapped sentence in the sources has an entry here and that placeholders match.
 */
object HindiText {
    val map: Map<String, String> = mapOf(
        // FaultySession.kt
        "Use a length from 0.05 to 2.5 metres, with one decimal point or comma." to
            "0.05 से 2.5 मीटर के बीच की लंबाई लिखें, दशमलव बिंदु या अल्पविराम के साथ।",
        "That timing was cancelled and not saved. %s cancelled so far." to
            "वह समय-माप रद्द हुआ और सहेजा नहीं गया। अब तक %s रद्द हुए।",
        "That timing was %s seconds. Too short or too long to use. Try again." to
            "वह समय %s सेकंड था। उपयोग के लिए बहुत छोटा या बहुत लंबा। फिर कोशिश करें।",
        "That timing could not be trusted, so it was not saved. Time again." to
            "वह समय-माप भरोसेमंद नहीं था, इसलिए सहेजा नहीं गया। समय दोबारा नापें।",
        "Enter the count as a whole number, for example 10." to
            "गिनती पूरी संख्या में लिखें, जैसे 10।",
        "Enter the period you would write, in seconds." to
            "जो आवर्तकाल आप लिखेंगे, वह सेकंड में लिखें।",
        "Your own timing" to "आपका अपना समय-माप",
        "You timed %s seconds at %s metres and wrote period %s seconds." to
            "आपने %s सेकंड मापे, %s मीटर की लंबाई पर, और आवर्तकाल %s सेकंड लिखा।",
        "Enter one period in seconds, or choose that you cannot tell." to
            "एक आवर्तकाल सेकंड में लिखें, या चुनें कि आप नहीं बता सकते।",
        "Choose a reason or write your own." to "कोई कारण चुनें या अपने शब्दों में लिखें।",
        "Supplied practice retime: %s seconds for ten confirmed cycles, one period %s seconds." to
            "दिया गया अभ्यास नया समय: %s सेकंड, दस पक्के चक्कर, एक आवर्तकाल %s सेकंड।",
        "Time again, then enter the new timing." to "समय दोबारा नापें, फिर नया समय लिखें।",
        "This record was reset." to "यह रिकॉर्ड फिर से शुरू हुआ।",
        "Choose a different length and time again." to "दूसरी लंबाई चुनें और समय दोबारा नापें।",
        "Prediction: %s." to "पूर्वानुमान: %s।",
        "%s: %s metres, %s seconds, " to "%s: %s मीटर, %s सेकंड, ",
        "%s confirmed cycles, period %s seconds." to "%s पक्के चक्कर, आवर्तकाल %s सेकंड।",
        "count not confirmed, excluded from the graph." to "गिनती पक्की नहीं, ग्राफ़ से बाहर रखा गया।",
        "First decision on %s: %s. " to "%s पर पहला निर्णय: %s। ",
        "What I would repeat: %s" to "मैं क्या दोहराऊँगा: %s",
        "My explanation: %s" to "मेरी समझ: %s",
        " Record %s, %s." to " रिकॉर्ड %s, %s।",
        " Ready to start." to " शुरू करने के लिए तैयार।",
        " Countdown running." to " उलटी गिनती चल रही है।",
        " Timing is running." to " समय-माप चल रहा है।",
        "Step %s of %s: %s.%s %s answers logged. Progress is saved on this phone." to
            "चरण %s / %s: %s।%s %s उत्तर दर्ज हैं। प्रगति इसी फ़ोन में सहेजी जाती है।",
        " An earlier timing was interrupted and must be repeated." to
            " पहले का एक समय-माप बाधित हुआ था, उसे दोहराना होगा।",
        "Find the faulty trial. " to "गलत परीक्षण खोजें। ",
        "Read the check below." to "नीचे दी जाँच पढ़ें।",
        "The timing was interrupted and not saved. Start the countdown again." to
            "समय-माप बाधित हुआ और सहेजा नहीं गया। उलटी गिनती फिर शुरू करें।",
        "The timing in progress when the app closed was not saved. Start the countdown again." to
            "ऐप बंद होने के समय चल रहा समय-माप सहेजा नहीं गया। उलटी गिनती फिर शुरू करें।",
        "none recorded" to "कुछ दर्ज नहीं",
        // FaultStage and CaseStep titles
        "Start" to "शुरुआत",
        "Safe setup" to "सुरक्षित व्यवस्था",
        "Prediction" to "पूर्वानुमान",
        "Length" to "लंबाई",
        "Measure" to "माप",
        "Count" to "गिनती",
        "Notebook entry" to "नोटबुक प्रविष्टि",
        "Check the record" to "रिकॉर्ड की जाँच",
        "New timer reading" to "नया टाइमर माप",
        "Graph" to "ग्राफ़",
        "Your explanation" to "आपका स्पष्टीकरण",
        "Saved" to "सहेजा गया",
        "Review" to "समीक्षा",
        "What the number means" to "संख्या का अर्थ",
        "Work out one period" to "एक आवर्तकाल निकालें",
        "Your decision" to "आपका निर्णय",
        "Your reason" to "आपका कारण",
        "How sure are you" to "आप कितने आश्वस्त हैं",
        "Check against the evidence" to "प्रमाण से मिलाकर जाँचें",
        // StudyStage titles
        "Question" to "प्रश्न",
        "Apparatus and safety" to "उपकरण और सुरक्षा",
        "Table" to "तालिका",
        "Inference" to "निष्कर्ष",
        "Practice assessment" to "अभ्यास मूल्यांकन",
        // LabModel.kt
        "Continue pendulum · %s" to "लोलक जारी रखें · %s",
        "Continue pendulum study · %s" to "लोलक अध्ययन जारी रखें · %s",
        "Continue dissolving study · %s" to "घुलने का अध्ययन जारी रखें · %s",
        "Continue two-phone pendulum" to "दो-फ़ोन लोलक जारी रखें",
        "Continue practice exam" to "परीक्षा का अभ्यास जारी रखें",
        "Continue activity · " to "गतिविधि जारी रखें · ",
        "sheet" to "शीट",
        "Continue lab sheet checklist" to "लैब शीट जाँचसूची जारी रखें",
        "Continue faulty trial · %s" to "गलत परीक्षण जारी रखें · %s",
        "Continue peer challenge" to "साथी की चुनौती जारी रखें",
        "Continue Evidence Challenge" to "प्रमाण चुनौती जारी रखें",
        "Continue light lab · %s" to "प्रकाश लैब जारी रखें · %s",
        "Continue angle lab · %s" to "कोण लैब जारी रखें · %s",
        "Continue pitch lab" to "सुर लैब जारी रखें",
        "Continue camera practice · %s kept" to "कैमरा अभ्यास जारी रखें · %s रखे",
        "Continue motion tracker · %s swings" to "गति ट्रैकर जारी रखें · %s झूले",
        "Return to sheet reader" to "शीट रीडर पर लौटें",
        "Could not save. Try again." to "सहेजा नहीं जा सका। फिर कोशिश करें।",
        "Practice copies stay in this session. They are not saved." to
            "अभ्यास की प्रतियाँ इसी सत्र में रहती हैं। वे सहेजी नहीं जातीं।",
        "Light notebook · %s readings" to "प्रकाश नोटबुक · %s माप",
        "Peer review · %s readings" to "साथी की समीक्षा · %s माप",
        "That investigation could not be reopened. The saved copy stays listed." to
            "वह जाँच फिर नहीं खुली। सहेजी प्रति सूची में बनी रहती है।",
        "That investigation could not be reopened." to "वह जाँच फिर नहीं खुली।",
        "Progress could not be saved on this phone. Free some space." to
            "प्रगति इस फ़ोन में सहेजी नहीं जा सकी। कुछ जगह खाली करें।",
        "Activity progress could not be saved on this phone. Free some space." to
            "गतिविधि की प्रगति इस फ़ोन में सहेजी नहीं जा सकी। कुछ जगह खाली करें।",
        "Checklist progress could not be saved on this phone. Free some space." to
            "जाँचसूची की प्रगति इस फ़ोन में सहेजी नहीं जा सकी। कुछ जगह खाली करें।",
        "Practice answers could not be saved on this phone. Free some space." to
            "अभ्यास के उत्तर इस फ़ोन में सहेजे नहीं जा सके। कुछ जगह खाली करें।",
        "Could not rename. Try again." to "नाम बदला नहीं जा सका। फिर कोशिश करें।",
        "Could not delete. Try again." to "हटाया नहीं जा सका। फिर कोशिश करें।",
        "Learner B, press Start when you have the phone." to
            "शिक्षार्थी B, फ़ोन मिलने पर शुरू दबाएँ।",
        // Study.kt — guided stages
        "Answers stay as they are. Submit when you are sure." to
            "उत्तर वैसे ही रहेंगे। आश्वस्त होने पर जमा करें।",
        "Apparatus and safety. %s" to "उपकरण और सुरक्षा। %s",
        "Prediction. %s" to "पूर्वानुमान। %s",
        "Choose your prediction." to "अपना पूर्वानुमान चुनें।",
        "Graph. Play or step through the points." to "ग्राफ़। बिंदु बजाकर या एक-एक करके सुनें।",
        "Assessment submitted. Read the rubric feedback." to "मूल्यांकन जमा हुआ। रूब्रिक फ़ीडबैक पढ़ें।",
        "Practice assessment. Answer every question, then submit." to
            "अभ्यास मूल्यांकन। हर प्रश्न का उत्तर दें, फिर जमा करें।",
        "Saved investigation %s reopened." to "सहेजी गई जाँच %s फिर खुली।",
        "Review." to "समीक्षा।",
        // Study.kt — pendulum
        "Pendulum length study" to "लोलक की लंबाई का अध्ययन",
        "How does the length of the string change the time of one swing?" to
            "धागे की लंबाई एक झूले के समय को कैसे बदलती है?",
        "Use a stable support such as a table edge or doorway. Keep the knot tight and the bob light." to
            "मेज़ के किनारे या दरवाज़े की चौखट जैसा मज़बूत आधार उपयोग करें। गाँठ कसकर रखें और गोलक हल्का रखें।",
        "Keep every swing small, about a hand width to each side." to
            "हर झूला छोटा रखें, दोनों ओर लगभग हथेली की चौड़ाई तक।",
        "Keep the phone stationary and outside the swing. Nothing should strike the phone." to
            "फ़ोन स्थिर रखें और झूले से बाहर रखें। फ़ोन से कुछ भी न टकराए।",
        "Measure from the pivot to the centre of the bob." to
            "टेक बिंदु से गोलक के केंद्र तक नापें।",
        "A longer string takes more time per swing." to "लंबे धागे में एक झूले का समय ज़्यादा लगता है।",
        "A longer string takes less time per swing." to "लंबे धागे में एक झूले का समय कम लगता है।",
        "The length does not change the time per swing." to "लंबाई बदलने से एक झूले का समय नहीं बदलता।",
        "When the string is longer, the time for one complete swing…" to
            "जब धागा लंबा होता है, एक पूरे झूले का समय…",
        "Gets longer" to "बढ़ जाता है",
        "Gets shorter" to "घट जाता है",
        "Stays about the same" to "लगभग वैसा ही रहता है",
        "The timings should take longer for longer strings, because the period grows with the square root of length." to
            "लंबे धागों पर समय ज़्यादा लगना चाहिए, क्योंकि आवर्तकाल लंबाई के वर्गमूल के साथ बढ़ता है।",
        "The graph of time squared against length should be…" to
            "लंबाई के मुक़ाबले समय के वर्ग का ग्राफ़ होना चाहिए…",
        "A straight line rising with length" to "लंबाई के साथ बढ़ती सीधी रेखा",
        "A flat line" to "सपाट रेखा",
        "Random scatter" to "बिखरे बिंदु",
        "Time squared rises in a straight line with length for small swings, so T squared equals about 4.03 seconds squared per metre." to
            "छोटे झूलों पर समय का वर्ग लंबाई के साथ सीधी रेखा में बढ़ता है, इसलिए T वर्ग लगभग 4.03 सेकंड² प्रति मीटर होता है।",
        "How do you judge the uncertainty of one length?" to "एक लंबाई की अनिश्चितता कैसे जाँचें?",
        "Compare repeated runs at the same length" to "एक ही लंबाई पर दोहराए माप मिलाएँ",
        "Compare runs at different lengths" to "अलग-अलग लंबाइयों के माप मिलाएँ",
        "Use the fastest run only" to "केवल सबसे तेज़ माप उपयोग करें",
        "Repeated runs at the same length show how much your timing itself moves." to
            "एक ही लंबाई पर दोहराए माप बताते हैं कि आपका समय-माप अपने आप कितना बदलता है।",
        "Timing runs at %s m. Count %s complete swings." to
            "%s मीटर पर समय-माप चल रहा है। %s पूरे झूले गिनें।",
        "Timing. Count %s complete swings." to "समय-माप चल रहा है। %s पूरे झूले गिनें।",
        "That timing was too long or too short. Try again." to
            "वह समय बहुत लंबा या बहुत छोटा था। फिर कोशिश करें।",
        "That time does not fit this length. Check the swing count and try again." to
            "वह समय इस लंबाई से मेल नहीं खाता। झूलों की गिनती जाँचें और फिर कोशिश करें।",
        "Saved. T = %s seconds." to "सहेजा गया। T = %s सेकंड।",
        "Simulated. T = %s seconds. Clearly labelled simulation, not a measurement." to
            "सिमुलेशन। T = %s सेकंड। साफ़ तौर पर चिह्नित सिमुलेशन, माप नहीं।",
        "Last run removed." to "आख़िरी माप हटाया गया।",
        "Length %s m. No timing yet." to "लंबाई %s मीटर। अभी कोई समय-माप नहीं।",
        "Length %s m. Runs: %s. Mean T %s s. T squared %s s². Spread %s s. %s run(s)." to
            "लंबाई %s मीटर। माप: %s। औसत T %s सेकंड। T वर्ग %s सेकंड²। फैलाव %s सेकंड। %s माप।",
        "No runs yet." to "अभी कोई माप नहीं।",
        "Add timings at a second length before drawing an inference." to
            "निष्कर्ष निकालने से पहले दूसरी लंबाई पर समय नापें।",
        "From %s m to %s m, T squared changed by %s s² per %s m." to
            "लंबाई %s मीटर से %s मीटर तक, T वर्ग प्रति %s मीटर %s सेकंड² बदला।",
        "Your timings do not rise with length, so there is no meaningful slope. Repeat runs at each length and check the swing count." to
            "आपके माप लंबाई के साथ नहीं बढ़ते, इसलिए कोई सार्थक ढाल नहीं है। हर लंबाई पर माप दोहराएँ और झूलों की गिनती जाँचें।",
        "Your slope is %s s² per metre. The expected slope for small swings is about %s s² per metre." to
            "आपकी ढाल %s सेकंड² प्रति मीटर है। छोटे झूलों के लिए अपेक्षित ढाल लगभग %s सेकंड² प्रति मीटर है।",
        "As practice, this slope would give g = %s m/s². The accepted value is about 9.81 m/s². This is a practice estimate, not a calibrated measurement." to
            "अभ्यास के तौर पर यह ढाल g = %s मी/से² देगी। स्वीकृत मान लगभग 9.81 मी/से² है। यह अभ्यास का अनुमान है, अंशांकित माप नहीं।",
        "Your timings support the expected pattern: longer strings, longer swings, and a straight line within your spread." to
            "आपके माप अपेक्षित पैटर्न को पुष्ट करते हैं: लंबे धागे, लंबे झूले, और आपके फैलाव के भीतर सीधी रेखा।",
        "Your timings do not rise with length. Repeat runs at the same length and check the count." to
            "आपके माप लंबाई के साथ नहीं बढ़ते। एक ही लंबाई पर माप दोहराएँ और गिनती जाँचें।",
        "Your slope is far from the expected line. Repeat each length and compare the spread." to
            "आपकी ढाल अपेक्षित रेखा से बहुत दूर है। हर लंबाई दोहराएँ और फैलाव मिलाएँ।",
        "Timing uncertainty: repeated runs at %s m differ by %s s. Judge conclusions against this spread." to
            "समय की अनिश्चितता: %s मीटर पर दोहराए माप %s सेकंड तक अलग हैं। निष्कर्ष इसी फैलाव से तौलें।",
        "Length %s m" to "लंबाई %s मीटर",
        "Length %s m, %s swings" to "लंबाई %s मीटर, %s झूले",
        "simulation" to "सिमुलेशन",
        "manual timing" to "हाथ से समय-माप",
        "%s lengths, %s runs" to "%s लंबाइयाँ, %s माप",
        "Pendulum lengths · %s lengths" to "लोलक की लंबाइयाँ · %s लंबाइयाँ",
        // Study.kt — dissolving
        "Dissolving study" to "घुलने का अध्ययन",
        "Does stirring change how long equal portions of sugar take to dissolve in equal volumes of room-temperature water?" to
            "क्या हिलाना बदलता है कि चीनी के बराबर हिस्से कमरे के तापमान के पानी की बराबर मात्रा में घुलने में कितना समय लेती हैं?",
        "Use room-temperature water only. Never use hot water near the phone." to
            "केवल कमरे के तापमान का पानी उपयोग करें। फ़ोन के पास कभी गरम पानी न रखें।",
        "Keep water and the phone apart. The phone stays on the table, away from the glasses." to
            "पानी और फ़ोन को अलग रखें। फ़ोन मेज़ पर, गिलासों से दूर रहता है।",
        "Use the same volume of water and the same portion of sugar in every trial." to
            "हर परीक्षण में उतनी ही मात्रा का पानी और उतना ही हिस्सा चीनी का उपयोग करें।",
        "Stir gently and at a steady rate for the whole stirred trial." to
            "पूरे हिलाए वाले परीक्षण में धीरे और एक-सी गति से हिलाएँ।",
        "Stirring dissolves the sugar faster." to "हिलाने से चीनी जल्दी घुलती है।",
        "Stirring dissolves the sugar slower." to "हिलाने से चीनी धीरे घुलती है।",
        "Stirring makes no difference." to "हिलाने से कोई फ़र्क़ नहीं पड़ता।",
        "What must stay the same between trials for a fair comparison?" to
            "सही तुलना के लिए परीक्षणों के बीच क्या वैसा ही रहना चाहिए?",
        "Water volume, sugar portion and temperature" to "पानी की मात्रा, चीनी का हिस्सा और तापमान",
        "The person who stirs" to "जो हिलाता है वह व्यक्ति",
        "Nothing, any trial is fair" to "कुछ नहीं, कोई भी परीक्षण सही है",
        "Equal volumes, equal portions and the same water temperature let only the stirring differ." to
            "बराबर मात्रा, बराबर हिस्से और एक-से पानी के तापमान से केवल हिलाना अलग रहता है।",
        "How should the endpoint be recorded?" to "अंतिम बिंदु कैसे दर्ज करना चाहिए?",
        "When a partner confirms no grains are visible" to "जब कोई साथी पक्का करे कि कोई कण नहीं दिखता",
        "When the first grain disappears" to "जब पहला कण ओझल हो जाए",
        "After a fixed time" to "एक तय समय बाद",
        "A partner-confirmed endpoint, with who observed it recorded, avoids one person's guess." to
            "साथी से पक्का किया हुआ अंतिम बिंदु, जिसने देखा वह दर्ज रहे, ताकि एक व्यक्ति का अंदाज़ा न चले।",
        "Your two stirred trials took 40 and 48 seconds. The best statement is…" to
            "आपके दो हिलाए परीक्षणों में 40 और 48 सेकंड लगे। सबसे सही कथन है…",
        "The spread suggests timing uncertainty of several seconds" to
            "फैलाव बताता है कि समय-माप में कई सेकंड की अनिश्चितता है",
        "The first trial was wrong" to "पहला परीक्षण गलत था",
        "The sugar was different" to "चीनी अलग थी",
        "The difference between repeated trials under the same conditions shows the uncertainty." to
            "एक-सी स्थितियों में दोहराए परीक्षणों का अंतर अनिश्चितता दिखाता है।",
        "Timing. Start the gentle stirring now and keep it steady." to
            "समय-माप चल रहा है। अब धीरे हिलाना शुरू करें और एक-सी गति रखें।",
        "Timing. Do not stir. Watch for the last grain." to
            "समय-माप चल रहा है। हिलाएँ नहीं। आख़िरी कण पर नज़र रखें।",
        "That trial was too short or too long. Try again." to
            "वह परीक्षण बहुत छोटा या बहुत लंबा था। फिर कोशिश करें।",
        "Saved. %s trial, %s seconds. Endpoint recorded by %s." to
            "सहेजा गया। %s परीक्षण, %s सेकंड। अंतिम बिंदु %s ने देखा।",
        "Last trial removed." to "आख़िरी परीक्षण हटाया गया।",
        "Trial %s. %s. %s seconds. Endpoint observed by %s." to
            "परीक्षण %s। %s। %s सेकंड। अंतिम बिंदु %s ने देखा।",
        "No trials yet." to "अभी कोई परीक्षण नहीं।",
        "%s trial %s" to "%s परीक्षण %s",
        "Record at least one stirred and one unstirred trial before an inference." to
            "निष्कर्ष से पहले कम से कम एक हिलाया और एक बिना हिलाया परीक्षण दर्ज करें।",
        "Stirred mean %s seconds over %s trial(s). Unstirred mean %s seconds over %s trial(s)." to
            "हिलाए परीक्षणों का औसत %s सेकंड, %s परीक्षण। बिना हिलाए का औसत %s सेकंड, %s परीक्षण।",
        "Stirred trials were %s seconds faster than unstirred trials." to
            "हिलाए परीक्षण बिना हिलाए से %s सेकंड तेज़ थे।",
        "Stirred trials were %s seconds slower than unstirred trials." to
            "हिलाए परीक्षण बिना हिलाए से %s सेकंड धीमे थे।",
        "Trial spread: %s seconds. If the difference is smaller than the spread, treat the result as uncertain and repeat." to
            "परीक्षणों का फैलाव: %s सेकंड। यदि अंतर फैलाव से छोटा है, तो नतीजे को अनिश्चित मानें और दोहराएँ।",
        "Both conditions measured, with a repeated trial and recorded observer." to
            "दोनों स्थितियाँ मापी गईं, एक परीक्षण दोहराया गया और देखने वाला दर्ज है।",
        "Measure both conditions, repeat one of them and record who observed the endpoint." to
            "दोनों स्थितियाँ मापें, उनमें से एक दोहराएँ और अंतिम बिंदु किसने देखा, वह दर्ज करें।",
        "Trial %s" to "परीक्षण %s",
        "Trial %s · %s" to "परीक्षण %s · %s",
        "Endpoint observed by %s" to "अंतिम बिंदु %s ने देखा",
        "stirred" to "हिलाया",
        "unstirred" to "बिना हिलाया",
        "Stirred" to "हिलाया हुआ",
        "Unstirred" to "बिना हिलाया",
        "%s trials" to "%s परीक्षण",
        "Dissolving · %s trials" to "घुलना · %s परीक्षण",
        // Study.kt — shared rubric lines
        "Prediction made before measuring. Good practice." to
            "मापने से पहले पूर्वानुमान बनाया गया। अच्छा अभ्यास।",
        "Make a prediction before the next capture so you can test it." to
            "अगले माप से पहले पूर्वानुमान बनाएँ ताकि उसे जाँच सकें।",
        "Make a prediction before the next trial so you can test it." to
            "अगले परीक्षण से पहले पूर्वानुमान बनाएँ ताकि उसे जाँच सकें।",
        "Two or more lengths measured, with a repeated run to show timing spread." to
            "दो या ज़्यादा लंबाइयाँ मापी गईं, समय का फैलाव दिखाने के लिए एक माप दोहराया गया।",
        "Add another length and repeat one length to show the timing spread." to
            "एक और लंबाई जोड़ें और एक लंबाई दोहराएँ ताकि समय का फैलाव दिखे।",
        "Assessment answers: %s of %s supported by the data. " to
            "मूल्यांकन के उत्तर: %s में से %s आँकड़ों से पुष्ट। ",
        "Model answers are shown with each question." to "हर प्रश्न के साथ नमूना उत्तर दिखता है।",
        "Read the model answers with each question and try the assessment again." to
            "हर प्रश्न के साथ नमूना उत्तर पढ़ें और मूल्यांकन फिर दें।",
        // FaultyTrial.kt — enum labels, aligned with the strings.xml wording
        "Manual timing" to "हाथ से समय-मापन",
        "Camera timing, experimental" to "कैमरे से समय-मापन, प्रायोगिक",
        "Two-phone camera station" to "दो-फ़ोन कैमरा स्टेशन",
        "Supplied practice data" to "दिया गया अभ्यास डेटा",
        "Simulation" to "अनुकरण",
        "Keep the entry" to "प्रविष्टि रखें",
        "Correct the entry" to "प्रविष्टि सुधारें",
        "Repeat the timing" to "समय-मापन दोहराएँ",
        "Nothing is wrong with this record" to "इस रिकॉर्ड में कुछ गलत नहीं है",
        "A total time was written as one period" to "कुल समय को एक आवर्तकाल के रूप में लिखा गया",
        "The total was typed or copied wrongly" to "कुल समय गलत टाइप या नकल किया गया",
        "The number of complete cycles is not known" to "पूरे चक्करों की संख्या ज्ञात नहीं है",
        "The time for one complete cycle" to "एक पूरे चक्कर का समय",
        "The total time for all the cycles" to "सभी चक्करों का कुल समय",
        "A number that does not match the timer" to "ऐसी संख्या जो टाइमर से मेल नहीं खाती",
        "I cannot tell without the count" to "गिनती के बिना मैं बता नहीं सकता",
        "Not sure" to "पक्का नहीं",
        "Fairly sure" to "काफ़ी हद तक पक्का",
        "Very sure" to "बहुत पक्का",
        "Period" to "आवर्तकाल",
        "Total time for the cycles" to "सभी चक्करों का कुल समय",
        "%s %s seconds" to "%s %s सेकंड",
        // FaultyTrial.kt — grade() feedback
        "The %s seconds is the total for %s complete cycles. One period is %s divided by %s, which is %s seconds. Period squared is %s seconds squared. The original timer reading stays; the corrected copy is a new entry." to
            "%s सेकंड %s पूरे चक्करों का कुल समय है। एक आवर्तकाल %s को %s से भाग देकर आता है, जो %s सेकंड है। आवर्तकाल का वर्ग %s सेकंड वर्ग है। मूल टाइमर माप वैसा ही रहता है; सुधारी प्रति नई प्रविष्टि बनती है।",
        "Without a reliable count of complete cycles, the period cannot be worked out, even if some value would look sensible. A value from a formula is not a measurement. Repeat the timing." to
            "पूरे चक्करों की भरोसेमंद गिनती के बिना आवर्तकाल नहीं निकाला जा सकता, भले ही कोई मान ठीक लगे। सूत्र से मिला मान माप नहीं होता। समय दोबारा नापें।",
        "The timer showed %s seconds but the notebook has %s. Copy the original reading into a corrected entry and keep the first one." to
            "टाइमर ने %s सेकंड दिखाए पर नोटबुक में %s है। मूल माप को सुधारी प्रविष्टि में नकल करें और पहली प्रविष्टि रखें।",
        "The entry matches the timer, the label and the count. Keep it. " to
            "प्रविष्टि टाइमर, नाम और गिनती से मेल खाती है। इसे रखें। ",
        "One period is %s seconds." to "एक आवर्तकाल %s सेकंड है।",
        "You gave a period, but with no reliable count there is nothing to divide by." to
            "आपने आवर्तकाल दिया, पर भरोसेमंद गिनती नहीं होने से भाग देने के लिए कुछ नहीं है।",
        "Your period was not the total divided by the count. Expected %s seconds." to
            "आपका आवर्तकाल कुल समय को गिनती से भाग देकर नहीं बना। अपेक्षित %s सेकंड था।",
        "Your decision was '%s'. The evidence supports '%s'." to
            "आपका निर्णय '%s' था। प्रमाण '%s' को पुष्ट करते हैं।",
        "Your reason was '%s'. This record shows: %s." to
            "आपका कारण '%s' था। यह रिकॉर्ड दिखाता है: %s।",
        // FaultyTrial.kt — Transfer
        "A new timer reads 12.0 seconds for eight complete cycles. What is one period, in seconds?" to
            "एक नया टाइमर आठ पूरे चक्करों के लिए 12.0 सेकंड दिखाता है। एक आवर्तकाल, सेकंड में कितना है?",
        "Enter a number of seconds." to "सेकंड की संख्या लिखें।",
        "Correct. 12.0 divided by 8 is 1.5 seconds. Period squared is 2.25 seconds squared." to
            "सही। 12.0 को 8 से भाग देने पर 1.5 सेकंड। आवर्तकाल का वर्ग 2.25 सेकंड वर्ग।",
        "That is the total for eight cycles, not one period. Divide by 8." to
            "वह आठ चक्करों का कुल समय है, एक आवर्तकाल नहीं। 8 से भाग दें।",
        "That multiplied the total by the count. Divide instead." to
            "वह कुल समय को गिनती से गुणा करता है। भाग दें।",
        "Not yet. One period is the total time divided by the number of complete cycles." to
            "अभी नहीं। एक आवर्तकाल कुल समय को पूरे चक्करों की संख्या से भाग देकर आता है।",
        // FaultyTrial.kt — fit rejections
        "There are no confirmed timings with a length yet. I need another observation." to
            "अभी कोई पक्का समय-माप लंबाई के साथ नहीं है। मुझे एक और अवलोकन चाहिए।",
        "These timings come from different sources. Do not combine supplied, simulated and live timings. Keep one source." to
            "ये समय-माप अलग-अलग स्रोतों से हैं। दिए गए, सिमुलेटेड और असली माप न मिलाएँ। एक ही स्रोत रखें।",
        "All timings are at the same length. A line needs at least two different lengths. I need another observation." to
            "सभी समय-माप एक ही लंबाई पर हैं। रेखा के लिए कम से कम दो अलग लंबाइयाँ चाहिए। मुझे एक और अवलोकन चाहिए।",
        "The lengths are too close together to fit a line." to
            "लंबाइयाँ रेखा बिठाने के लिए एक-दूसरे के बहुत पास हैं।",
        "T squared does not rise with length in these timings. Check the counts and repeat a timing." to
            "इन समय-मापों में T वर्ग लंबाई के साथ नहीं बढ़ता। गिनतियाँ जाँचें और एक समय दोबारा नापें।",
        // FaultyTrial.kt — practice records
        "Timer note, case A" to "टाइमर नोट, केस A",
        "Timer note, case B" to "टाइमर नोट, केस B",
        "Timer note, case C" to "टाइमर नोट, केस C",
        "Timer note, case D" to "टाइमर नोट, केस D",
        "At about one metre, a timer recorded 20.0 seconds for ten complete cycles. The notebook says period 20.0 seconds." to
            "लगभग एक मीटर पर टाइमर ने दस पूरे चक्करों के लिए 20.0 सेकंड दर्ज किए। नोटबुक में आवर्तकाल 20.0 सेकंड लिखा है।",
        "A timer recorded 20.0 seconds. The student lost count of the swings. The notebook says period 20.0 seconds." to
            "टाइमर ने 20.0 सेकंड दर्ज किए। छात्र झूलों की गिनती भूल गया। नोटबुक में आवर्तकाल 20.0 सेकंड लिखा है।",
        "A timer recorded 20.0 seconds for ten complete cycles. The notebook column is total time for the cycles and says 20.0 seconds." to
            "टाइमर ने दस पूरे चक्करों के लिए 20.0 सेकंड दर्ज किए। नोटबुक का कॉलम चक्करों का कुल समय है और उसमें 20.0 सेकंड लिखा है।",
        "The timer display showed 20.0 seconds for ten complete cycles. The notebook column is total time and says 200.0 seconds." to
            "टाइमर के परदे पर दस पूरे चक्करों के लिए 20.0 सेकंड दिखे। नोटबुक का कॉलम कुल समय है और उसमें 200.0 सेकंड लिखा है।",
        // FaultyTrial.kt — example graph
        "Idealised example, supplied data. Not your measurement." to
            "आदर्श उदाहरण, दिया गया डेटा। यह आपकी माप नहीं है।",
        // LabModel.kt — spoken navigation locations
        "Review table" to "तालिका समीक्षा",
        "Second view" to "दूसरा दृश्य",
        "Scan a table" to "तालिका स्कैन करें",
        "Data Lab" to "डेटा लैब",
        "Plot %s" to "आरेख %s",
        "Rainfall · %s" to "वर्षा · %s",
        "Simulation · %s %s cm" to "अनुकरण · %s %s सेमी",
        "Pendulum study · %s" to "लोलक अध्ययन · %s",
        "Dissolving study · %s" to "घुलने का अध्ययन · %s",
        "Two-phone pendulum · %s" to "दो-फ़ोन लोलक · %s",
        "Saved activity · " to "सहेजी गतिविधि · ",
        "Activity · " to "गतिविधि · ",
        " %s of %s" to " %s / %s",
        "Activity sheets" to "गतिविधि शीट",
        "Saved lab sheet · " to "सहेजी लैब शीट · ",
        "Lab sheet checklist" to "लैब शीट जाँचसूची",
        "Lab sheet · check the text" to "लैब शीट · शब्द जाँचें",
        "Lab sheet · step %s of %s" to "लैब शीट · चरण %s / %s",
        "Lab sheet · finished" to "लैब शीट · पूरा",
        "Find the faulty trial · %s" to "गलत परीक्षण खोजें · %s",
        "Light readings" to "प्रकाश माप",
        "Angle readings" to "कोण माप",
        // EvidenceSession.kt
        "Corrected reading %s in the notebook." to "सुधारा गया माप %s नोटबुक में लिखा गया।",
        "Edit notebook" to "नोटबुक बदलें",
        "Edit reading %s. Draft %s lux." to "माप %s बदलें। प्रारूप %s लक्स।",
        "Edit undone. Reading %s. %s" to "बदलाव वापस किया। माप %s। %s",
        "Evidence Challenge. Use saved light readings or choose a practice notebook." to
            "प्रमाण चुनौती। सहेजे प्रकाश माप उपयोग करें या अभ्यास नोटबुक चुनें।",
        "Missing sensor time." to "यंत्र का समय नहीं मिला।",
        " New observation %s lux." to " नया अवलोकन %s लक्स।",
        "Practice %s of 3" to "अभ्यास %s / 3",
        "Reading %s" to "माप %s",
        "Reading %s. %s" to "माप %s। %s",
        "Reading %s. %s You chose %s. %s " to "माप %s। %s आपने %s चुना। %s ",
        "Repeat measurement" to "माप दोहराएँ",
        "Repeat reading %s under the same conditions. Save a new observation." to
            "माप %s को वैसी ही स्थितियों में दोहराएँ। नया अवलोकन सहेजें।",
        "Review your answer. " to "अपना उत्तर समीक्षा करें। ",
        "Saved light readings" to "सहेजे प्रकाश माप",
        "Saved reading %s in the notebook." to "माप %s नोटबुक में सहेजा गया।",
        "%s Compare the notebook with the source and start the viva." to
            "%s नोटबुक को स्रोत से मिलाएँ और मौखिक जाँच शुरू करें।",
        "Short viva" to "छोटी मौखिक जाँच",
        "%s Keep, correct or repeat? Choose a reason." to "%s रखें, सुधारें या दोहराएँ? कारण चुनें।",
        "Viva result" to "मौखिक जाँच का परिणाम",
        // domain/Evidence.kt
        "Correct the copy to %s lux. The instrument record stays intact." to
            "प्रति को %s लक्स पर सुधारें। यंत्र का रिकॉर्ड अपरिवर्तित रहता है।",
        "Keep the entry. Both values agree. You still need a controlled test to explain why." to
            "प्रविष्टि रखें। दोनों मान मेल खाते हैं। फिर भी कारण समझाने के लिए नियंत्रित प्रयोग चाहिए।",
        "Notebook %s lux. %s" to "नोटबुक %s लक्स। %s",
        "Repeat under the same conditions. A new reading cannot prove the old value." to
            "वैसी ही स्थितियों में दोहराएँ। नई माप पुराने मान को साबित नहीं कर सकती।",
        "Sensor time unavailable." to "यंत्र का समय उपलब्ध नहीं।",
        "Source missing." to "स्रोत नहीं मिला।",
        "Source %s lux." to "स्रोत %s लक्स।",
        "Stale evidence. The sample was over five seconds old at capture." to
            "पुराना प्रमाण। नमूना लेने के समय वह पाँच सेकंड से ज़्यादा पुराना था।",
        "Stale evidence. This sensor event was already saved." to "पुराना प्रमाण। यह यंत्र-घटना पहले ही सहेजी जा चुकी है।",
        "The notebook differs from a reliable source." to "नोटबुक भरोसेमंद स्रोत से अलग है।",
        "The notebook matches a reliable source." to "नोटबुक भरोसेमंद स्रोत से मेल खाती है।",
        "The shape of the graph proves the value." to "ग्राफ़ का आकार मान साबित करता है।",
        "The source is missing or stale." to "स्रोत नहीं मिला या पुराना है।",
        // RainLesson.kt
        "According to the source table, which month had the most rain?" to
            "स्रोत तालिका के अनुसार, किस महीने में सबसे ज़्यादा वर्षा हुई?",
        "All three entries match the source." to "तीनों प्रविष्टियाँ स्रोत से मेल खाती हैं।",
        "Check your entry. %s" to "अपनी प्रविष्टि जाँचें। %s",
        "Compare your choice with the source. " to "अपना चुनाव स्रोत से मिलाएँ। ",
        "Example · fictional rainfall" to "उदाहरण · काल्पनिक वर्षा",
        "%s has the highest rainfall in the source table at %s millimetres." to
            "स्रोत तालिका में सबसे ज़्यादा वर्षा %s में है, %s मिलीमीटर।",
        "%s was %s mm in the table and %s mm on your graph." to
            "तालिका में %s %s मिमी था और आपके ग्राफ़ पर %s मिमी।",
        "Teacher table · scanned and confirmed" to "शिक्षक की तालिका · स्कैन कर पक्का की गई",
        "Tie for highest" to "सबसे ज़्यादा में बराबरी",
        "Tie for highest. %s each had %s millimetres." to
            "सबसे ज़्यादा में बराबरी। %s में से प्रत्येक में %s मिलीमीटर।",
        "Your choice matches the table. " to "आपका चुनाव तालिका से मेल खाता है। ",
        // DataLab.kt
        "Answer locked. Reveal the solution when ready." to "उत्तर लॉक हुआ। तैयार होने पर समाधान देखें।",
        " Your entry." to " आपकी प्रविष्टि।",
        "Answer question" to "प्रश्न का उत्तर दें",
        " Chosen %s." to " चुना हुआ %s।",
        "Enter rainfall in millimetres." to "वर्षा मिलीमीटर में लिखें।",
        "Lock answer" to "उत्तर लॉक करें",
        " Plot one point for each month." to " हर महीने के लिए एक बिंदु आरेखित करें।",
        "Read solution" to "समाधान पढ़ें",
        "Reveal solution" to "समाधान देखें",
        "Review graph" to "ग्राफ़ समीक्षा",
        "Revisit graph" to "ग्राफ़ फिर देखें",
        "Save %s" to "%s सहेजें",
        "%s is now %s millimetres. Graph updated." to "%s अब %s मिलीमीटर है। ग्राफ़ बदल गया।",
        "Source %s, %s millimetres. " to "स्रोत %s, %s मिलीमीटर। ",
        "%s, %s millimetres." to "%s, %s मिलीमीटर।",
        "Start plotting" to "आरेखण शुरू करें",
        "Undo last save" to "आख़िरी सहेजना वापस करें",
        "You chose %s. %s" to "आपने %s चुना। %s",
        "You locked %s. Reveal the solution when ready." to "आपने %s लॉक किया। तैयार होने पर समाधान देखें।",
        "Your draft %s millimetres." to "आपका प्रारूप %s मिलीमीटर।",
        // SensorLab.kt
        "1 reading" to "1 माप",
        "%s readings" to "%s माप",
        "Ambient light" to "आसपास की रोशनी",
        "Angle from face up" to "सपाट चेहरे से कोण",
        "Cancel timer" to "टाइमर रद्द करें",
        "Could not" to "सहेजा नहीं जा सका।",
        "Could not save. Wait for a stable reading and try again." to
            "सहेजा नहीं जा सका। माप स्थिर होने का इंतज़ार करें और फिर कोशिश करें।",
        "Evidence Challenge" to "प्रमाण चुनौती",
        "Explore readings" to "माप खोजें",
        "Hold still for a moment." to "एक क्षण ठहरकर रहें।",
        "Last reading removed." to "आख़िरी माप हटाया गया।",
        "Light reading unavailable." to "प्रकाश की माप उपलब्ध नहीं।",
        "Measure an angle" to "कोण मापें",
        "Measure light" to "प्रकाश मापें",
        "Measurement paused." to "माप रुका हुआ है।",
        "No recent signal. Hold steady or restart measuring." to
            "हाल का संकेत नहीं। स्थिर रहें या मापना फिर शुरू करें।",
        "Prediction for reading 2, %s. Save another reading." to "माप 2 के लिए पूर्वानुमान, %s। एक और माप सहेजें।",
        "Readings cleared." to "माप साफ़ किए गए।",
        "Reading %s. %s %s. " to "माप %s। %s %s। ",
        "Return to readings" to "मापों पर लौटें",
        "Saved as your reference. Predict the next reading." to
            "आपके संदर्भ के रूप में सहेजा गया। अगली माप का पूर्वानुमान लगाएँ।",
        "Saved reading %s." to "माप %s सहेजा गया।",
        "Save in 3 seconds" to "3 सेकंड में सहेजें",
        "Save reading" to "माप सहेजें",
        "%s. Hold steady to save a first reading." to "%s। पहली माप सहेजने के लिए स्थिर रहें।",
        "Start measuring" to "मापना शुरू करें",
        "Start measuring to take your first reading." to "पहली माप लेने के लिए मापना शुरू करें।",
        "This sensor is unavailable. Try another lab." to "यह यंत्र उपलब्ध नहीं। दूसरी लैब आज़माएँ।",
        "Timer active. Position the phone now." to "टाइमर चालू है। अब फ़ोन सही जगह रखें।",
        "Timer cancelled. Start again when ready." to "टाइमर रद्द हुआ। तैयार होने पर फिर शुरू करें।",
        "Undo last reading" to "आख़िरी माप वापस करें",
        "Waiting for a reading…" to "माप का इंतज़ार…",
        // duo/DuoMachines.kt
        "No run" to "कोई रन नहीं",
        "Waiting for the camera station to accept" to "कैमरा स्टेशन के स्वीकार करने का इंतज़ार",
        "Camera starting" to "कैमरा शुरू हो रहा है",
        "Camera ready. Press Go, then release the bob" to "कैमरा तैयार। गो दबाएँ, फिर गोलक छोड़ें",
        "Starting the timing" to "समय-माप शुरू हो रहा है",
        "Timing on the camera station" to "कैमरा स्टेशन पर समय-माप",
        "Cancelling" to "रद्द हो रहा है",
        "Cancelled" to "रद्द हुआ",
        "Timing received" to "समय मिला",
        "Interrupted. This run is not used" to "बाधित। यह रन उपयोग नहीं हुआ",
        "No answer from the camera station" to "कैमरा स्टेशन से कोई जवाब नहीं",
        "Not connected." to "जुड़ा नहीं है।",
        " Last confirmed: %s, %s seconds ago." to " आख़िरी पक्का: %s, %s सेकंड पहले।",
        "Connected. Waiting for the camera station to confirm." to "जुड़ गया। कैमरा स्टेशन के पक्का करने का इंतज़ार।",
        "The connection was lost." to "कनेक्शन टूट गया।",
        "%s The run in progress is not used. Reconnect and start a new run." to
            "%s चल रहा रन उपयोग नहीं हुआ। फिर जोड़ें और नया रन शुरू करें।",
        "Asking the camera station to start a %s swing run." to
            "कैमरा स्टेशन से %s झूलों का रन शुरू करने का अनुरोध।",
        "Starting the timing. Release the bob." to "समय-माप शुरू। गोलक छोड़ें।",
        "Cancelling this run." to "यह रन रद्द हो रहा है।",
        "The camera station did not confirm in time." to "कैमरा स्टेशन ने समय पर पक्का नहीं किया।",
        "No news from the camera station." to "कैमरा स्टेशन से कोई ख़बर नहीं।",
        "The camera station stopped answering." to "कैमरा स्टेशन ने जवाब देना बंद कर दिया।",
        "The camera station did not answer. This run is not used." to
            "कैमरा स्टेशन ने जवाब नहीं दिया। यह रन उपयोग नहीं हुआ।",
        "Camera station connected." to "कैमरा स्टेशन जुड़ गया।",
        "Camera station accepted. Camera starting." to "कैमरा स्टेशन ने स्वीकार किया। कैमरा शुरू हो रहा है।",
        "Timing. Release the bob." to "समय-माप। गोलक छोड़ें।",
        "timing started" to "समय-माप शुरू हुआ",
        "The camera station could not continue: %s." to "कैमरा स्टेशन आगे नहीं बढ़ सका: %s।",
        "The camera station was interrupted (%s). This run is not used." to
            "कैमरा स्टेशन बाधित हुआ (%s)। यह रन उपयोग नहीं हुआ।",
        "Run cancelled." to "रन रद्द हुआ।",
        "A timing arrived for a run that was already cancelled or interrupted. It was not used." to
            "पहले से रद्द या बाधित रन के लिए समय आया। उसका उपयोग नहीं हुआ।",
        "Timing received: %s swings in %s seconds." to "समय मिला: %s झूले, %s सेकंड में।",
        "timing received" to "समय मिला",
        "The camera stopped. The run was not used." to "कैमरा रुक गया। रन उपयोग नहीं हुआ।",
        "The learner's phone disconnected." to "शिक्षार्थी का फ़ोन अलग हो गया।",
        "The timing was not plausible and was discarded." to "समय विश्वसनीय नहीं था, छोड़ दिया गया।",
        "Timing delivered." to "समय पहुँच गया।",
        "Timing run %s." to "समय-माप रन %s।",
        "Learner's phone allowed." to "शिक्षार्थी के फ़ोन को अनुमति मिली।",
        "Learner's phone was not allowed." to "शिक्षार्थी के फ़ोन को अनुमति नहीं मिली।",
        "A learner's phone wants to use this camera. Allow it?" to
            "एक शिक्षार्थी का फ़ोन यह कैमरा उपयोग करना चाहता है। अनुमति दें?",
        "Waiting for the learner's phone." to "शिक्षार्थी के फ़ोन का इंतज़ार।",
        "Connected. Waiting for the learner's phone." to "जुड़ गया। शिक्षार्थी के फ़ोन का इंतज़ार।",
        "Run %s complete. Sending the timing." to "रन %s पूरा। समय भेजा जा रहा है।",
        "Run %s started. Waiting for the bob." to "रन %s शुरू। गोलक का इंतज़ार।",
        // DuoLab.kt
        "Allow nearby devices" to "पास के यंत्रों की अनुमति दें",
        "Allow this phone" to "इस फ़ोन की अनुमति दें",
        "Cancel this run" to "यह रन रद्द करें",
        "Do not allow" to "अनुमति न दें",
        "Go, then release the bob" to "गो दबाएँ, फिर गोलक छोड़ें",
        "Keep this timing in the list" to "यह समय सूची में रखें",
        "not used" to "उपयोग नहीं हुआ",
        "Open Bluetooth settings" to "ब्लूटूथ सेटिंग खोलें",
        "Run again" to "फिर चलाएँ",
        "Start a run" to "रन शुरू करें",
        "This phone is the camera station" to "यह फ़ोन कैमरा स्टेशन है",
        "This phone is the learner's phone" to "यह फ़ोन शिक्षार्थी का फ़ोन है",
        "Use %s" to "%s उपयोग करें",
        "Use this timing in my investigation" to "यह समय अपनी जाँच में उपयोग करें",
        "Wait for the learner's phone" to "शिक्षार्थी के फ़ोन का इंतज़ार करें",
        "Option %s. %s" to "विकल्प %s। %s",
        "Option %s, %s" to "विकल्प %s, %s",
        "Correct." to "सही।",
        "Curriculum assets" to "पाठ्यक्रम सामग्री",
        "Built-in fallback practice bank" to "अंतर्निहित अभ्यास प्रश्न",
        "metres per second squared" to "मीटर प्रति सेकंड वर्ग",
        "seconds squared" to "सेकंड वर्ग",
        "square metres" to "वर्ग मीटर",
        "square centimetres" to "वर्ग सेंटीमीटर",
        "metres per second" to "मीटर प्रति सेकंड",
        "kilograms" to "किलोग्राम",
        "centimetres" to "सेंटीमीटर",
        "millimetres" to "मिलीमीटर",
        "hertz" to "हर्ट्ज़",
        "lux" to "लक्स",
        "degrees Celsius" to "डिग्री सेल्सियस",
        "seconds" to "सेकंड",
        "metres" to "मीटर",
        "squared" to "का वर्ग",
        "cubed" to "का घन",
        "pi" to "पाई",
        "the square root of" to "वर्गमूल",
        "times" to "गुणा",
        "divided by" to "भाग",
        "approximately equals" to "लगभग बराबर",
        "is less than or equal to" to "से छोटा या बराबर",
        "is greater than or equal to" to "से बड़ा या बराबर",
        "degrees" to "डिग्री",
        "equals" to "बराबर",
        "plus" to "जोड़",
        "minus" to "ऋण",
        "open bracket" to "कोष्ठक शुरू",
        "close bracket" to "कोष्ठक बंद",
        "to the power of" to "की घात",
        "Ask about this experiment" to "इस प्रयोग के बारे में पूछें",
        "Offline lab help" to "ऑफ़लाइन प्रयोग सहायता",
        "Your question" to "आपका प्रश्न",
        "Search notes" to "नोट्स में खोजें",
        "Read answer" to "उत्तर सुनें",
        "Evidence" to "प्रमाण",
        "App audio is off. Change Quiet mode in Accessibility." to "ऐप की आवाज़ बंद है। सुलभता में शांत मोड बदलें।",
        "Audio busy. Try again when other playback stops." to "ऑडियो व्यस्त है। दूसरी आवाज़ रुकने पर फिर कोशिश करें।",
        "Tone playback unavailable. Check your audio output and try again." to "ध्वनि नहीं बज सकी। ऑडियो आउटपुट जाँचें और फिर कोशिश करें।",
        "Printed warning in this step. " to "इस चरण में चेतावनी है। ",
        "Step %s of %s. " to "चरण %s, कुल %s। ",
        "Lab sheet checklist. Choose where the sheet text comes from." to "प्रयोगशाला सूची। पाठ का स्रोत चुनें।",
        "Check the recognised lines. %s lines, %s corrected." to "पहचानी गई पंक्तियाँ जाँचें। कुल %s, सुधारी गईं %s।",
        " Marked done." to " पूरा हुआ।",
        " Not done yet." to " अभी बाकी है।",
        " %s of %s done." to " पूरे हुए %s, कुल %s।",
        "Checklist finished. %s of %s steps marked done." to "सूची समाप्त। पूरे चरण %s, कुल %s।",
        // ExamHub.kt — spoken navigation and result summaries
        "Command: next." to "आदेश: आगे।",
        "Command: previous." to "आदेश: पीछे।",
        "Command: repeat." to "आदेश: दोहराएँ।",
        "Command: review." to "आदेश: समीक्षा।",
        "Command: skip." to "आदेश: छोड़ें।",
        "I could not hear a command. Use the buttons, or try again." to
            "मुझे कोई आदेश नहीं सुनाई दिया। बटन उपयोग करें या फिर कोशिश करें।",
        "I heard \"%s\". That is not a command. Nothing was changed." to
            "मैंने \"%s\" सुना। वह आदेश नहीं है। कुछ नहीं बदला।",
        "Listen to the question first, then answer." to "पहले प्रश्न सुनें, फिर उत्तर दें।",
        "No confirmed answer" to "कोई पक्का उत्तर नहीं",
        "Not answered." to "उत्तर नहीं दिया।",
        "Not correct." to "सही नहीं।",
        "Practice exam" to "अभ्यास परीक्षा",
        "Practice exam · paused" to "अभ्यास परीक्षा · रुका हुआ",
        "Practice exam · question %s" to "अभ्यास परीक्षा · प्रश्न %s",
        "Practice exam · results" to "अभ्यास परीक्षा · परिणाम",
        "Practice exam · review" to "अभ्यास परीक्षा · समीक्षा",
        "Practice exam · %s of %s correct" to "अभ्यास परीक्षा · सही %s, कुल %s",
        "Practice exam · time up" to "अभ्यास परीक्षा · समय समाप्त",
        "Practice is ready to begin." to "अभ्यास शुरू करने को तैयार है।",
        "Practice only. Official assessment use depends on institutional approval." to
            "केवल अभ्यास। आधिकारिक मूल्यांकन उपयोग संस्था की स्वीकृति पर निर्भर है।",
        "Practice paused. Choose resume." to "अभ्यास रुका हुआ है। फिर शुरू करें चुनें।",
        "This attempt is untimed." to "इस अभ्यास की समय सीमा नहीं है।",
        "Less than a minute left." to "एक मिनट से कम समय बचा है।",
        "About %s minutes left." to "लगभग %s मिनट बचे हैं।",
        "Practice submitted." to "अभ्यास जमा हुआ।",
        "Practise an exam" to "परीक्षा का अभ्यास करें",
        "Practise an exam. %s Choose untimed or timed practice, then begin." to
            "परीक्षा का अभ्यास करें। %s समय-रहित या समयबद्ध अभ्यास चुनें, फिर शुरू करें।",
        "Question %s" to "प्रश्न %s",
        "Question %s of %s. %s" to "प्रश्न %s / %s। %s",
        "Review. %s of %s answered." to "समीक्षा। उत्तर दिए %s, कुल प्रश्न %s।",
        "Saved practice exam" to "सहेजी हुई अभ्यास परीक्षा",
        "%s My answer: %s. %s %s%s" to "%s मेरा उत्तर: %s। %s %s%s",
        "%s of %s closed correct, %s written, %s unanswered · %s" to
            "सही विकल्प %s, कुल बहुविकल्पीय प्रश्न %s, %s लिखित, %s बिना उत्तर · %s",
        " Teacher rubric: %s" to " शिक्षक रूब्रिक: %s",
        "The microphone is not allowed. Type your answer instead." to
            "माइक्रोफ़ोन की अनुमति नहीं है। अपना उत्तर टाइप करें।",
        "Time is up. Review and submit." to "समय समाप्त। समीक्षा करें और जमा करें।",
        "Written answer for teacher review." to "शिक्षक की समीक्षा के लिए लिखित उत्तर।",
    )
}
