# Android APK

This small Android WebView app opens https://everycentcount.vercel.app/home.
It uses the deployed website and existing Supabase accounts/data. An internet
connection is required. Website deployments appear automatically in the app.
It is not an offline copy of the website. No Play Store account is needed.

## Import payment notifications

On Android, open the Monthly page and choose **Enable notification access**.
Android will show its notification access settings; enable **Every Cent Counts**
and return to the app. Android notification access can read notifications from
apps on the device. This app checks notification text locally for likely payment
alerts. It keeps matches on the phone until you review them; no transaction is
created unless you choose **Review**, check or correct the details, and save it.
The first version recognizes common English payment words and SGD or dollar
amounts. Alerts vary by bank, so some may need edits or may not be detected.

## Install

Download [Every Cent Counts Android APK v1.1](https://github.com/Eugene838/Every-cent-count/raw/refs/heads/main/releases/v1.1/Every-Cent-Counts-v1.1.apk)
to an Android 8.0 or newer phone. Open it from Files and allow that app to
install unknown apps if Android requests it.
Create or sign in with your existing account. Email verification links open in your usual
browser; return to the app to sign in after confirmation.

