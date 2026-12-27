# पलNote: Store page

**Version:** 1.0\
**Status:** Draft, waiting for the owner's approval\
**Date:** 27 December 2026

Texts and answers for the page of पलNote on Google Play. Nothing here has been published.

## 1. Texts

| Field | Limit | English | हिन्दी |
| --- | --- | --- | --- |
| App name | 30 | पलNote: Photo Diary | पलNote: तस्वीरों की डायरी |
| Short description | 80 | A private photo diary that looks like a real book. In English and Hindi. | असली किताब जैसी आपकी निजी डायरी, तस्वीरों के साथ। हिन्दी और अंग्रेज़ी में। |

### Full description, English

पलNote is a diary for your photos and the moments behind them. It opens like a book, and you turn its pages with your finger.

- Put one or two photos on a page and write a few lines.
- Find a memory by its words, date, tag or category. Hindi words are found in any common spelling.
- Ask ChatGPT or Gemini about a photo, for example "What place is this?", and keep the short answer on the page. You see first what is sent.
- Lock the diary with your fingerprint, face or phone lock.
- Back up to your own Google Drive, or save the whole diary in one file, and bring it back on a new phone.

Your diary stays on your phone, encrypted. It works without the internet. There are no advertisements and there is no पलNote account.

The AI apps are not part of पलNote. You need the app you want to ask.

### Full description, हिन्दी

पलNote आपकी तस्वीरों और उनके पीछे के पलों की डायरी है। यह किताब की तरह खुलती है, और पन्ने आप उँगली से पलटते हैं।

- एक पन्ने पर एक या दो तस्वीरें लगाएँ और कुछ पंक्तियाँ लिखें।
- याद को उसके शब्द, तारीख, टैग या श्रेणी से खोजें। हिन्दी शब्द हर आम वर्तनी में मिल जाते हैं।
- किसी तस्वीर के बारे में ChatGPT या Gemini से पूछें, जैसे "यह कौन सी जगह है?", और छोटा उत्तर पन्ने पर रखें। क्या भेजा जाएगा, यह आप पहले देखते हैं।
- डायरी को फ़िंगरप्रिंट, चेहरे या फ़ोन लॉक से बंद रखें।
- अपने Google Drive पर बैकअप लें या पूरी डायरी एक फ़ाइल में सहेजें, और नए फ़ोन पर वापस लाएँ।

आपकी डायरी आपके फ़ोन पर एन्क्रिप्टेड रहती है। यह इंटरनेट के बिना चलती है। इसमें विज्ञापन नहीं हैं और पलNote का कोई खाता नहीं बनाना पड़ता।

एआई ऐप पलNote का हिस्सा नहीं हैं। जिस ऐप से पूछना है, वह फ़ोन में होना चाहिए।

## 2. Pictures

| Picture | Google's rule | State |
| --- | --- | --- |
| App icon | 512 × 512, PNG, at most 1 MB | `Source/Images/Final Logo/App icon 2/PalNote_play_store_icon_512.png` |
| Feature graphic | 1024 × 500, JPEG or PNG without transparency | To be made |
| Phone screenshots | 2 to 8, each side 320 to 3,840 px, 9:16 | To be taken with made-up memories: cover, a page, Contents, Search, Ask AI, dark mode |

## 3. Data safety answers

Google's own words decide. Check them again on the day of publishing.

| Question | Proposed answer | Reason |
| --- | --- | --- |
| Does the app collect data? | No | The app itself sends the developer nothing. Feedback is a mail that the user writes and sends in their own mail app. A backup goes straight to the user's own Google Drive, which Google does not count if the app's maker never gets the data |
| Does the app share data? | No | A photo goes to an AI app only after the user taps Send, and a page to another app only after the user picks that app. Google does not count this as sharing |
| Is data encrypted on the way? | Yes | Google Drive is reached by HTTPS only |
| Can users ask for deletion? | Yes, in the app | Settings, Privacy, Delete all diary data |

Other answers: category Lifestyle, no advertisements, no login needed for review, not made for children.

## 4. What the owner must do

1. Open a Google Play developer account. A personal account opened after 13 November 2023 needs a closed test with at least 12 testers for 14 days without a break.
2. Make the upload key and keep a copy outside the project folder. It must never be put in this project or on GitHub.
3. Put the privacy policy on a public web page. Its texts are `Source/PalNote/app/src/main/res/raw/privacy_policy.txt` and `raw-hi/privacy_policy.txt`.
4. Give the public contact e-mail address. The app and the policy name Rajesh.Vedi@gmail.com.
5. In the Google Cloud project, add the SHA-1 of the key that Google Play signs with, and publish the consent screen.
6. Let a Hindi reader check the Hindi texts.

## 5. Sources

- [Data safety](https://support.google.com/googleplay/android-developer/answer/10787469?hl=en)
- [Pictures of the store page](https://support.google.com/googleplay/android-developer/answer/9866151?hl=en)
- [Test before publishing](https://support.google.com/googleplay/android-developer/answer/14151465?hl=en)
