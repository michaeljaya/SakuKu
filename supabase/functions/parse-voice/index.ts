// Mirrored local reference for deployed Supabase Edge Function: parse-voice
// Note: Live version deployed on project sakuku-v2 (cxhtoeqspwjenuhcwwmy), verify_jwt: true.
import "jsr:@supabase/functions-js/edge-runtime.d.ts";

const MODEL = Deno.env.get("GEMINI_MODEL") ?? "gemini-3.5-flash-lite";
const GEMINI_API_KEY = Deno.env.get("GEMINI_API_KEY") ?? "";

interface ParsedVoiceTx {
  judul: string;
  nominal: number;
  tipe: "PENGELUARAN" | "PEMASUKAN";
  kategori: string;
  kantong: string;
  catatan: string;
  is_prioritas: boolean;
}

function localFallback(transcript: string, defaultKantong: string): ParsedVoiceTx[] {
  const parts = transcript.split(/\b(?:dan|sama|lalu|kemudian|serta)\b|,/i).map((s) => s.trim()).filter(Boolean);
  const out: ParsedVoiceTx[] = [];
  for (const part of parts) {
    const low = part.toLowerCase();
    let nominal = 0;
    if (/\bsetengah\s+juta\b/.test(low)) nominal = 500_000;
    else if (/\bgocap\b/.test(low)) nominal = 50_000;
    else if (/\bcepek\b/.test(low)) nominal = 100_000;
    else if (/\bseceng\b/.test(low)) nominal = 1_000;
    else if (/\bsejuta\b/.test(low)) nominal = 1_000_000;
    else {
      const m = /(\d+(?:[.,]\d+)?)\s*(juta|jt|ribu|rb|k)\b/i.exec(low);
      if (m) {
        const base = Number(m[1].replace(",", ".")) || 0;
        nominal = /juta|jt/i.test(m[2]) ? Math.round(base * 1_000_000) : Math.round(base * 1_000);
      } else {
        const p = /\b(\d{1,3}(?:[.,]\d{3})+|\d{3,})\b/.exec(low);
        if (p) nominal = Number(p[1].replace(/[.,]/g, "")) || 0;
      }
    }
    if (nominal <= 0) continue;
    const tipe = /\b(pemasukan|masuk|terima|dapat|gaji|bonus|dikasih|thr|cashback)\b/i.test(low)
      ? "PEMASUKAN"
      : "PENGELUARAN";
    const kantong = /gopay|go-pay/i.test(low)
      ? "GoPay"
      : /shopeepay|spay/i.test(low)
      ? "ShopeePay"
      : /ovo/i.test(low)
      ? "OVO"
      : /bca|bank/i.test(low)
      ? "Bank BCA"
      : /tunai|cash/i.test(low)
      ? "Tunai"
      : defaultKantong || "Tunai";
    out.push({
      judul: part.slice(0, 80),
      nominal,
      tipe,
      kategori: tipe === "PEMASUKAN" ? "Lainnya" : "Lainnya",
      kantong,
      catatan: `Input suara: "${transcript.slice(0, 120)}"`,
      is_prioritas: false,
    });
  }
  return out;
}

Deno.serve(async (req) => {
  try {
    const body = await req.json();
    const transcript: string = body.transcript ?? "";
    const defaultKantong: string = body.default_kantong ?? "Tunai";

    if (!GEMINI_API_KEY) {
      return Response.json({
        mode: "fallback",
        warning: "GEMINI_API_KEY belum diatur di Supabase Secrets. Menggunakan parser lokal.",
        transactions: localFallback(transcript, defaultKantong),
      });
    }

    const schema = {
      type: "object",
      properties: {
        transactions: {
          type: "array",
          items: {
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
              catatan: { type: "string" },
              is_prioritas: { type: "boolean" },
            },
            required: ["judul", "nominal", "tipe", "kategori", "kantong"],
          },
        },
      },
      required: ["transactions"],
    };

    const res = await fetch("https://generativelanguage.googleapis.com/v1/interactions", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "x-goog-api-key": GEMINI_API_KEY,
      },
      body: JSON.stringify({
        model: MODEL,
        store: false,
        input: [
          {
            role: "user",
            content: [
              {
                type: "text",
                text: `Urai transkrip suara keuangan bahasa Indonesia (bisa lebih dari satu transaksi, pahami slang seperti gocap=50000, cepek=100000, seceng=1000, setengah juta=500000). Kantong default: ${defaultKantong}.\nTranskrip: "${transcript}"`,
              },
            ],
          },
        ],
        response_format: { type: "json_schema", schema },
      }),
    });

    if (!res.ok) {
      return Response.json({
        mode: "fallback",
        warning: `Gemini API mengembalikan HTTP ${res.status}. Menggunakan parser lokal.`,
        transactions: localFallback(transcript, defaultKantong),
      });
    }

    const payload = await res.json();
    const rawText = payload?.outputs?.[0]?.content?.[0]?.text ?? payload?.output_text ?? "{}";
    const parsed = JSON.parse(rawText) as { transactions?: ParsedVoiceTx[] };
    return Response.json({ mode: "gemini", warning: null, transactions: parsed.transactions ?? [] });
  } catch (err) {
    return Response.json(
      { mode: "fallback", warning: String(err), transactions: localFallback("", "Tunai") },
      { status: 200 },
    );
  }
});
