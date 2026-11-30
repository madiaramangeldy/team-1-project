/** Сандар мен мәртебелерді адамға түсінікті түрде көрсету */

export function money(value) {
  return `${Number(value ?? 0).toLocaleString('ru-RU', { maximumFractionDigits: 2 })} ₸`;
}

export function kg(value) {
  return `${Number(value ?? 0).toLocaleString('ru-RU', { maximumFractionDigits: 2 })} кг`;
}

export function date(value) {
  return value ? new Date(value).toLocaleString('ru-RU', { dateStyle: 'short', timeStyle: 'short' }) : '';
}

export const ORDER_STATUS = {
  CREATED: { text: 'Төлем күтілуде', tone: 'warn' },
  AWAITING_CASH: { text: 'Қолма-қол күтілуде', tone: 'warn' },
  PAID: { text: 'Төленді', tone: 'ok' },
  PAYMENT_FAILED: { text: 'Төлем өтпеді', tone: 'bad' },
};

export const VERIFICATION = {
  PENDING: { text: 'Тексерілуде', tone: 'warn' },
  APPROVED: { text: 'Расталған', tone: 'ok' },
  REJECTED: { text: 'Бас тартылды', tone: 'bad' },
};

export const DELIVERY_METHODS = {
  PICKUP: 'Өзі алып кету',
  CITY_COURIER: 'Қала ішіндегі курьер',
  INTERCITY: 'Қалааралық жеткізу',
};

export const PAYMENT_METHODS = { CARD: 'Карта', CASH: 'Қолма-қол' };

export const DELIVERY_STATUS = { NEW: 'Жаңа', ASSIGNED: 'Курьер тағайындалды', PICKED_UP: 'Жолда', DELIVERED: 'Жеткізілді' };

export const ROLES = { BUYER: 'Сатып алушы', FARMER: 'Фермер', COURIER: 'Курьер', MODERATOR: 'Модератор' };

/** Фото жоқ өнімге санатына сай түс пен белгі */
export const CATEGORY_LOOK = {
  'Көкөніс': ['🥕', 'v-veg'],
  'Жеміс': ['🍎', 'v-fruit'],
  'Сүт өнімдері': ['🥛', 'v-dairy'],
  'Ет': ['🥩', 'v-meat'],
  'Жұмыртқа': ['🥚', 'v-egg'],
  'Бал': ['🍯', 'v-honey'],
};

/** Атауынан танылатын өнімдерге нақты белгі (қызанақ — 🍅, картоп — 🥔) */
const NAME_ICONS = [
  ['қызанақ', '🍅'], ['помидор', '🍅'], ['картоп', '🥔'], ['қияр', '🥒'], ['пияз', '🧅'], ['сәбіз', '🥕'],
  ['қырыққабат', '🥬'], ['бұрыш', '🫑'], ['алма', '🍎'], ['алмұрт', '🍐'], ['өрік', '🍑'], ['жүзім', '🍇'],
  ['қарбыз', '🍉'], ['қауын', '🍈'], ['сүт', '🥛'], ['ірімшік', '🧀'], ['бал', '🍯'], ['жұмыртқа', '🥚'],
];

export function lookOf(category, name = '') {
  const [icon, tone] = CATEGORY_LOOK[category] || ['🌾', 'v-other'];
  const lower = name.toLowerCase();
  const byName = NAME_ICONS.find(([word]) => lower.includes(word));
  return [byName ? byName[1] : icon, tone];
}

/** Маусымдық жеңілдік бүгін жұмыс істей ме */
export function seasonalActive(p) {
  const today = new Date().toISOString().slice(0, 10);
  return Boolean(p.seasonalDiscountPercent) && p.seasonalFrom <= today && today <= p.seasonalTo;
}
