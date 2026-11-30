/** Қате немесе сәтті әрекет туралы хабар (беттердің үстінде) */
export default function Message({ error, success }) {
  if (error) return <p className="alert alert-bad">{error}</p>;
  if (success) return <p className="alert alert-ok">{success}</p>;
  return null;
}
