/** Бос бет: не болып жатқанын және келесі қадамды түсіндіреді */
export default function EmptyState({ icon, title, children }) {
  return (
    <div className="card empty">
      <div className="big">{icon}</div>
      <h3>{title}</h3>
      {children && <div className="muted">{children}</div>}
    </div>
  );
}
