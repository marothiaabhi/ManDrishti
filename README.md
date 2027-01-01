# MindPulse AI — Android Speech & Voice Psychology Analyzer

[![Build MindPulse AI APK](https://github.com/marothiaabhi/ManDrishti/actions/workflows/android-apk.yml/badge.svg)](https://github.com/marothiaabhi/ManDrishti/actions/workflows/android-apk.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

**MindPulse AI** एक आधुनिक Android (Jetpack Compose + Material 3) ऐप है जो किसी व्यक्ति की लाइव आवाज़, सीधी ऑडियो रिकॉर्डिंग, या पेस्ट किए गए टेक्स्ट/चैट को समझकर भाषाई व ध्वनि संकेतों के आधार पर विश्लेषण करता है:

- **संभावित मानसिकता (Mentality Archetype & Summary)**
- **अभी क्या सोच रहा है (Current Mindset)**
- **क्या करना चाहता है (Wants / Positive Intents)** — negation-aware Hindi/Hinglish/English clause extraction के साथ
- **क्या नहीं करना चाहता / हिचकिचाहट (Avoids / Resistance / Boundaries)**
- **आवाज़ व स्वर विश्लेषण (Direct Audio Emotion AI)** — पिच, ऊर्जा, बोलने की गति, झिझक के विराम और शब्द बनाम आवाज़ का भाव
- **मल्टी-स्पीकर पहचान (Multi-Speaker Diarization)** — 2+ लोगों की बातचीत में `वक्ता A` / `वक्ता B` का अलग-अलग विश्लेषण व बोलने का % हिस्सा (ऑफ़लाइन और Gemini AI दोनों में)
- **भावनात्मक संकेत (Emotional Signals)** — विश्वास, सकारात्मकता, उत्साह, हिचकिचाहट, चिंता/तनाव, नाराज़गी
- **बात करने और सोचने का तरीका** — Tone, Directness, Politeness, Certainty, Logical vs Emotional, Past/Present/Future focus, Self/We/Other pronoun focus
- **अनकहे संकेत (Subtext)**, **जवाब कैसे दें (Actionable Tips)** और **स्मार्ट Follow-Up सवाल**
- **रिपोर्ट शेयर / WhatsApp व PDF एक्सपोर्ट** — एक टैप में formatted टेक्स्ट या A4 PDF शेयर करें
- **हैंड्स-फ़्री वॉइस AI असिस्टेंट (`वॉइस AI` टैब)** — आपकी आवाज़ सुनकर हर सवाल का जवाब बोलकर (`TextToSpeech`) देता है, और Hands-Free ऑटो-लूप में लगातार बातचीत जारी रखता है (Gemini `gemini-helium` multi-turn memory + पिछली रिपोर्ट का संदर्भ + ऑफ़लाइन Q&A फ़ॉलबैक)
- **इतिहास सर्च, फ़िल्टर और भावनात्मक ट्रेंड ग्राफ़** — पिछली बातचीत में विश्वास, सकारात्मकता, तनाव व नाराज़गी का ग्राफ़

> ⚠️ **नैतिक उपयोग व पारदर्शिता:** यह ऐप सामने वाले की सहमति और जानकारी के साथ ही उपयोग करने के लिए बनाया गया है (स्क्रीन पर स्पष्ट सहमति बैनर भी शामिल है)। AI या ऑफ़लाइन भाषाई विश्लेषण किसी के मन की 100% गारंटी नहीं देता — यह केवल कही गई बातों और स्वर संकेतों के आधार पर संभावित संकेत व अनुमान प्रस्तुत करता है।

---

## ✨ मुख्य आर्किटेक्चर

```
app/src/main/java/com/mindpulse/ai/
├── MainActivity.kt                         # Entry point + RECORD_AUDIO runtime permission
├── model/AnalysisModels.kt                 # Models (Report, VoiceTone, SpeakerInsight, Signals)
├── analyzer/
│   ├── OnDevicePsychologyAnalyzer.kt       # Offline Hindi/Hinglish/English + multi-speaker engine
│   ├── GeminiPsychologyClient.kt           # Gemini Interactions API (text + inline audio AI)
│   └── SampleConversations.kt              # 4 built-in demo dialogues (including 2-speaker negotiation)
├── speech/
│   ├── ContinuousSpeechController.kt       # Continuous Android SpeechRecognizer wrapper
│   └── AudioClipRecorder.kt                # Compact AAC (.m4a) recorder for Voice Tone AI
├── export/ReportExporter.kt                # WhatsApp/text share + multi-page Devanagari PDF generator
├── data/SessionRepository.kt               # On-device SharedPreferences + JSON history storage
└── ui/
    ├── MainViewModel.kt                    # State management, live capture, AI & export orchestration
    ├── MindPulseApp.kt                    # Bottom navigation scaffold
    ├── theme/Theme.kt                      # Dark-first Material 3 design system
    └── screens/
        ├── ListenScreen.kt                 # Live/Audio-Tone switcher, speaker tags, mic orb & samples
        ├── ReportScreen.kt                 # Mentality, Voice Tone, Multi-Speaker, Share/PDF & tips
        ├── HistoryScreen.kt                # Search, engine filters & Canvas Emotional Trend Graph
        └── SettingsScreen.kt               # Gemini API key setup, test key, language & privacy
```

---

## 🤖 GitHub Actions (Auto-Build APK)

हर `push` (या `v*` टैग) पर `.github/workflows/android-apk.yml`:
1. यूनिट टेस्ट चलाता है (`gradle testDebugUnitTest`)
2. Debug APK बनाता है (`gradle assembleDebug`)
3. **Actions → Latest Run → Artifacts** में डाउनलोड करने योग्य **`MindPulseAI-debug-apk`** अपलोड करता है (और `v*` टैग पर GitHub Release भी बनाता है)।

---

## 🚀 लोकल बिल्ड और इंस्टॉल

```bash
# Unit tests चलाएँ
gradle testDebugUnitTest

# Debug APK बनाएँ
gradle assembleDebug
# APK लोकेशन: app/build/outputs/apk/debug/app-debug.apk
```

## योगदान और सुरक्षा (Contributing & Security)

सुझाव, बग रिपोर्ट और सुधार के लिए Pull Request का स्वागत है! कृपया [CONTRIBUTING.md](CONTRIBUTING.md) देखें। `main` ब्रांच पर सभी बदलाव मेंटेनर के रिव्यू और अनुमति के बाद ही मर्ज किए जाते हैं।

सुरक्षा या गोपनीयता से जुड़े मुद्दों की ज़िम्मेदारी से रिपोर्ट करने के लिए [SECURITY.md](SECURITY.md) पढ़ें।

## लाइसेंस (License)

यह प्रोजेक्ट [MIT License](LICENSE) के तहत जारी किया गया है।
