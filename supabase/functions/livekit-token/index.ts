import { createClient } from "npm:@supabase/supabase-js@2";
import { AccessToken } from "npm:livekit-server-sdk@2";

const corsHeaders = {
  "Access-Control-Allow-Origin": Deno.env.get("APP_ORIGIN") ?? "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: corsHeaders });
  if (req.method !== "POST") return reply({ error: "Method not allowed" }, 405);

  try {
    const authHeader = req.headers.get("Authorization");
    if (!authHeader?.startsWith("Bearer ")) return reply({ error: "Unauthorized" }, 401);

    const url = Deno.env.get("SUPABASE_URL");
    const anon = Deno.env.get("SUPABASE_ANON_KEY");
    const serviceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");
    const apiKey = Deno.env.get("LIVEKIT_API_KEY");
    const apiSecret = Deno.env.get("LIVEKIT_API_SECRET");
    const livekitUrl = Deno.env.get("LIVEKIT_URL");
    if (!url || !anon || !serviceKey || !apiKey || !apiSecret || !livekitUrl) {
      return reply({ error: "Server configuration incomplete" }, 503);
    }

    const userClient = createClient(url, anon, {
      global: { headers: { Authorization: authHeader } },
      auth: { persistSession: false, autoRefreshToken: false },
    });
    const { data: userData, error: userError } = await userClient.auth.getUser();
    if (userError || !userData.user) return reply({ error: "Unauthorized" }, 401);

    const body = await req.json().catch(() => ({}));
    const roomId = typeof body.roomId === "string" ? body.roomId : "";
    if (!roomId) return reply({ error: "roomId is required" }, 400);

    const admin = createClient(url, serviceKey, { auth: { persistSession: false } });
    const { data: room, error: roomError } = await admin
      .from("rooms").select("id,name,status,host_id,system_enabled").eq("id", roomId).maybeSingle();
    if (roomError || !room || room.status !== "open" || !room.system_enabled) {
      return reply({ error: "Room unavailable" }, 404);
    }

    const { data: membership } = await admin.from("room_members")
      .select("role").eq("room_id", roomId).eq("user_id", userData.user.id).maybeSingle();
    if (!membership && room.host_id !== userData.user.id) {
      return reply({ error: "Join the room before requesting audio access" }, 403);
    }

    const identity = userData.user.id;
    const token = new AccessToken(apiKey, apiSecret, {
      identity,
      name: userData.user.user_metadata?.display_name ?? "ALE Leave member",
      ttl: "15m",
    });
    token.addGrant({
      roomJoin: true,
      room: roomId,
      canPublish: membership?.role === "speaker" || membership?.role === "host" || room.host_id === identity,
      canSubscribe: true,
      canPublishData: true,
    });

    const jwt = await token.toJwt();
    return reply({ serverUrl: livekitUrl, token: jwt, roomId }, 200);
  } catch (_error) {
    return reply({ error: "Unable to create room token" }, 500);
  }
});

function reply(payload: Record<string, unknown>, status = 200) {
  return new Response(JSON.stringify(payload), {
    status,
    headers: { ...corsHeaders, "Content-Type": "application/json" },
  });
}
