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
    const { app_id, device_id, device_label } = await req.json();
    if (app_id !== "cs16-android" || typeof device_id !== "string" ||
        !/^[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i.test(device_id)) {
      return Response.json({ error: "Invalid request" }, { status: 400, headers: cors });
    }

    const url = Deno.env.get("SUPABASE_URL")!;
    const serviceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;
    const db = createClient(url, serviceKey, { auth: { persistSession: false } });

    let { data: license, error } = await db.from("cs16_device_licenses")
      .select("id,status,expires_at")
      .eq("app_id", app_id).eq("device_id", device_id).maybeSingle();

    if (error) throw error;

    if (!license) {
      const inserted = await db.from("cs16_device_licenses").insert({
        app_id, device_id,
        device_label: typeof device_label === "string" ? device_label.slice(0, 80) : "Android device",
        status: "pending"
      }).select("id,status,expires_at").single();
      if (inserted.error) throw inserted.error;
      license = inserted.data;
      await db.from("cs16_license_events").insert({ license_id: license.id, app_id, device_id, event_type: "first_seen" });
    } else {
      await db.from("cs16_device_licenses").update({
        last_seen: new Date().toISOString(),
        device_label: typeof device_label === "string" ? device_label.slice(0, 80) : "Android device"
      }).eq("id", license.id);
    }

    const notExpired = !license.expires_at || new Date(license.expires_at).getTime() > Date.now();
    const allowed = license.status === "active" && notExpired;
    await db.from("cs16_license_events").insert({
      license_id: license.id, app_id, device_id,
      event_type: allowed ? "allowed_check" : license.status === "blocked" ? "blocked_check" : "pending_check"
    });

    return Response.json({
      allowed,
      status: license.status,
      message: allowed ? "License active" : license.status === "blocked" ? "This device is blocked" : "Waiting for license approval"
    }, { headers: { ...cors, "Cache-Control": "no-store" } });
  } catch (_error) {
    return Response.json({ error: "License service unavailable" }, { status: 503, headers: cors });
  }
});