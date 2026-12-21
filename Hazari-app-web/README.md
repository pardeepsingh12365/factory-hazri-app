# Factory Hazri Web (`hazari-app-web`)

Production React + TypeScript + Vite web portal synced live with the Factory Hazri Android APK via Firebase project `hazari-app-cd06a` (`users` and `hazari_companies/{companyId}`).

## Setup

1. Create `Hazari-app-web/.env` from `.env.example` and add your Firebase Web API key:
   ```env
   VITE_FIREBASE_API_KEY=your_firebase_web_api_key
   VITE_GOOGLE_WEB_CLIENT_ID=824496595711-h5kqvej70r8cvfem77bdpq7t6o1l7l47.apps.googleusercontent.com
   ```
2. Install and build:
   ```bash
   cd Hazari-app-web
   npm install
   npm run build
   ```
3. Deploy to Firebase Hosting (`hazari-app-web`):
   ```bash
   firebase login
   firebase deploy --only hosting
   ```
4. Ensure your Hosting domain (`hazari-app-web.web.app` / `hazari-app-web.firebaseapp.com`) is listed under **Firebase Console > Authentication > Settings > Authorized domains**.
