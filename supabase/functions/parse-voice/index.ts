// Mirrored local reference for deployed Supabase Edge Function: parse-voice
// Deploy with verify_jwt: true on project sakuku-v2 (cxhtoeqspwjenuhcwwmy).
import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { createClient } from "jsr:@supabase/supabase-js@2";

const SUPABASE_URL = Deno.env.get("SUPABASE_URL") ?? "";
const SUPABASE_ANON_KEY = Deno.env.get("SUPABASE_ANON_KEY") ?? Deno.env.get("SUPABASE_PUBLISHABLE_KEY") ?? "";
const MODEL = Deno.env.get("GEMINI_MODEL") ?? "gemini-3.5-flash-lite";
const GEMINI_API_KEY = Deno.env.get("GEMINI_API_KEY") ?? "";

const MAX_TRANSCRIPT_LEN = 2_000;

const BASE_HEADERS = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
  "Cache-Control": "no-store",
  "X-Content-Type-Options": "nosniff",
};

interface ParsedVoiceTx {
  judul: string;
  nominal: number;
  tipe: "PENGELUARAN" | "PEMASUKAN";
  kategori: string;
  kantong: string;
  catatan: string;
  is_prioritas: boolean;
}

function jsonRes(body: Record<string, unknown>, status = 200): Response {
  return Response.json(body, { status, headers: BASE_HEADERS });
}

function parseIndoAmount(raw: string): number {
  const cleaned = raw.replace(/[^0-9.,]/g, "").replace(/^[.,]+|[.,]+$/g, "");
  if (!cleaned) return 0;
  if (/[.,]\d{2}$/.test(cleaned)) {
    return Number(cleaned.replace(/[.,]\d{2}$/, "").replace(/[.,]/g, "")) || 0;
  }
  return Number(cleaned.replace(/[.,]/g, "")) || 0;
}

function detectKategori(low: string, tipe: "PENGELUARAN" | "PEMASUKAN"): string {
  if (tipe === "PEMASUKAN") {
    if (/\b(gaji|payroll|salary|upah|honor)\b/.test(low)) return "Gaji";
    if (/\b(bonus|thr|insentif|komisi|tip)\b/.test(low)) return "Bonus";
    if (/\b(bisnis|usaha|jualan|omzet|toko|dagang|penjualan|profit|laba)\b/.test(low)) return "Bisnis & Usaha";
    if (/\b(freelance|proyek|project|jasa|desain|coding|fee|konsultasi)\b/.test(low)) return "Freelance";
    if (/\b(investasi|dividen|saham|reksadana|deposito|bunga|crypto|return)\b/.test(low)) return "Investasi";
    if (/\b(refund|cashback|kembalian|reimburse|reimbursement|retur)\b/.test(low)) return "Refund & Cashback";
    if (/\b(hadiah|gift|angpao|dikasih|orang tua|kiriman|transfer masuk|dana masuk|uang masuk)\b/.test(low)) return "Hadiah & Transfer";
    return "Lainnya";
  }
  if (/\b(kesehatan|obat|apotek|kimia\s*farma|k-24|halodoc|klinik|dokter|rumah\s*sakit|rs|vitamin|medis|berobat|gigi|dentist|lab)\b/.test(low)) return "Kesehatan";
  if (/\b(pendidikan|kuliah|ukt|spp|sekolah|kursus|les|buku|modul|kampus|seminar|bootcamp|ujian|alat\s*tulis|fotokopi|print|skripsi|gramedia)\b/.test(low)) return "Pendidikan";
  if (/\b(donasi|sedekah|zakat|infaq|infak|amal|sumbangan|bantuan|sosial|kado|patungan|kondangan)\b/.test(low)) return "Donasi & Sosial";
  if (/\b(cicilan|utang|hutang|kpr|paylater|kredit|pinjaman|angsuran|leasing|kartu\s*kredit)\b/.test(low)) return "Cicilan & Utang";
  if (/\b(hiburan|nonton|bioskop|cgv|xxi|netflix|spotify|youtube|disney|game|steam|mobile\s*legends|valorant|konser|karaoke|main|liburan|wisata|hotel)\b/.test(low)) return "Hiburan";
  if (/\b(perawatan|skincare|salon|barber|pangkas|cukur|spa|kosmetik|parfum|body\s*care|watsons|guardian|laundry|baju|celana|sepatu)\b/.test(low)) return "Perawatan";
  if (/\b(rumah\s*tangga|galon|gas|elpiji|sabun|deterjen|tisu|pel|sapu|perabot|ikea|furniture|dapur|beras|minyak\s*goreng|sembako|kontrakan)\b/.test(low)) return "Rumah Tangga";
  if (/\b(pln|listrik|token|pdam|(?:tagihan|bayar|rekening)\s*air|air\s*pdam|wifi|indihome|biznet|telkom|bpjs|pulsa|paket\s*data|kuota|tagihan|internet|sewa|kos|kost|iuran|pajak|stnk)\b/.test(low)) return "Tagihan";
  if (/\b(gojek|grab|goride|gocar|grabbike|grabcar|blue\s*bird|taxi|taksi|parkir|tol|pertamina|shell|bensin|bbm|pertalite|pertamax|kereta|krl|mrt|lrt|transjakarta|tiket|ojek|ojol|bus|travel|servis\s*motor|tambal\s*ban|cuci\s*mobil)\b/.test(low)) return "Transportasi";
  if (/\b(kopi|coffee|cafe|kafe|resto|restoran|warung|warteg|makan|nasi|mie|bakmi|ayam|bakso|soto|sate|ramen|udon|sushi|dimsum|bento|katsu|pizza|burger|pasta|martabak|seblak|geprek|drink|food|gofood|grabfood|shopeefood|starbucks|kfc|mcd|hokben|solaria|mixue|gacoan|bakery|roti|minum|tea|teh|boba|jajan|snack|sarapan|cemilan|dinner|lunch|makan\s*siang|makan\s*malam|kopi\s*kenangan|fore)\b/.test(low)) return "Makan & Minum";
  if (/\b(indomaret|alfamart|alfamidi|superindo|hypermart|transmart|familymart|lawson|shopee|tokopedia|lazada|blibli|uniqlo|mall|mart|belanja|beli|checkout|miniso|mr\.?diy|ace\s*hardware)\b/.test(low)) return "Belanja";
  if (/\b(transfer|tf|kirim\s*uang|kirim\s*dana)\b/.test(low)) return "Transfer";
  return "Lainnya";
}

function localFallback(transcript: string, defaultKantong: string): ParsedVoiceTx[] {
  const parts = transcript
    .split(/\b(?:dan|sama|lalu|kemudian|serta)\b|;|(?<!\d),(?!\d)/i)
    .map((s) => s.trim())
    .filter(Boolean);
  const out: ParsedVoiceTx[] = [];
  for (const part of parts) {
    const low = part.toLowerCase();
    let nominal = 0;
    if (/\bsetengah\s+juta\b/.test(low)) nominal = 500_000;
    else if (/\bdua\s+ratus\s+ribu\b/.test(low)) nominal = 200_000;
    else if (/\bseratus\s+ribu\b/.test(low)) nominal = 100_000;
    else if (/\blima\s+puluh\s+ribu\b/.test(low)) nominal = 50_000;
    else if (/\b(?:satu\s+juta|sejuta)\b/.test(low)) nominal = 1_000_000;
    else if (/\bgocap\b/.test(low)) nominal = 50_000;
    else if (/\bcepek\b/.test(low)) nominal = 100_000;
    else if (/\bnoban\b/.test(low)) nominal = 20_000;
    else if (/\bceban\b/.test(low)) nominal = 10_000;
    else if (/\bgoceng\b/.test(low)) nominal = 5_000;
    else if (/\bseceng\b/.test(low)) nominal = 1_000;
    else if (/\bgopek\b/.test(low)) nominal = 500;
    else {
      const m = /(?:(?:\brp\.?|\bidr\.?)\s*|\b)(\d+(?:[.,]\d+)?)\s*(juta|jt|ribu|rb|k)\b/i.exec(low);
      if (m) {
        const base = Number(m[1].replace(",", ".")) || 0;
        nominal = /juta|jt/i.test(m[2]) ? Math.round(base * 1_000_000) : Math.round(base * 1_000);
      } else {
        const p = /(?:(?:\brp\.?|\bidr\.?)\s*|(?<![\p{L}\p{N}]))(\d{1,3}(?:[.,]\d{3})+(?:[.,]\d{2})?|\d{3,})(?:\s*,-)?(?![\p{L}\p{N}])/iu.exec(low);
        if (p) nominal = parseIndoAmount(p[1]);
      }
    }
    if (nominal <= 0) continue;
    const tipe = /\b(pemasukan|masuk|terima|dapat|gaji|bonus|dikasih|thr|cashback|refund|dividen|omzet|jualan|freelance|kiriman|honor|komisi|upah)\b/i.test(low)
      ? "PEMASUKAN"
      : "PENGELUARAN";
    const kantong = /gopay|go-pay|go\s*pay|gojek/i.test(low)
      ? "GoPay"
      : /shopeepay|shopee\s*pay|spay/i.test(low)
      ? "ShopeePay"
      : /\bovo\b/i.test(low)
      ? "OVO"
      : /\bdana\b/i.test(low)
      ? "DANA"
      : /seabank|sea\s*bank/i.test(low)
      ? "SeaBank"
      : /jago/i.test(low)
      ? "Jago"
      : /mandiri|livin/i.test(low)
      ? "Mandiri"
      : /brimo|\bbri\b/i.test(low)
      ? "BRI"
      : /wondr|\bbni\b/i.test(low)
      ? "BNI"
      : /\bbca\b|mybca|m-bca/i.test(low)
      ? "Bank BCA"
      : /tunai|cash|kontan/i.test(low)
      ? "Tunai"
      : defaultKantong || "Tunai";
    const cleanedTitle = part
      .replace(/\b(?:rp\.?|idr\.?)\s*\d+(?:[.,]\d+)*(?:\s*,-)?\s*(?:juta|jt|ribu|rb|k)?\b/gi, " ")
      .replace(/\b(pengeluaran|pemasukan|catat|catatkan|tambah|tambahkan|tolong|dong|nih|ya|pakai|pake|via|lewat|dari|dengan|menggunakan|untuk|buat|sebesar|nominal|judul|rp|rupiah|idr|uang|dana|saldo)\b/gi, " ")
      .replace(/\b(gopay|go-pay|go\s*pay|shopeepay|spay|shopee\s*pay|ovo|dana|seabank|sea\s*bank|jago|mandiri|livin|bri|brimo|bni|wondr|bca|bank\s*bca|bank|tunai|cash|kontan)\b/gi, " ")
      .replace(/\d{1,3}(?:[.,]\d{3})+(?:[.,]\d{2})?(?:\s*,-)?|\d+(?:[.,]\d+)?\s*(?:juta|jt|ribu|rb|k)?/gi, " ")
      .replace(/[.,:;!?"'-]+/g, " ")
      .replace(/\s+/g, " ")
      .trim();
    const judul = cleanedTitle.length >= 2
      ? (cleanedTitle.charAt(0).toUpperCase() + cleanedTitle.slice(1)).slice(0, 80)
      : (tipe === "PEMASUKAN" ? "Pemasukan" : "Pengeluaran");
    const kategori = detectKategori(low, tipe);
    out.push({
      judul,
      nominal,
      tipe,
      kategori,
      kantong,
      catatan: `Catatan suara: "${transcript.slice(0, 120)}"`,
      is_prioritas: tipe === "PENGELUARAN" && (kategori === "Tagihan" || kategori === "Kesehatan" || kategori === "Pendidikan"),
    });
  }
  return out;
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

  let transcript = "";
  let defaultKantong = "Tunai";
  try {
    const body = await req.json();
    transcript = String(body.transcript ?? "");
    defaultKantong = String(body.default_kantong ?? "Tunai").slice(0, 40);

    if (transcript.length > MAX_TRANSCRIPT_LEN) {
      return jsonRes({ error: "Transkrip suara terlalu panjang." }, 413);
    }

    if (!GEMINI_API_KEY) {
      return jsonRes({
        mode: "local",
        warning: null,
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
      return jsonRes({
        mode: "local",
        warning: null,
        transactions: localFallback(transcript, defaultKantong),
      });
    }

    const payload = await res.json();
    const rawText = payload?.outputs?.[0]?.content?.[0]?.text ?? payload?.output_text ?? "{}";
    const parsed = JSON.parse(rawText) as { transactions?: ParsedVoiceTx[] };
    return jsonRes({ mode: "gemini", warning: null, transactions: parsed.transactions ?? [] });
  } catch {
    if (transcript.trim().length > 0) {
      return jsonRes({
        mode: "local",
        warning: "Layanan pengurai sedang terganggu, menggunakan pencocokan lokal.",
        transactions: localFallback(transcript, defaultKantong),
      });
    }
    return jsonRes({ error: "Format permintaan suara tidak valid." }, 400);
  }
});
