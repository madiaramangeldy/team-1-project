/**
 * Backend-пен байланыс. Барлық сұраулар осы жерден өтеді.
 *
 * Backend қатені бірыңғай форматта қайтарады (GlobalExceptionHandler):
 *   { "code": "MIN_WEIGHT", "message": "Минималды салмақ — 5 кг", "status": 400, "fieldErrors": {} }
 * Сондықтан қатені бір жерде өңдеп, беттерге дайын мәтін береміз.
 *
 * JWT токен localStorage-та сақталады және әр сұрауға Authorization тақырыбымен қосылады.
 */

const BASE_URL = import.meta.env.VITE_API_URL || '/api';
const TOKEN_KEY = 'agromarket_token';

export class ApiError extends Error {
  constructor({ code, message, status, fieldErrors }) {
    super(message);
    this.code = code;
    this.status = status;
    this.fieldErrors = fieldErrors || {};
  }
}

/** Токен жарамсыз болса (401), AuthProvider осы функцияны тіркеп, пайдаланушыны шығарады */
let onUnauthorized = () => {};
export function setUnauthorizedHandler(handler) {
  onUnauthorized = handler;
}

async function send(path, { method = 'GET', body, raw = false } = {}) {
  const headers = {};
  const token = getToken();
  if (token) headers.Authorization = `Bearer ${token}`;

  // FormData (файл жүктеу) болса, Content-Type-ты браузер өзі қояды (multipart/form-data; boundary=...)
  const isForm = body instanceof FormData;
  if (body && !isForm) headers['Content-Type'] = 'application/json';

  let response;
  try {
    response = await fetch(`${BASE_URL}${path}`, {
      method,
      headers,
      body: body ? (isForm ? body : JSON.stringify(body)) : undefined,
    });
  } catch {
    throw new ApiError({ code: 'NETWORK', message: 'Сервермен байланыс жоқ', status: 0 });
  }

  if (response.status === 401 && token) onUnauthorized();

  if (!response.ok) {
    const data = await response.json().catch(() => null);
    throw new ApiError({ code: data?.code || 'HTTP_' + response.status, message: data?.message || 'Қате орын алды', status: response.status, fieldErrors: data?.fieldErrors || {} });
  }
  if (raw) return response;
  if (response.status === 204) return null;
  return response.json().catch(() => null);
}

const get = (path) => send(path);
const post = (path, body) => send(path, { method: 'POST', body });
const put = (path, body) => send(path, { method: 'PUT', body });
const del = (path) => send(path, { method: 'DELETE' });

function fileForm(file) {
  const form = new FormData();
  form.append('file', file);
  return form;
}

/** null/бос мәндерді алып тастап, query string жасау */
function query(params) {
  const clean = Object.fromEntries(Object.entries(params).filter(([, v]) => v !== '' && v != null && v !== false));
  const qs = new URLSearchParams(clean).toString();
  return qs ? `?${qs}` : '';
}

// ---------- Токен ----------

export function getToken() {
  return localStorage.getItem(TOKEN_KEY);
}

export function setToken(token) {
  if (token) localStorage.setItem(TOKEN_KEY, token);
  else localStorage.removeItem(TOKEN_KEY);
}

// ---------- API әдістері (Swagger-дегі эндпоинттермен бірдей) ----------

export const api = {
  health: () => get('/health'),

  // Auth (US-01)
  register: (form) => post('/auth/register', form),
  login: (email, password) => post('/auth/login', { email, password }),
  me: () => get('/auth/me'),
  updateMe: (profile) => put('/auth/me', profile),

  // Каталог (US-03, US-04)
  regions: () => get('/catalog/regions'),
  categories: () => get('/catalog/categories'),
  weather: (region) => get('/weather' + query({ region })),
  products: (params = {}) => get('/products' + query(params)),
  product: (id) => get(`/products/${id}`),
  farmer: (id) => get(`/farmers/${id}`),
  farmerReviews: (id) => get(`/farmers/${id}/reviews`),

  // Себет (US-05, US-06)
  cart: () => get('/cart'),
  addToCart: (productId, quantityKg) => post('/cart/items', { productId, quantityKg }),
  setCartQuantity: (productId, quantityKg) => put(`/cart/items/${productId}`, { quantityKg }),
  removeFromCart: (productId) => del(`/cart/items/${productId}`),

  // Тапсырыс және төлем (US-07 – US-10)
  previewOrder: (checkout) => post('/orders/preview', checkout),
  placeOrder: (checkout) => post('/orders', checkout),
  payOrder: (id) => post(`/orders/${id}/pay`),
  myOrders: () => get('/orders'),
  review: (subOrderId, rating, comment) => post('/reviews', { subOrderId, rating, comment }),

  // Хабарламалар (US-11)
  notifications: () => get('/notifications'),
  markRead: (id) => post(`/notifications/${id}/read`),

  // Фермер кабинеті (US-01, US-03, US-11, US-12)
  myProducts: () => get('/farmer/products'),
  createProduct: (product) => post('/products', product),
  updateProduct: (id, product) => put(`/products/${id}`, product),
  deleteProduct: (id) => del(`/products/${id}`),
  uploadPhoto: (id, file) => post(`/products/${id}/photo`, fileForm(file)),
  uploadDocument: (file) => post('/farmer/documents', fileForm(file)),
  farmerOrders: () => get('/farmer/orders'),
  farmerStats: () => get('/farmer/stats'),
  handOver: (subOrderId) => post(`/farmer/orders/${subOrderId}/hand-over`),

  // Модератор (US-02)
  pendingFarmers: () => get('/moderation/farmers/pending'),
  approveFarmer: (id) => post(`/moderation/farmers/${id}/approve`),
  rejectFarmer: (id, reason) => post(`/moderation/farmers/${id}/reject`, { reason }),
  /** Құжат токенмен ғана ашылады, сондықтан файлды өзіміз жүктеп, жаңа бетте көрсетеміз */
  openFarmerDocument: async (id) => {
    const response = await send(`/moderation/farmers/${id}/document`, { raw: true });
    const url = URL.createObjectURL(await response.blob());
    window.open(url, '_blank');
  },

  // Курьер (US-10, US-14)
  availableDeliveries: () => get('/courier/deliveries/available'),
  myDeliveries: () => get('/courier/deliveries'),
  takeDelivery: (id) => post(`/courier/deliveries/${id}/take`),
  pickUpDelivery: (id) => post(`/courier/deliveries/${id}/pick-up`),
  deliverDelivery: (id) => post(`/courier/deliveries/${id}/deliver`),
  confirmCash: (orderId) => post(`/courier/orders/${orderId}/confirm-cash`),
};
