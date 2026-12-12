# TuffBrowser

Chromium tabanlı (Android System WebView) cam arayüzlü Android tarayıcı.

* **Motor:** Sistem WebView'i (Chromium). Play Store'dan otomatik güncellenir; uygulama güncel olmadığında uyarır.
* **Arayüz:** iOS Safari tarzı alt cam çubuk (geri · adres hapı · sekmeler), gerçek arka plan bulanıklığı (Android 12+).
* **Sekmeler, yer imleri, geçmiş, indirmeler, sayfada bul, masaüstü sitesi.**
* **Şifreler:** Android otomatik doldurma hizmeti (Google Şifre Yöneticisi vb.).
* **Yer imi senkronu:** Google Drive'ın gizli uygulama klasörü (drive.appdata).

## Derleme
GitHub Actions (`.github/workflows/build.yml`) APK üretir. Secrets: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD` (TuffStream ile aynı anahtar kullanılabilir; anahtar takma adı `tuffstream`).

## Drive senkronu kurulumu (bir kez)
1. Google Cloud Console → yeni proje → **Google Drive API**'yi etkinleştir.
2. OAuth onay ekranı: Harici, test kullanıcısı olarak kendi Google hesabını ekle; kapsam: `.../auth/drive.appdata`.
3. Kimlik bilgileri → **OAuth istemci kimliği** → tür **Android**: paket adı `com.tuff.browser`, SHA-1 = imza anahtarının parmak izi
   (`keytool -list -v -keystore tuffbrowser.jks`).
4. Uygulamada Ayarlar → *Google ile yer imlerini eşitle*.

Not: Chrome'un kendi senkron servisi üçüncü taraf uygulamalara açık değildir; bu yüzden yer imleri kendi dosya biçimimizle eşitlenir.
