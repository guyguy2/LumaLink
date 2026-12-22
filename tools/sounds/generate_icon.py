#!/usr/bin/env python3
"""Generate the 1024x1024 opaque RGB iOS AppIcon.png for Luma Link.

Renders a crisp SVG with luminous glow filters via rsvg-convert and strips any
alpha channel via ImageMagick so the output satisfies Apple App Store rules.
"""

from __future__ import annotations

import shutil
import struct
import subprocess
import tempfile
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[2]
DEFAULT_OUT = (
    REPO_ROOT
    / "iosApp"
    / "iosApp"
    / "Assets.xcassets"
    / "AppIcon.appiconset"
    / "AppIcon.png"
)

SVG_SOURCE = """<svg xmlns="http://www.w3.org/2000/svg" width="1024" height="1024" viewBox="0 0 1024 1024">
  <defs>
    <radialGradient id="bgGlow" cx="50%" cy="48%" r="68%">
      <stop offset="0%" stop-color="#19254A"/>
      <stop offset="52%" stop-color="#101833"/>
      <stop offset="100%" stop-color="#0B1020"/>
    </radialGradient>
    <radialGradient id="boardGlow" cx="50%" cy="45%" r="55%">
      <stop offset="0%" stop-color="#1A2952" stop-opacity="0.72"/>
      <stop offset="100%" stop-color="#0E152B" stop-opacity="0.92"/>
    </radialGradient>
    <radialGradient id="coralHalo" cx="50%" cy="50%" r="50%">
      <stop offset="0%" stop-color="#FF5C77" stop-opacity="0.75"/>
      <stop offset="55%" stop-color="#FF5C77" stop-opacity="0.22"/>
      <stop offset="100%" stop-color="#FF5C77" stop-opacity="0"/>
    </radialGradient>
    <radialGradient id="cyanHalo" cx="50%" cy="50%" r="50%">
      <stop offset="0%" stop-color="#00E5FF" stop-opacity="0.75"/>
      <stop offset="55%" stop-color="#00E5FF" stop-opacity="0.22"/>
      <stop offset="100%" stop-color="#00E5FF" stop-opacity="0"/>
    </radialGradient>
    <radialGradient id="amberHalo" cx="50%" cy="50%" r="50%">
      <stop offset="0%" stop-color="#FFB800" stop-opacity="0.75"/>
      <stop offset="55%" stop-color="#FFB800" stop-opacity="0.22"/>
      <stop offset="100%" stop-color="#FFB800" stop-opacity="0"/>
    </radialGradient>
    <filter id="glowSoft" x="-30%" y="-30%" width="160%" height="160%">
      <feGaussianBlur stdDeviation="24" result="blur"/>
      <feMerge>
        <feMergeNode in="blur"/>
      </feMerge>
    </filter>
    <filter id="glowMid" x="-25%" y="-25%" width="150%" height="150%">
      <feGaussianBlur stdDeviation="11" result="blur"/>
      <feMerge>
        <feMergeNode in="blur"/>
        <feMergeNode in="SourceGraphic"/>
      </feMerge>
    </filter>
  </defs>

  <!-- Opaque deep indigo canvas -->
  <rect x="0" y="0" width="1024" height="1024" fill="#0B1020"/>
  <rect x="0" y="0" width="1024" height="1024" fill="url(#bgGlow)"/>

  <!-- Subtle outer architectural grid lines -->
  <g stroke="#22325C" stroke-opacity="0.34" stroke-width="2">
    <line x1="170" y1="0" x2="170" y2="1024"/>
    <line x1="398" y1="0" x2="398" y2="1024"/>
    <line x1="626" y1="0" x2="626" y2="1024"/>
    <line x1="854" y1="0" x2="854" y2="1024"/>
    <line x1="0" y1="170" x2="1024" y2="170"/>
    <line x1="0" y1="398" x2="1024" y2="398"/>
    <line x1="0" y1="626" x2="1024" y2="626"/>
    <line x1="0" y1="854" x2="1024" y2="854"/>
  </g>

  <!-- Soft recessed 3x3 board frame -->
  <rect x="136" y="136" width="752" height="752" rx="136" fill="url(#boardGlow)" stroke="#2A3E73" stroke-opacity="0.58" stroke-width="4"/>

  <!-- Subtle 3x3 cell tiles -->
  <g fill="#121C38" fill-opacity="0.72" stroke="#243563" stroke-opacity="0.55" stroke-width="2">
    <rect x="186" y="186" width="196" height="196" rx="44"/>
    <rect x="414" y="186" width="196" height="196" rx="44"/>
    <rect x="642" y="186" width="196" height="196" rx="44"/>
    <rect x="186" y="414" width="196" height="196" rx="44"/>
    <rect x="414" y="414" width="196" height="196" rx="44"/>
    <rect x="642" y="414" width="196" height="196" rx="44"/>
    <rect x="186" y="642" width="196" height="196" rx="44"/>
    <rect x="414" y="642" width="196" height="196" rx="44"/>
    <rect x="642" y="642" width="196" height="196" rx="44"/>
  </g>

  <!-- Cell centers: (284, 284), (512, 284), (740, 284) / row 2: 512 / row 3: 740 -->
  <!-- Wide soft outer glow pass -->
  <g fill="none" stroke-linecap="round" stroke-linejoin="round" filter="url(#glowSoft)">
    <path d="M284,284 L284,424 Q284,512 372,512 L512,512" stroke="#FF5C77" stroke-width="84" stroke-opacity="0.65"/>
    <path d="M512,284 L652,284 Q740,284 740,372 L740,512" stroke="#00E5FF" stroke-width="84" stroke-opacity="0.65"/>
    <path d="M284,740 L740,740" stroke="#FFB800" stroke-width="84" stroke-opacity="0.62"/>
  </g>

  <!-- Crisp glowing core pipes -->
  <g fill="none" stroke-linecap="round" stroke-linejoin="round" filter="url(#glowMid)">
    <path d="M284,284 L284,424 Q284,512 372,512 L512,512" stroke="#FF5C77" stroke-width="64"/>
    <path d="M512,284 L652,284 Q740,284 740,372 L740,512" stroke="#00E5FF" stroke-width="64"/>
    <path d="M284,740 L740,740" stroke="#FFB800" stroke-width="64"/>
  </g>

  <!-- Delicate inner glass specular filament -->
  <g fill="none" stroke="#FFFFFF" stroke-linecap="round" stroke-linejoin="round">
    <path d="M284,284 L284,424 Q284,512 372,512 L512,512" stroke-width="18" stroke-opacity="0.46"/>
    <path d="M512,284 L652,284 Q740,284 740,372 L740,512" stroke-width="18" stroke-opacity="0.46"/>
    <path d="M284,740 L740,740" stroke-width="18" stroke-opacity="0.48"/>
  </g>

  <!-- Endpoint luminous halos -->
  <g>
    <circle cx="284" cy="284" r="106" fill="url(#coralHalo)"/>
    <circle cx="512" cy="512" r="106" fill="url(#coralHalo)"/>
    <circle cx="512" cy="284" r="106" fill="url(#cyanHalo)"/>
    <circle cx="740" cy="512" r="106" fill="url(#cyanHalo)"/>
    <circle cx="284" cy="740" r="106" fill="url(#amberHalo)"/>
    <circle cx="740" cy="740" r="106" fill="url(#amberHalo)"/>
  </g>

  <!-- Crisp endpoint nodes -->
  <g>
    <circle cx="284" cy="284" r="62" fill="#FF5C77"/>
    <circle cx="284" cy="284" r="28" fill="#FFF3F5"/>
    <circle cx="512" cy="512" r="62" fill="#FF5C77"/>
    <circle cx="512" cy="512" r="28" fill="#FFF3F5"/>

    <circle cx="512" cy="284" r="62" fill="#00E5FF"/>
    <circle cx="512" cy="284" r="28" fill="#F0FDFF"/>
    <circle cx="740" cy="512" r="62" fill="#00E5FF"/>
    <circle cx="740" cy="512" r="28" fill="#F0FDFF"/>

    <circle cx="284" cy="740" r="62" fill="#FFB800"/>
    <circle cx="284" cy="740" r="28" fill="#FFFBF0"/>
    <circle cx="740" cy="740" r="62" fill="#FFB800"/>
    <circle cx="740" cy="740" r="28" fill="#FFFBF0"/>
  </g>
</svg>
"""


def inspect_png(path: Path) -> tuple[int, int, int, int]:
    """Read PNG IHDR chunk and return (width, height, bit_depth, color_type)."""
    data = path.read_bytes()
    if data[:8] != b"\x89PNG\r\n\x1a\n":
        raise ValueError(f"{path} is not a valid PNG file")
    ihdr_len = struct.unpack(">I", data[8:12])[0]
    if data[12:16] != b"IHDR" or ihdr_len != 13:
        raise ValueError(f"{path} has an invalid IHDR chunk")
    width, height, bit_depth, color_type = struct.unpack(">IIBB", data[16:26])
    return width, height, bit_depth, color_type


def main() -> int:
    rsvg = shutil.which("rsvg-convert")
    magick = shutil.which("magick")
    if not rsvg or not magick:
        raise RuntimeError("Both rsvg-convert and magick are required on PATH.")

    DEFAULT_OUT.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory() as tmp:
        tmp_path = Path(tmp)
        svg_path = tmp_path / "icon.svg"
        rgba_png = tmp_path / "icon_rgba.png"
        svg_path.write_text(SVG_SOURCE, encoding="utf-8")

        subprocess.run(
            [rsvg, "-w", "1024", "-h", "1024", "-o", str(rgba_png), str(svg_path)],
            check=True,
        )
        subprocess.run(
            [
                magick,
                str(rgba_png),
                "-background",
                "#0B1020",
                "-alpha",
                "remove",
                "-alpha",
                "off",
                "-strip",
                f"PNG24:{DEFAULT_OUT}",
            ],
            check=True,
        )

    width, height, bit_depth, color_type = inspect_png(DEFAULT_OUT)
    size_bytes = DEFAULT_OUT.stat().st_size
    if (width, height, bit_depth, color_type) != (1024, 1024, 8, 2):
        raise ValueError(
            f"Unexpected PNG format: {width}x{height} depth={bit_depth} color_type={color_type}"
        )
    print(
        f"Generated {DEFAULT_OUT} ({width}x{height}, 8-bit RGB no-alpha, {size_bytes} bytes)"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
