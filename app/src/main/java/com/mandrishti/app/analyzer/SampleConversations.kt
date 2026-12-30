package com.mandrishti.app.analyzer

import com.mandrishti.app.model.SampleConversation
import com.mandrishti.app.model.SpeechLanguage

object SampleConversations {
    val items: List<SampleConversation> = listOf(
        SampleConversation(
            id = "business_deal",
            title = "बिज़नेस डील बातचीत",
            category = "व्यापार / निवेश",
            language = SpeechLanguage.HINDI,
            transcript = "जी, आपका आइडिया मुझे सच में बढ़िया लगा और मैं आगे चलकर आपके साथ काम करना चाहता हूँ। " +
                "लेकिन अभी तुरंत बड़ा बजट लगाना मेरे लिए मुश्किल है क्योंकि पिछले साल एक प्रोजेक्ट में मुझे नुकसान हुआ था और थोड़ा डर लग रहा है। " +
                "हम पहले आंकड़े और प्लान देख लेते हैं, शायद अगले महीने छोटे लेवल से शुरू कर सकते हैं।"
        ),
        SampleConversation(
            id = "career_hinglish",
            title = "जॉब और करियर चर्चा",
            category = "करियर / टीम",
            language = SpeechLanguage.HINGLISH,
            transcript = "Bhai honestly main is company mein grow karna chahta hoon aur mujhe naya project lene ka mann bhi hai. " +
                "Lekin roz late night kaam karna nahi chahta, main thak gaya hoon aur tension badh rahi hai. " +
                "Agar team milkar clear deadline banaye aur support kare toh zaroor pakka ready hoon."
        ),
        SampleConversation(
            id = "trust_relationship",
            title = "रिश्ते व भरोसे की बात",
            category = "व्यक्तिगत संवाद",
            language = SpeechLanguage.HINDI,
            transcript = "मैं आपसे सच में दिल से बात करना चाहता हूँ क्योंकि मुझे शांति और सम्मान चाहिए। " +
                "पर जब आप मेरी बात अनसुनी करते हैं तो मुझे बहुत गुस्सा आता है और अकेला लगता है। " +
                "मैं बहस करना नहीं चाहता, बस हम दोनों मिलकर एक-दूसरे पर भरोसा रखकर आगे बढ़ें।"
        ),
        SampleConversation(
            id = "two_speaker_negotiation",
            title = "दो लोगों की डील बातचीत",
            category = "2 वक्ता • साझेदारी",
            language = SpeechLanguage.HINGLISH,
            isMultiSpeaker = true,
            transcript = "वक्ता A: Hum agle hafte se yeh deal shuru karna chahte hain aur main pakka 100% ready hoon. Budget aur timeline bilkul clear rakhenge.\n" +
                "वक्ता B: Idea accha hai lekin mujhe thoda darr lag raha hai kyunki pehle loss hua tha. Main abhi bada risk lena nahi chahta, shayad chhote trial se dekhenge."
        )
    )
}
