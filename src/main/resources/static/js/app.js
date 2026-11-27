import { api, session, subirImagen } from './api.js';

const PUBLIC_VIEWS = ['entrar', 'registro'];
const CALIFICACIONES_ACTIVAS = true;
const app = document.getElementById('app');
const nav = document.getElementById('nav');
const navUser = document.getElementById('nav-user');
const toastEl = document.getElementById('toast');
let routeId = 0;

// ---------- utilidades ----------

const esc = (v) =>
  String(v ?? '').replace(/[&<>"']/g, (c) => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;',
  })[c]);

const safeUrl = (u) => (/^(https?:\/\/|\/uploads\/)/i.test(u ?? '') ? u : null);

const go = (hash) => {
  if (location.hash === hash) route();
  else location.hash = hash;
};

function toast(msg) {
  toastEl.textContent = msg;
  toastEl.classList.add('show');
  clearTimeout(toast.timer);
  toast.timer = setTimeout(() => toastEl.classList.remove('show'), 3200);
}

const setErr = (el, msg = '') => { el.textContent = msg; };

const estrellas = (p) => {
  const n = Math.round(Number(p));
  return `${'★'.repeat(n)}${'☆'.repeat(5 - n)} ${Number(p).toFixed(1)}`;
};

function updateChrome(section) {
  const logueado = Boolean(session.token);
  nav.hidden = !logueado;
  navUser.textContent = logueado ? session.email : '';
  document.querySelectorAll('[data-nav]').forEach((a) => {
    if (a.dataset.nav === section) a.setAttribute('aria-current', 'page');
    else a.removeAttribute('aria-current');
  });
}

document.getElementById('logout').addEventListener('click', () => {
  session.clear();
  toast('Sesión cerrada');
  go('#/entrar');
});

window.addEventListener('session-expired', () => {
  toast('Tu sesión expiró. Vuelve a entrar.');
  go('#/entrar');
});

window.addEventListener('hashchange', route);

// ---------- enrutador ----------

async function route() {
  const id = ++routeId;
  const alive = () => id === routeId;
  const [section = '', arg, sub] = location.hash.replace(/^#\/?/, '').split('/').filter(Boolean);

  if (!section) return go(session.token ? '#/canciones' : '#/entrar');
  if (!session.token && !PUBLIC_VIEWS.includes(section)) return go('#/entrar');
  if (session.token && PUBLIC_VIEWS.includes(section)) return go('#/canciones');

  const view = views[section];
  updateChrome(section);
  if (!view) {
    app.innerHTML = '<p class="empty">Esa página no existe. <a href="#/canciones">Ir a canciones</a></p>';
    return;
  }

  app.innerHTML = '<p class="loading">Cargando…</p>';
  try {
    await view({ arg, sub, alive });
  } catch (err) {
    if (!alive()) return;
    app.innerHTML = `<div class="notice" role="alert">${esc(err.message)}</div>`;
  }
}

// ---------- entrada y registro ----------

function viewLogin() {
  app.innerHTML = `
    <section class="auth">
      <div class="auth-brand">
        <p class="wordmark"><span>Coda</span><span class="wordmark-hz">Hertz</span></p>
        <p class="auth-lede">Registra canciones, cuéntalas y organízalas en playlists.</p>
      </div>
      <form class="auth-form" id="f">
        <h1>Entrar</h1>
        <label>Correo
          <input name="email" type="email" autocomplete="email" required>
        </label>
        <label>Contraseña
          <input name="password" type="password" autocomplete="current-password" required>
        </label>
        <p class="form-error" id="err" role="alert"></p>
        <div class="actions">
          <button class="btn" type="submit">Entrar</button>
        </div>
        <p class="muted">¿Aún no tienes cuenta? <a href="#/registro">Regístrate</a></p>
      </form>
    </section>`;

  const form = document.getElementById('f');
  const err = document.getElementById('err');
  form.addEventListener('submit', async (e) => {
    e.preventDefault();
    setErr(err);
    const d = new FormData(form);
    try {
      const r = await api('/auth/login', {
        method: 'POST',
        body: { email: String(d.get('email')).trim(), password: d.get('password') },
      });
      session.save(r.token, r.email);
      go('#/canciones');
    } catch (ex) {
      setErr(err, ex.message);
    }
  });
}

function viewRegistro() {
  app.innerHTML = `
    <section class="auth">
      <div class="auth-brand">
        <p class="wordmark"><span>Coda</span><span class="wordmark-hz">Hertz</span></p>
        <p class="auth-lede">Crea tu cuenta y empieza a registrar la música que te importa.</p>
      </div>
      <form class="auth-form" id="f">
        <h1>Crear cuenta</h1>
        <label>Nombre
          <input name="nombre" autocomplete="name" required>
        </label>
        <label>Correo
          <input name="email" type="email" autocomplete="email" required>
        </label>
        <label>Contraseña
          <input name="password" type="password" autocomplete="new-password" required>
        </label>
        <p class="form-error" id="err" role="alert"></p>
        <div class="actions">
          <button class="btn" type="submit">Crear cuenta</button>
        </div>
        <p class="muted">¿Ya tienes cuenta? <a href="#/entrar">Entra aquí</a></p>
      </form>
    </section>`;

  const form = document.getElementById('f');
  const err = document.getElementById('err');
  form.addEventListener('submit', async (e) => {
    e.preventDefault();
    setErr(err);
    const d = new FormData(form);
    try {
      const r = await api('/auth/register', {
        method: 'POST',
        body: {
          nombre: String(d.get('nombre')).trim(),
          email: String(d.get('email')).trim(),
          password: d.get('password'),
        },
      });
      session.save(r.token, r.email);
      toast('Cuenta creada');
      go('#/canciones');
    } catch (ex) {
      setErr(err, ex.message);
    }
  });
}

// ---------- canciones ----------

const cancionRow = (c) => {
  const url = safeUrl(c.enlace);
  const imagenUrl = safeUrl(c.imagenUrl);
  const imagen = imagenUrl
    ? `<img class="portada" src="${esc(imagenUrl)}" alt="" loading="lazy">`
    : '<span class="portada portada-vacia"><i class="ti ti-disc" aria-hidden="true"></i></span>';
  const enlace = c.enlace
    ? url
      ? `<a class="ext" href="${esc(url)}" target="_blank" rel="noopener noreferrer">Dónde escucharla</a>`
      : `<p class="track-meta">Disponible en: ${esc(c.enlace)}</p>`
    : '';
  const promedio = c.promedio != null
    ? `<p class="estrellas">${estrellas(c.promedio)}</p>`
    : '';
    const llenas = Math.round(c.promedio ?? 0);
    const calificar = CALIFICACIONES_ACTIVAS
    ? `<form class="calificar" data-calificar="${esc(c.id)}" role="group" aria-label="Calificar canción">
         ${[5, 4, 3, 2, 1].map((n) => `<button type="submit" name="puntaje" value="${n}" class="estrella-btn${n <= llenas ? ' llena' : ''}" aria-label="${n} ${n === 1 ? 'estrella' : 'estrellas'}">★</button>`).join('')}
       </form>`
    : '';

  return `
    <li class="track">
      ${imagen}
      <div class="track-body">
        <h2 class="track-title">${esc(c.titulo)}</h2>
        <p class="track-meta">
          <span>${esc(c.artista?.nombre || 'Sin artista')}</span>
          <span>${esc(c.genero?.nombre || 'Sin género')}</span>
        </p>
        ${c.descripcion ? `<p class="track-desc">${esc(c.descripcion)}</p>` : ''}
        ${enlace}
        ${promedio}
        ${calificar}
      </div>
      <div class="row-actions">
        <a class="icon-btn" href="#/canciones/${esc(c.id)}/editar" aria-label="Editar canción">
          <i class="ti ti-edit" aria-hidden="true"></i>
        </a>
        <button type="button" class="icon-btn danger" data-del="${esc(c.id)}" data-titulo="${esc(c.titulo)}" aria-label="Eliminar canción">
          <i class="ti ti-trash" aria-hidden="true"></i>
        </button>
      </div>
    </li>`;
};

async function viewCanciones({ arg, sub, alive }) {
  if (arg === 'nueva') return formCancion(null, alive);
  if (arg && sub === 'editar') return formCancion(arg, alive);

  const [canciones, generos] = await Promise.all([api('/canciones'), api('/generos')]);
  if (!alive()) return;

  app.innerHTML = `
    <header class="page-head">
      <h1>Canciones</h1>
      <a class="btn" href="#/canciones/nueva">Nueva canción</a>
    </header>
    <form class="filters" id="filtros" role="search">
      <label>Buscar
        <input type="search" name="q" placeholder="Título o artista">
      </label>
      <label>Género
        <select name="genero">
          <option value="">Todos los géneros</option>
          ${generos.map((g) => `<option value="${esc(g.id)}">${esc(g.nombre)}</option>`).join('')}
        </select>
      </label>
    </form>
    <ul class="tracks" id="lista"></ul>`;

  const filtros = document.getElementById('filtros');
  const lista = document.getElementById('lista');

  const pintar = () => {
    const fd = new FormData(filtros);
    const q = String(fd.get('q') ?? '').trim().toLowerCase();
    const g = String(fd.get('genero') ?? '');
    const visibles = canciones.filter((c) =>
      (!q
        || (c.titulo || '').toLowerCase().includes(q)
        || (c.artista?.nombre || '').toLowerCase().includes(q))
      && (!g || String(c.genero?.id) === g));

    lista.innerHTML = visibles.length
      ? visibles.map(cancionRow).join('')
      : `<li class="empty">${canciones.length
          ? 'Ninguna canción coincide con la búsqueda.'
          : 'Aún no hay canciones. Registra la primera con “Nueva canción”.'}</li>`;
  };

  filtros.addEventListener('input', pintar);
  filtros.addEventListener('change', pintar);
  pintar();

  lista.addEventListener('click', async (e) => {
    const btn = e.target.closest('[data-del]');
    if (!btn) return;
    if (!confirm(`¿Eliminar «${btn.dataset.titulo}»? Esta acción no se puede deshacer.`)) return;
    try {
      await api(`/canciones/${btn.dataset.del}`, { method: 'DELETE' });
      toast('Canción eliminada');
      route();
    } catch (ex) {
      toast(ex.message);
    }
  });

  lista.addEventListener('submit', async (e) => {
    const form = e.target.closest('[data-calificar]');
    if (!form) return;
    e.preventDefault();
        const puntaje = Number(e.submitter?.value);
    if (!puntaje) return;
    try {
      await api(`/canciones/${form.dataset.calificar}/calificacion`, { method: 'POST', body: { puntaje } });
      toast('Calificación guardada');
      route();
    } catch (ex) {
      toast(ex.message);
    }
  });
}

async function formCancion(id, alive) {
  const [generos, artistas, actual] = await Promise.all([
    api('/generos'),
    api('/artistas'),
    id ? api(`/canciones/${id}`) : null,
  ]);
  if (!alive()) return;

  const c = actual ?? {};
  const opciones = (items, seleccionado) =>
    '<option value="">Sin asignar</option>' +
    items.map((i) =>
      `<option value="${esc(i.id)}" ${String(i.id) === String(seleccionado) ? 'selected' : ''}>${esc(i.nombre)}</option>`
    ).join('');

  app.innerHTML = `
    <header class="page-head">
      <h1>${id ? 'Editar canción' : 'Nueva canción'}</h1>
    </header>
    <form class="form narrow" id="f">
      <label>Título
        <input name="titulo" required maxlength="255" value="${esc(c.titulo)}">
      </label>
      <label>Descripción
        <textarea name="descripcion" rows="3" maxlength="500">${esc(c.descripcion)}</textarea>
      </label>
      <label>Enlace o lugar donde escucharla
        <input name="enlace" maxlength="500" placeholder="https://… o el nombre de la plataforma" value="${esc(c.enlace)}">
      </label>
      <label>Imagen (enlace, opcional)
        <input name="imagenUrl" maxlength="500" placeholder="https://…" value="${esc(c.imagenUrl)}">
      </label>
      <label>O sube una imagen desde tu computadora (JPG o PNG, máximo 2 MB)
        <input type="file" name="archivo" accept="image/jpeg,image/png">
      </label>
      <label>Artista
        <select name="artista">${opciones(artistas, c.artista?.id)}</select>
      </label>
      ${artistas.length ? '' : '<p class="muted">Aún no hay artistas. Puedes crearlos en la sección Artistas.</p>'}
      <label>Género
        <select name="genero">${opciones(generos, c.genero?.id)}</select>
      </label>
      ${generos.length ? '' : '<p class="muted">Aún no hay géneros. Puedes crearlos en la sección Géneros.</p>'}
      <p class="form-error" id="err" role="alert"></p>
      <div class="actions">
        <button class="btn" type="submit">${id ? 'Guardar cambios' : 'Guardar canción'}</button>
        <a class="link" href="#/canciones">Cancelar</a>
      </div>
    </form>`;

  const form = document.getElementById('f');
  const err = document.getElementById('err');
  const ref = (v) => (v ? { id: Number(v) } : null);

  form.addEventListener('submit', async (e) => {
    e.preventDefault();
    setErr(err);
    const d = new FormData(form);
    const body = {
      titulo: String(d.get('titulo')).trim(),
      descripcion: String(d.get('descripcion')).trim() || null,
      enlace: String(d.get('enlace')).trim() || null,
      imagenUrl: String(d.get('imagenUrl')).trim() || null,
      artista: ref(d.get('artista')),
      genero: ref(d.get('genero')),
    };
    const archivo = d.get('archivo');
    try {
      let cancionId = id;
      if (id) {
        await api(`/canciones/${id}`, { method: 'PUT', body });
      } else {
        const nueva = await api('/canciones', { method: 'POST', body });
        cancionId = nueva.id;
      }
      if (archivo && archivo.size > 0) {
        await subirImagen(cancionId, archivo);
      }
      toast(id ? 'Cambios guardados' : 'Canción guardada');
      go('#/canciones');
    } catch (ex) {
      setErr(err, ex.message);
    }
  });
}

// ---------- artistas y géneros (mismo patrón CRUD) ----------

function crudView(cfg) {
  return async ({ alive }) => {
    const items = await api(cfg.path);
    if (!alive()) return;

    const byId = new Map(items.map((i) => [String(i.id), i]));
    const campo = (f) => f.textarea
      ? `<label>${esc(f.label)}
           <textarea name="${f.name}" rows="3" maxlength="${f.max}" ${f.required ? 'required' : ''}></textarea>
         </label>`
      : `<label>${esc(f.label)}
           <input name="${f.name}" maxlength="${f.max}" ${f.required ? 'required' : ''}>
         </label>`;

    const fila = (i) => `
      <li class="row">
        <div class="row-body">
          <h2 class="row-title">${esc(i[cfg.titulo])}</h2>
          ${cfg.detalle(i)}
        </div>
        <div class="row-actions">
          <button type="button" class="icon-btn" data-edit="${esc(i.id)}" aria-label="Editar">
            <i class="ti ti-edit" aria-hidden="true"></i>
          </button>
          <button type="button" class="icon-btn danger" data-del="${esc(i.id)}" data-nombre="${esc(i[cfg.titulo])}" aria-label="Eliminar">
            <i class="ti ti-trash" aria-hidden="true"></i>
          </button>
        </div>
      </li>`;

    app.innerHTML = `
      <header class="page-head"><h1>${esc(cfg.titulo_pagina)}</h1></header>
      <div class="split">
        <section class="split-form">
          <h2 id="form-titulo">Agregar ${esc(cfg.singular)}</h2>
          <form class="form" id="f">
            ${cfg.campos.map(campo).join('')}
            <p class="form-error" id="err" role="alert"></p>
            <div class="actions">
              <button class="btn" type="submit">Guardar</button>
              <button type="button" class="link-btn" id="cancelar" hidden>Cancelar edición</button>
            </div>
          </form>
        </section>
        <ul class="rows" id="lista">
          ${items.length ? items.map(fila).join('') : `<li class="empty">${esc(cfg.vacio)}</li>`}
        </ul>
      </div>`;

    const form = document.getElementById('f');
    const err = document.getElementById('err');
    const cancelar = document.getElementById('cancelar');
    const formTitulo = document.getElementById('form-titulo');
    const lista = document.getElementById('lista');
    let editandoId = null;

    const reset = () => {
      editandoId = null;
      form.reset();
      formTitulo.textContent = `Agregar ${cfg.singular}`;
      form.querySelector('button[type="submit"]').textContent = 'Guardar';
      cancelar.hidden = true;
      setErr(err);
    };
    cancelar.addEventListener('click', reset);

    lista.addEventListener('click', async (e) => {
      const editar = e.target.closest('[data-edit]');
      const borrar = e.target.closest('[data-del]');

      if (editar) {
        const item = byId.get(editar.dataset.edit);
        editandoId = editar.dataset.edit;
        cfg.campos.forEach((f) => { form.elements[f.name].value = item[f.name] ?? ''; });
        formTitulo.textContent = `Editar ${cfg.singular}`;
        form.querySelector('button[type="submit"]').textContent = 'Guardar cambios';
        cancelar.hidden = false;
        form.elements[cfg.campos[0].name].focus();
        return;
      }

      if (borrar) {
        if (!confirm(`¿Eliminar «${borrar.dataset.nombre}»?`)) return;
        try {
          await api(`${cfg.path}/${borrar.dataset.del}`, { method: 'DELETE' });
          toast(`${cfg.singular[0].toUpperCase()}${cfg.singular.slice(1)} eliminado`);
          route();
        } catch (ex) {
          toast(ex.message);
        }
      }
    });

    form.addEventListener('submit', async (e) => {
      e.preventDefault();
      setErr(err);
      const d = new FormData(form);
      const body = {};
      cfg.campos.forEach((f) => {
        const v = String(d.get(f.name) ?? '').trim();
        body[f.name] = v || null;
      });
      try {
        if (editandoId) await api(`${cfg.path}/${editandoId}`, { method: 'PUT', body });
        else await api(cfg.path, { method: 'POST', body });
        toast(editandoId ? 'Cambios guardados' : `${cfg.singular[0].toUpperCase()}${cfg.singular.slice(1)} guardado`);
        route();
      } catch (ex) {
        setErr(err, ex.message);
      }
    });
  };
}

const viewArtistas = crudView({
  path: '/artistas',
  titulo_pagina: 'Artistas',
  singular: 'artista',
  titulo: 'nombre',
  vacio: 'Aún no hay artistas. Agrega el primero con el formulario.',
  campos: [
    { name: 'nombre', label: 'Nombre', required: true, max: 255 },
    { name: 'paisOrigen', label: 'País de origen', max: 255 },
    { name: 'biografia', label: 'Biografía', textarea: true, max: 1000 },
  ],
  detalle: (a) => `
    ${a.paisOrigen ? `<p class="row-meta">${esc(a.paisOrigen)}</p>` : ''}
    ${a.biografia ? `<p class="row-desc">${esc(a.biografia)}</p>` : ''}`,
});

const viewGeneros = crudView({
  path: '/generos',
  titulo_pagina: 'Géneros',
  singular: 'género',
  titulo: 'nombre',
  vacio: 'Aún no hay géneros. Agrega el primero con el formulario.',
  campos: [
    { name: 'nombre', label: 'Nombre', required: true, max: 255 },
    { name: 'descripcion', label: 'Descripción', textarea: true, max: 300 },
  ],
  detalle: (g) => (g.descripcion ? `<p class="row-desc">${esc(g.descripcion)}</p>` : ''),
});

// ---------- ranking ----------

async function viewRanking({ alive }) {
  const ranking = await api('/canciones/ranking');
  if (!alive()) return;

  app.innerHTML = `
    <header class="page-head"><h1>Ranking</h1></header>
    <ol class="tracks">
      ${ranking.length
        ? ranking.map((c, i) => `
            <li class="track">
              <span class="puesto">${i + 1}</span>
              <div class="track-body">
                <h2 class="track-title">${esc(c.titulo)}</h2>
                <p class="track-meta">
                  <span>${esc(c.artista?.nombre || 'Sin artista')}</span>
                  <span>${esc(c.totalCalificaciones ?? 0)} calificaciones</span>
                </p>
              </div>
              <p class="estrellas">${estrellas(c.promedio)}</p>
            </li>`).join('')
        : '<li class="empty">Todavía no hay calificaciones.</li>'}
    </ol>`;
}

// ---------- playlists ----------

async function viewPlaylists({ arg, alive }) {
  if (arg) return viewPlaylist(arg, alive);

  const lista = await api('/playlists');
  if (!alive()) return;

  app.innerHTML = `
    <header class="page-head"><h1>Playlists</h1></header>
    <div class="split">
      <section class="split-form">
        <h2>Nueva playlist</h2>
        <form class="form" id="f">
          <label>Nombre
            <input name="nombre" required maxlength="255">
          </label>
          <label>Descripción
            <textarea name="descripcion" rows="3" maxlength="500"></textarea>
          </label>
          <p class="form-error" id="err" role="alert"></p>
          <div class="actions"><button class="btn" type="submit">Crear playlist</button></div>
        </form>
      </section>
      <ul class="rows" id="rows">
        ${lista.length ? '' : '<li class="empty">Aún no tienes playlists. Crea una con el formulario.</li>'}
        ${lista.map((p) => {
          const n = p.canciones?.length ?? 0;
          return `
            <li class="row">
              <div class="row-body">
                <h2 class="row-title"><a href="#/playlists/${esc(p.id)}">${esc(p.nombre)}</a></h2>
                <p class="row-meta">${n} ${n === 1 ? 'canción' : 'canciones'}</p>
                ${p.descripcion ? `<p class="row-desc">${esc(p.descripcion)}</p>` : ''}
              </div>
            </li>`;
        }).join('')}
      </ul>
    </div>`;

  const form = document.getElementById('f');
  const err = document.getElementById('err');
  form.addEventListener('submit', async (e) => {
    e.preventDefault();
    setErr(err);
    const d = new FormData(form);
    try {
      await api('/playlists', {
        method: 'POST',
        body: {
          nombre: String(d.get('nombre')).trim(),
          descripcion: String(d.get('descripcion')).trim() || null,
        },
      });
      toast('Playlist creada');
      route();
    } catch (ex) {
      setErr(err, ex.message);
    }
  });
}

async function viewPlaylist(id, alive) {
  const [p, canciones] = await Promise.all([api(`/playlists/${id}`), api('/canciones')]);
  if (!alive()) return;

  const enPlaylist = new Set(p.canciones.map((c) => String(c.id)));
  const disponibles = canciones.filter((c) => !enPlaylist.has(String(c.id)));

  app.innerHTML = `
    <header class="page-head">
      <div>
        <a class="back" href="#/playlists">Todas las playlists</a>
        <h1>${esc(p.nombre)}</h1>
        ${p.descripcion ? `<p class="lede">${esc(p.descripcion)}</p>` : ''}
      </div>
      <button type="button" class="link-btn danger" id="borrar">Eliminar playlist</button>
    </header>

    <form class="inline-form" id="agregar">
      <label>Agregar canción
        <select name="cancion" ${disponibles.length ? 'required' : 'disabled'}>
          ${disponibles.length
            ? '<option value="">Elige una canción</option>' +
              disponibles.map((c) => `<option value="${esc(c.id)}">${esc(c.titulo)}</option>`).join('')
            : '<option>No hay más canciones disponibles</option>'}
        </select>
      </label>
      <button class="btn" type="submit" ${disponibles.length ? '' : 'disabled'}>Agregar</button>
    </form>
    <p class="form-error" id="err" role="alert"></p>

    <ul class="tracks" id="lista">
      ${p.canciones.length
        ? p.canciones.map((c) => `
            <li class="track">
              <div class="track-body">
                <h2 class="track-title">${esc(c.titulo)}</h2>
                <p class="track-meta">
                  <span>${esc(c.artista?.nombre || 'Sin artista')}</span>
                  <span>${esc(c.genero?.nombre || 'Sin género')}</span>
                </p>
              </div>
              <div class="row-actions">
                <button type="button" class="link-btn danger" data-quitar="${esc(c.id)}" data-titulo="${esc(c.titulo)}">Quitar</button>
              </div>
            </li>`).join('')
        : '<li class="empty">Esta playlist está vacía. Agrega una canción arriba.</li>'}
    </ul>`;

  const err = document.getElementById('err');

  document.getElementById('agregar').addEventListener('submit', async (e) => {
    e.preventDefault();
    setErr(err);
    const cancionId = new FormData(e.currentTarget).get('cancion');
    if (!cancionId) return setErr(err, 'Elige una canción para agregar.');
    try {
      await api(`/playlists/${id}/canciones/${cancionId}`, { method: 'POST' });
      toast('Canción agregada a la playlist');
      route();
    } catch (ex) {
      setErr(err, ex.message);
    }
  });

  document.getElementById('lista').addEventListener('click', async (e) => {
    const btn = e.target.closest('[data-quitar]');
    if (!btn) return;
    try {
      await api(`/playlists/${id}/canciones/${btn.dataset.quitar}`, { method: 'DELETE' });
      toast(`«${btn.dataset.titulo}» se quitó de la playlist`);
      route();
    } catch (ex) {
      toast(ex.message);
    }
  });

  document.getElementById('borrar').addEventListener('click', async () => {
    if (!confirm(`¿Eliminar la playlist «${p.nombre}»? Las canciones no se borran.`)) return;
    try {
      await api(`/playlists/${id}`, { method: 'DELETE' });
      toast('Playlist eliminada');
      go('#/playlists');
    } catch (ex) {
      toast(ex.message);
    }
  });
}

// ---------- tabla de vistas ----------

const views = {
  entrar: viewLogin,
  registro: viewRegistro,
  canciones: viewCanciones,
  artistas: viewArtistas,
  generos: viewGeneros,
  playlists: viewPlaylists,
  ranking: viewRanking,
};

route();
