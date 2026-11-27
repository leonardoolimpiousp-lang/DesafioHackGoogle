import type { Metadata, Viewport } from "next";
import { Atkinson_Hyperlegible_Next, Atkinson_Hyperlegible_Mono } from "next/font/google";
import Link from "next/link";
import "./globals.css";

const sans = Atkinson_Hyperlegible_Next({ subsets: ["latin"], display: "swap", variable: "--font-sans" });
const mono = Atkinson_Hyperlegible_Mono({ subsets: ["latin"], display: "swap", variable: "--font-mono" });

export const metadata: Metadata = {
  title: { default: "VacinAI", template: "%s · VacinAI" },
  description:
    "Assistente para profissionais da sala de vacina: respostas com seção e página do Manual de Normas e Procedimentos para Vacinação.",
};

export const viewport: Viewport = { width: "device-width", initialScale: 1 };

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="pt-BR" className={`${sans.variable} ${mono.variable}`}>
      <body>
        <a className="skip-link" href="#conteudo">
          Pular para o conteúdo
        </a>
        <div className="app-shell">
          <header className="app-header">
            <Link href="/" className="brand">
              VacinAI
            </Link>
          </header>
          <main id="conteudo" className="app-main" tabIndex={-1}>
            {children}
          </main>
          <footer className="app-footer">
            VacinAI — projeto de hackathon, sem vínculo com o Ministério da Saúde. Fonte: Manual de Normas e
            Procedimentos para Vacinação, 2ª ed. rev., 2024.
          </footer>
        </div>
      </body>
    </html>
  );
}
