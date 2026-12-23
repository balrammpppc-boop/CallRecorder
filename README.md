# Call Recorder (Android, Kotlin)

एक PIN-locked Android ऐप जो incoming/outgoing call के दौरान speaker अपने आप
चालू करता है और mic से रिकॉर्ड करता है (दोनों तरफ़ की आवाज़ speaker से mic तक
पहुँचती है)।

## यह कैसे काम करता है

1. Recordings list screen पर ऊपर एक **"Monitor calls" स्विच** है — इसे एक बार
   चालू कर दें। यह एक हमेशा-background-में-चलने वाली service शुरू करता है जो
   फोन के audio mode को हर 1 सेकंड में चेक करती रहती है:
   - सामान्य SIM call पर फोन `MODE_IN_CALL` में चला जाता है।
   - WhatsApp, Messenger, Telegram जैसी internet (VoIP) call पर फोन
     `MODE_IN_COMMUNICATION` में चला जाता है।
   इनमें से किसी भी स्थिति को यह service पहचान लेती है — यानी SIM call और
   WhatsApp/Messenger/Telegram, दोनों तरह की calls अपने आप पकड़ी जाती हैं।
2. ऐसी कोई भी call शुरू होते ही ऐप अपने आप speakerphone चालू करता है और
   तुरंत mic से रिकॉर्डिंग शुरू कर देता है — आपको कुछ दबाना नहीं पड़ता।
3. अगर call के बीच में आप खुद speaker बंद कर दें, रिकॉर्डिंग रुककर file सेव
   हो जाती है; दोबारा speaker चालू करने पर नई file से रिकॉर्डिंग शुरू होती है।
4. Call कटते ही रिकॉर्डिंग रुक जाती है, speaker अपनी पहले वाली स्थिति में
   लौट आता है, और file `Call_yyyyMMdd_HHmmss.m4a` नाम से सेव होती है। Service
   फिर अगली call के इंतज़ार में monitoring जारी रखती है।
5. ऐप खोलने पर सबसे पहले PIN माँगा जाता है (पहली बार खोलने पर PIN सेट करना
   होगा)। सही PIN के बिना recordings की लिस्ट नहीं दिखेगी।
6. List में किसी recording पर टैप करने से उसे play किया जा सकता है (play/
   pause/seek/delete)।
7. फोन restart होने पर, अगर आपने स्विच पहले से चालू रखा था, तो monitoring
   अपने आप फिर शुरू हो जाएगी (दोबारा स्विच दबाने की ज़रूरत नहीं)।

**ज़रूरी**: जब तक स्विच चालू रहेगा, status bar में एक स्थायी (permanent)
notification दिखती रहेगी ("Watching for calls…" / "Recording call…")। Android
का नियम है कि इस तरह की background service हमेशा एक दिखने वाली notification
रखे — इसे छुपाया नहीं जा सकता।

Files यहाँ सेव होती हैं:
`Android/data/com.binay.callrecorder/files/Music/CallRecordings/`

## GitHub पर अपलोड करके APK कैसे बनाएँ (बिना Android Studio के)

इस प्रोजेक्ट में `.github/workflows/build.yml` पहले से शामिल है — GitHub
Actions इसे पढ़कर अपने आप APK बना देगा।

1. GitHub पर एक नया **repository** बनाएँ (public या private, कोई फ़र्क़ नहीं
   पड़ता) — उदाहरण के लिए नाम `CallRecorder`।
2. इस zip को अपने कंप्यूटर/फोन में extract करें, फिर repository में सारी
   फ़ाइलें और फ़ोल्डर (including छुपा हुआ `.github` फ़ोल्डर) upload करें:
   - GitHub की वेबसाइट पर repo खोलकर "Add file" → "Upload files" से सीधे
     drag-and-drop करें, या
   - `git` इस्तेमाल करते हैं तो:
     ```
     git init
     git add .
     git commit -m "Call recorder app"
     git branch -M main
     git remote add origin https://github.com/<आपका-username>/CallRecorder.git
     git push -u origin main
     ```
3. Upload होते ही GitHub अपने आप **Actions** टैब में "Build APK" workflow चला
   देगा (ऊपर push होते ही ट्रिगर होता है)। अगर अपने आप शुरू न हो, तो
   Repository → **Actions** टैब → "Build APK" → **Run workflow** बटन दबाएँ।
4. कुछ मिनट में build पूरा हो जाएगा (हरा ✓ निशान दिखेगा)। उस run पर क्लिक
   करें, नीचे **Artifacts** सेक्शन में `CallRecorder-debug-apk` नाम की zip
   फ़ाइल दिखेगी — उसे डाउनलोड करें।
5. उस zip को खोलने पर `app-debug.apk` मिलेगी। इसे अपने Honor 400 Pro में
   भेजें (Google Drive, email, या USB से), फिर उस पर टैप करके install करें।
   अगर फोन "Unknown sources" की चेतावनी दे, तो Settings → Apps → "Install
   unknown apps" में उस app (जैसे Files या Chrome) को allow करना होगा जिससे
   आप APK खोल रहे हैं।

> यह debug APK है (खुद इस्तेमाल के लिए ठीक है), Play Store पर publish करने
> लायक नहीं। अगर आगे चलकर signed/release APK चाहिए तो बताइए, वह भी इसी
> workflow में जोड़ा जा सकता है।

## Android Studio में build करना (वैकल्पिक तरीका)

अगर GitHub Actions की जगह सीधे कंप्यूटर पर build करना हो:

1. [Android Studio](https://developer.android.com/studio) इंस्टॉल करें।
2. "Open" करके यह `CallRecorder` फ़ोल्डर खोलें।
3. Gradle sync खुद हो जाएगा (इंटरनेट चाहिए)।
4. फोन को USB से जोड़ें (Developer Options → USB Debugging चालू करें), फिर
   Run ▶ बटन दबाएँ। या Build → Generate Signed Bundle/APK से APK बनाकर फोन
   में install करें।

## ज़रूरी Permissions

पहली बार खुलने पर ऐप यह permissions माँगेगा — सभी "Allow" करें:
- Microphone (रिकॉर्डिंग के लिए)
- Phone state (call शुरू/खत्म पहचानने के लिए)
- Notifications (रिकॉर्डिंग के दौरान चल रही notification दिखाने के लिए)

**Honor (MagicOS) पर ज़रूरी अतिरिक्त कदम:**
- Settings → Apps → Call Recorder → Battery → "No restrictions" / "Unrestricted"
  चुनें, वरना फोन कुछ मिनट बाद background में ऐप को बंद कर देगा और recording
  बीच में रुक सकती है।
- Settings → Apps → Call Recorder → Permissions में Microphone को "Allow all
  the time" रखें।

## सीमाएँ (ज़रूर पढ़ें)

- यह VOICE_CALL audio को सीधे नहीं पकड़ता (वह Android 10+ पर third-party
  ऐप्स के लिए बंद है) — इसकी जगह speaker से निकली आवाज़ mic से रिकॉर्ड होती
  है। इसलिए आसपास का शोर भी रिकॉर्ड में आ सकता है, और आवाज़ की गुणवत्ता
  built-in call-recorder जितनी साफ़ नहीं होगी।
- Speaker हमेशा ज़ोर से बजता रहेगा जब तक call चले — अगर आसपास कोई है तो
  दूसरे व्यक्ति की आवाज़ उसे भी सुनाई देगी।
- PIN सिर्फ़ ऐप के अंदर recordings को बचाता है; यह ऐप को home screen/app
  drawer से छुपाता नहीं है।
- WhatsApp/Messenger/Telegram की पहचान `MODE_IN_COMMUNICATION` के आधार पर है
  — यह तीनों ऐप्स पर भरोसेमंद तरीक़े से काम करता है, पर अगर कोई ऐप इस mode
  का इस्तेमाल न करे (बहुत कम होता है), तो वहाँ auto-detect नहीं होगा।
- Monitoring हमेशा चालू रहने से स्थायी notification दिखती रहेगी (ऊपर देखें)
  — इसे बंद करने का एकमात्र तरीका है ऐप खोलकर स्विच बंद करना।
- Honor पर "No restrictions" battery सेटिंग (नीचे देखें) के बिना फोन कुछ घंटों
  बाद background service को खुद बंद कर सकता है, और monitoring रुक जाएगी।

## कानूनी नोट

कई जगह बिना बताए दूसरे व्यक्ति की call record करना गैरकानूनी है। रिकॉर्डिंग
से पहले सामने वाले को सूचित करना सुरक्षित और नैतिक तरीका है।
