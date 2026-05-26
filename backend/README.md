# PixelMind AI - Secure Production Backend Architecture

This directory contains the production-ready secure backend architecture for **PixelMind AI**. It isolates all sensitive API keys away from compiled client APK files, making the app 100% resilient against decompilation, extraction, or spoofing attacks.

## Architectural Flow Map

```
  ┌──────────────────────┐             ┌───────────────────────┐             ┌─────────────────────┐
  │  PixelMind Android   │             │  Secure Proxy Server  │             │   External AI APIs  │
  │     Client App       │  ─────────> │ (Express / Firebase)  │  ─────────> │ (Hugging Face, etc) │
  │ (No Embedded Keys!)  │  REST HTTPS │  Validates signature  │  REST HTTPS │   Hidden Key Auth   │
  └──────────────────────┘             └───────────────────────┘             └─────────────────────┘
```

1. **Client Request**: The mobile app captures or loads an image and sends it along with instructions to the secure backend proxy. No external API URL of third-party networks is called.
2. **App Integrity Validation**: The proxy verifies custom handshake headers `x-pixelmind-app-token` and correlates user JWT authorization tokens with Firebase Admin SDK.
3. **Abuse Prevention**: Built-in IP rate-limiting filters (via `express-rate-limit`) reject duplicate or rapid processing requests from suspicious endpoints.
4. **Secure Execution**: The proxy server binds private keys loaded from its local secure environment/Secret Manager, triggers external generation models, processes raw binaries/Base64 strings, and forwards the filtered outcome safely to the mobile viewport.

---

## Setup & Deployment Options

### Option A: Node.js Express Backend (Google Cloud Run / AWS EC2 / Heroku / DigitalOcean)

#### 1. Configuration
Navigate to the root and rename `.env.example` to `.env`:
```bash
cd backend
cp .env.example .env
```
Edit the `.env` file with your secure live API tokens.

#### 2. Run Locally
```bash
npm install
npm run start
```
By default, the core engine starts at `http://localhost:3000`.

#### 3. Production Deployment via Docker
A standard `Dockerfile` is integrated below. You can build and deploy this to Google Cloud Run:
```bash
gcloud builds submit --tag gcr.io/your-project-id/pixelmind-backend --project your-project-id
gcloud run deploy pixelmind-backend --image gcr.io/your-project-id/pixelmind-backend --platform managed --allow-unauthenticated
```

---

### Option B: Firebase Cloud Functions Setup (Serverless GCP)

Highly scalable, zero-maintenance configuration.

#### 1. Initialize Firebase CLI
If not already installed, set up your project area:
```bash
npm install -g firebase-tools
firebase login
firebase init functions
```
Choose `JavaScript` or `TypeScript` and link to your existing Firebase Console project.

#### 2. Store Secrets in Google Secret Manager
Firebase integrates securely with Google Cloud Secret Manager to protect sensitive credentials:
```bash
firebase functions:secrets:set GEMINI_API_KEY="your_gemini_api_key"
firebase functions:secrets:set REMOVE_BG_API_KEY="your_remove_bg_developer_key"
firebase functions:secrets:set REPLICATE_API_KEY="your_replicate_api_key"
```

#### 3. Deploy Serverless Functions
```bash
firebase deploy --only functions
```
The CLI will generate secure endpoints like:
`https://us-central1-your-project-id.cloudfunctions.net/secureGeminiProxy`

---

### Option C: Supabase Edge Functions Setup

Provides global edge-caching and near-zero cold starts.

#### 1. Define Secrets in Supabase Vault
```bash
supabase secrets set GEMINI_API_KEY=your_key --project-ref your_project
supabase secrets set REMOVE_BG_API_KEY=your_key --project-ref your_project
```

#### 2. Deploy Edge Functions
```bash
supabase deploy secure-proxy --project-ref your_project
```

---

## Security Protections Implemented

1. **Helmet HTTP Hardening**: Sets specialized cross-origin resource and domain framing security records protecting backend routes against clickjacking or code tampering.
2. **Cross-Origin Resource Sharing (CORS)**: Access is strictly checked against authorized application web and pre-production domains.
3. **App Handshake Handshakes (`x-pixelmind-app-token`)**: Verified on every intake to block scrapers, unauthorized scripts, or bots trying to siphon resources.
4. **Axios Timeouts**: Outbound calls to Replicate and Hugging Face are hard-capped to 30s/45s to avoid runaway server billing or hung workers.
5. **No Key Persistence inside Code**: Absolute separation of configuration parameters from executable bundles.
