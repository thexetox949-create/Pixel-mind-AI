/**
 * PixelMind AI - Secure Firebase Cloud Functions
 * Designed to act as a production-hardened proxy flow.
 * Pulls variables securely using Firebase Environment variables or Google Cloud Secret Manager.
 */

const { onRequest } = require("firebase-functions/v2/https");
const admin = require("firebase-admin");
const axios = require("axios");
const cors = require("cors")({ origin: true });

admin.initializeApp();

// 1. HELPER: Authentication Token Validation check
const verifyUserAndIntegrity = async (req) => {
  const appToken = req.headers["x-pixelmind-app-token"];
  const authHeader = req.headers["authorization"];

  // Hidden integrity check matching
  if (process.env.APP_INTEGRITY_TOKEN && appToken !== process.env.APP_INTEGRITY_TOKEN) {
    throw new Error("UNAUTHORIZED_INTEGRITY");
  }

  // Firebase Auth validation
  if (authHeader && authHeader.startsWith("Bearer ")) {
    const idToken = authHeader.split("Bearer ")[1];
    try {
      const decodedToken = await admin.auth().verifyIdToken(idToken);
      return decodedToken; // authenticated user metadata
    } catch (e) {
      throw new Error("UNAUTHORIZED_USER");
    }
  }

  return null;
};

// 2. FUNCTION: Proxy Gemini API Requests
exports.secureGeminiProxy = onRequest({ secrets: ["GEMINI_API_KEY"] }, async (req, res) => {
  cors(req, res, async () => {
    // Standard CORS and Method check
    if (req.method !== "POST") {
      return res.status(405).json({ success: false, error: "Only POST allowed." });
    }

    try {
      await verifyUserAndIntegrity(req);
    } catch (err) {
      const status = err.message === "UNAUTHORIZED_INTEGRITY" ? 403 : 401;
      return res.status(status).json({ success: false, error: "Security validation failed." });
    }

    const { prompt, imageBase64 } = req.body;
    if (!prompt) {
      return res.status(400).json({ success: false, error: "Missing active prompt." });
    }

    const apiKey = process.env.GEMINI_API_KEY;
    if (!apiKey) {
      return res.status(500).json({ success: false, error: "Server Configuration Error: Gemini API Key not initialized." });
    }

    try {
      const parts = [{ text: prompt }];
      if (imageBase64) {
        parts.push({
          inlineData: {
            mimeType: "image/jpeg",
            data: imageBase64
          }
        });
      }

      const response = await axios.post(
        `https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=${apiKey}`,
        {
          contents: [{ parts }],
          generationConfig: { temperature: 0.4 },
          systemInstruction: {
            parts: [{ text: "You are PixelMind AI, an expert photo creative assistant. Help analyze or suggest detailed creative modifications." }]
          }
        },
        { headers: { "Content-Type": "application/json" }, timeout: 25000 }
      );

      const responseText = response.data?.candidates?.[0]?.content?.parts?.[0]?.text || "AI processing completed successfully.";
      res.json({ success: true, text: responseText });
    } catch (error) {
      console.error("Gemini Cloud Proxy Failed: ", error.message);
      res.status(500).json({ success: false, error: "Failed to connect to AI engine securely: " + error.message });
    }
  });
});

// 3. FUNCTION: Proxy remove.bg (Background Remover)
exports.secureRemoveBgProxy = onRequest({ secrets: ["REMOVE_BG_API_KEY"] }, async (req, res) => {
  cors(req, res, async () => {
    if (req.method !== "POST") {
      return res.status(405).json({ success: false, error: "Only POST allowed." });
    }

    try {
      await verifyUserAndIntegrity(req);
    } catch (err) {
      return res.status(403).json({ success: false, error: "Validation block." });
    }

    const { imageBase64 } = req.body;
    if (!imageBase64) {
      return res.status(400).json({ success: false, error: "Missing photograph base." });
    }

    const rmBgKey = process.env.REMOVE_BG_API_KEY;
    if (!rmBgKey) {
      return res.status(500).json({ success: false, error: "Background clean key omitted on server." });
    }

    try {
      const formData = new URLSearchParams();
      formData.append("image_file_b64", imageBase64);
      formData.append("size", "auto");

      const response = await axios.post("https://api.remove.bg/v1.0/removebg", formData, {
        headers: {
          "X-Api-Key": rmBgKey,
          "Content-Type": "application/x-www-form-urlencoded"
        },
        responseType: "arraybuffer",
        timeout: 25000
      });

      const processedBase64 = Buffer.from(response.data, "binary").toString("base64");
      res.json({ success: true, imageBase64: processedBase64 });
    } catch (error) {
      console.error("BG Remove Failure: ", error.message);
      res.status(500).json({ success: false, error: "Removing background proxy failed." });
    }
  });
});

// 4. FUNCTION: Proxy Replicate (SDXL Avatars)
exports.secureReplicateProxy = onRequest({ secrets: ["REPLICATE_API_KEY"] }, async (req, res) => {
  cors(req, res, async () => {
    if (req.method !== "POST") {
      return res.status(405).json({ success: false, error: "Only POST allowed." });
    }

    try {
      await verifyUserAndIntegrity(req);
    } catch (err) {
      return res.status(403).json({ success: false, error: "Validation status check failure." });
    }

    const { imageBase64, stylePrompt } = req.body;
    if (!imageBase64) {
      return res.status(400).json({ success: false, error: "Missing portrait image string." });
    }

    const repKey = process.env.REPLICATE_API_KEY;
    if (!repKey) {
      return res.status(500).json({ success: false, error: "Replicate server key absent." });
    }

    try {
      // Create prediction request
      const initResponse = await axios.post(
        "https://api.replicate.com/v1/predictions",
        {
          version: "39ed5e0ceb41169ec7d73dddb7ae1c0eb9ede4c9cd7eb44385a7821a119134b8",
          input: {
            image: `data:image/jpeg;base64,${imageBase64}`,
            prompt: stylePrompt || "cyberpunk vector graphic avatar"
          }
        },
        { headers: { "Authorization": `Token ${repKey}` } }
      );

      const predId = initResponse.data.id;
      let status = initResponse.data.status;
      let outputUrl = null;

      // Single server-side brief poll limit for cloud function safety timeout
      let loops = 0;
      while (status !== "succeeded" && status !== "failed" && loops < 12) {
        await new Promise((r) => setTimeout(r, 2000));
        loops++;
        const poll = await axios.get(`https://api.replicate.com/v1/predictions/${predId}`, {
          headers: { "Authorization": `Token ${repKey}` }
        });
        status = poll.data.status;
        if (status === "succeeded") {
          outputUrl = Array.isArray(poll.data.output) ? poll.data.output[0] : poll.data.output;
          break;
        }
      }

      if (!outputUrl) {
         return res.status(408).json({ success: false, error: "Replicate polling timed out." });
      }

      // Download result into buffer & return as inline base64
      const dld = await axios.get(outputUrl, { responseType: "arraybuffer" });
      const responseB64 = Buffer.from(dld.data, "binary").toString("base64");

      res.json({ success: true, imageBase64: responseB64 });
    } catch (error) {
      res.status(500).json({ success: false, error: "Replicate proxy function crashed." });
    }
  });
});
