"""Numbers in a phrase (digits and ru/en number words) for the cleanup guard."""

import re
from dataclasses import dataclass

_RU_UNITS = {
    0: "ноль нуль нуля нулю",
    1: "один одна одно одну одного одной одному одним",
    2: "два две двух двум двумя",
    3: "три трёх трех трём трем тремя",
    4: "четыре четырёх четырех четырём четырем четырьмя",
    5: "пять пяти пятью",
    6: "шесть шести шестью",
    7: "семь семи семью",
    8: "восемь восьми восемью",
    9: "девять девяти девятью",
    10: "десять десяти десятью",
    11: "одиннадцать одиннадцати",
    12: "двенадцать двенадцати",
    13: "тринадцать тринадцати",
    14: "четырнадцать четырнадцати",
    15: "пятнадцать пятнадцати",
    16: "шестнадцать шестнадцати",
    17: "семнадцать семнадцати",
    18: "восемнадцать восемнадцати",
    19: "девятнадцать девятнадцати",
    20: "двадцать двадцати",
    30: "тридцать тридцати",
    40: "сорок сорока",
    50: "пятьдесят пятидесяти",
    60: "шестьдесят шестидесяти",
    70: "семьдесят семидесяти",
    80: "восемьдесят восьмидесяти",
    90: "девяносто девяноста",
    100: "сто ста",
    200: "двести двухсот",
    300: "триста трёхсот трехсот",
    400: "четыреста четырёхсот четырехсот",
    500: "пятьсот пятисот",
    600: "шестьсот шестисот",
    700: "семьсот семисот",
    800: "восемьсот восьмисот",
    900: "девятьсот девятисот",
    1000: "тысяча тысячи тысяч тысячу",
}
_EN = {
    0: "zero",
    1: "one",
    2: "two",
    3: "three",
    4: "four",
    5: "five",
    6: "six",
    7: "seven",
    8: "eight",
    9: "nine",
    10: "ten",
    11: "eleven",
    12: "twelve",
    13: "thirteen",
    14: "fourteen",
    15: "fifteen",
    16: "sixteen",
    17: "seventeen",
    18: "eighteen",
    19: "nineteen",
    20: "twenty",
    30: "thirty",
    40: "forty",
    50: "fifty",
    60: "sixty",
    70: "seventy",
    80: "eighty",
    90: "ninety",
    100: "hundred",
    1000: "thousand",
}

WORDS: dict[str, int] = {}
for value, forms in list(_RU_UNITS.items()) + list(_EN.items()):
    for form in forms.split():
        WORDS[form] = value

_TOKEN = re.compile(r"\d+(?:[.,]\d+)?|[a-zа-яё]+", re.IGNORECASE)

CORRECTION = re.compile(
    r"\b(нет|не|вернее|точнее|то есть|в смысле|ой|верней|no|i mean|sorry|actually|rather|make it)\b",
    re.IGNORECASE,
)


@dataclass
class Number:
    value: float
    start: int
    end: int


def _rank(value: int) -> int:
    if value >= 1000:
        return 3
    if value >= 100:
        return 2
    if value >= 10:
        return 1
    return 0


def extract(text: str) -> list[Number]:
    result: list[Number] = []
    group: list[int] = []
    group_start = group_end = 0
    last_rank = 99

    def close():
        nonlocal group, last_rank
        if group:
            total = 0
            current = 0
            for v in group:
                if v == 1000:
                    total += max(current, 1) * 1000
                    current = 0
                elif v == 100 and 0 < current < 10:
                    current *= 100
                else:
                    current += v
            result.append(Number(float(total + current), group_start, group_end))
        group = []
        last_rank = 99

    for match in _TOKEN.finditer(text):
        token = match.group(0)
        if token[0].isdigit():
            close()
            result.append(Number(float(token.replace(",", ".")), match.start(), match.end()))
            continue
        value = WORDS.get(token.lower())
        if value is None:
            close()
            continue
        rank = _rank(value)
        joinable = group and (
            value == 1000
            or (value == 100 and group[-1] < 10)
            or (rank < last_rank and not (10 <= group[-1] < 20))
        )
        if not joinable:
            close()
            group_start = match.start()
        group.append(value)
        group_end = match.end()
        last_rank = 2 if value == 100 else rank
    close()
    return result


def guard(raw: str, cleaned: str) -> tuple[bool, str]:
    """True if the cleaned text keeps every number, except ones the speaker corrected."""
    raw_numbers = extract(raw)
    out_values = [n.value for n in extract(cleaned)]
    remaining = list(out_values)
    for value in out_values:
        if value not in [n.value for n in raw_numbers]:
            return False, f"number {value:g} is not in the input"
    missing = []
    for number in raw_numbers:
        if number.value in remaining:
            remaining.remove(number.value)
        else:
            missing.append(number)
    if remaining:
        return False, "a number repeats more often than in the input"
    for number in missing:
        tail = raw[number.end :]
        marker = CORRECTION.search(tail)
        if not marker:
            return False, f"number {number.value:g} was dropped"
        after = raw[number.end + marker.end() :]
        if not any(n.value in out_values for n in extract(after)):
            return False, f"number {number.value:g} was dropped without a replacement"
    return True, ""
