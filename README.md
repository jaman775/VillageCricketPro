# মাঠস্কোর (সার্ভার ছাড়া)

## ১. APK বানানো
সব ফাইল GitHub repository-র `main` branch-এ push করুন। Actions শেষ হলে `mathscore-release` নামান।
কোনো সার্ভার বা অ্যাকাউন্ট সেটআপ লাগে না। চাইলে Actions variable `APP_ORG` দিন (যেমন com.yourname)।

## ২. নিজের signing key (প্রকাশের আগে জরুরি)
কম্পিউটারে (JDK লাগবে):

    keytool -genkeypair -v -keystore key.jks -storetype PKCS12 -alias mathscore -keyalg RSA -keysize 2048 -validity 10000
    base64 -w0 key.jks > key.txt      (macOS: base64 -i key.jks -o key.txt)

`key.txt`-এর লেখা `KEYSTORE_BASE64` secret-এ, পাসওয়ার্ড `KEYSTORE_PASSWORD` secret-এ দিন।
`key.jks` ও পাসওয়ার্ড নিরাপদে রাখুন, repository-তে দেবেন না।
key না দিলে প্রতি build-এর সই আলাদা হয়, তাই পুরোনো অ্যাপের ওপর আপডেট বসবে না।

## ৩. সীমাবদ্ধতা
- ডেটা শুধু ওই ফোনে থাকে। অ্যাপ মুছলে ডেটাও যায়, তাই সেটিংস থেকে ব্যাকআপ রাখুন।
- অন্য ফোনে লাইভ স্কোর দেখা ও কমিউনিটি নেই।
- অনলাইন ফন্ট প্রথমবার ইন্টারনেট থেকে নামে।
- রান আউটের সময় নেওয়া রান রেকর্ড হয় না।
