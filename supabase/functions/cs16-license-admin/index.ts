import { createClient } from "https://esm.sh/@supabase/supabase-js@2.120.1";

const cors = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: cors });
  if (req.method !== "POST") return Response.json({ error: "POST required" }, { status: 405, headers: cors });

  try {
    const authHeader = req.headers.get("Authorization") || "";
    const token = authHeader.replace(/^Bearer\s+/i, "");
    if (!token) return Response.json({ error: "Unauthorized" }, { status: 401, headers: cors });

    const url = Deno.env.get("SUPABASE_URL")!;
    const serviceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;
    const admin = createClient(url, serviceKey, { auth: { persistSession: false } });
    const { data: authData, error: authError } = await admin.auth.getUser(token);
    if (authError || !authData.user || authData.user.app_metadata?.role !== "admin") {
      return Response.json({ error: "Admin access required" }, { status: 403, headers: cors });
    }

    const body = await req.json();
    if (body.action === "list") {
      const { data, error } = await admin.from("cs16_device_licenses")
        .select("id,device_id,device_label,status,first_seen,last_seen,expires_at,notes")
        .eq("app_id", "cs16-android").order("last_seen", { ascending: false }).limit(500);
      if (error) throw error;
      return Response.json({ devices: data }, { headers: cors });
    }

    if (body.action === "set_status" && typeof body.id === "string" &&
        ["active", "blocked", "pending"].includes(body.status)) {
      const update: Record<string, unknown> = { status: body.status };
      if (body.status === "active" && body.days && Number.isInteger(body.days) && body.days > 0 && body.days <= 3650) {
        update.expires_at = new Date(Date.now() + body.days * 86400000).toISOString();
      }
      const { data, error } = await admin.from("cs16_device_licenses")
        .update(update).eq("id", body.id).select("id,status,expires_at").single();
      if (error) throw error;
      await admin.from("cs16_license_events").insert({
        license_id: body.id, app_id: "cs16-android", device_id: body.device_id,
        event_type: "admin_" + body.status
      });
      return Response.json({ license: data }, { headers: cors });
    }

    return Response.json({ error: "Invalid action" }, { status: 400, headers: cors });
  } catch (_error) {
    return Response.json({ error: "Admin request failed" }, { status: 500, headers: cors });
  }
});