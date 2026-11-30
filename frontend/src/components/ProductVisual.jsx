import { lookOf } from '../format.js';

/** Өнім суреті: фото болса — фото, болмаса санатқа сай түсті фон мен белгі */
export default function ProductVisual({ product, large = false, children }) {
  const [icon, tone] = lookOf(product.category, product.name);
  return (
    <div className={`visual ${tone} ${large ? 'visual-large' : ''}`}>
      {product.photoUrl ? <img src={product.photoUrl} alt={product.name} /> : <span>{icon}</span>}
      {children}
    </div>
  );
}
