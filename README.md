# SmartRoad

Crowdsourced Road Hazard Reporting and Monitoring System — Android application.

SmartRoad lets users report road hazards (potholes, flooding, fallen trees, accidents, damaged signs, broken traffic lights) with a photo, automatically capturing GPS location, date, and time. Reports are shared on a live crowdsourced map so other drivers can see and avoid hazards nearby.

## Features

- Firebase Authentication login with session persistence
- Live GPS location tracking, shown on an embedded Google Map
- Hazard reporting with photo capture (camera or gallery), uploaded via Cloudinary
- Auto-captured GPS coordinates, date, and time on every report
- Crowdsourced hazard map with markers color-coded by hazard type, filter and refresh controls
- Tap a marker to view full hazard details, including status and photo
- Editable user profile — name, username, and password
- About page with app info, developer credits, and links

## Screens

| Screen | Description |
|---|---|
| Login | Email/password authentication |
| Home | Live personal location map |
| Hazard Map | Crowdsourced hazard markers with filter/refresh |
| Report Hazard | Submit a new hazard report with photo |
| Hazard Details | Full record view for a single report |
| Profile | User info, live report stats, edit profile, logout |
| About | App info, developer credits, GitHub link |

## Tech stack

- **Language:** Java
- **Min SDK:** 24 (Android 7.0)
- **Auth & data:** Firebase Authentication, Cloud Firestore
- **Maps:** Google Maps SDK for Android
- **Photo storage:** Cloudinary (unsigned client-side upload)

## Setup

1. Clone this repository
2. Open the project in Android Studio
3. Add your own `google-services.json` to the `app/` folder (from your Firebase project)
4. Add the following to `local.properties` (not committed to version control):
   ```
   MAPS_API_KEY=your_maps_api_key
   CLOUDINARY_CLOUD_NAME=your_cloudinary_cloud_name
   CLOUDINARY_UPLOAD_PRESET=your_unsigned_upload_preset
   ```
5. Build and run on an emulator or device

## Related repository

Admin web panel (manage hazard reports, view users, update statuses): [SmartRoad-Admin](https://github.com/norirfan10/SmartRoad-Admin)

## Developed by

- Nor Irfan Bin Nor Hisham
- Danial Farhan Bin Muhammad Faisal
- Muhammad Eidlan Muqri Bin Munir

*ICT602 Mobile Technology Group Project*

## License

© 2026 SmartRoad Team. All rights reserved.
