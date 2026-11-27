/**
 * Cliente Supabase do servidor com a chave PÚBLICA (anon) + RLS.
 * Nunca usar SUPABASE_SERVICE_ROLE_KEY no app: ela é só do script de ingestão local.
 */
import { createClient, type SupabaseClient } from "@supabase/supabase-js";
import { supabaseConfigurado } from "./config";

let cliente: SupabaseClient | null = null;

export function obterSupabaseAnon(): SupabaseClient | null {
  if (!supabaseConfigurado()) return null;
  if (!cliente) {
    cliente = createClient(process.env.NEXT_PUBLIC_SUPABASE_URL!, process.env.NEXT_PUBLIC_SUPABASE_ANON_KEY!, {
      auth: { persistSession: false, autoRefreshToken: false },
    });
  }
  return cliente;
}
