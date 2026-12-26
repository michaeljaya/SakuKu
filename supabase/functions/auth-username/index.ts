// Supabase Edge Function: auth-username
// Deploy with --no-verify-jwt so logged-out users can sign up or reset password via one-time recovery code.
// Passwords are handled directly by Supabase Auth (salted bcrypt). Recovery codes are stored SHA-256 hashed.
import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { createClient } from "jsr:@supabase/supabase-js@2";

const SUPABASE_URL = Deno.env.get("SUPABASE_URL") ?? "";
const SERVICE_ROLE_KEY = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
const USERNAME_RE = /^[a-z0-9._]{3,24}$/;
const SHA256_HEX_RE = /^[0-9a-f]{64}$/;

const BASE_HEADERS = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
  "Cache-Control": "no-store",
  "X-Content-Type-Options": "nosniff",
};

function jsonRes(body: Record<string, unknown>, status = 200): Response {
  return Response.json(body, { status, headers: BASE_HEADERS });
}

async function sha256Hex(value: string): Promise<string> {
  const bytes = new TextEncoder().encode(value);
  const digest = await crypto.subtle.digest("SHA-256", bytes);
  return Array.from(new Uint8Array(digest))
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
}

function timingSafeEqualHex(a: string, b: string): boolean {
  if (a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i++) {
    diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
  }
  return diff === 0;
}

function normalizeRecoveryCode(raw: string): string {
  return raw.toUpperCase().replace(/[^A-Z0-9]/g, "");
}

async function checkRateLimit(
  admin: ReturnType<typeof createClient>,
  keyMaterial: string,
  maxAttempts: number,
  windowSeconds: number,
): Promise<boolean> {
  const key = await sha256Hex(keyMaterial);
  const { data, error } = await admin.rpc("consume_auth_rate_limit", {
    p_key: key,
    p_max_attempts: maxAttempts,
    p_window_seconds: windowSeconds,
  });
  // Fail open only when migration 003 has not been applied yet (missing RPC)
  if (error) {
    if (error.message.toLowerCase().includes("could not find")) return true;
    return false;
  }
  return data === true;
}

Deno.serve(async (req) => {
  if (req.method === "OPTIONS") {
    return new Response(null, { status: 204, headers: BASE_HEADERS });
  }
  if (req.method !== "POST") {
    return jsonRes({ ok: false, error: "Metode tidak diizinkan." }, 405);
  }

  try {
    const body = await req.json();
    const action = String(body.action ?? "signup").trim().toLowerCase();
    const rawUsername = String(body.username ?? "").trim().toLowerCase();
    const trustedIp =
      req.headers.get("cf-connecting-ip")?.trim() ||
      req.headers.get("x-real-ip")?.trim() ||
      (req.headers.get("x-forwarded-for") ?? "unknown").split(",").map((s) => s.trim()).filter(Boolean).pop() ||
      "unknown";
    const clientIp = trustedIp;

    if (!USERNAME_RE.test(rawUsername)) {
      return jsonRes(
        { ok: false, error: "Username hanya boleh huruf, angka, titik, atau garis bawah (3 sampai 24 karakter)." },
        400,
      );
    }

    const admin = createClient(SUPABASE_URL, SERVICE_ROLE_KEY, {
      auth: { autoRefreshToken: false, persistSession: false },
    });

    if (action === "reset_password") {
      const recoveryCode = normalizeRecoveryCode(String(body.recovery_code ?? ""));
      const newPassword = String(body.new_password ?? "");

      if (recoveryCode.length !== 15 || !recoveryCode.startsWith("SKK")) {
        return jsonRes({ ok: false, error: "Username atau kode pemulihan tidak valid." }, 400);
      }
      if (newPassword.length < 6 || newPassword.length > 72) {
        return jsonRes({ ok: false, error: "Password harus 6 sampai 72 karakter." }, 400);
      }

      const ipAllowed = await checkRateLimit(admin, `reset:ip:${clientIp}`, 10, 900);
      const userAllowed = await checkRateLimit(admin, `reset:user:${rawUsername}`, 5, 900);
      if (!ipAllowed || !userAllowed) {
        return jsonRes({ ok: false, error: "Terlalu banyak percobaan. Coba lagi 15 menit lagi." }, 429);
      }

      const { data: profile, error: profErr } = await admin
        .from("profiles")
        .select("id")
        .eq("username", rawUsername)
        .maybeSingle();

      if (profErr || !profile?.id) {
        return jsonRes({ ok: false, error: "Username atau kode pemulihan tidak valid." }, 400);
      }

      const { data: storedHash, error: hashErr } = await admin.rpc("get_recovery_code_for_user", {
        p_user_id: profile.id,
      });

      if (hashErr) {
        if (hashErr.message.toLowerCase().includes("could not find")) {
          return jsonRes(
            { ok: false, error: "Fitur reset password belum aktif di server." },
            503,
          );
        }
        return jsonRes({ ok: false, error: "Gagal memverifikasi kode pemulihan." }, 500);
      }

      const candidateHash = await sha256Hex(recoveryCode);
      if (
        typeof storedHash !== "string" ||
        !SHA256_HEX_RE.test(storedHash) ||
        !timingSafeEqualHex(candidateHash, storedHash)
      ) {
        return jsonRes({ ok: false, error: "Username atau kode pemulihan tidak valid." }, 400);
      }

      const { error: updErr } = await admin.auth.admin.updateUserById(profile.id, {
        password: newPassword,
      });
      if (updErr) {
        return jsonRes({ ok: false, error: "Gagal memperbarui password. Coba lagi sebentar." }, 500);
      }

      // Single-use recovery code: mark consumed immediately after password reset.
      await admin.rpc("clear_recovery_code_for_user", { p_user_id: profile.id });

      return jsonRes({
        ok: true,
        message: "Password berhasil diatur ulang. Silakan masuk dengan password baru.",
      });
    }

    if (action !== "signup") {
      return jsonRes({ ok: false, error: "Aksi tidak dikenali." }, 400);
    }

    const password = String(body.password ?? "");
    const displayName = String(body.display_name ?? rawUsername).trim().slice(0, 40);
    const recoveryCodeHash = String(body.recovery_code_hash ?? "").trim().toLowerCase();

    if (password.length < 6 || password.length > 72) {
      return jsonRes({ ok: false, error: "Password harus 6 sampai 72 karakter." }, 400);
    }
    if (recoveryCodeHash && !SHA256_HEX_RE.test(recoveryCodeHash)) {
      return jsonRes({ ok: false, error: "Format kode pemulihan tidak valid." }, 400);
    }

    const signupIpAllowed = await checkRateLimit(admin, `signup:ip:${clientIp}`, 8, 900);
    const signupUserAllowed = await checkRateLimit(admin, `signup:user:${rawUsername}`, 5, 900);
    if (!signupIpAllowed || !signupUserAllowed) {
      return jsonRes({ ok: false, error: "Terlalu banyak percobaan. Coba lagi 15 menit lagi." }, 429);
    }

    const syntheticEmail = `${rawUsername}@users.sakuku.app`;

    const { data, error } = await admin.auth.admin.createUser({
      email: syntheticEmail,
      password,
      email_confirm: true,
      user_metadata: {
        username: rawUsername,
        display_name: displayName,
      },
    });

    if (error) {
      const msg = error.message.toLowerCase();
      if (msg.includes("already") || msg.includes("exists")) {
        return jsonRes({ ok: false, error: "Username sudah dipakai. Pilih username lain." }, 409);
      }
      return jsonRes({ ok: false, error: "Gagal membuat akun. Coba lagi sebentar." }, 400);
    }

    const uid = data.user?.id;
    if (!uid) {
      return jsonRes({ ok: false, error: "Gagal membuat akun. Coba lagi sebentar." }, 500);
    }

    const { error: profileErr } = await admin.from("profiles").upsert({
      id: uid,
      username: rawUsername,
      display_name: displayName,
    });

    if (profileErr) {
      // Roll back auth user so no orphan account remains without a profile row.
      await admin.auth.admin.deleteUser(uid);
      return jsonRes({ ok: false, error: "Gagal menyimpan profil akun. Coba lagi." }, 500);
    }

    let recoveryStored = false;
    if (recoveryCodeHash) {
      const { error: recErr } = await admin.rpc("store_recovery_code_for_user", {
        p_user_id: uid,
        p_hash: recoveryCodeHash,
      });
      recoveryStored = !recErr;
    }

    return jsonRes({
      ok: true,
      email: syntheticEmail,
      recovery_stored: recoveryStored,
      message: "Akun berhasil dibuat.",
    });
  } catch {
    return jsonRes({ ok: false, error: "Terjadi gangguan pada server." }, 500);
  }
});
