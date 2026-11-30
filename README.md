# Agle (আগলে)

## ⬇️ [Download the app (agle.apk)](https://github.com/ArmanAhmedMiraj/agle/releases/latest/download/agle.apk)

Tap the link on an Android phone (Android 8.0 or newer) and install. If Android asks, allow "Install unknown apps" for your browser. All analysis stays on the phone; the app has no internet permission.

**A private, Bangla-first Android app that helps women notice online abuse, keep proof, and find help.**
Her guide is **Ananna (অনন্যা)**, an AI character (not a human counsellor).

| | |
|---|---|
| **Team** | **NeuroNex** (5 members, Daffodil International University) |
| **Members** | 1. Arman Ahmed Miraj (team lead)<br>2. Rawnak Alam<br>3. Shinthiya Islam Ayshi<br>4. MD Abid Hasan Khan<br>5. Afia Fahmida |
| **Event** | AI & TGBV Hackathon 2026, organised by Share-Net Bangladesh |
| **Challenge theme** | **3. Empowerment and Response**: tools that help young people recognise, prevent and respond to technology-facilitated gender-based violence (TGBV) |
| **Team lead** | Arman Ahmed Miraj, CSE, Daffodil International University (GitHub: [ArmanAhmedMiraj](https://github.com/ArmanAhmedMiraj)) |
| **Platform** | Android 8.0+ (APK built by GitHub Actions) |
| **Licence** | AGPL-3.0 |

---

## 1. The problem

In a study of 521 women, 45.5% had experienced technology-facilitated gender-based violence, only 4.6% had reported it to the police, and 81.8% saw little or no progress. Among women who reported to platforms, 56% saw no action.

Women are left alone with threats, blackmail and unwanted pictures. Three things are missing:

1. **Recognise.** A private tool in Bangla that explains whether a message is dangerous.
2. **Prove.** Easy, timestamped proof that is kept safe, so a report is believed.
3. **Respond.** The right helpline or service at the right moment, without having to search for it while scared.

Most existing tools need an account, upload chats to a server, or are in English. Many women will not use something that could expose them to the abuser or to family.

## 2. Our solution

Agle watches **only what she allows**, understands it **on her own phone**, and helps her **recognise → prove → respond**.
**Nothing is ever reported automatically. She decides every action.**

![How Agle works](docs/architecture.png)

## 3. How it helps, step by step

1. **She sets it up in two minutes.** Ananna introduces herself, explains every permission, and lets her pick which apps to watch and set a secret PIN. Under-18 users get child-safety rules.
2. **A message arrives.** Agle reads the notification (Notification Guard) or the open chat (Chat Guard), if she switched them on.
3. **The AI judges it.** The text model scores abuse, sexual harassment and threat. The Context Engine reads her earlier messages: if she asked for or welcomed the message, Agle stays silent; if she refused it, the level goes up.
4. **She is alerted at once, privately.** A card slides in over the chat with the level, the reason and the case ID, plus buttons to collect proof or get help. The lock screen shows only a generic warning, never the message.
5. **A case is created automatically.** Each alert gets a case ID (`AGL-2026-0001`). Cases from the same person on the same app link into a Master Case (`AGL-M-001`), which shows a pattern of repeated abuse.
6. **She collects proof.** One tap for a screenshot or screen recording of the chat, with the case ID and time written on the image.
7. **She gets help.** Ananna walks her through six steps: safety, proof, helplines, stopping image spread, block and report, follow-up. Every number and link is one tap.
8. **She can leave instantly.** The "বের হোন" (Exit) button is on every screen. It closes the app and removes it from recent apps.

## 4. App screens

> These are **UI previews** rendered from the app's real screen layout, colours, text and artwork, using example data. Replace them with phone screenshots in `docs/screenshots/` after installing the APK.

| Welcome (Ananna) | Permissions | Choose apps |
|:--:|:--:|:--:|
| <img src="docs/screenshots/01-welcome.png" width="230"> | <img src="docs/screenshots/02-permissions.png" width="230"> | <img src="docs/screenshots/03-choose-apps.png" width="230"> |
| Ananna introduces herself as an AI guide. | Every feature is opt-in and can be switched off. | She picks which of 17 apps are watched. |

| Home | Check a message | Alerts and Guard |
|:--:|:--:|:--:|
| <img src="docs/screenshots/04-home.png" width="230"> | <img src="docs/screenshots/05-check-message.png" width="230"> | <img src="docs/screenshots/06-alerts-guard.png" width="230"> |
| Guard status, cases, master cases, help. | Paste a message and her earlier reply; get a level and reason. | Switch on guards; see alerts with case IDs. |

| Cases and Master Case | Proof capture | Image Shield |
|:--:|:--:|:--:|
| <img src="docs/screenshots/07-cases-master-case.png" width="230"> | <img src="docs/screenshots/08-proof-capture.png" width="230"> | <img src="docs/screenshots/09-image-shield.png" width="230"> |
| Linked incidents, stored encrypted. | Timestamped screenshots and recordings. | Blurred preview; asks "Did you ask for this picture?" |

| Step-by-step help | Instant alert popup |
|:--:|:--:|
| <img src="docs/screenshots/10-step-by-step-help.png" width="230"> | <img src="docs/screenshots/11-popup-alert.png" width="230"> |
| Six calm steps with one-tap calls and links. | Slides in over the chat the moment a risky message arrives. |

### UI and UX choices

- **Bangla first**, simple words, large buttons, one idea per screen.
- **Calm colours** (aubergine, violet, rose on soft ivory) so the app feels safe, not clinical.
- **Ananna** (character art by our designer) gives short, kind explanations instead of warnings and jargon.
- **Quick exit** on every screen, for when someone walks in.
- **No surprises:** every permission is explained first, and everything can be stopped at any time.

## 5. Features

| Feature | What it does |
|---|---|
| **Notification Guard** | With permission, checks incoming notifications from the apps she chooses: WhatsApp, Messenger, Facebook, Instagram, Telegram, imo, Viber, Signal, Snapchat, TikTok, X, LINE, WeChat, SMS, Discord, Skype, Gmail. Pictures shown in notifications are checked too. |
| **Chat Guard** | Optional accessibility service that reads the open chat. It sees her earlier messages, so the Context Engine can tell a message she asked for from one she refused. |
| **Instant alert popup** | When something risky arrives while she is chatting, a card slides in from the side over the chat (and a top notification for Notification Guard). It shows the level, the reason and her case ID, never the message text, with buttons **প্রমাণ নিন** (collect proof), **সাহায্য** (help) and **বন্ধ** (close). The case is already saved. |
| **Context Engine** | Silent if she asked for or welcomed the message. Otherwise Medium, High or Critical. Threats and blackmail are never treated as consent. The latest refusal wins. |
| **Image Shield** | Share a picture to Agle (or pick one from the gallery). It is checked on the phone and shown blurred, and Agle asks "Did you ask for this picture?" before saving anything. The picture itself is never saved. |
| **Cases and Master Case** | Every alert becomes a case. Cases from the same person on the same app link into a Master Case. Stored encrypted on the phone. |
| **Proof capture** | Timestamped screenshots and screen recordings, tied to a case ID. Android asks for permission every session and a notification stays visible while it runs. |
| **Step-by-step help** | Safety, proof, help, image removal, block and report, follow-up, with one-tap links: 999, 109, Police Cyber Support for Women (01320000888, cybersupport.women@police.gov.bd, facebook.com/PCSW.PHQ), StopNCII.org (18+), Take It Down (under 18). |
| **Quick exit** | The "বের হোন" button on every screen. |

### How severity is decided (Context Engine)

| Situation | Result |
|---|---|
| Threat **and** blackmail (or very high threat score) | **Critical** |
| Threat | **High** |
| Sexual or abusive message **after she refused** | **High** |
| Sexual message she **asked for** | No alert |
| Sexual message, no context | Medium |
| Abusive message, no context | Medium |
| Nothing found | No alert |

## 6. AI models

**Text model `agle_text_v1`** (trained by us, runs on the phone, about 0.8 MB)
- Features: normalised text, character 2/3/4-grams hashed into 65,536 buckets. One logistic regression each for abuse, sexual harassment and threat.
- Trained on the public Mendeley dataset *Bangla Multilabel Cyberbully, Sexual Harassment, Threat and Spam Detection* (CC BY 4.0) plus about 300 invented Banglish examples.
- Test results on Bangla text (1,021 messages): **abuse F1 0.876, threat F1 0.802, sexual F1 0.671** (the weakest label).
- Banglish was tested only on a small, templated set, so Banglish accuracy is not established. Training script and report are in `model/`.

**Image model** (not trained by us)
- NudeNet 320n detector, run on the phone with ONNX Runtime. It finds exposed body parts (score of 0.60 or more is High, 0.45 or more is Medium). It cannot know whether consent exists, so Agle always asks her.
- We did not collect, store or train on any nude images.
- Sanity check only: on 8 neutral sample photos the highest score was 0.34, below the alert threshold. This is **not** an accuracy evaluation. False alarms and misses are possible.

## 7. Privacy and safety design

- All analysis happens on the phone. There is **no server and no internet permission** in the app.
- Cases are encrypted with **AES-256-GCM**. The key is held in the **Android Keystore**. Cloud backup is switched off.
- Every monitoring feature is **opt-in**, limited to the apps she picks, and can be stopped at any time.
- Alert notifications never show the message text on the lock screen.
- Screen capture needs Android's own permission every session.
- Ananna is clearly an AI guide. Estimates can be wrong, so Agle explains its reasoning and leaves the decision to her.

## 8. Code structure

```
agle/
├── app/src/main/
│   ├── java/com/agle/app/
│   │   ├── MainActivity.kt          screens and navigation, share-to-Agle intent
│   │   ├── ai/
│   │   │   ├── AgleTextModel.kt     on-device text model (hashed n-grams + logistic regression)
│   │   │   ├── ContextEngine.kt     severity rules using her earlier messages
│   │   │   └── ImageShield.kt       NudeNet via ONNX Runtime, blurred preview
│   │   ├── guard/
│   │   │   ├── AgleListener.kt      Notification Guard
│   │   │   ├── ChatGuardService.kt  Chat Guard (accessibility)
│   │   │   ├── Platforms.kt         the 17 apps and her choices
│   │   │   └── AlertStore.kt        alert list; every alert creates a case
│   │   ├── data/
│   │   │   ├── CaseVault.kt         AES-GCM encryption with Android Keystore
│   │   │   └── CaseStore.kt         case IDs, Master Cases
│   │   ├── proof/                   screenshot and screen-recording service
│   │   └── ui/                      Compose screens (home, check, alerts, cases, proof, image, help)
│   ├── assets/
│   │   ├── agle_text_v1.bin/.json   trained text model
│   │   └── nudenet_320n.onnx        image model
│   └── res/                         artwork (Ananna, logo, Guard badge), accessibility config
├── model/                           training script and evaluation report
├── docs/                            architecture diagram and screenshots
└── .github/workflows/build-apk.yml  builds the APK on every push
```

**Tech:** Kotlin, Jetpack Compose, NotificationListenerService, AccessibilityService, MediaProjection, Android Keystore, ONNX Runtime Mobile, GitHub Actions.

## 9. Honest limits

- Android only. iPhone does not allow reading other apps' messages.
- Notification Guard sees only what a notification shows. Some apps hide text, and silent message requests may not notify. Chat Guard covers more but guesses which messages are hers from bubble position, so it is best-effort.
- Screen recording stops if the screen locks. A screenshot cannot be taken while recording.
- Proof files are kept in the app's private folder but are not yet encrypted. Case text is encrypted.
- Sideloaded apps may need "Allow restricted settings" before Notification Guard or Chat Guard can be switched on (App info, three-dot menu).
- Current builds use a fixed test signing key. A private release key is needed before any public release.
- The text model is strongest on Bangla; Banglish and the image model need more evaluation.

## 10. Status

Where Team NeuroNex is at for the hackathon: **the Android app is built and ready.** All features above are implemented, the project compiles with the Android toolchain, and the APK is built by GitHub Actions.

**Testing is under way.** The app is being tested by a small, limited group of girls from our university, on their own phones. We are collecting their feedback on the wording, the alerts and the help steps, and we will improve Agle from it. This is early testing with a small group, not a formal study, so we do not claim measured results yet.

## 11. Install and build

1. On an Android phone (8.0 or newer), open the **[direct download link](https://github.com/ArmanAhmedMiraj/agle/releases/latest/download/agle.apk)** at the top of this page and install `agle.apk`. If Android asks, allow "Install unknown apps" for your browser.
2. Open Agle, follow Ananna's steps, then switch on Notification Guard (and Chat Guard if wanted) from the **সতর্কতা** screen.

To build locally: open the project in Android Studio, or run `gradle assembleDebug` with JDK 17 and the Android SDK.

## 12. Next steps

- Evaluate the image model and a larger Banglish test set.
- Encrypt proof files; add a private release signing key.
- Work with Share-Net Bangladesh and support organisations to check the help steps and wording.
- Add a companion web page for awareness and referral information.

## 13. Team and licence

**Team NeuroNex** (Daffodil International University)

| # | Member | Role |
|---|---|---|
| 1 | Arman Ahmed Miraj | Team lead ([GitHub](https://github.com/ArmanAhmedMiraj)) |
| 2 | Rawnak Alam | Team member |
| 3 | Shinthiya Islam Ayshi | Team member |
| 4 | MD Abid Hasan Khan | Team member |
| 5 | Afia Fahmida | Team member |

Character art, logo and Guard badge by our designer.

Licensed under AGPL-3.0, because Agle includes the AGPL-licensed NudeNet model. See `LICENSE` and `THIRD_PARTY_NOTICES.md`.
