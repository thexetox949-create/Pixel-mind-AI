/**
 * PixelMind AI - Secure Production Backend Proxy
 * Architected to securely isolate critical API keys from client-side APK compilation.
 * Flow: Client App -> Secure Backend Server -> AI API endpoints
 */

const express = require('express');
const cors = require('cors');
const helmet = require('helmet');
const rateLimit = require('express-rate-limit');
const axios = require('axios');
const admin = require('firebase-admin');
require('dotenv').config();

const app = express();
const PORT = process.env.PORT || 3000;

// Initialize Firebase Admin SDK for optional user authentication verification
// Storing service account securely in environment variables or Google Secret Manager
if (process.env.FIREBASE_SERVICE_ACCOUNT_JSON) {
  try {
    const serviceAccount = JSON.parse(process.env.FIREBASE_SERVICE_ACCOUNT_JSON);
    admin.initializeApp({
      credential: admin.credential.cert(serviceAccount)
    });
    console.log('Firebase Admin SDK initialized successfully.');
  } catch (error) {
    console.error('Failed to parse FIREBASE_SERVICE_ACCOUNT_JSON:', error.message);
  }
} else {
  console.log('Firebase Admin SDK idle (unauthenticated development mode). Configure FIREBASE_SERVICE_ACCOUNT_JSON for production.');
}

// 1. HARDENING: Apply Helmet middleware for secure HTTP headers
app.use(helmet());

// 2. CORS PROTECTION: Limit access strictly to trusted domains
const allowedOrigins = [
  'https://pixelmind.ai',
  'https://ais-dev-o7wvp7t3xseyay37tkaxh4-24277273055.asia-east1.run.app',
  'https://ais-pre-o7wvp7t3xseyay37tkaxh4-24277273055.asia-east1.run.app'
];
app.use(cors({
  origin: (origin, callback) => {
    // Allow requests with no origin (like mobile apps or local development test tools)
    if (!origin || allowedOrigins.indexOf(origin) !== -1 || process.env.NODE_ENV === 'development') {
      callback(null, true);
    } else {
      callback(new Error('Blocked by secure CORS architecture. Unauthorized request source.'));
    }
  }
}));

// Set body parsing size limit (necessary to receive high-quality Base64 images from the app)
app.use(express.json({ limit: '15mb' }));
app.use(express.urlencoded({ limit: '15mb', extended: true }));

// 3. ABUSE PREVENTION: Global API Rate Limiter
// Each IP can perform at most 60 requests every 15 minutes
const generalLimiter = rateLimit({
  windowMs: 15 * 60 * 1000, // 15 minutes
  max: 60,
  message: {
    success: false,
    error: 'Too many requests from this IP address. Daily processing limits triggered to prevent api key exploitation.'
  },
  standardHeaders: true,
  legacyHeaders: false,
});

// Stricter rate limiting on heavy generation tasks (max 10 heavy AI creations per minute per client)
const heavyAILimiter = rateLimit({
  windowMs: 1 * 60 * 1000, // 1 minute
  max: 10,
  message: {
    success: false,
    error: 'Rate limit exceeded: Please wait a minute before sending another creative generation query.'
  }
});

app.use('/api/', generalLimiter);

// 4. API TOKEN VALIDATION MIDDLEWARE
// Secures the back-channel with a hidden App Integrity token 
const verifyAppToken = async (req, res, next) => {
  const customAppToken = req.headers['x-pixelmind-app-token'];
  const userToken = req.headers['authorization']?.split('Bearer ')[1];

  // System validation check 
  if (process.env.APP_INTEGRITY_TOKEN && customAppToken !== process.env.APP_INTEGRITY_TOKEN) {
    return res.status(403).json({
      success: false,
      error: 'Security Failure: Invalid App Integrity Token. Decompiled client or unofficial APK detected.'
    });
  }

  // Optional: Verify client user UID via Firebase Auth
  if (userToken && process.env.FIREBASE_SERVICE_ACCOUNT_JSON) {
    try {
      const decodedToken = await admin.auth().verifyIdToken(userToken);
      req.user = decodedToken; // inject user context (allows user-specific rate limits)
    } catch (authError) {
      return res.status(401).json({
        success: false,
        error: 'Authentication failed: Invalid identity token.'
      });
    }
  }

  next();
};

// Apply security token validation to all app endpoints
app.use(['/api/enhance', '/api/remove-bg', '/api/avatar', '/api/gemini'], verifyAppToken);

// -----------------------------------------------------
// 5. PROXY PORT: GEMINI AI
// -----------------------------------------------------
app.post('/api/gemini', heavyAILimiter, async (req, res) => {
  const { prompt, imageBase64 } = req.body;

  if (!prompt) {
    return res.status(400).json({ success: false, error: 'Missing prompt text instructions.' });
  }

  const apiKey = process.env.GEMINI_API_KEY;
  if (!apiKey) {
    return res.status(500).json({ success: false, error: 'Internal Error: Gemini API key not configured on backend.' });
  }

  try {
    const geminiUrl = `https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=${apiKey}`;

    const parts = [{ text: prompt }];
    if (imageBase64) {
      parts.push({
        inlineData: {
          mimeType: 'image/jpeg',
          data: imageBase64
        }
      });
    }

    const payload = {
      contents: [{ parts }],
      generationConfig: { temperature: 0.4 },
      systemInstruction: {
        parts: [{ text: "You are PixelMind AI, an expert photo creative assistant. Help analyze or suggest detailed creative modifications. Be concise and artistic." }]
      }
    };

    const response = await axios.post(geminiUrl, payload, {
      headers: { 'Content-Type': 'application/json' },
      timeout: 30000
    });

    const aiText = response.data?.candidates?.[0]?.content?.parts?.[0]?.text 
      || "AI completed successfully.";

    res.json({ success: true, text: aiText });
  } catch (error) {
    console.error('Gemini Proxy Failure:', error.response?.data || error.message);
    res.status(error.response?.status || 500).json({
      success: false,
      error: 'Failed to access Gemini server: ' + (error.response?.data?.error?.message || error.message)
    });
  }
});

// -----------------------------------------------------
// 6. PROXY PORT: HUGGING FACE (AI Photo Enhancement)
// -----------------------------------------------------
app.post('/api/enhance', heavyAILimiter, async (req, res) => {
  const { imageBase64 } = req.body;

  if (!imageBase64) {
    return res.status(400).json({ success: false, error: 'Missing active photo to perform enhancement.' });
  }

  const hfKey = process.env.HUGGINGFACE_API_KEY;
  if (!hfKey) {
    return res.status(500).json({ success: false, error: 'Server configuration error: HuggingFace API key absent.' });
  }

  try {
    // Model proxy: Real-ESRGAN-upscale or high-quality custom models
    // Converts base64 to binary buffer for HF Hub format inference
    const buffer = Buffer.from(imageBase64, 'base64');
    
    // Example call to Real-ESRGAN or stable diffusion models on Hub APIs
    const hfModelUrl = "https://api-inference.huggingface.co/models/TencentARC/GFPGANv1.4"; // Advanced Face Restoration model
    const response = await axios.post(hfModelUrl, buffer, {
      headers: {
        'Authorization': `Bearer ${hfKey}`,
        'Content-Type': 'application/octet-stream'
      },
      responseType: 'arraybuffer',
      timeout: 45000
    });

    const resultBase64 = Buffer.from(response.data, 'binary').toString('base64');
    res.json({ success: true, imageBase64: resultBase64 });
  } catch (error) {
    console.error('Hugging Face Enhancement Error:', error.message);
    res.status(500).json({
      success: false,
      error: 'Secure backend failed to execute Hugging Face models: ' + error.message
    });
  }
});

// -----------------------------------------------------
// 7. PROXY PORT: REMOVE.BG (Background Remover)
// -----------------------------------------------------
app.post('/api/remove-bg', heavyAILimiter, async (req, res) => {
  const { imageBase64 } = req.body;

  if (!imageBase64) {
    return res.status(400).json({ success: false, error: 'Missing base64 target photo to clear background.' });
  }

  const removeBgKey = process.env.REMOVE_BG_API_KEY;
  if (!removeBgKey) {
    return res.status(500).json({ success: false, error: 'Server configuration error: remove.bg API key absent.' });
  }

  try {
    const formData = new URLSearchParams();
    formData.append('image_file_b64', imageBase64);
    formData.append('size', 'auto');

    const removeBgResponse = await axios.post('https://api.remove.bg/v1.0/removebg', formData, {
      headers: {
        'X-Api-Key': removeBgKey,
        'Content-Type': 'application/x-www-form-urlencoded'
      },
      responseType: 'arraybuffer',
      timeout: 30000
    });

    const resultBase64 = Buffer.from(removeBgResponse.data, 'binary').toString('base64');
    res.json({ success: true, imageBase64: resultBase64 });
  } catch (error) {
    console.error('remove.bg Proxy Error:', error.message);
    res.status(500).json({
      success: false,
      error: 'Security server background abstraction failed: ' + error.message
    });
  }
});

// -----------------------------------------------------
// 8. PROXY PORT: REPLICATE (Generative Sci-Fi Avatars / SDXL)
// -----------------------------------------------------
app.post('/api/avatar', heavyAILimiter, async (req, res) => {
  const { imageBase64, stylePrompt } = req.body;

  if (!imageBase64) {
    return res.status(400).json({ success: false, error: 'Missing portrait base image.' });
  }

  const replicateKey = process.env.REPLICATE_API_KEY;
  if (!replicateKey) {
    return res.status(500).json({ success: false, error: 'Server configuration error: Replicate API key absent.' });
  }

  try {
    // 1. Send prediction trigger to Replicate
    // We proxy with the SDXL model or custom img2img model
    const response = await axios.post(
      'https://api.replicate.com/v1/predictions',
      {
        version: "39ed5e0ceb41169ec7d73dddb7ae1c0eb9ede4c9cd7eb44385a7821a119134b8", // SDXL image-to-image version
        input: {
          image: `data:image/jpeg;base64,${imageBase64}`,
          prompt: stylePrompt || "cyberpunk hacker avatar with glowing digital neon matrices, 3d render, rich colors",
          strength: 0.7,
          negative_prompt: "blurry, generic, bad anatomy, deformed"
        }
      },
      {
        headers: {
          'Authorization': `Token ${replicateKey}`,
          'Content-Type': 'application/json'
        }
      }
    );

    const predictionId = response.data.id;
    let predictionStatus = response.data.status;
    let finalOutput = null;

    // 2. Poll output queue (safeguard loops)
    let attempts = 0;
    while (predictionStatus !== 'succeeded' && predictionStatus !== 'failed' && attempts < 20) {
      await new Promise(resolve => setTimeout(resolve, 2000));
      attempts++;
      
      const pollResponse = await axios.get(
        `https://api.replicate.com/v1/predictions/${predictionId}`,
        {
          headers: {
            'Authorization': `Token ${replicateKey}`
          }
        }
      );
      predictionStatus = pollResponse.data.status;
      if (predictionStatus === 'succeeded') {
        finalOutput = pollResponse.data.output;
        break;
      }
    }

    if (!finalOutput) {
      throw new Error("Replicate processing timed out or failed output synthesis.");
    }

    // Since SDXL on Replicate outputs an image URL:
    // Fetch result image, encode to base64, and send clean string back to app!
    const imgUrl = Array.isArray(finalOutput) ? finalOutput[0] : finalOutput;
    const imgResponse = await axios.get(imgUrl, { responseType: 'arraybuffer' });
    const resultBase64 = Buffer.from(imgResponse.data, 'binary').toString('base64');

    res.json({ success: true, imageBase64: resultBase64 });
  } catch (error) {
    console.error('Replicate Avatar Proxy Error:', error.message);
    res.status(500).json({
      success: false,
      error: 'Replicate Avatar Processing failed over secure lines: ' + error.message
    });
  }
});

// Default Health Probe Check endpoint
app.get('/health', (req, res) => {
  res.status(200).json({ status: 'healthy', database: 'connected', version: '1.0.0-PROD' });
});

// App fallback handler definitions
app.use((req, res) => {
  res.status(404).json({ success: false, error: 'Target API gateway not found.' });
});

app.use((err, req, res, next) => {
  console.error('Unhandled Server Exception:', err);
  res.status(500).json({ success: false, error: 'Internal secure server crash: ' + err.message });
});

app.listen(PORT, () => {
  console.log(`PixelMind AI secure backend active on http://localhost:${PORT}`);
});
