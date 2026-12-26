---
name: palnote-privacy-and-ai
description: Use for पलNote AI assistant handoff, capturing AI answers, sharing in or out, app lock, encryption, permissions or logging.
---

# Privacy, app lock and AI handoff

## AI handoff steps

1. The user picks an image and writes a question.
2. Show exactly what will leave the phone, and the receiver if it is known. Ask for permission. Allow cancel.
3. Make a copy, apply its rotation, then remove GPS and all other embedded metadata. Never share the original.
4. Offer to copy the question, because the assistant may receive only the image.
5. Share through a documented Android mechanism with a temporary read-only link.
6. Accept the answer by share or paste. Match it to the pending question.
7. Save only what the user accepts, marked as AI content, with its question, image, provider label and time.

## Never

- Read another app's screen, storage, session or subscription.
- Claim that an answer returns automatically unless a documented mechanism is in use.
- Overwrite a user's note with AI text, or present AI text as fact.
- Add an API key or a पलNote server.

## App lock

- Use BiometricPrompt with device passcode fallback. Never store biometrics, PINs or patterns.
- Lock immediately by default, or after 1 or 5 minutes, and always after the app process restarts.
- Require authentication to turn the lock off.
- With the lock on, hide content in recent apps and in notifications. A share into the app shows only the capture screen.

## Owner's details

- Name, date of birth, gender and profile photo are all optional (FR-167 to FR-169).
- The locked cover may show the name only. Never show the other details there or in recent apps.
- Never send any of them to an AI app or write them to logs.
- Include them in backup, export and Delete all diary data.

## Storage and permissions

- Encrypt the database and originals with data keys protected by Android Keystore.
- Use the system photo picker. Do not request READ_MEDIA_IMAGES.
- Ask for a permission only when its feature is used.
- Never log notes, prompts, answers, image content or tokens.
