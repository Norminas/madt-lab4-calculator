# Calculator

An Android calculator written in Java for MADT Lab 4 (Viber). Review past calculations, reuse results and store multiple numbers in memory.

<p align="center">
  <img src="docs/screenshots/standard.png" width="270" alt="Standard keypad with 12 + 8 = 20 on the display">
  <img src="docs/screenshots/history.png" width="270" alt="History showing 12 + 8 = 20 above the reciprocal of 8, which is 0.125">
</p>

## Run in Android Studio

1. Choose **Open** and select the folder containing `settings.gradle.kts`.
2. Install **Android SDK Platform 37** in **SDK Manager**. For **Gradle JDK**, select Android Studio’s bundled **JDK 25**, the version used to check this project.
3. Wait for sync to finish. The included Gradle wrapper downloads Gradle automatically.
4. Select **app** and a device or emulator running **Android 7.0 (API 24) or later**. Click **Run**.

## Recreate the screenshots

Both screenshots come from an API 35 emulator.

1. Tap `8`, then `1/x`. The reciprocal appears immediately as **0.125**.
2. Tap `C`, then enter `12 + 8 =`. The display shows **20**.
3. Tap the **clock** at the top right to see both results, newest first. Tap **0.125**, then enter `× 8 =` to get **1**.

The app follows the device language. English uses a decimal point (`0.125`) and Lithuanian uses a comma (`0,125`).

## Keypad

| Keys | What they do |
| --- | --- |
| `0`–`9`, `.` or `,`, `±` | Enter a number, add a decimal separator or change the sign. |
| `+`, `−`, `×`, `÷`, `=` | Add, subtract, multiply or divide. Tap `=` for the result. |
| `x²`, `²√x`, `1/x` | Square the current number, take its square root or divide 1 by it. |
| `⌫` | Delete the last character while typing. |
| `CE` | Clear the current number and keep the pending operation. |
| `C` | Reset the calculation without clearing history or memory. |

Multiplication and division come before addition and subtraction. In `2 + 3 × 4 = 14`, the calculator multiplies 3 by 4 first. Operations of equal priority run left to right.

### Percentages

| Tap `%` | How it works | Examples |
| --- | --- | --- |
| On its own | Divide by 100. | `10 %` gives **0.1** |
| After `+` or `−` | Take a percentage of the subtotal. Here, 10% of 200 is **20**. | `200 + 10 % = 220` or `200 − 10 % = 180` |
| After `×` or `÷` | Use the percentage as a decimal. Here, 10% is **0.1**. | `200 × 10 % = 20` or `200 ÷ 10 % = 2000` |

## History and memory

- **History** lists completed calculations. Tapping a result replaces the current calculation.
- **Memory** can supply a number mid-calculation. Tap `MS` to store a value, `MR` to recall the latest one or `M⌄` to choose from the list.
- `M+` and `M−` add to or subtract from the latest stored value, starting from zero if memory is empty. Try `12 MS 7 M+ 4 M− MR` to get **15**.
- The **trash** icon clears the open list. `MC` clears all memory.

Tap the arrow beside **Standard** to enlarge the display. Press **Back** to restore the keypad or close a list.

The calculation, history and memory survive rotation. They last **only for this session** and disappear when the app process ends.

## Limits and errors

Enter up to **16 digits** and one decimal separator per number. The calculator rounds results to **16 significant digits** for display and keeps extra precision for later steps. Very large or small numbers use scientific notation, such as `1E-9` for `0.000000001`.

You’ll see an error if you divide by zero, take the square root of a negative number or exceed the supported number range. Tap **C** or type a new number to start over. Errors stay out of history.

## Tests and lint

Open PowerShell in the project root with `JAVA_HOME` pointing to the Gradle JDK. Run JUnit tests and Android lint locally without a device.

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
```

For Espresso UI tests, start **one emulator** and disconnect other Android devices first.

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest
```

On macOS or Linux, replace `.\gradlew.bat` with `./gradlew`.
