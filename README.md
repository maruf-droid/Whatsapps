# DSK WhatsApp Controller

## ফোল্ডার
- `web/index.html` — পুরো অ্যাপ (একটাই ফাইল, ডাবল-ক্লিকে PC/Laptop এ চলে)
- `android/` — Android অ্যাপের প্রজেক্ট (WebView + অটো-রিপ্লাই সার্ভিস)
- `.github/workflows/build-apk.yml` — GitHub এ APK নিজে নিজে বিল্ড করে

## APK বানানোর সহজ উপায় (GitHub, ফ্রি, ইনস্টল ছাড়া)
1. github.com এ একটা নতুন repository খুলুন।
2. এই ফোল্ডারের সব ফাইল (`.github` সহ) আপলোড করুন।
3. Actions ট্যাব → "Build APK" → Run workflow।
4. ৩-৫ মিনিট পরে ওই run এর নিচে Artifacts থেকে `DSK-WhatsApp-APK` ডাউনলোড করুন (ভেতরে `app-debug.apk`)।
5. ফোনে APK ইনস্টল করুন ("Unknown sources" অনুমতি লাগবে)।

## Android Studio দিয়ে
`android` ফোল্ডার Open করুন → Build > Build APK(s)।

## PC / Laptop এ
- `web/index.html` ব্রাউজারে খুলুন (Chrome/Edge)। WhatsApp Web বাটন দিয়ে সরাসরি পাঠানো যাবে।
- হোস্ট করলে (GitHub Pages ইত্যাদি) Chrome/Edge এর "Install app" দিয়ে ডেস্কটপ অ্যাপ হিসেবেও বসানো যায়।
- APK সরাসরি Windows এ চলে না; চালাতে হলে BlueStacks/অ্যান্ড্রয়েড এমুলেটর লাগবে।
