"""A shared, zero-based scale for comparing model errors by length."""


def chart(groups):
    labels = []
    bars = []
    for i, (length, group) in enumerate(groups.items()):
        y = 153 + 64*i
        labels.append(f'<text x="40" y="{y+17}" fill="#fff">{length} m</text>')
        for model, color, dy in (("ideal", "#ffbe65", 0), ("finite", "#6be8ce", 24)):
            ms = group[model + "_ms"]
            if not 0 <= ms <= 60:
                raise ValueError("Reconsider the fixed chart bounds")
            width = ms*11
            bars.append(f'<rect x="150" y="{y+dy-11}" width="{width:.2f}" height="15" '
                        f'rx="3" fill="{color}"/>')
            bars.append(f'<text x="{width+162:.2f}" y="{y+dy+3}" fill="{color}">{ms:.2f}</text>')
    ticks = [f'<path d="M{x} 135v306" stroke="#36526a"/>'
             f'<text x="{x}" y="125" text-anchor="middle" fill="#c8dbec">{ms}</text>'
             for ms in range(0, 61, 10) for x in (150 + 11*ms,)]
    plot = "\n".join(ticks + labels + bars)
    return f"""<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 940 480" width="940" height="480" role="img" aria-labelledby="title desc">
<title id="title">Mean absolute difference between measured and predicted periods</title>
<desc id="desc">Nine recordings per length. At every length the lower bar, accounting for amplitude, shows a smaller discrepancy in milliseconds than the small-angle approximation above it.</desc>
<rect width="940" height="480" fill="#081628" rx="16"/>
<g font-family="DejaVu Sans, sans-serif" font-size="18">
<text x="40" y="48" font-size="27" font-weight="bold" fill="#fff">Mean absolute period difference (ms)</text>
<text x="40" y="83" fill="#ffbe65">Upper bar · Small angle</text>
<text x="300" y="83" fill="#6be8ce">Lower bar · Finite amplitude</text>
<text x="900" y="83" text-anchor="end" fill="#c8dbec">9 recordings per length</text>
{plot}
</g>
</svg>
"""
