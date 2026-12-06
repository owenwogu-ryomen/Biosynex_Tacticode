# TactiCode

#### Video Demo: <URL HERE>

#### Description:

TactiCode is an Android app for communicating in International Morse code by touch rather than by sight. A message is encoded into dots and dashes and played as a timed pattern of vibration — a short pulse for a dot, a longer one for a dash — so it can be read with the phone in a pocket, in the dark, or by someone who cannot see the screen. It also works the other way round: a message can be tapped in with one thumb, decoded to text, and spoken aloud. It was built for people who are deafblind, for quiet or dark settings where speech and screens fail, and for anyone who wants a channel only the person holding the phone can receive.

There are two working modes. **Receive** takes typed text (A–Z, 0–9) and transmits it as haptics, with a visual monitor showing each pulse as it fires and a choice of three speeds. **Send** turns the screen into a telegraph key: a brief press gives a dot, a longer hold gives a dash, and the letter commits itself after a pause. A **Learn** tab holds the full reference grid, where tapping a character plays its pattern so it can be memorised by feel.

**Files I wrote**

- `app/src/main/java/com/example/MainActivity.kt` — the entry point; enables edge-to-edge drawing, creates the view model, and hosts the theme and root screen.
- `morse/MorseEngine.kt` — the pure-Kotlin core, with no Android dependencies. It holds the letter and digit tables, encodes and decodes, normalises pretty glyphs (•, —) to ASCII, validates partial input for live feedback, and builds the ITU timing schedule (dot 1 unit, dash 3, inner gap 1, letter gap 3, word gap 7).
- `tactile/TactileController.kt` — all vibration output. It plays the schedule as individual pulses, corrects drift against the system clock, scales amplitude to the motor, checks permissions and power-save state, and exposes transmitting/step/progress as flows. It also fires the keyer's short feedback taps.
- `speech/SpeechController.kt` — a small TextToSpeech wrapper that reports readiness and speaking state and falls back to `Locale.US` when the device lacks the default language.
- `ui/TactiCodeViewModel.kt` — the state logic: one immutable `UiState` in a `StateFlow`, the press-and-hold timing that decides dot versus dash, auto-commit timers, symbol-level undo, raw Morse editing, and the haptics permission flow.
- `ui/TactiCodeScreen.kt` — the scaffold and adaptive navigation (rail on tablets, bottom bar on phones), the Send/Receive switcher, and lifecycle handling that re-checks haptics when the app resumes.
- `ui/components/` — `ComposePanel.kt` (touch pad and live pulse feedback), `TransmitPanel.kt` (text entry, Morse preview, speed), `VisualSignalMonitor.kt` (scrolling pulse bars with the current element lit), `LearnPanel.kt` (reference grid), `HapticsSettingsDialog.kt` (motor, permission, system and battery-saver checks plus a test pattern), and `TactiCodeLogo.kt` (a hand-drawn waveform mark).
- `ui/theme/` — `Color.kt`, `Theme.kt` and `Type.kt`: light and dark schemes with a System/Light/Dark switch, and Inter and JetBrains Mono bundled as fonts.
- `app/src/test/java/com/example/MorseEngineTest.kt` — eight unit tests covering encoding, decoding, invalid input and prefix validation.

**Design choices**

The longest argument with myself was how to drive the motor. Sending the whole pattern as one waveform looks tidier, but on several phones the haptics driver smeared the gaps and the rhythm became unreadable; on others a muted ringer silenced the pattern entirely. I settled on firing each dot, dash and gap as its own pulse flagged as an alarm, which survives those settings, and I correct cumulative drift by measuring against the system clock rather than trusting the delay calls. The cost is many more API calls, but the timing is what the user is actually reading.

For the keyer I considered two buttons, one for dots and one for dashes, and rejected them: they are quicker to learn but they break how a real Morse key feels and pull the eye back to the screen. One pad with a 220 ms threshold keeps the hand still, and a distinct confirmation pulse fires the instant the hold becomes a dash, so the decision can be felt rather than seen.

Auto-commit versus an explicit "next letter" button was the next question. A button is unambiguous but adds a gesture per character; the timer keeps the hand in one place at the cost of a pause, so I kept the timer and made undo delete a single symbol, which makes a mistimed dash cheap to correct. Finally, unknown Morse decodes to a visible `?` and stays in the invalid list instead of vanishing — a wrong pattern should look wrong.

The project builds with Gradle and Kotlin; every push to `main` is unit-tested, assembled, signature-verified, and published as a debug APK to the `latest-apk` release, signed with a committed key so new builds install over old ones.
