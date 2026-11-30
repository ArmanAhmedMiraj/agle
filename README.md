# Agle (আগলে)

**A private, Bangla-first Android app that helps women notice online abuse, keep proof, and find help.**
Guide: **Ananna (অনন্যা)**, an AI guide character. Not a human counsellor.

Built for the AI & TGBV Hackathon 2026 (Share-Net Bangladesh), theme: Networking and Safety.

## The problem

In a study of 521 women, 45.5% had experienced technology-facilitated gender-based violence, only 4.6% had reported it to the police, and 81.8% saw little or no progress. Among women who reported to platforms, 56% saw no action. Women are left alone with threats, blackmail and unwanted images, with no private Bangla tool to understand the risk, keep proof and find the right helpline.

## What Agle does

| Feature | What it does |
|---|---|
| **Notification Guard** | With permission, checks incoming notifications from the apps she chooses (WhatsApp, Messenger, Facebook, Instagram, Telegram, imo, Viber, Signal, Snapchat, TikTok, X, LINE, WeChat, SMS, Discord, Skype, Gmail). Pictures shown in notifications are checked too. |
| **Chat Guard** | Optional accessibility service that reads the open chat in messaging apps. It sees her earlier messages, so the context engine can tell a message she asked for from one she refused. |
| **Context Engine** | Silent if she asked for or welcomed the message. Otherwise Medium, High or Critical. Threats and blackmail are never treated as consent. The latest refusal wins. |
| **Image Shield** | Share a picture from any chat to Agle (or pick one from the gallery). It is checked on the phone, shown blurred, and Agle asks "Did you ask for this picture?" before saving anything. The picture itself is never saved. |
| **Cases and Master Case** | Every alert becomes a case (`AGL-2026-0001`). Cases from the same person on the same app link into a Master Case (`AGL-M-001`). Stored encrypted on the phone. |
| **Proof capture** | Timestamped screenshots and screen recordings. Android asks for permission every session and a notification stays visible while it runs. |
| **Step-by-step help** | Safety, proof, help, image removal, block and report, follow-up, with one-tap links: 999, 109, Police Cyber Support for Women (01320000888, cybersupport.women@police.gov.bd, facebook.com/PCSW.PHQ), StopNCII.org (18+), Take It Down (under 18). |
| **Quick exit** | The "বের হোন" button on every screen closes the app and removes it from recent apps. |

**Nothing is ever reported automatically. She decides every action.**

## AI models

**Text model `agle_text_v1`** (trained by us, runs on the phone, about 0.8 MB)
- Hashed character 2 to 4-gram features with one logistic regression per label: abuse, sexual, threat.
- Trained on the public Mendeley dataset *Bangla Multilabel Cyberbully, Sexual Harassment, Threat and Spam Detection* (CC BY 4.0) plus about 300 invented Banglish examples.
- Test results on Bangla text (1,021 messages): abuse F1 0.876, threat F1 0.802, sexual F1 0.671 (weakest label).
- Banglish was evaluated only on a small, templated set, so Banglish accuracy is not established. See `model/` for the training script and report.

**Image model** (not trained by us)
- NudeNet 320n detector, run on the phone with ONNX Runtime. It finds exposed body parts. It cannot know whether consent exists, so Agle always asks her.
- We did not collect, store or train on any nude images.
- Sanity check only: on 8 neutral sample photos the highest score was 0.34 (a coffee cup), below the 0.45 alert threshold. This is not an accuracy evaluation. Both false alarms and misses are possible.

## Privacy and safety design

- All analysis happens on the phone. There is no server and no internet permission in the app.
- Cases are encrypted with AES-256-GCM. The key is held in the Android Keystore. Cloud backup is switched off.
- Every monitoring feature is opt-in, limited to the apps she picks, and can be stopped at any time.
- Alert notifications never show the message text on the lock screen.
- Screen capture needs Android's own permission every session.
- Ananna is clearly an AI guide. Estimates can be wrong, so Agle explains its reasoning and leaves the decision to her.

## Honest limits

- Android only. iPhone does not allow reading other apps' messages.
- Notification Guard sees only what a notification shows. Some apps hide text, and silent message requests may not notify. Chat Guard covers more but guesses message sides from bubble position, so it is best-effort.
- Screen recording stops if the screen locks. A screenshot cannot be taken while recording.
- Proof files are kept in the app's private folder but are not yet encrypted. Case text is encrypted.
- Sideloaded apps may need "Allow restricted settings" before Notification Guard or Chat Guard can be switched on (App info, three-dot menu).
- Current builds use a fixed test signing key. A private release key is needed before any public release.

## Install and build

1. On GitHub open **Actions**, pick the latest green run, and download **agle-apk** from Artifacts.
2. Unzip it and install `app-debug.apk` on an Android phone (Android 8.0 or newer).
3. Open Agle, follow Ananna's steps, then switch on Notification Guard (and Chat Guard if wanted) from the **সতর্কতা** screen.

To build locally: open the project in Android Studio, or run `gradle assembleDebug` with JDK 17 and the Android SDK.

## Tech

Kotlin, Jetpack Compose, NotificationListenerService, AccessibilityService, MediaProjection, Android Keystore, ONNX Runtime Mobile, GitHub Actions.

## License

AGPL-3.0, because Agle includes the AGPL-licensed NudeNet model. See `LICENSE` and `THIRD_PARTY_NOTICES.md`.
