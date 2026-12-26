# মাঠস্কোর: নিজে চালানো ও প্রকাশ

## ১. সার্ভার (Supabase)
1. supabase.com-এ নতুন project খুলুন।
2. SQL Editor-এ `supabase/schema.sql`-এর সব লেখা পেস্ট করে একবার Run করুন।
3. Authentication-এর Email সেটিংসে "Confirm email" বন্ধ করুন।
4. Project settings থেকে Project URL আর publishable key কপি করুন। secret key কখনো অ্যাপে দেবেন না।

## ২. GitHub
Settings > Secrets and variables > Actions:
- Secrets: `SUPABASE_URL`, `SUPABASE_KEY`
- Variables: `APP_ORG` (যেমন com.yourname, প্রথম প্রকাশের পর বদলাবেন না), `PRIVACY_URL`

সব ফাইল `main` branch-এ push করুন। Actions শেষ হলে `mathscore-release` নামান।

## ৩. নিজের signing key (প্রকাশের আগে জরুরি)
কম্পিউটারে (JDK লাগবে):

    keytool -genkeypair -v -keystore key.jks -storetype PKCS12 -alias mathscore -keyalg RSA -keysize 2048 -validity 10000
    base64 -w0 key.jks > key.txt      (macOS: base64 -i key.jks -o key.txt)

`key.txt`-এর লেখা `KEYSTORE_BASE64` secret-এ, পাসওয়ার্ড `KEYSTORE_PASSWORD` secret-এ দিন।
`key.jks` ও পাসওয়ার্ড নিরাপদে রাখুন, repository-তে দেবেন না।
key না দিলে প্রতি build-এর সই আলাদা হয়, তাই পুরোনো অ্যাপের ওপর আপডেট বসবে না।

## ৪. মানুষের কাছে পৌঁছানো
- সহজ উপায়: APK ফাইল শেয়ার করুন।
- Play Store: developer account খুলে `.aab` আপলোড করুন। ১৩ নভেম্বর ২০২৩-এর পরের ব্যক্তিগত account হলে আগে অন্তত ১২ জন tester নিয়ে টানা ১৪ দিন closed test লাগবে।
- `docs/privacy.md`-এর ফাঁকা জায়গা পূরণ করে GitHub Pages-এ প্রকাশ করুন, লিংকটি `PRIVACY_URL`-এ দিন।

## ৫. সীমাবদ্ধতা
- পাসওয়ার্ড রিসেট ও ইমেইল যাচাই নেই। Supabase dashboard থেকে সাহায্য করতে হবে।
- ছবি আপলোড, পুশ নোটিফিকেশন নেই।
- লিডারবোর্ড যে কারও দেওয়া স্কোর থেকে হয়; যাচাই করা হয় না।
- রান আউটের সময় নেওয়া রান রেকর্ড হয় না।
- রিপোর্ট করা পোস্ট ৩টি রিপোর্টে লুকায়; আপনাকেও dashboard-এ নজর রাখতে হবে।
- ফ্রি সার্ভারের সীমা আছে; ব্যবহার বাড়লে প্ল্যান দেখুন।
