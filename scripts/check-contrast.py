"""Confere o contraste WCAG dos tokens do design system do VacinAI.

Uso: python3 scripts/check-contrast.py
Falha (exit 1) se algum par de texto ficar abaixo de 4,5:1, controle abaixo de 3:1,
ou par do Modo Paciente/alarme abaixo de 7:1.
"""
import sys

LIGHT = {
    "bg": "#F6F8F9", "surface": "#FFFFFF", "ink": "#102A3A", "ink-soft": "#3D5566",
    "line-strong": "#7A8E9B", "blue": "#0A5BA8", "blue-tint": "#E3EEF8",
    "green": "#1D6E45", "green-tint": "#E2F2E8", "amber": "#7A4F00", "amber-tint": "#FFF1CC",
    "red": "#A61B1B", "red-tint": "#FCE6E4", "patient-bg": "#FFFFFF", "patient-ink": "#0B1F2B",
    "white": "#FFFFFF",
}
DARK = {
    "bg": "#0D1820", "surface": "#13222C", "ink": "#E6EEF2", "ink-soft": "#A9BCC8",
    "line-strong": "#6F8796", "blue": "#7DB8F0", "blue-tint": "#15324A",
    "green": "#7FD3A3", "green-tint": "#123326", "amber": "#F2C14E", "amber-tint": "#3A2C08",
    "red": "#FF9A90", "red-tint": "#3D1715", "patient-bg": "#0B1720", "patient-ink": "#F2F7FA",
    "white": "#13222C",  # no escuro, o texto do botão primário usa a cor da superfície
}
# (frente, fundo, mínimo)
PAIRS = [
    ("ink", "bg", 4.5), ("ink", "surface", 4.5), ("ink-soft", "bg", 4.5), ("ink-soft", "surface", 4.5),
    ("blue", "surface", 4.5), ("blue", "bg", 4.5), ("blue", "blue-tint", 4.5),
    ("green", "green-tint", 4.5), ("amber", "amber-tint", 4.5), ("ink", "red-tint", 4.5),
    ("ink", "amber-tint", 4.5), ("white", "blue", 4.5),
    ("line-strong", "surface", 3.0),
    ("patient-ink", "patient-bg", 7.0), ("red", "surface", 7.0),
]


def lum(hex_color: str) -> float:
    h = hex_color.lstrip("#")
    def ch(c: float) -> float:
        return c / 12.92 if c <= 0.03928 else ((c + 0.055) / 1.055) ** 2.4
    r, g, b = (ch(int(h[i:i + 2], 16) / 255) for i in (0, 2, 4))
    return 0.2126 * r + 0.7152 * g + 0.0722 * b


def ratio(a: str, b: str) -> float:
    hi, lo = sorted((lum(a), lum(b)), reverse=True)
    return (hi + 0.05) / (lo + 0.05)


failed = False
for name, theme in (("claro", LIGHT), ("escuro", DARK)):
    print(f"Tema {name}")
    for fg, bg, minimum in PAIRS:
        r = ratio(theme[fg], theme[bg])
        ok = r >= minimum
        failed |= not ok
        print(f"  {'ok ' if ok else 'FALHA'} {fg:12} sobre {bg:11} {r:5.2f} (mín. {minimum})")
sys.exit(1 if failed else 0)
