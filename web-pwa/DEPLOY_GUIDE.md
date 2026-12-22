# Hamzyorn Play — Free Android-Phone-Only Publishing Guide

You do **NOT** need a computer, a credit card, or the $25 Google Play Console fee.
Everything in `/web-pwa` shares your existing Firebase database (`gen-lang-client-0653973263`), accounts, scores, games, lessons, quizzes, and private Admin Console.

---

## Easiest Method: Publish Using Only Your Android Phone (GitHub Pages — $0 Forever)

1. **Create a free GitHub account** (if you don't have one) at [github.com](https://github.com) in Chrome on your phone.
2. **Push this project to GitHub:**
   - Tap the **GitHub** button in AI Studio chat (or in the toolbar) and connect your repository.
3. **Turn on free GitHub Pages hosting (from Chrome on your phone):**
   - Open your new repository on `github.com`.
   - Tap **Settings → Pages**.
   - Under **Build and deployment → Source**, choose **GitHub Actions**.
   - The included `.github/workflows/deploy-pages.yml` workflow automatically publishes **`web-pwa/`** live with free HTTPS in ~1 minute.
   - Your public share link will appear right on that page (e.g., `https://YOUR_USERNAME.github.io/YOUR_REPO/`).
4. **Authorize your domain for Google Sign-In (one-time, from your phone):**
   - Open [Firebase Authentication Settings](https://console.firebase.google.com/project/gen-lang-client-0653973263/authentication/settings) in Chrome.
   - Under **Authorized domains**, tap **Add domain** and add `YOUR_USERNAME.github.io`.
5. **Share & Install on Android phones:**
   - Send your public link to friends on WhatsApp, Telegram, or social media.
   - Anyone who opens it in Chrome can tap **Install** inside Hamzyorn Play (or **⋮ → Install app / Add to Home screen**).

---

## Free Alternative (Unlimited Bandwidth): Cloudflare Pages

If your app gets very popular, connect the same GitHub repository to [pages.cloudflare.com](https://pages.cloudflare.com) (free, no card required):
- **Framework preset:** None
- **Build command:** *(leave blank)*
- **Build output directory:** `web-pwa`
- Add your `*.pages.dev` domain to Firebase **Authorized domains** (same step 4 above).

---

## Free Services Used ($0 Total)
- **GitHub Pages / Cloudflare Pages** — Free HTTPS hosting & public link.
- **Firebase Authentication (Google Sign-In)** — Free standard sign-ins.
- **Cloud Firestore (Spark Plan)** — Free tier: 1 GiB storage, 50,000 reads / 20,000 writes / 20,000 deletes per day.
- **No credit card or Google Play fee required.**
