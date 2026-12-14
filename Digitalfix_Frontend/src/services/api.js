
const API_BASE_URL =
  (import.meta.env.VITE_API_BASE_URL ?? '').trim().replace(/\/+$/, '');

async function request(path, options = {}, token = null) {

  const headers = {
    'Content-Type': 'application/json',
    ...(options.headers || {}),
  };

  // TOKEN JWT DE MICROSOFT ENTRA ID
  if (token) {
    headers['Authorization'] = `Bearer ${token}`;
  }

  const response = await fetch(`${API_BASE_URL}${path}`, {
    ...options,
    headers
  });

  // MANEJO DE ERRORES
  if (!response.ok) {
    const message = await response.text();
    throw new Error(message || `Error ${response.status}`);
  }

  // RESPUESTAS SIN CONTENIDO
  if (response.status === 204) {
    return null;
  }

  // RESPUESTAS JSON O TEXTO
  const contentType =
    response.headers.get('content-type') || '';

  if (contentType.includes('application/json')) {
    return response.json();
  }

  return response.text();
}

// CONSTRUIR PARAMETROS DE CONSULTA
function buildQuery(params = {}) {

  const query = new URLSearchParams();

  Object.entries(params).forEach(([key, value]) => {

    if (
      value !== undefined &&
      value !== null &&
      value !== ''
    ) {
      query.append(key, value);
    }

  });

  const result = query.toString();

  return result ? `?${result}` : '';
}

export const api = {

  // =====================================
  // WORKORDERS
  // =====================================

  getWorkorders: (token) =>
    request('/api/workorders', {}, token),

  createWorkorder: (data, token) =>
    request('/api/workorders', {
      method: 'POST',
      body: JSON.stringify(data)
    }, token),

  updateStatus: (id, status, token) =>
    request(`/api/workorders/${id}/status`, {
      method: 'PUT',
      body: JSON.stringify({ status })
    }, token),

  // =====================================
  // CATALOG
  // =====================================

  getCatalog: (token) =>
    request('/api/catalog/services', {}, token),

  createCatalogItem: (data, token) =>
    request('/api/catalog/services', {
      method: 'POST',
      body: JSON.stringify(data)
    }, token),

  // =====================================
  // REPORTERIA - KAFKA
  // =====================================

  getKpis: (token, params = {}) =>
    request(
      `/api/report/kpis${buildQuery(params)}`,
      {},
      token
    ),

  getTopServices: (token, params = {}) =>
    request(
      `/api/report/top-services${buildQuery(params)}`,
      {},
      token
    ),

  // =====================================
  // AUDITORIA - KAFKA
  // =====================================

  getAudit: (token, params = {}) =>
    request(
      `/api/audit/eventos${buildQuery(params)}`,
      {},
      token
    ),

  getOrderTimeline: (ordenId, token) =>
    request(
      `/api/audit/ordenes/${encodeURIComponent(ordenId)}/timeline`,
      {},
      token
    ),

  // =====================================
  // NOTIFICACIONES - RABBITMQ
  // =====================================

  getNotificaciones: (token) =>
    request('/api/bff/notificaciones', {}, token),

  getNotificacionesNoLeidas: (token) =>
    request('/api/bff/notificaciones/no-leidas', {}, token),

  marcarNotificacionLeida: (id, token) =>
    request(`/api/bff/notificaciones/${id}/leida`, {
      method: 'PATCH'
    }, token),

};

export { API_BASE_URL };
