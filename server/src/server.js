import crypto from "node:crypto";
import express from "express";
import rateLimit from "express-rate-limit";
import helmet from "helmet";

const app = express();
app.set("trust proxy", 1);
app.use(helmet());
app.use(express.json({ limit: "32kb" }));

const initiateLimiter = rateLimit({
  windowMs: 60_000,
  limit: 10,
  standardHeaders: "draft-7",
  legacyHeaders: false,
});

const payments = new Map();
const paymentIdByCheckoutId = new Map();
const paymentIdByReference = new Map();

function requiredEnv(name) {
  const value = process.env[name]?.trim();
  if (!value) throw new Error(`Missing required environment variable: ${name}`);
  return value;
}

function darajaBaseUrl() {
  return (process.env.DARAJA_BASE_URL?.trim() || "https://sandbox.safaricom.co.ke")
    .replace(/\/$/, "");
}

function kenyaTimestamp() {
  const parts = new Intl.DateTimeFormat("en-GB", {
    timeZone: "Africa/Nairobi",
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
    hour: "2-digit",
    minute: "2-digit",
    second: "2-digit",
    hourCycle: "h23",
  }).formatToParts(new Date());

  const value = Object.fromEntries(parts.map(({ type, value: part }) => [type, part]));
  return `${value.year}${value.month}${value.day}${value.hour}${value.minute}${value.second}`;
}

async function readJson(response) {
  const text = await response.text();
  return text ? JSON.parse(text) : {};
}

async function accessToken() {
  const credentials = Buffer.from(
    `${requiredEnv("DARAJA_CONSUMER_KEY")}:${requiredEnv("DARAJA_CONSUMER_SECRET")}`,
  ).toString("base64");

  const response = await fetch(
    `${darajaBaseUrl()}/oauth/v1/generate?grant_type=client_credentials`,
    {
      headers: {
        Authorization: `Basic ${credentials}`,
        Accept: "application/json",
      },
      signal: AbortSignal.timeout(15_000),
    },
  );
  const body = await readJson(response);
  if (!response.ok || !body.access_token) {
    throw new Error(`Daraja authorization failed (HTTP ${response.status})`);
  }
  return body.access_token;
}

async function initiateStkPush({ phone, amount, reference }) {
  const shortcode = requiredEnv("DARAJA_SHORTCODE");
  const timestamp = kenyaTimestamp();
  const password = Buffer.from(
    `${shortcode}${requiredEnv("DARAJA_PASSKEY")}${timestamp}`,
  ).toString("base64");

  const response = await fetch(`${darajaBaseUrl()}/mpesa/stkpush/v1/processrequest`, {
    method: "POST",
    headers: {
      Authorization: `Bearer ${await accessToken()}`,
      "Content-Type": "application/json",
      Accept: "application/json",
    },
    body: JSON.stringify({
      BusinessShortCode: shortcode,
      Password: password,
      Timestamp: timestamp,
      TransactionType: "CustomerPayBillOnline",
      Amount: amount,
      PartyA: phone,
      PartyB: shortcode,
      PhoneNumber: phone,
      CallBackURL: requiredEnv("DARAJA_CALLBACK_URL"),
      AccountReference: reference.slice(0, 12),
      TransactionDesc: "Registration",
    }),
    signal: AbortSignal.timeout(20_000),
  });

  const body = await readJson(response);
  if (!response.ok || body.ResponseCode !== "0" || !body.CheckoutRequestID) {
    const reason = body.errorMessage || body.ResponseDescription || `HTTP ${response.status}`;
    throw new Error(`Daraja rejected the STK push: ${reason}`);
  }
  return body;
}

function publicPayment(req, payment) {
  const result = {
    payment_id: payment.id,
    status: payment.status,
    status_url: `/mpesa/payments/${payment.id}`,
  };
  if (payment.receipt) result.receipt = payment.receipt;
  if (payment.message) result.message = payment.message;
  return result;
}

app.get("/healthz", (req, res) => {
  res.json({ status: "ok" });
});

app.post("/mpesa/stk-push", initiateLimiter, async (req, res) => {
  const phone = String(req.body?.phone ?? "").trim();
  const amount = Number(req.body?.amount);
  const reference = String(req.body?.account_reference ?? "").trim();

  if (!/^254(7|1)\d{8}$/.test(phone)) {
    return res.status(400).json({ message: "A valid Kenyan mobile number is required" });
  }
  if (!Number.isSafeInteger(amount) || amount < 1 || amount > 250_000) {
    return res.status(400).json({ message: "Amount must be a whole number between 1 and 250000" });
  }
  if (!/^[A-Za-z0-9._/-]{1,40}$/.test(reference)) {
    return res.status(400).json({ message: "A valid account reference is required" });
  }

  const previousId = paymentIdByReference.get(reference);
  const previous = previousId ? payments.get(previousId) : undefined;
  if (previous && (previous.status === "PENDING" || previous.status === "SUCCESS")) {
    const statusCode = previous.status === "SUCCESS" ? 200 : 202;
    return res.status(statusCode).json(publicPayment(req, previous));
  }

  const payment = {
    id: crypto.randomUUID(),
    phone,
    amount,
    reference,
    status: "PENDING",
    createdAt: Date.now(),
  };
  payments.set(payment.id, payment);
  paymentIdByReference.set(reference, payment.id);

  try {
    const daraja = await initiateStkPush({ phone, amount, reference });
    payment.checkoutRequestId = daraja.CheckoutRequestID;
    paymentIdByCheckoutId.set(payment.checkoutRequestId, payment.id);
    return res.status(202).json(publicPayment(req, payment));
  } catch (error) {
    payment.status = "FAILED";
    payment.message = "Could not start the M-PESA prompt";
    return res.status(502).json({ message: payment.message });
  }
});

app.get("/mpesa/payments/:paymentId", (req, res) => {
  const payment = payments.get(req.params.paymentId);
  if (!payment) return res.status(404).json({ message: "Payment was not found" });
  return res.json(publicPayment(req, payment));
});

app.post("/mpesa/callback", (req, res) => {
  const callback = req.body?.Body?.stkCallback;
  if (!callback?.CheckoutRequestID) {
    return res.status(400).json({ message: "Invalid callback payload" });
  }

  const paymentId = paymentIdByCheckoutId.get(callback.CheckoutRequestID);
  const payment = paymentId ? payments.get(paymentId) : undefined;
  if (payment) {
    if (Number(callback.ResultCode) === 0) {
      const items = callback.CallbackMetadata?.Item ?? [];
      const fields = Object.fromEntries(
        items.filter((item) => item?.Name).map((item) => [item.Name, item.Value]),
      );
      payment.status = "SUCCESS";
      payment.receipt = String(fields.MpesaReceiptNumber ?? "");
      payment.confirmedAmount = fields.Amount;
      payment.confirmedPhone = fields.PhoneNumber;
      payment.transactionDate = fields.TransactionDate;
      payment.message = undefined;
    } else {
      payment.status = "FAILED";
      payment.message = String(callback.ResultDesc || "Payment was not completed");
    }
  }

  // Acknowledge valid Daraja callbacks quickly; never wait for the Android app here.
  return res.json({ ResultCode: 0, ResultDesc: "Accepted" });
});

setInterval(() => {
  const cutoff = Date.now() - 24 * 60 * 60 * 1000;
  for (const [id, payment] of payments) {
    if (payment.createdAt < cutoff) {
      payments.delete(id);
      paymentIdByReference.delete(payment.reference);
      if (payment.checkoutRequestId) paymentIdByCheckoutId.delete(payment.checkoutRequestId);
    }
  }
}, 60 * 60 * 1000).unref();

const port = Number(process.env.PORT || 8080);
app.listen(port, () => {
  console.log(`M-PESA server listening on port ${port}`);
});
