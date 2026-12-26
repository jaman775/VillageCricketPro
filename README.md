# মাঠস্কোর (Kotlin)

## ১. APK বানানো
সব ফাইল (`.github` ফোল্ডারসহ) নতুন GitHub repository-র `main` branch-এ push করুন। Actions শেষ হলে `mathscore-release` নামান।

## ২. নিজের signing key (প্রকাশের আগে জরুরি)
কম্পিউটারে (JDK লাগবে):

    keytool -genkeypair -v -keystore key.jks -storetype PKCS12 -alias mathscore -keyalg RSA -keysize 2048 -validity 10000
    base64 -w0 key.jks > key.txt      (macOS: base64 -i key.jks -o key.txt)

`key.txt`-এর লেখা `KEYSTORE_BASE64` secret-এ, পাসওয়ার্ড `KEYSTORE_PASSWORD` secret-এ দিন।
`key.jks` ও পাসওয়ার্ড নিরাপদে রাখুন, repository-তে দেবেন না।
key না দিলে প্রতি build-এর সই আলাদা হয়, তাই পুরোনো অ্যাপের ওপর আপডেট বসবে না।

## ৩. পুরোনো সংস্করণ থেকে
আগের অ্যাপের সেটিংস থেকে ব্যাকআপ কপি করে এখানে "আরও" পেজে ফিরিয়ে আনুন।
