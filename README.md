<div align="center">

<img src="Source/Images/Readme/icon.png" width="150" alt="The पलNote app icon: a gold loop with three photos on a plum diary cover">

# पलNote

**You took a screenshot to use later. Now it is lost among 5,000 photos.**<br>
**पलNote keeps it in a diary you can search, in Hindi or English.**

<p><a href="https://github.com/rajeshvedi/-Note/releases/latest/download/PalNote.apk"><img src="Source/Images/Readme/download.svg" width="300" alt="Download the app for Android 8.0 or newer"></a></p>

Free · No ads · No account · Works without internet

<img src="Source/Images/Readme/cover.png" width="30%" alt="The closed diary: a plum leather cover with the gold पलNote logo and a strap that says Open diary">
<img src="Source/Images/Readme/page.png" width="30%" alt="A diary page with two photos held by paper corners and a few handwritten lines about a boat ride">
<img src="Source/Images/Readme/turn.png" width="30%" alt="A page of the diary being turned with a finger">

</div>

## Why I made it

We all take screenshots: a recipe, a ticket, an address, a good idea. "I will need this later."

Then later comes. You scroll and scroll through thousands of photos, and you cannot search for it, because a photo has no words. And if the phone breaks one day, everything is gone.

So I made पलNote. Put the screenshot on a diary page, write a few words beside it, and find it again by those words. It works just as well for the photos you love.

## Find it in seconds

<div align="center">
<img src="Source/Images/Readme/search.png" width="30%" alt="Searching for the word pickle finds the page Nani's mango pickle">
<img src="Source/Images/Readme/recipe.png" width="30%" alt="The page that was found, with a screenshot of the recipe and a photo of the pickle jar">
<img src="Source/Images/Readme/contents.png" width="30%" alt="The contents page of the diary, with a small photo, title and page number for each memory">
</div>

Type "pickle", and there is Nani's recipe. Hindi words are found even if you spell them a little differently.

## What you can do

- **Save it.** Put one or two photos or screenshots on a page and write what you want to remember.
- **Find it.** Search by word, date, tag or category.
- **Keep it safe.** Save the whole diary in one file, and bring it back on a new phone.
- **Enjoy it.** It looks like a real diary. You turn the pages with your finger.
- **Ask about it.** Send a photo to ChatGPT or Gemini, ask "What place is this?", and keep the answer on the page.
- **Lock it.** Your diary opens with your fingerprint, face or phone lock.

## अपनी भाषा में

<img align="right" src="Source/Images/Readme/hindi-dark.png" width="30%" alt="A diary page about Diwali in Hindi and dark mode">

**स्क्रीनशॉट लिया था, "बाद में काम आएगा"। अब हज़ारों तस्वीरों में मिल नहीं रहा?**

पलNote में स्क्रीनशॉट या तस्वीर को डायरी के पन्ने पर लगाइए और साथ में दो शब्द लिख दीजिए। बाद में उन्हीं शब्दों से खोजिए, हिन्दी में या अंग्रेज़ी में।

पूरी डायरी एक फ़ाइल में सहेज लीजिए, ताकि फ़ोन ख़राब हो जाए तो भी यादें आपके पास रहें।

पूरा ऐप हिन्दी में चलता है। रात के लिए डार्क मोड भी है।

<br clear="right">

## Your diary is only yours

Your pages and photos stay on your phone, encrypted. Nothing goes to me. A photo leaves the phone only when you send, share or back it up yourself.

## Get the app

You need a phone with Android 8.0 or newer.

1. On your phone, tap **[Download the app](https://github.com/rajeshvedi/-Note/releases/latest/download/PalNote.apk)**.
2. Open the downloaded file. Android asks if you allow apps from this source. Allow it, and go back.
3. Tap **Install**, then open पलNote and write your first page.

## Good to know

This is an early version (1.5), so please keep your original photos too.

- Search finds the words **you write**. It cannot yet read the words inside a screenshot. That is planned.
- The diary file you save is not encrypted. Keep it in a safe place.
- Google Drive backup is built, but it has not been tried with a real account yet.
- पलNote is not on Google Play yet.

Do you have an idea, or did something go wrong? In the app, open **Settings → Feedback or a problem**.

<details>
<summary><b>For developers</b></summary>

<br>

The app is written in Kotlin with Jetpack Compose. The diary is kept in an encrypted SQLite database (Room and SQLCipher). There is no server.

The code is in [this branch](https://github.com/rajeshvedi/-note/tree/claude/round-1-owner-observations/Source/PalNote) and will move to the main branch soon. You need JDK 21 and the Android SDK. Then:

```bash
cd Source/PalNote
./gradlew assembleDebug
```

The app is then in `app/build/outputs/apk/debug/app-debug.apk`.

| Folder | What is in it |
| --- | --- |
| [`Source/PalNote`](https://github.com/rajeshvedi/-note/tree/claude/round-1-owner-observations/Source/PalNote) | The app |
| [`Source/poc`](https://github.com/rajeshvedi/-note/tree/claude/round-1-owner-observations/Source/poc) | Small test app from the start of the project |
| [`Requirements`](Requirements) | What the app does and how it looks |
| [`Plans`](Plans) | Plans and pictures of each step |

The pictures on this page show made-up memories with drawn photos. The fonts Kalam, Mukta and Tiro Devanagari Hindi are used under the [SIL Open Font License](https://github.com/rajeshvedi/-note/tree/claude/round-1-owner-observations/Source/PalNote/licenses).

</details>

<div align="center">
<br>
<b>पल</b> means <i>moment</i> in Hindi. Every moment has a story.
</div>
