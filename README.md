# मनदृष्टि (ManDrishti) — Android Speech Psychology Analyzer

**मनदृष्टि (ManDrishti)** एक आधुनिक Android (Jetpack Compose + Material 3) ऐप है जो किसी व्यक्ति की लाइव आवाज़ (या पेस्ट किए गए टेक्स्ट/चैट) को सुनकर और पढ़कर भाषाई संकेतों (linguistic signals) के आधार पर विश्लेषण करता है:

- **संभावित मानसिकता (Mentality Archetype & Summary)**
- **अभी क्या सोच रहा है (Current Mindset)**
- **क्या करना चाहता है (Wants / Positive Intents)** — negation-aware clause extraction के साथ
- **क्या नहीं करना चाहता / हिचकिचाहट (Avoids / Resistance / Boundaries)**
- **बात करने का तरीका (Communication Style)** — Tone, Directness, Politeness, Certainty, व बोलने की रफ़्तार (WPM)
- **सोचने का तरीका (Thinking Style)** — Logical vs Emotional, Past/Present/Future focus, Self/We/Other pronoun focus, Risk appetite
- **भावनात्मक संकेत (Emotional Signals)** — विश्वास, सकारात्मकता, उत्साह, हिचकिचाहट, चिंता/तनाव, नाराज़गी
- **अनकहे संकेत (Subtext / Between the Lines)**, **जवाब कैसे दें (Actionable Tips)** और **स्मार्ट Follow-Up सवाल**

> ⚠️ **नैतिक उपयोग व पारदर्शिता:** यह ऐप सामने वाले की सहमति और जानकारी के साथ ही उपयोग करने के लिए बनाया गया है (स्क्रीन पर स्पष्ट सहमति बैनर भी शामिल है)। AI या ऑफ़लाइन भाषाई विश्लेषण किसी के मन की 100% गारंटी नहीं देता — यह केवल कही गई बातों के आधार पर संभावित संकेत व अनुमान प्रस्तुत करता है।

---

## ✨ मुख्य फ़ीचर्स

- **दोहरे विश्लेषण इंजन (Dual Analysis Engines):**
  1. **ऑन-डिवाइस ऑफ़लाइन इंजन (`OnDevicePsychologyAnalyzer`)**: बिना इंटरनेट और बिना किसी API Key के तुरंत हिंदी (Devanagari), Hinglish और English बातचीत का विश्लेषण। पूरा डेटा केवल फ़ोन पर निजी रहता है।
  2. **वैकल्पिक Gemini AI डीप विश्लेषण (`GeminiPsychologyClient`)**: Settings टैब में अपनी Google AI Studio API Key जोड़कर `gemini-helium` मॉडल (`v1beta/interactions` REST API, structured JSON output) से और भी गहरा, संदर्भ-आधारित हिंदी विश्लेषण।
- **लाइव निरंतर सुनना (Continuous Listening Mode):** Android `SpeechRecognizer` के साथ auto-restart, लाइव partial transcription, और आवाज़ की तीव्रता (`RMS`) पर प्रतिक्रिया देने वाला एनिमेटेड माइक बटन।
- **भाषा समर्थन:** हिंदी (`hi-IN`), Hinglish (`en-IN`), और English (`en-US`)।
- **इंस्टेंट डेमो सैंपल:** बिज़नेस डील, करियर/जॉब चर्चा, और रिश्ते/भरोसे के 3 उदाहरण।
- **निजी स्थानीय इतिहास (Local History):** सभी रिपोर्ट्स फ़ोन के `filesDir` में JSON के रूप में सेव होती हैं।

---

## 🏗️ प्रोजेक्ट संरचना

```
app/src/main/java/com/mandrishti/app/
├── MainActivity.kt                         # Entry point + RECORD_AUDIO runtime permission
├── model/AnalysisModels.kt                 # Data models (Report, Signals, Thinking, Settings)
├── analyzer/
│   ├── OnDevicePsychologyAnalyzer.kt       # Offline Hindi/Hinglish/English psycholinguistic engine
│   ├── GeminiPsychologyClient.kt           # Gemini Interactions API (v1beta, gemini-helium) client
│   └── SampleConversations.kt              # Built-in sample dialogues for testing
├── speech/ContinuousSpeechController.kt    # Continuous Android SpeechRecognizer wrapper
├── data/SessionRepository.kt               # On-device SharedPreferences + JSON history storage
└── ui/
    ├── MainViewModel.kt                    # State management & live analysis orchestration
    ├── ManDrishtiApp.kt                    # Bottom navigation scaffold
    ├── theme/Theme.kt                      # Dark-first Material 3 design system
    └── screens/
        ├── ListenScreen.kt                 # Live mic orb, consent banner, transcript & samples
        ├── ReportScreen.kt                 # Full psychology insight report
        ├── HistoryScreen.kt                # Saved local history
        └── SettingsScreen.kt               # Gemini API key setup, key test, language & privacy
```

---

## 🚀 बिल्ड और इंस्टॉल कैसे करें

### Android Studio से:
1. इस रिपॉज़िटरी को क्लोन करें:
   ```bash
   git clone https://github.com/marothiaabhi/ManDrishti.git
   ```
2. Android Studio में प्रोजेक्ट खोलें (SDK 35, JDK 17+)।
3. `Run` बटन दबाकर अपने Android फ़ोन या Emulator पर इंस्टॉल करें।

### Command Line से:
```bash
# Unit tests चलाएँ
gradle testDebugUnitTest

# Debug APK बनाएँ
gradle assembleDebug
# APK लोकेशन: app/build/outputs/apk/debug/app-debug.apk
```

---

## 🔮 अगले संभावित अपग्रेड (Roadmap)
- [ ] **Direct Audio Emotion Detection:** आवाज़ के पिच, उतार-चढ़ाव और विराम (pauses) का विश्लेषण (`gemini-helium` / `gemini-transcribe-1` के साथ)
- [ ] **Multi-Speaker Diarization:** 2+ लोगों की बातचीत में अलग-अलग वक्ता की पहचान (`Speaker A`, `Speaker B`)
- [ ] **PDF / WhatsApp Share Export:** विश्लेषण रिपोर्ट को एक टैप में शेयर या एक्सपोर्ट करना
- [ ] **Conversation Trend Graphs:** समय के साथ किसी बातचीत में भरोसा बनाम तनाव का ग्राफ़
- [ ] **Encrypted Local Storage:** Android Keystore / EncryptedSharedPreferences से API Key व इतिहास की अतिरिक्त सुरक्षा
- [ ] **On-device Whisper / Gemma Edge option**
