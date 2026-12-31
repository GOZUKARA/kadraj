# Kadraj
Sinematik ve sanatsal kamera uygulaması (Android 10+). Çevrimdışı çalışır, yalnızca kamera izni ister.

## Derleme
Gerekenler: JDK 17, Android SDK 36, Gradle 8.13 (ilk kez internet gerekir).

    gradle wrapper --gradle-version 8.13
    .\build.ps1
    .\build.ps1 -Type Release

APK `dist` klasörüne kopyalanır. İmzalı Release için ortam değişkenleri:
`KADRAJ_KEYSTORE`, `KADRAJ_STORE_PASSWORD`, `KADRAJ_KEY_ALIAS`, `KADRAJ_KEY_PASSWORD`.
İmzasız Release APK telefona kurulamaz.

Film görünümleri esinlenen yaklaşık ayarlardır.
