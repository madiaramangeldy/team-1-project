import { useState } from 'react';
import { lookOf } from '../format.js';
const images = {'Көкөніс':'vegetables','Жеміс':'fruits','Сүт өнімдері':'dairy','Ет':'meat','Жұмыртқа':'eggs','Бал':'honey'};
export default function ProductVisual({ product, large = false, children }) {
 const [icon,tone] = lookOf(product.category,product.name);
 const [failed,setFailed] = useState([]);
 const fallback = images[product.category] && `/images/${images[product.category]}.webp`;
 const photo = [product.photoUrl,fallback].find(url=>url&&!failed.includes(url));
 return <div className={`visual ${tone} ${large?'visual-large':''}`}>
 {photo ? <img src={photo} alt={photo===fallback ? `${product.category} — санаттың иллюстрациясы` : product.name} loading="lazy" onError={()=>setFailed(prev=>[...prev,photo])}/> : <span>{icon}</span>}
 {photo && photo===fallback && <small className="illustration-label">Санат суреті</small>}{children}</div>;
}
