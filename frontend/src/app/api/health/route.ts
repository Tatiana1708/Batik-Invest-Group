import { NextResponse } from "next/server";

// Route toujours dynamique : la reponse ne doit jamais etre servie depuis un cache.
export const dynamic = "force-dynamic";

export async function GET() {
  return NextResponse.json(
    {
      status: "ok",
      service: "batik-invest-web",
      timestamp: new Date().toISOString(),
    },
    { headers: { "Cache-Control": "no-store" } },
  );
}

export const HEAD = GET;
