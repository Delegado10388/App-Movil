const functions = require("firebase-functions");
const admin = require("firebase-admin");
const fetch = require("node-fetch");

admin.initializeApp();

exports.githubToFirebase = functions.https.onRequest(async (req, res) => {
    res.set("Access-Control-Allow-Origin", "*");
    res.set("Access-Control-Allow-Headers", "Content-Type");

    if (req.method === "OPTIONS") {
        res.status(204).send("");
        return;
    }

    const accessToken = req.body.access_token;

    if (!accessToken) {
        res.status(400).json({error: "Missing access_token"});
        return;
    }

    try {
        // 1. Obtener datos del usuario desde GitHub API
        const userRes = await fetch("https://api.github.com/user", {
            headers: { Authorization: `token ${accessToken}` }
        });

        const githubUser = await userRes.json();

        if (githubUser.error) {
            return res.status(400).json({error: "Invalid GitHub token"});
        }

        // 2. Obtener correo del usuario
        let email = githubUser.email;

        if (!email) {
            const emailRes = await fetch("https://api.github.com/user/emails", {
                headers: { Authorization: `token ${accessToken}` }
            });

            const emails = await emailRes.json();
            const primary = emails.find(e => e.primary) || emails[0];
            email = primary ? primary.email : null;
        }

        const uid = `github:${githubUser.id}`;

        // 3. Crear Custom Token para Firebase
        const customToken = await admin.auth().createCustomToken(uid, {
            provider: "github",
            login: githubUser.login,
            email: email || "",
            avatar: githubUser.avatar_url || ""
        });

        // 4. Devolver token al cliente Android
        res.json({ customToken });

    } catch (error) {
        console.error("Error:", error);
        res.status(500).json({error: "Internal server error"});
    }
});
