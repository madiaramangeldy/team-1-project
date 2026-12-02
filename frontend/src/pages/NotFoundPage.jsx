import { Link } from 'react-router-dom';

export default function NotFoundPage() {
  return (
    <section>
      <h1>404</h1>
      <p>Мұндай бет жоқ. <Link to="/products">Каталогқа оралу</Link></p>
    </section>
  );
}
