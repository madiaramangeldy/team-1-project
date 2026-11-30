import { useEffect, useState, useCallback } from 'react';
import { api } from '../api.js';
const days = ['Жексенбі','Дүйсенбі','Сейсенбі','Сәрсенбі','Бейсенбі','Жұма','Сенбі'];
function dayName(date) { return days[new Date(date+'T12:00:00').getDay()] || date; }
export default function WeatherCard({ region }) {
 const [state,setState]=useState({loading:true});
 const [revision,setRevision]=useState(0);
 const retry=useCallback(()=>setRevision(n=>n+1),[]);
 useEffect(()=>{let active=true; let seq=0;
 const load=()=>{const id=++seq; setState(old=>({...old,loading:true})); api.weather(region).then(data=>{if(active&&id===seq)setState({data,loading:false,received:new Date()});}).catch(()=>{if(active&&id===seq)setState({loading:false,error:true});});};
 load(); const timer=setInterval(load,15*60*1000); return()=>{active=false;clearInterval(timer);};
 },[region,revision]);
 const w=state.data; const forecast=Array.isArray(w?.days)?w.days:[];
 return <section className="weather-studio" aria-label="Ауа райы">
 <div className="weather-top"><div><span className="weather-eyebrow">АГРОМЕТЕО · OPEN-METEO</span><h2>{region} — ауа райы</h2><p>Жеткізу мен дала жұмыстарын жоспарлаңыз</p></div><button type="button" onClick={retry} disabled={state.loading} className="weather-refresh">↻ Жаңарту</button></div>
 <div aria-live="polite">{state.loading&&!w?<p>Болжам жүктелуде…</p>:!w?.available||!forecast.length?<p>{w?.message||'Ауа райы уақытша қолжетімсіз. Қайта көріңіз.'}</p>:<><div className="weather-grid">{forecast.map((d,i)=><article key={d.date} className={i===0?'weather-tile today':'weather-tile'}><span>{d.date===new Intl.DateTimeFormat('en-CA',{timeZone:'Asia/Almaty',year:'numeric',month:'2-digit',day:'2-digit'}).format(new Date())?'Бүгін':dayName(d.date)}</span><small>{d.date}</small><div className="weather-temp">{Math.round(d.tempMax)}° <small>/ {Math.round(d.tempMin)}°C</small></div><div className="nova-tempbar" aria-hidden="true"/><div className="weather-rain"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7" aria-hidden="true"><path d="M12 3C9 8 5 12 5 15a7 7 0 0 0 14 0c0-3-4-7-7-12Z"/></svg> Жауын-шашын: {d.precipitationMm} мм</div></article>)}</div>{(w.advice||[]).map((tip,i)=><p className="weather-advice" key={i}>{tip}</p>)}<div className="weather-source">{w.stale?'Кэштегі болжам · '+(w.message||'Жаңа дерек алынбады'):'API жауабы алынды: '+state.received?.toLocaleTimeString('kk-KZ')} · <a href="https://open-meteo.com/" target="_blank" rel="noreferrer">Дереккөзі: Open-Meteo</a></div></>}</div>
 </section>;
}
