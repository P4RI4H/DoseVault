# DoseVault 💊

**DoseVault v1.20.0** is a secure, 100% free, open-source Android application for medication organization, dose tracking, and personal health management.

Designed with privacy in mind, DoseVault is **100% ad-free**, contains no tracking, and stores your health data locally on your device. No accounts, no subscriptions, and no external servers handling your medical data.

**Coming Soon to F-Droid!** DoseVault is planned for distribution through the F-Droid repository in the near future, providing another convenient way to discover and install the application.

## 📱 Screenshots

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.jpg" width="24%" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.jpg" width="24%" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.jpg" width="24%" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.jpg" width="24%" />
</p>

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5.jpg" width="24%" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/6.jpg" width="24%" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/7.jpg" width="24%" />
</p>

## ✨ Features

### 💊 Medication Management
- **Daily Dose Tracking:** Manage your daily medication schedule and record doses as `Taken`, `Missed`, or `Skipped`.
- **Custom Logging:** Add notes and record actual dosages for individual entries.
- **Flexible Scheduling:** Supports daily, weekly (specific days), interval-based, and PRN (as-needed) medications.
- **Inventory Management:** View and update medication stock levels.
- **Upcoming Cycles:** Medications awaiting their next cycle are organized into a dedicated section on the main screen, keeping your daily schedule organized.
- **Cycle Status Information:** View completed-cycle status and suggested start dates directly beneath applicable medications.

### 🔄 Advanced Cycle & Peptide Tracking
- Track cycle start dates, durations, and completion status.
- Configure cycle durations in days or weeks.
- **Weeks On / Weeks Off Scheduling:** Configure specific active and off-cycle durations for medications.
- **Smart Suggested Start Dates:** Automatically calculate suggested dates for the next cycle using the last actual dose date and configured off-cycle duration, accounting for additional days taken.
- **Calendar Cycle Visualization:** View active cycles directly on the calendar with distinct `START` and `END` markers.
- **Overlapping Cycle Visualization:** When multiple medication or peptide cycles overlap, calendar cells display split-color backgrounds representing the individual cycles.
- **Cycle Filters:** Toggle individual medication and peptide cycle overlays on or off from the calendar.
- **Cycle Status Alerts:** Receive visual indicators for important milestones, such as the final day of a cycle.
- **Completed Cycle Indicators:** View cycle completion status and suggested next start dates from the Meds tab.

### 📊 Biometric Vitals & Trend Analysis
- Record personal health metrics, including:
  - Weight
  - Blood pressure
  - Blood glucose
  - Heart rate
  - Other supported biometric measurements
- Visualize progress with interactive line graphs.
- Analyze trends across **7, 30, 90, 180, or 365-day** periods.
- **Calendar Indicators:** A heart indicator (❤️) marks calendar days containing recorded biometric entries.
- Track changes in personal health measurements over time using visual trend analysis.

### 🧮 Peptide Calculator
- Calculate peptide reconstitution and dosing measurements using the built-in calculator.
- Access mathematical tools designed to simplify common peptide calculations.

*Calculator availability can be controlled through Settings.*

### 💾 Backup, Restore & Reports
- Export and import complete JSON backups.
- Selectively include or exclude historical logs and biometric data during backup operations.
- Export biometric data separately.
- Generate readable HTML reports of medication logs.
- Copy backups directly to the clipboard.

### 🎨 Custom Themes Vault
- Choose from built-in themes.
- Create personalized color schemes with the integrated theme builder.
- Import and export custom themes using JSON files.

### ⚙️ Customization & Preferences
- Toggle the Calculator tab on or off.
- Switch between 12-hour and 24-hour time formats.
- Customize the application's appearance with your preferred theme.
- Configure medication-specific scheduling and cycle preferences.

---

## 📱 How to Use DoseVault

### 1. Managing Medications: Meds Tab

1. Open the **Meds** tab in the bottom navigation bar to view your registered medications and PRN items.
2. Tap **Add Medication** to register a new medication.
3. Configure its dosage, unit, schedule type, and any optional cycle-tracking parameters.
4. Select an existing medication to view its details, edit its dosage, or update its inventory.
5. Review completed-cycle information and suggested next start dates beneath applicable medications.

### 2. Tracking Daily Doses: Today Tab

1. Open the **Today** tab to view all doses scheduled for the current day.
2. Mark each dose as **Taken**, **Missed**, or **Skipped**.
3. Add notes or record the actual dosage when needed.
4. Monitor active cycle status alerts, including milestones such as the final day of a cycle.
5. Review medications awaiting their next cycle in the dedicated **Upcoming Cycles** section.

Dose logs update in real time as you record your entries.

### 3. Calendar & Cycle Visualization: Calendar Tab

The Calendar tab provides a color-coded overview of your historical medication logs, active cycles, and biometric entries.

- **Log Heatmap:** View historical adherence activity through calendar color coding.
- **Cycle Highlighting:** Identify days within active medication or peptide cycles using colored borders and background tints.
- **Start & End Markers:** Quickly identify the beginning and end of each cycle with `START` and `END` indicators.
- **Overlapping Cycles:** Easily distinguish multiple active cycles occurring on the same day through split-color calendar cells.
- **Cycle Visibility:** Use **Toggle Cycle Views** to show or hide individual medication and peptide cycles.
- **Biometric Indicators:** Heart icons (❤️) identify calendar days containing recorded biometric data.
- **Biometric Trends:** Select **View Biometric Data (Line Graphs & Trends)** to access your recorded vitals and interactive charts.

### 4. Mathematical Tools: Calculator Tab

When enabled in Settings, the Calculator tab provides tools for peptide reconstitution and dosing calculations.

### 5. Settings, Backups & Support: Settings Tab

The Settings tab provides access to application preferences, data management, themes, and creator support.

**Application Preferences**
- Enable or disable the Calculator tab.
- Switch between 12-hour and 24-hour time formats.

**Data Management**
- Export complete JSON backups.
- Import previously saved backups.
- Copy backup data to the clipboard.
- Generate readable HTML medication log reports.
- Choose whether historical logs and biometric data are included in backups.
- Export biometric data separately.

**Themes Vault**
- Select built-in themes.
- Create custom color schemes.
- Import and export themes using JSON files.

**Safety & Agreements**
- Review the application's safety notices and usage agreement.
- Timed agreement confirmation is required, with a longer waiting period during first-time acceptance and a shorter period on subsequent launches.

**About & Creator Support**

DoseVault is and will always be free, open-source, and ad-free.

If you find the application useful and would like to support its creator, **p4ri4h**, you can donate directly through Cash App:

[💚 Support the Creator via Cash App](https://cash.app/$p4ri4h)

---

## 🔒 Privacy & Security

Your health data belongs to you.

DoseVault is designed to operate entirely offline, using local database storage through **Room** and **DataStore**.

- **Local Storage:** Your medication records, dose logs, and biometric data remain on your device.
- **No External Servers:** The application does not send your medical data to external servers.
- **No Tracking:** No user tracking or analytics infrastructure.
- **No Ads:** No advertising SDKs or ad-supported experiences.
- **No Billing Libraries:** No in-app purchases, payment processing, or subscription infrastructure.
- **No Subscription Fees:** All application features are free to use.
- **No Accounts Required:** Use DoseVault without registering or creating an account.

**Important:** DoseVault is a personal organization and tracking tool, not a substitute for professional medical advice. Always verify medication schedules, dosages, peptide calculations, and other medical decisions with a licensed healthcare professional.

---

## License

DoseVault is licensed under the Apache License 2.0.

Copyright 2026 DoseVault Author.

See the [LICENSE](LICENSE) file for details.

---

## 🛠️ Open Source

DoseVault is free and open-source software. You can explore the source code, review how the application works, and contribute to its development through GitHub.

If you find a bug, have a feature suggestion, or want to contribute, feel free to open an issue or submit a pull request.

Thank you for using DoseVault!
