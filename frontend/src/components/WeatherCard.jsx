import { useEffect, useState } from 'react';
import { api } from '../api.js';

/**
 * Сыртқы API (Open-Meteo): фермер өңірінің 3 күндік ауа райы және кеңес.
 * Сервис қолжетімсіз болса — бет құламайды, тек қысқа хабар шығады.
 */
export default function WeatherCard({ region }) {
  const [weather, setWeather] = useState(null);

  useEffect(() => {
    api.weather(region).then(setWeather).catch(() => setWeather({ available: false, message: 'Ауа райы жүктелмеді' }));
  }, [region]);

  if (!weather) return null;
  if (!weather.available) {
    return <div className="card weather muted">🌤️ {region}: {weather.message}</div>;
  }

  return (
    <div className="card weather">
      <strong>🌤️ {region} — ауа райы</strong>
      {weather.stale && <span className="badge badge-warn">{weather.message}</span>}
      <div className="weather-days">
        {weather.days.map((d) => (
          <div key={d.date} className="weather-day">
            <span>{new Date(d.date).toLocaleDateString('kk-KZ', { weekday: 'short', day: '2-digit', month: '2-digit' })}</span>
            <b>{d.tempMin < 0 ? '❄️' : d.precipitationMm >= 2 ? '🌧️' : '☀️'} {Math.round(d.tempMin)}…{Math.round(d.tempMax)}°C</b>
            {d.precipitationMm > 0 && <small>{d.precipitationMm} мм</small>}
          </div>
        ))}
      </div>
      {weather.advice.map((tip) => <p key={tip} className="hint">💡 {tip}</p>)}
    </div>
  );
}
