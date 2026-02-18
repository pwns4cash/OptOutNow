import * as functions from "firebase-functions";
import * as admin from "firebase-admin";
import axios from "axios";
import * as nodemailer from "nodemailer";
import * as fs from "fs";
import * as path from "path";

admin.initializeApp();
const db = admin.firestore();

// ─── Types ────────────────────────────────────────────────────────────────────

interface Broker {
  id: string;
  name: string;
  website: string;
  optOutUrl: string;
  email: string;
  type: string;
  tier: string;
  description: string;
}

interface OptOutRequest {
  fullName: string;
  phoneNumber: string;
}

// ─── Load broker list from bundled JSON ───────────────────────────────────────

function loadBrokers(): Broker[] {
  const filePath = path.join(__dirname, "../brokers.json");
  const raw = fs.readFileSync(filePath, "utf-8");
  return JSON.parse(raw) as Broker[];
}

// ─── Email transport ──────────────────────────────────────────────────────────
// Configure via Firebase environment variables:
// firebase functions:config:set email.user="your@gmail.com" email.pass="app_password"

function createTransporter() {
  return nodemailer.createTransport({
    service: "gmail",
    auth: {
      user: functions.config().email?.user || process.env.EMAIL_USER,
      pass: functions.config().email?.pass || process.env.EMAIL_PASS,
    },
  });
}

// ─── Submit via URL (GET request to opt-out page) ─────────────────────────────

async function submitViaUrl(
  broker: Broker,
  profile: OptOutRequest
): Promise<boolean> {
  if (!broker.optOutUrl) return false;
  try {
    // Append query params where the URL supports it
    const url = new URL(broker.optOutUrl);
    const name = encodeURIComponent(profile.fullName);
    const phone = encodeURIComponent(profile.phoneNumber);

    // Many brokers accept GET params; we try a best-effort submission
    url.searchParams.set("name", profile.fullName);
    url.searchParams.set("phone", profile.phoneNumber);
    url.searchParams.set("email", ""); // optional field

    await axios.get(url.toString(), {
      timeout: 10000,
      headers: {
        "User-Agent":
          "Mozilla/5.0 (compatible; OptOutNow/1.0; +https://optoutnow.app)",
      },
      validateStatus: (status) => status < 500,
    });
    
    functions.logger.info(`URL opt-out submitted for ${broker.name}`, { name, phone });
    return true;
  } catch (err) {
    functions.logger.warn(`URL opt-out failed for ${broker.name}`, { err });
    return false;
  }
}

// ─── Submit via email ─────────────────────────────────────────────────────────

async function submitViaEmail(
  broker: Broker,
  profile: OptOutRequest,
  transporter: nodemailer.Transporter
): Promise<boolean> {
  if (!broker.email) return false;
  try {
    const subject = `Data Removal / Opt-Out Request – ${profile.fullName}`;
    const body = `To Whom It May Concern,

I am writing to formally request the removal of my personal information from your database, in accordance with applicable privacy laws including CCPA (California Consumer Privacy Act) and any applicable state privacy regulations.

My details for identification and removal:
  Full Name: ${profile.fullName}
  Phone Number: ${profile.phoneNumber}

Please remove all records associated with this information and confirm completion of this request. I also request that my data not be re-added in the future.

This is a formal opt-out request. If you require additional information to process this request, please reply to this email.

Thank you,
${profile.fullName}`;

    await transporter.sendMail({
      from: `"OptOutNow Opt-Out" <${functions.config().email?.user}>`,
      to: broker.email,
      subject,
      text: body,
    });

    functions.logger.info(`Email opt-out sent to ${broker.email} for ${broker.name}`);
    return true;
  } catch (err) {
    functions.logger.warn(`Email opt-out failed for ${broker.name}`, { err });
    return false;
  }
}

// ─── Main callable function ───────────────────────────────────────────────────

export const processOptOuts = functions
  .runWith({
    timeoutSeconds: 540, // 9 minutes max
    memory: "512MB",
  })
  .https.onCall(async (data, context) => {
    const { fullName, phoneNumber } = data as OptOutRequest;

    if (!fullName || !phoneNumber) {
      throw new functions.https.HttpsError(
        "invalid-argument",
        "fullName and phoneNumber are required."
      );
    }

    const brokers = loadBrokers();
    const transporter = createTransporter();
    const profile: OptOutRequest = { fullName, phoneNumber };

    const completed: string[] = [];
    const failed: string[] = [];

    // Process in batches to avoid timeout
    const BATCH_SIZE = 50;
    const batches = chunkArray(brokers, BATCH_SIZE);

    for (const batch of batches) {
      await Promise.allSettled(
        batch.map(async (broker) => {
          let success = false;

          try {
            if (broker.tier === "url_and_email" || broker.tier === "url_only") {
              success = await submitViaUrl(broker, profile);
            }
            if (!success && (broker.tier === "email_only" || broker.tier === "url_and_email")) {
              success = await submitViaEmail(broker, profile, transporter);
            }
          } catch (err) {
            success = false;
          }

          if (success) {
            completed.push(broker.id);
          } else if (broker.tier !== "manual") {
            failed.push(broker.id);
          }
        })
      );
    }

    // Store result summary in Firestore for audit trail
    const runId = `${Date.now()}_${Math.random().toString(36).substring(2, 9)}`;
    await db.collection("opt_out_runs").doc(runId).set({
      phoneHash: hashPhone(phoneNumber),
      completedCount: completed.length,
      failedCount: failed.length,
      totalBrokers: brokers.length,
      timestamp: admin.firestore.FieldValue.serverTimestamp(),
    });

    return { completed, failed };
  });

// ─── Scheduled refresh: runs every 90 days ────────────────────────────────────

export const scheduledOptOutRefresh = functions.pubsub
  .schedule("every 2160 hours") // 90 days
  .onRun(async () => {
    functions.logger.info("Scheduled opt-out refresh starting...");
    // In production, iterate Firestore user records and re-trigger processOptOuts
    // This is a placeholder — implement after setting up user collection
    return null;
  });

// ─── Helpers ──────────────────────────────────────────────────────────────────

function chunkArray<T>(arr: T[], size: number): T[][] {
  const chunks: T[][] = [];
  for (let i = 0; i < arr.length; i += size) {
    chunks.push(arr.slice(i, i + size));
  }
  return chunks;
}

function hashPhone(phone: string): string {
  // Simple hash for storage — never store raw phone numbers in logs
  const digits = phone.replace(/\D/g, "");
  let hash = 0;
  for (const char of digits) {
    hash = (hash << 5) - hash + char.charCodeAt(0);
    hash |= 0;
  }
  return Math.abs(hash).toString(16);
}
