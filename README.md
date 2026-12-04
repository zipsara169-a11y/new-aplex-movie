# APLEX Movies — Native Android app
The catalogue UI is now built with native Android views. It does not load the website's HTML, CSS or JavaScript for its interface. Movie/TV data comes from TMDB. Playback opens the configured external player.
Website: https://aplexmovies.vercel.app/
The app checks the latest GitHub Release and prompts to download an APK. Android still requires the user to confirm installation.
IMPORTANT: In-place APK updates require every release to use the same persistent signing keystore. A protected signing key must be configured in GitHub Actions before distributing production updates.