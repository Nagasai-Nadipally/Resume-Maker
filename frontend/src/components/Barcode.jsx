// Deterministic "barcode": same seed always renders the same bars.
// Purely visual — encodes nothing — but grounded in the report's own id/score
// so each ticket looks genuinely unique rather than decorative noise.
function seededBars(seed, count) {
  let x = 0;
  for (let i = 0; i < seed.length; i++) x = (x * 31 + seed.charCodeAt(i)) >>> 0;
  const bars = [];
  for (let i = 0; i < count; i++) {
    x = (x * 1103515245 + 12345) >>> 0;
    bars.push(1 + (x % 4)); // width 1–4
  }
  return bars;
}

export default function Barcode({ seed, height = 40, className = '' }) {
  const bars = seededBars(String(seed), 42);
  const gap = 2;
  let cursor = 0;
  const rects = bars.map((w, i) => {
    const x = cursor;
    cursor += w + gap;
    return <rect key={i} x={x} y={0} width={w} height={height} fill="currentColor" />;
  });
  return (
    <svg
      viewBox={`0 0 ${cursor} ${height}`}
      height={height}
      width="100%"
      preserveAspectRatio="none"
      className={className}
      role="img"
      aria-label="Report reference barcode"
    >
      {rects}
    </svg>
  );
}
