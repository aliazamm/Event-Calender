# Event Calender Android WebView

## App details
- App name: Event Calender
- Package: com.eventcalender.webviewapp
- Web App: https://script.google.com/macros/s/AKfycbx10qxP0XUh3Yke0J2pU2mmDeHxSpeC4UbhluBQv6OJeOeeDXTZDrGEjOkrD_QzdhDq/exec

## Build with GitHub Actions
1. Upload all project files to a GitHub repository (keep the folder structure).
2. Open the repository's Actions tab.
3. Select "Build Event Calender APK".
4. Click "Run workflow".
5. When the workflow succeeds, open the run and download the `Event-Calender-APK` artifact.
6. Extract the artifact ZIP to get `app-debug.apk`.

## Notes
- Camera permission is requested only when the web page requests camera capture.
- File uploads use Android's system file picker (Storage Access Framework); broad storage permission is not required.
- Phone links use the dialer (`ACTION_DIAL`), so the user confirms the call.
- Wi-Fi/network state permissions are informational; the app does not change Wi-Fi settings.
- This is a debug APK. For public distribution, create and securely manage a release signing key.
