import { useEffect, useState } from 'react';
import { api } from '../api.js';
import { money } from '../format.js';
import ProductVisual from '../components/ProductVisual.jsx';
import { Link } from 'react-router-dom';
import { useAuth } from '../auth.jsx';
export const categories = [['Көкөніс','vegetables'],['Жеміс','fruits'],['Сүт өнімдері','dairy'],['Ет','meat'],['Жұмыртқа','eggs'],['Бал','honey']];
export default function HomePage() {
 const { user } = useAuth();
 const [products,setProducts]=useState([]);
 useEffect(()=>{let active=true; api.products({page:1,size:4}).then(d=>{if(active)setProducts(d.items||[])}).catch(()=>{});return()=>{active=false}},[]);
 return <div className="agro-home">
  <section className="home-hero"><div className="home-content"><span className="home-kicker">AGROMARKET · QAZAQSTAN</span><h1>Фермерден тікелей —<br/>делдалсыз.</h1><p>Қазақстан фермерлерінің өнімдері. Даладан дастарқанға — делдалсыз.</p><div className="home-actions"><Link className="home-primary" to="/products">Өнімдерді көру →</Link>{(!user || user.role === 'FARMER') && <Link className="home-secondary" to={user ? '/farmer' : '/register?role=FARMER'}>{user ? 'Фермер кабинеті' : 'Фермер болу'}</Link>}</div></div><a className="home-scroll" href="#home-categories">Санаттарды көру ↓</a></section>
  <section className="home-section" id="home-categories"><div className="home-heading"><div><span className="home-label">01 / ӨНІМДЕР</span><h2>Өнім санаттары</h2></div><Link to="/products">Барлық өнімдер →</Link></div><div className="home-categories">{categories.map(([name,img])=><Link key={name} to={'/products?category='+encodeURIComponent(name)} className="home-category"><img src={'/images/'+img+'.webp'} alt={name} loading="lazy"/><span>{name} <b>↗</b></span></Link>)}</div></section>
  <section className="home-section"><div className="home-heading"><h2>Каталогтағы өнімдер</h2><Link to="/products">Барлығын көру →</Link></div><div className="grid">{products.map(p=><Link className="card product" key={p.id} to={`/products/${p.id}`}><ProductVisual product={p}/><div className="product-body"><h3>{p.name}</h3><p>{p.farmName}</p><strong>{money(p.pricePerKg)} / кг</strong></div></Link>)}</div>{!products.length&&<p>Өнімдер каталогта қолжетімді болғанда көрсетіледі.</p>}</section><section className="home-section home-intro"><span className="home-label">02 / ҚАЛАЙ ЖҰМЫС ІСТЕЙДІ</span><h2>Табиғи өнім. Сенімді таңдау.</h2><div className="home-benefits">{[['Өнімді таңдаңыз','Каталогтан қажетті өнімді іздеңіз.'],['Себетке қосыңыз','Қажетті салмақты және жеткізу тәсілін таңдаңыз.'],['Тапсырыс беріңіз','Тапсырыстың күйін жеке кабинеттен бақылаңыз.']].map(([title,desc],i)=><article key={title}><span>0{i+1}</span><h3>{title}</h3><p>{desc}</p></article>)}</div></section>
  <section className="home-bottom"><div><span className="home-kicker">03 / AGROMARKET</span><h2>Даладан дастарқанға.</h2><p>Фермерлер мен сатып алушыларды байланыстыратын платформа.</p><Link className="home-primary" to="/products">Каталогқа өту →</Link></div></section>
 </div>;
}
