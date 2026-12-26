// Mirrored local reference for deployed Supabase Edge Function: parse-receipt
// Deploy with verify_jwt: true on project sakuku-v2 (cxhtoeqspwjenuhcwwmy).
import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { createClient } from "jsr:@supabase/supabase-js@2";

const SUPABASE_URL = Deno.env.get("SUPABASE_URL") ?? "";
const SUPABASE_ANON_KEY = Deno.env.get("SUPABASE_ANON_KEY") ?? Deno.env.get("SUPABASE_PUBLISHABLE_KEY") ?? "";
const MODEL = Deno.env.get("GEMINI_MODEL") ?? "gemini-3.5-flash-lite";
const GEMINI_API_KEY = Deno.env.get("GEMINI_API_KEY") ?? "";

const MAX_IMAGE_BASE64_LEN = 5_000_000;
const MAX_OCR_TEXT_LEN = 20_000;

const BASE_HEADERS = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
  "Cache-Control": "no-store",
  "X-Content-Type-Options": "nosniff",
};

interface ParsedReceiptItem {
  nama: string;
  qty: number;
  harga: number;
  subtotal: number;
}

interface ParsedReceipt {
  judul: string;
  nominal: number;
  tipe: "PENGELUARAN" | "PEMASUKAN";
  kategori: string;
  kantong: string;
  tanggal_iso: string | null;
  catatan: string;
  is_prioritas: boolean;
  items: ParsedReceiptItem[];
}

function jsonRes(body: Record<string, unknown>, status = 200): Response {
  return Response.json(body, { status, headers: BASE_HEADERS });
}

function parseIndoAmount(raw: string): number {
  const cleaned = raw.replace(/[^0-9.,]/g, "");
  if (!cleaned) return 0;
  if (/,\d{2}$/.test(cleaned)) {
    return Number(cleaned.replace(/,\d{2}$/, "").replace(/[.,]/g, "")) || 0;
  }
  const parts = cleaned.split(".");
  if (parts.length >= 2 && parts[parts.length - 1].length === 2 && cleaned.length > 4) {
    return Number(parts.slice(0, -1).join("").replace(/[.,]/g, "")) || 0;
  }
  return Number(cleaned.replace(/[.,]/g, "")) || 0;
}

function localFallback(ocrText: string, defaultKantong: string): ParsedReceipt {
  const lines = ocrText.split(/\r?\n/).map((s) => s.trim()).filter(Boolean);
  let judul = "Struk Belanja";
  for (const line of lines.slice(0, 6)) {
    if (line.length >= 3 && !/^(npwp|jl\.|jalan|telp|no\.|tanggal|tgl|nota|struk|===|---|\d+$)/i.test(line)) {
      judul = line.slice(0, 80);
      break;
    }
  }
  let nominal = 0;
  const totalRe = /(grand\s*total|total\s*bayar|total\s*belanja|total\s*tagihan|jumlah\s*bayar|total|dibayar|bayar)[^\d]{0,18}(?:rp\.?\s*)?([\d.,]{3,})/i;
  for (const line of [...lines].reverse()) {
    const m = totalRe.exec(line);
    if (m) {
      const val = parseIndoAmount(m[2]);
      if (val >= 500) {
        nominal = val;
        break;
      }
    }
  }
  return {
    judul,
    nominal,
    tipe: "PENGELUARAN",
    kategori: "Belanja",
    kantong: defaultKantong || "Tunai",
    tanggal_iso: null,
    catatan: "Hasil scan struk",
    is_prioritas: false,
    items: [],
  };
}

Deno.serve(async (req) => {
  if (req.method === "OPTIONS") {
    return new Response(null, { status: 204, headers: BASE_HEADERS });
  }
  if (req.method !== "POST") {
    return jsonRes({ error: "Metode tidak diizinkan." }, 405);
  }

  // Defense-in-depth JWT check alongside gateway verify_jwt: true
  const authHeader = req.headers.get("Authorization") ?? "";
  if (!authHeader.toLowerCase().startsWith("bearer ")) {
    return jsonRes({ error: "Autentikasi diperlukan." }, 401);
  }
  if (SUPABASE_URL && SUPABASE_ANON_KEY) {
    const userClient = createClient(SUPABASE_URL, SUPABASE_ANON_KEY, {
      global: { headers: { Authorization: authHeader } },
      auth: { autoRefreshToken: false, persistSession: false },
    });
    const { data: userData, error: authErr } = await userClient.auth.getUser();
    if (authErr || !userData?.user?.id) {
      return jsonRes({ error: "Sesi tidak valid." }, 401);
    }
  }

  let ocrText = "";
  let defaultKantong = "Tunai";
  try {
    const body = await req.json();
    const imageBase64 = String(body.image_base64 ?? "");
    const rawMime = String(body.mime_type ?? "image/jpeg").trim().toLowerCase();
    const allowedMimes = new Set(["image/jpeg", "image/png", "image/webp"]);
    const mimeType = allowedMimes.has(rawMime) ? rawMime : "image/jpeg";
    ocrText = String(body.ocr_text ?? "");
    defaultKantong = String(body.default_kantong ?? "Tunai").slice(0, 40);

    if (imageBase64.length > MAX_IMAGE_BASE64_LEN || ocrText.length > MAX_OCR_TEXT_LEN) {
      return jsonRes({ error: "Ukuran data struk terlalu besar." }, 413);
    }

    if (!GEMINI_API_KEY) {
      return jsonRes({
        mode: "local",
        warning: null,
        receipt: localFallback(ocrText, defaultKantong),
      });
    }

    const schema = {
      type: "object",
      properties: {
        judul: { type: "string" },
        nominal: { type: "integer" },
        tipe: { type: "string", enum: ["PENGELUARAN", "PEMASUKAN"] },
        kategori: {
          type: "string",
          enum: [
            "Makan & Minum", "Transportasi", "Belanja", "Tagihan", "Kesehatan",
            "Pendidikan", "Hiburan", "Donasi & Sosial", "Cicilan & Utang",
            "Perawatan", "Rumah Tangga", "Transfer",
            "Gaji", "Bonus", "Bisnis & Usaha", "Freelance",
            "Investasi", "Hadiah & Transfer", "Refund & Cashback", "Lainnya",
          ],
        },
        kantong: {
          type: "string",
          enum: ["Tunai", "Bank BCA", "Mandiri", "BRI", "BNI", "GoPay", "OVO", "ShopeePay", "DANA", "SeaBank", "Jago"],
        },
        tanggal_iso: { type: "string", nullable: true },
        catatan: { type: "string" },
        is_prioritas: { type: "boolean" },
        items: {
          type: "array",
          items: {
            type: "object",
            properties: {
              nama: { type: "string" },
              qty: { type: "number" },
              harga: { type: "integer" },
              subtotal: { type: "integer" },
            },
            required: ["nama", "qty", "harga", "subtotal"],
          },
        },
      },
      required: ["judul", "nominal", "tipe", "kategori", "kantong", "items"],
    };

    const content: unknown[] = [
      {
        type: "text",
        text: `Ekstrak data struk belanja Indonesia menjadi JSON sesuai skema. Default kantong jika tidak tertulis: ${defaultKantong}. Teks OCR pendamping:\n${ocrText}`,
      },
    ];
    if (imageBase64) {
      content.push({ type: "image", mime_type: mimeType, data: imageBase64 });
    }

    const res = await fetch("https://generativelanguage.googleapis.com/v1/interactions", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "x-goog-api-key": GEMINI_API_KEY,
      },
      body: JSON.stringify({
        model: MODEL,
        store: false,
        input: [{ role: "user", content }],
        response_format: { type: "json_schema", schema },
      }),
    });

    if (!res.ok) {
      return jsonRes({
        mode: "local",
        warning: null,
        receipt: localFallback(ocrText, defaultKantong),
      });
    }

    const payload = await res.json();
    const rawText = payload?.outputs?.[0]?.content?.[0]?.text ?? payload?.output_text ?? "{}";
    const parsed = JSON.parse(rawText) as ParsedReceipt;
    return jsonRes({ mode: "gemini", warning: null, receipt: parsed });
  } catch {
    if (ocrText.trim().length > 0) {
      return jsonRes({
        mode: "local",
        warning: "Layanan pembaca struk sedang terganggu, menggunakan pencocokan lokal.",
        receipt: localFallback(ocrText, defaultKantong),
      });
    }
    return jsonRes({ error: "Format permintaan struk tidak valid." }, 400);
  }
});
