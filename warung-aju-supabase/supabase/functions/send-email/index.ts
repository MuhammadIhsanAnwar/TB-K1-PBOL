
import { Webhook } from "https://esm.sh/standardwebhooks@1.0.0";

const BREVO_API_URL = "https://api.brevo.com/v3/smtp/email";

type SupabaseEmailHookPayload = {
  user?: {
    email?: string;
  };
  email_data?: {
    token?: string;
    email_action_type?: string;
  };
};

function safeDiagnostic(value: unknown): string {
  const message = value instanceof Error ? value.message : String(value);
  return message
    .replace(/\b[A-Z0-9._%+-]+@[A-Z0-9.-]+\.[A-Z]{2,}\b/gi, "[email]")
    .replace(/\b[0-9]{6}\b/g, "[otp]")
    .replace(/Bearer\s+\S+/gi, "Bearer [redacted]")
    .replace(/\beyJ[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\b/g, "[token]")
    .replace(/\b(?:sb_publishable|sb_secret)_[A-Za-z0-9_-]+\b/gi, "[key]")
    .replace(/(password|token|secret|api[-_ ]?key)\s*[:=]\s*\S+/gi, "$1=[redacted]")
    .replace(/[\r\n]/g, " ")
    .slice(0, 500);
}

/**
 * Supabase Auth requires every Send Email Hook response, including errors, to
 * be JSON and to explicitly declare its content type.  Without this header
 * Auth rejects the hook response after the provider has already delivered the
 * email, which makes signup/recovery appear to fail in the desktop app.
 */
function hookResponse(body: Record<string, unknown>, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { "Content-Type": "application/json" },
  });
}

function hookError(status: number, message: string): Response {
  return hookResponse({
    error: {
      http_code: status,
      message,
    },
  }, status);
}

async function brevoErrorDescription(response: Response): Promise<string> {
  const body = await response.text();
  if (!body) return "empty response";

  try {
    const parsed: unknown = JSON.parse(body);
    if (typeof parsed === "object" && parsed !== null) {
      const error = parsed as { code?: unknown; message?: unknown; error?: unknown };
      const fields = [error.code, error.message, error.error]
        .filter((field): field is string => typeof field === "string");
      if (fields.length > 0) return safeDiagnostic(fields.join(": "));
    }
    return "non-descriptive JSON response";
  } catch (error) {
    if (!(error instanceof SyntaxError)) throw error;
    return "non-JSON error response";
  }
}

function escapeHtml(value: string): string {
  return value
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#039;");
}

function createEmailTemplate(
  token: string,
  email: string,
  action: "signup" | "recovery",
): { subject: string; htmlContent: string } {
  const isSignup = action === "signup";

  const subject = isSignup
    ? "Verifikasi Email Akun Warung Aju"
    : "Pemulihan Password Warung Aju";

  const heading = isSignup
    ? "Verifikasi Email Anda"
    : "Pemulihan Password";

  const description = isSignup
    ? "Gunakan kode OTP berikut untuk memverifikasi alamat email dan menyelesaikan pendaftaran akun Warung Aju."
    : "Kami menerima permintaan untuk mengatur ulang password akun Warung Aju. Gunakan kode OTP berikut untuk melanjutkan proses pemulihan.";

  const safeEmail = escapeHtml(email);

  const htmlContent = `
<!DOCTYPE html>
<html lang="id">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>${subject}</title>
</head>
<body style="margin:0;padding:0;background-color:#f5f5dc;font-family:Arial,Helvetica,sans-serif;color:#3e302b;">
  <table width="100%" cellpadding="0" cellspacing="0" role="presentation"
    style="background-color:#f5f5dc;padding:40px 16px;">
    <tr>
      <td align="center">
        <table width="100%" cellpadding="0" cellspacing="0" role="presentation"
          style="max-width:520px;background-color:#ffffff;border-radius:12px;overflow:hidden;">

          <tr>
            <td style="background-color:#5d4037;padding:30px 24px;text-align:center;">
              <h1 style="margin:0;color:#ffffff;font-size:27px;">
                Warung Aju
              </h1>
              <p style="margin:8px 0 0;color:#e8d9ca;font-size:13px;">
                Sistem Informasi Warung Aju
              </p>
            </td>
          </tr>

          <tr>
            <td style="padding:35px 30px 20px;">
              <h2 style="margin:0 0 16px;color:#5d4037;font-size:22px;">
                ${heading}
              </h2>

              <p style="font-size:14px;line-height:1.8;color:#655b56;">
                Halo,
              </p>

              <p style="font-size:14px;line-height:1.8;color:#655b56;">
                ${description}
              </p>

              <p style="font-size:13px;color:#82766f;margin-bottom:8px;">
                Alamat email:
                <strong>${safeEmail}</strong>
              </p>

              <div style="background-color:#f5f5dc;border:1px solid #e5d8cb;border-radius:10px;padding:22px;text-align:center;margin:25px 0;">
                <p style="margin:0 0 10px;font-size:12px;color:#82766f;letter-spacing:1px;">
                  KODE VERIFIKASI OTP
                </p>
                <div style="font-size:34px;font-weight:bold;letter-spacing:9px;color:#5d4037;">
                  ${escapeHtml(token)}
                </div>
              </div>

              <p style="font-size:13px;line-height:1.8;color:#655b56;">
                Masukkan kode tersebut pada aplikasi Warung Aju.
                Kode ini hanya berlaku dalam waktu terbatas.
              </p>

              <p style="font-size:13px;line-height:1.8;color:#655b56;">
                Jika Anda tidak merasa melakukan permintaan ini,
                abaikan email ini dan jangan berikan kode OTP kepada siapa pun.
              </p>
            </td>
          </tr>

          <tr>
            <td style="padding:20px 30px;background-color:#faf8f4;border-top:1px solid #eee5dc;text-align:center;">
              <p style="margin:0;font-size:12px;color:#82766f;">
                Email ini dikirim secara otomatis oleh Warung Aju.
              </p>
              <p style="margin:8px 0 0;font-size:12px;color:#a3978e;">
                &copy; ${new Date().getFullYear()} Warung Aju.
                All rights reserved.
              </p>
            </td>
          </tr>

        </table>
      </td>
    </tr>
  </table>
</body>
</html>`;

  return { subject, htmlContent };
}

Deno.serve(async (req: Request) => {
  if (req.method !== "POST") {
    return hookError(405, "Method not allowed");
  }

  try {
    const brevoApiKey = Deno.env.get("BREVO_API_KEY");
    const fromEmail = Deno.env.get("FROM_EMAIL");
    const fromName = Deno.env.get("FROM_NAME");
    const hookSecret = Deno.env.get("SEND_EMAIL_HOOK_SECRET");

    if (!brevoApiKey || !fromEmail || !fromName || !hookSecret) {
      console.error("Required environment configuration is missing.");

      return hookError(500, "Server configuration error");
    }

    // Verify the Supabase Auth webhook signature.
    const secret = hookSecret.replace(/^v1,whsec_/, "");
    const webhook = new Webhook(secret);

    const payload = await req.text();

    const headers = Object.fromEntries(req.headers.entries());

    let verifiedPayload: SupabaseEmailHookPayload;
    try {
      verifiedPayload = webhook.verify(payload, headers) as SupabaseEmailHookPayload;
    } catch {
      console.error("Supabase Send Email Hook signature or payload verification failed.");
      return hookError(400, "Invalid signed webhook payload");
    }

    const email = verifiedPayload.user?.email;
    const token = verifiedPayload.email_data?.token;
    const action = verifiedPayload.email_data?.email_action_type;

    if (typeof email !== "string" || !email.trim()
      || typeof token !== "string" || !/^[0-9]{6}$/.test(token)) {
      return hookError(400, "Invalid email payload");
    }

    if (action !== "signup" && action !== "recovery") {
      console.error("Unsupported email action:", safeDiagnostic(action ?? "missing"));

      return hookError(400, "Unsupported email action");
    }

    const { subject, htmlContent } = createEmailTemplate(
      token,
      email,
      action,
    );

    // Send the email using Brevo Transactional Email API.
    let brevoResponse: Response;
    try {
      brevoResponse = await fetch(BREVO_API_URL, {
        method: "POST",
        headers: {
          "accept": "application/json",
          "content-type": "application/json",
          "api-key": brevoApiKey,
        },
        body: JSON.stringify({
          sender: {
            name: fromName,
            email: fromEmail,
          },
          to: [
            {
              email,
            },
          ],
          subject,
          htmlContent,
        }),
      });
    } catch (error) {
      console.error("Brevo API request failed:", safeDiagnostic(error));
      return hookError(503, "Email delivery temporarily unavailable");
    }

    if (!brevoResponse.ok) {
      let details = "response body unavailable";
      try {
        details = await brevoErrorDescription(brevoResponse);
      } catch (error) {
        console.error("Could not read Brevo error response:", safeDiagnostic(error));
      }
      console.error(
        "Brevo API returned HTTP status:",
        brevoResponse.status,
        "details:",
        details,
      );

      return hookError(brevoResponse.status >= 500 ? 503 : 502,
        "Email delivery failed");
    }

    return hookResponse({ message: "Email sent successfully." });

  } catch (error) {
    console.error(
      "Send email hook failed:",
      safeDiagnostic(error),
    );

    return hookError(500, "Webhook processing failed");
  }
});
