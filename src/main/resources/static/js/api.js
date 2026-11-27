// Cliente mínimo para la API de CodaHertz.
// Guarda el JWT en localStorage y lo envía en el encabezado Authorization.

const TOKEN_KEY = 'codahertz.token';
const EMAIL_KEY = 'codahertz.email';

export const session = {
  get token() {
    return localStorage.getItem(TOKEN_KEY);
  },
  get email() {
    return localStorage.getItem(EMAIL_KEY);
  },
  save(token, email) {
    localStorage.setItem(TOKEN_KEY, token);
    localStorage.setItem(EMAIL_KEY, email);
  },
  clear() {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(EMAIL_KEY);
  },
};

const FALLBACK_BY_STATUS = {
  401: 'Tu sesión no es válida. Vuelve a entrar.',
  403: 'No tienes permiso para hacer esto.',
  404: 'No encontramos lo que buscabas.',
  409: 'No se pudo completar: hay datos duplicados o relacionados.',
};

function parse(text) {
  try {
    return JSON.parse(text);
  } catch {
    return text;
  }
}

// Convierte las respuestas de error del backend en un texto legible.
// El GlobalExceptionHandler responde { mensaje } o { mensaje, errores }.
function messageFrom(data, status) {
  if (data && typeof data === 'object') {
    if (data.errores && typeof data.errores === 'object') {
      const detalles = Object.values(data.errores).filter(Boolean);
      if (detalles.length) return detalles.join('. ');
    }
    const msg = data.mensaje || data.detail || data.message;
    if (msg) return msg;
  } else if (typeof data === 'string' && data.trim()) {
    return data;
  }
  return FALLBACK_BY_STATUS[status] ?? `Algo salió mal (error ${status}).`;
}

export async function api(path, { method = 'GET', body } = {}) {
  const headers = { Accept: 'application/json' };
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  if (session.token) headers.Authorization = `Bearer ${session.token}`;

  const res = await fetch(`/api${path}`, {
    method,
    headers,
    body: body !== undefined ? JSON.stringify(body) : undefined,
  });

  if (res.status === 204) return null;

  const text = await res.text();
  const data = text ? parse(text) : null;

  if (!res.ok) {
    const esLogin = path.startsWith('/auth/');
    if (res.status === 401 && !esLogin) {
      session.clear();
      window.dispatchEvent(new Event('session-expired'));
    }
    throw new Error(messageFrom(data, res.status));
  }
  return data;
}

export async function subirImagen(cancionId, archivo) {
  const fd = new FormData();
  fd.append('archivo', archivo);
  const headers = {};
  if (session.token) headers.Authorization = `Bearer ${session.token}`;

  const res = await fetch(`/api/canciones/${cancionId}/imagen`, { method: 'POST', headers, body: fd });
  const text = await res.text();
  const data = text ? parse(text) : null;
  if (!res.ok) throw new Error(messageFrom(data, res.status));
  return data;
}