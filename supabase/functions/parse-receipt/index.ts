// Mirrored local reference for deployed Supabase Edge Function: parse-receipt
// Note: Live version deployed on project sakuku-v2 (cxhtoeqspwjenuhcwwmy), verify_jwt: true.
import "jsr:@supabase/functions-js/edge-runtime.d.ts";

const MODEL = Deno.env.get("GEMINI_MODEL") ?? "gemini-3.5-flash-lite";
const GEMINI_API_KEY = Deno.env.get("GEMINI_API_KEY") ?? "";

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
    catatan: "Hasil pembacaan OCR (mode fallback)",
    is_prioritas: false,
    items: [],
  };
}

Deno.serve(async (req) => {
  try {
    const body = await req.json();
    const imageBase64: string = body.image_base64 ?? "";
    const mimeType: string = body.mime_type ?? "image/jpeg";
    const ocrText: string = body.ocr_text ?? "";
    const defaultKantong: string = body.default_kantong ?? "Tunai";

    if (!GEMINI_API_KEY) {
      return Response.json({
        mode: "fallback",
        warning: "GEMINI_API_KEY belum diatur di Supabase Secrets. Menggunakan parser lokal.",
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
          enum: ["Makan & Minum", "Transportasi", "Tagihan", "Belanja", "Kesehatan", "Gaji", "Bonus", "Lainnya"],
        },
        kantong: { type: "string", enum: ["Tunai", "Bank BCA", "GoPay", "OVO", "ShopeePay"] },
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
      return Response.json({
        mode: "fallback",
        warning: `Gemini API mengembalikan HTTP ${res.status}. Menggunakan parser lokal.`,
        receipt: localFallback(ocrText, defaultKantong),
      });
    }

    const payload = await res.json();
    const rawText = payload?.outputs?.[0]?.content?.[0]?.text ?? payload?.output_text ?? "{}";
    const parsed = JSON.parse(rawText) as ParsedReceipt;
    return Response.json({ mode: "gemini", warning: null, receipt: parsed });
  } catch (err) {
    return Response.json(
      { mode: "fallback", warning: String(err), receipt: localFallback("", "Tunai") },
      { status: 200 },
    );
  }
});
