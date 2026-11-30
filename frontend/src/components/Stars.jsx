/** Рейтинг жұлдыздары: 4.6 → ★★★★★ (жартысы дөңгелектенеді) */
export default function Stars({ value, count }) {
  if (value == null) return <span className="muted">Әзірге пікір жоқ</span>;
  const full = Math.round(Number(value));
  return (
    <span className="stars" title={`${value} / 5`}>
      {'★'.repeat(full)}<span className="off">{'★'.repeat(5 - full)}</span>
      <span className="muted"> {Number(value).toFixed(1)}{count != null && ` · ${count} пікір`}</span>
    </span>
  );
}
