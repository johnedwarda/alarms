"""Generates app/src/main/resources/holidays.txt from the `holidays` package (pip install holidays).

Run:  python tools/gen_holidays.py
Format, per country:
  #CC                      ISO country code
  Name 0|Name 1|...        holiday names, English where the package has it
  2026:0101.0,0106.1,...   one line per year: MMDD.nameIndex
Countries with hand-written rules in Holidays.kt are left out (India is kept, see below).
Re-run after `pip install -U holidays` to pick up corrections and extend YEARS.
"""
import pathlib
import re

import holidays

YEARS = range(2025, 2036)
# India stays in: its festivals fill the years past the DoPT table in Holidays.kt.
HAND_WRITTEN = {"DK", "FI", "DE", "NO", "SE", "GB", "US"}
OUT = pathlib.Path(__file__).resolve().parent.parent / "app/src/main/resources/holidays.txt"


def clean(name: str) -> str:
    # "(observed, estimated)", "(substituted from 01/26/2025)": the same holiday, so the same name.
    name = re.sub(r"\s*\([^)]*(?:estimated|observed|substitut|\d+/\d+)[^)]*\)", "", name, flags=re.I)
    name = re.sub(r"^(?:estimated|observed)\s+", "", name, flags=re.I)
    name = re.sub(r"\*", "", name)
    return name.replace("|", "/").strip()


def main() -> None:
    lines = []
    count = 0
    for code in sorted(holidays.list_supported_countries()):
        if len(code) != 2 or code in HAND_WRITTEN:
            continue
        langs = holidays.list_localized_countries().get(code, [])
        lang = next((l for l in (f"en_{code}", "en_US", "en_GB", "en") if l in langs), None)
        try:
            cal = holidays.country_holidays(code, years=YEARS, language=lang)
        except Exception as e:  # noqa: BLE001
            print("skip", code, e)
            continue
        names: list[str] = []
        per_year: dict[int, list[str]] = {y: [] for y in YEARS}
        for date in sorted(cal):
            for raw in cal.get_list(date):
                n = clean(raw)
                if not n:
                    continue
                if n not in names:
                    names.append(n)
                entry = f"{date.month:02d}{date.day:02d}.{names.index(n)}"
                if entry not in per_year[date.year]:
                    per_year[date.year].append(entry)
        if not names:
            continue
        lines.append(f"#{code}")
        lines.append("|".join(names))
        lines.extend(f"{y}:{','.join(v)}" for y, v in per_year.items() if v)
        count += 1
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text("\n".join(lines) + "\n", encoding="utf-8", newline="\n")
    print(count, "countries,", OUT.stat().st_size, "bytes ->", OUT)


if __name__ == "__main__":
    main()
