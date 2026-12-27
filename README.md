# মাঠস্কোর ৬.০

## APK বানানো
সব ফাইল (`.github` ফোল্ডারসহ) GitHub repository-র `main` branch-এ রাখুন। Actions শেষ হলে `mathscore-release` নামান।

## নিজের signing key (প্রকাশের আগে)
`keytool -genkeypair -keystore key.jks -storetype PKCS12 -alias mathscore -keyalg RSA -keysize 2048 -validity 10000`
তারপর key.jks-এর base64 `KEYSTORE_BASE64` আর পাসওয়ার্ড `KEYSTORE_PASSWORD` secret-এ দিন।

## ব্র্যান্ড
`brand/` ফোল্ডারে আইকন ও লোগো। সব ছবি `python3 tools/render_assets.py` দিয়ে তৈরি।
